package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.entity.Status;
import BsK.common.packet.req.CallPatientRequest;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.util.RoomCalls;
import BsK.server.network.handler.CallPage;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The web page that calls numbers from a PC without the client. */
class CallPageTest extends ServerTestBase {
  private static final HttpClient BROWSER = HttpClient.newHttpClient();
  private TestClient tv;

  @BeforeEach
  void startOver() throws Exception {
    tv = user();
    tv.send(RoomCalls.startOver());
    while (tv.require(CallPatientResponse.class).getRoomId() != 0) { /* calls of an earlier test */ }
  }

  @AfterEach
  void unlock() {
    TestServer.callPageNanos += CallPage.LOCK.toNanos();
  }

  private static HttpRequest.Builder to(String path, String pin) throws Exception {
    var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + TestServer.start() + path)).timeout(REPLY);
    return pin == null ? request : request.header(CallPage.PIN_HEADER, pin);
  }

  private static HttpResponse<String> get(String path, String pin) throws Exception {
    return BROWSER.send(to(path, pin).build(), HttpResponse.BodyHandlers.ofString());
  }

  private static HttpRequest callRequest(String form, String pin) throws Exception {
    return to("/goi/call", pin).POST(HttpRequest.BodyPublishers.ofString(form)).build();
  }

  private static HttpResponse<String> call(String form, String pin) throws Exception {
    return BROWSER.send(callRequest(form, pin), HttpResponse.BodyHandlers.ofString());
  }

  private static void assertState(String expected, HttpResponse<String> answer) {
    assertEquals(200, answer.statusCode());
    assertEquals(expected, answer.body());
  }

  private void assertOnTv(int room, String number, Status status) {
    assertEquals(new CallPatientResponse(-1, room, number, status), tv.require(CallPatientResponse.class));
  }

  @Test
  @DisplayName("the page is sent without a PIN and may not be shown inside another website")
  void page() throws Exception {
    HttpResponse<String> page = get("/goi", null);
    assertEquals(200, page.statusCode());
    assertTrue(page.body().contains("GỌI SỐ TIẾP THEO"));
    assertEquals("DENY", page.headers().firstValue("X-Frame-Options").orElse(""));
    assertEquals("no-store", page.headers().firstValue("Cache-Control").orElse(""));
  }

  @Test
  @DisplayName("every button of the page reaches the TV")
  void calls() throws Exception {
    assertState("{\"rooms\":[0,0,0],\"next\":1}", get("/goi/state", TestServer.CALL_PIN));
    assertState("{\"rooms\":[0,0,1],\"next\":2}", call("room=3&action=next", TestServer.CALL_PIN));
    assertOnTv(3, "01", Status.PROCESSING);
    assertState("{\"rooms\":[0,0,1],\"next\":2}", call("room=3&action=again", TestServer.CALL_PIN));
    assertOnTv(3, "01", Status.PROCESSING);
    assertState("{\"rooms\":[0,0,20],\"next\":21}", call("room=3&action=number&number=20", TestServer.CALL_PIN));
    assertOnTv(3, "20", Status.PROCESSING);
    assertState("{\"rooms\":[0,0,0],\"next\":21}", call("room=3&action=free", TestServer.CALL_PIN));
    assertOnTv(3, "", Status.EMPTY);
    assertState("{\"rooms\":[0,0,0],\"next\":21}", call("room=3&action=again", TestServer.CALL_PIN)); // nobody there
    tv.send(RoomCalls.nextTicket(1)); // a normal station goes on from there
    assertOnTv(1, "21", Status.PROCESSING);
    assertState("{\"rooms\":[21,0,0],\"next\":22}", get("/goi/state", TestServer.CALL_PIN));
  }

  @Test
  @DisplayName("a patient called at the check-up page stays the same patient, but the web page sees only the number")
  void patient() throws Exception {
    tv.send(new CallPatientRequest(2, 777, "5", Status.PROCESSING));
    assertEquals(777, tv.require(CallPatientResponse.class).getPatientId());
    assertState("{\"rooms\":[0,5,0],\"next\":6}", call("room=2&action=again", TestServer.CALL_PIN));
    assertEquals(777, tv.require(CallPatientResponse.class).getPatientId());
  }

  @Test
  @DisplayName("the web page and the stations never get the same next number")
  void sameMoment() throws Exception {
    List<CompletableFuture<HttpResponse<String>>> answers = new ArrayList<>();
    for (int i = 0; i < 10; i++) {
      answers.add(BROWSER.sendAsync(callRequest("room=3&action=next", TestServer.CALL_PIN), HttpResponse.BodyHandlers.ofString()));
      tv.send(RoomCalls.nextTicket(1));
    }
    for (var answer : answers) {
      assertEquals(200, answer.get().statusCode());
    }
    for (int number = 1; number <= 20; number++) {
      assertEquals(number, RoomCalls.number(tv.require(CallPatientResponse.class)));
    }
  }

  @Test
  @DisplayName("without the right PIN nothing is shown or called")
  void wrongPin() throws Exception {
    assertEquals(403, get("/goi/state", null).statusCode());
    assertEquals("{}", get("/goi/state", "1111").body());
    assertEquals(403, call("room=3&action=next", "1111").statusCode());
    assertState("{\"rooms\":[0,0,0],\"next\":1}", get("/goi/state", TestServer.CALL_PIN));
    assertTrue(tv.drain(CallPatientResponse.class).isEmpty());
  }

  @Test
  @DisplayName("after too many wrong PINs even the right one has to wait, and the stations work on")
  void lock() throws Exception {
    for (int i = 0; i < CallPage.MAX_WRONG_PINS; i++) {
      assertEquals(403, get("/goi/state", "000" + i).statusCode());
    }
    assertEquals(429, get("/goi/state", TestServer.CALL_PIN).statusCode());
    assertEquals(429, call("room=3&action=next", TestServer.CALL_PIN).statusCode());
    tv.send(RoomCalls.nextTicket(1));
    assertOnTv(1, "01", Status.PROCESSING);
    TestServer.callPageNanos += CallPage.LOCK.toNanos();
    assertState("{\"rooms\":[1,0,0],\"next\":2}", get("/goi/state", TestServer.CALL_PIN));
  }

  @Test
  @DisplayName("requests that the page never sends are refused")
  void nonsense() throws Exception {
    for (String form : List.of("", "room=3", "action=next", "room=0&action=next", "room=4&action=next",
        "room=-1&action=next", "room=3&action=delete", "room=3&action=number", "room=3&action=number&number=0",
        "room=3&action=number&number=1000", "room=3&action=number&number=5x", "room=%zz&action=next",
        "room=3&action=next&x=" + "x".repeat(300))) {
      assertEquals(400, call(form, TestServer.CALL_PIN).statusCode(), form);
    }
    assertEquals(405, get("/goi/call", TestServer.CALL_PIN).statusCode());
    assertEquals(404, get("/goi/database", TestServer.CALL_PIN).statusCode());
    assertTrue(tv.drain(CallPatientResponse.class).isEmpty());
  }

  @Test
  @DisplayName("the page is off unless the PIN is 4 to 12 digits")
  void off() {
    for (String pin : List.of("", "123", "abcd", "1234567890123")) {
      assertFalse(new CallPage(pin).isOn(), pin);
    }
    assertTrue(new CallPage("1234").isOn());
  }
}
