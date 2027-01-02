package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.entity.Status;
import BsK.common.Protocol;
import BsK.common.packet.Packet;
import BsK.common.packet.req.CallPatientRequest;
import BsK.common.packet.req.GetCheckUpQueueRequest;
import BsK.common.packet.req.GetCheckUpQueueUpdateRequest;
import BsK.common.packet.req.LoginRequest;
import BsK.common.packet.req.LogoutRequest;
import BsK.common.packet.req.SaveClinicInfoRequest;
import BsK.common.packet.req.WatchRoomsRequest;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.packet.res.ClinicInfoResponse;
import BsK.common.packet.res.GetCheckUpQueueUpdateResponse;
import BsK.common.packet.res.LoginSuccessResponse;
import BsK.common.util.RoomCalls;
import BsK.server.network.handler.CallPage;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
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

  private static HttpRequest.Builder to(String path) throws Exception {
    return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + TestServer.start() + path)).timeout(REPLY);
  }

  private static HttpResponse<String> get(String path) throws Exception {
    return BROWSER.send(to(path).build(), HttpResponse.BodyHandlers.ofString());
  }

  private static HttpRequest callRequest(String form) throws Exception {
    return to("/goi/call").header(CallPage.CALL_HEADER, "1").POST(HttpRequest.BodyPublishers.ofString(form)).build();
  }

  private static HttpResponse<String> call(String form) throws Exception {
    return BROWSER.send(callRequest(form), HttpResponse.BodyHandlers.ofString());
  }

  private static void assertState(String expected, HttpResponse<String> answer) {
    assertEquals(200, answer.statusCode());
    assertEquals(expected, answer.body());
  }

  private void assertOnTv(int room, String number, Status status) {
    assertEquals(new CallPatientResponse(-1, room, number, status), tv.require(CallPatientResponse.class));
  }

  @Test
  @DisplayName("the page is sent and may not be shown inside another website")
  void page() throws Exception {
    HttpResponse<String> page = get("/goi");
    assertEquals(200, page.statusCode());
    assertTrue(page.body().contains("GỌI SỐ TIẾP THEO"));
    assertEquals("DENY", page.headers().firstValue("X-Frame-Options").orElse(""));
    assertEquals("no-store", page.headers().firstValue("Cache-Control").orElse(""));
  }

  @Test
  @DisplayName("every button of the page reaches the TV")
  void calls() throws Exception {
    assertState("{\"rooms\":[0,0,0],\"next\":1}", get("/goi/state"));
    assertState("{\"rooms\":[0,0,1],\"next\":2}", call("room=3&action=next"));
    assertOnTv(3, "01", Status.PROCESSING);
    assertState("{\"rooms\":[0,0,1],\"next\":2}", call("room=3&action=again"));
    assertOnTv(3, "01", Status.PROCESSING);
    assertState("{\"rooms\":[0,0,20],\"next\":21}", call("room=3&action=number&number=20"));
    assertOnTv(3, "20", Status.PROCESSING);
    assertState("{\"rooms\":[0,0,0],\"next\":21}", call("room=3&action=free"));
    assertOnTv(3, "", Status.EMPTY);
    assertState("{\"rooms\":[0,0,0],\"next\":21}", call("room=3&action=again")); // nobody there
    tv.send(RoomCalls.nextTicket(1)); // a normal station goes on from there
    assertOnTv(1, "21", Status.PROCESSING);
    assertState("{\"rooms\":[21,0,0],\"next\":22}", get("/goi/state"));
  }

  @Test
  @DisplayName("a patient called at the check-up page stays the same patient, but the web page sees only the number")
  void patient() throws Exception {
    tv.send(new CallPatientRequest(2, 777, "5", Status.PROCESSING));
    assertEquals(777, tv.require(CallPatientResponse.class).getPatientId());
    assertState("{\"rooms\":[0,5,0],\"next\":6}", call("room=2&action=again"));
    assertEquals(777, tv.require(CallPatientResponse.class).getPatientId());
  }

  @Test
  @DisplayName("a TV without a login gets the rooms, the calls and the clinic, but never a patient")
  void tvWithoutLogin() throws Exception {
    TestServer.insert("DELETE FROM Clinic");
    TestServer.insert("INSERT INTO Clinic(name,address,phone,prefix) VALUES ('Old','A','1','P')");
    TestClient screen = guest();
    tv.send(new CallPatientRequest(1, 776, "4", Status.PROCESSING));
    tv.require(CallPatientResponse.class);
    assertNull(screen.await(CallPatientResponse.class, Duration.ofMillis(300)), "before it asked");

    screen.send(new WatchRoomsRequest());
    assertEquals(new ClinicInfoResponse("Old", "A", "1", "P"), screen.require(ClinicInfoResponse.class));
    CallPatientResponse earlier = new CallPatientResponse(-1, 1, "4", Status.PROCESSING, true);
    assertEquals(earlier, screen.require(CallPatientResponse.class)); // the highest number
    assertEquals(earlier, screen.require(CallPatientResponse.class)); // the room
    tv.send(new CallPatientRequest(2, 777, "5", Status.PROCESSING));
    assertEquals(new CallPatientResponse(-1, 2, "5", Status.PROCESSING), screen.require(CallPatientResponse.class));
    assertEquals(777, tv.require(CallPatientResponse.class).getPatientId());

    // It only watches: it can neither call nor read or change anything
    screen.send(RoomCalls.nextTicket(3));
    screen.send(new GetCheckUpQueueRequest(0));
    screen.send(new SaveClinicInfoRequest("X", "", "", ""));
    TestClient admin = admin();
    admin.send(new SaveClinicInfoRequest("New", "B", "2", "P"));
    assertEquals(new ClinicInfoResponse("New", "B", "2", "P"), screen.require(ClinicInfoResponse.class));
    admin.send(new GetCheckUpQueueUpdateRequest(0)); // goes to all stations
    admin.require(GetCheckUpQueueUpdateResponse.class);
    tv.send(RoomCalls.nextTicket(3));
    assertEquals(new CallPatientResponse(-1, 3, "06", Status.PROCESSING), screen.require(CallPatientResponse.class));
    assertTrue(screen.drain(Packet.class).isEmpty());
  }

  @Test
  @DisplayName("a TV on which somebody logs in gets each call once, and none after the logout")
  void tvThenLogin() throws Exception {
    TestClient screen = guest();
    screen.send(new WatchRoomsRequest());
    screen.request(new LoginRequest(TestServer.USER, TestServer.PASSWORD, 0, Protocol.VERSION), LoginSuccessResponse.class);
    tv.send(new CallPatientRequest(2, 777, "5", Status.PROCESSING));
    assertEquals(777, screen.require(CallPatientResponse.class).getPatientId());
    assertNull(screen.await(CallPatientResponse.class, Duration.ofMillis(300)));
    screen.send(new LogoutRequest());
    screen.send(new WatchRoomsRequest()); // opened again afterwards
    assertEquals(-1, screen.require(CallPatientResponse.class).getPatientId());
    screen.send(new LogoutRequest());
    Thread.sleep(300);
    screen.drain(Packet.class);
    tv.send(RoomCalls.nextTicket(1));
    tv.require(CallPatientResponse.class);
    assertNull(screen.await(Packet.class, Duration.ofMillis(300)));
  }

  @Test
  @DisplayName("the web page and the stations never get the same next number")
  void sameMoment() throws Exception {
    List<CompletableFuture<HttpResponse<String>>> answers = new ArrayList<>();
    for (int i = 0; i < 10; i++) {
      answers.add(BROWSER.sendAsync(callRequest("room=3&action=next"), HttpResponse.BodyHandlers.ofString()));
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
  @DisplayName("another website that is open on a PC of the clinic cannot call")
  void otherWebsite() throws Exception {
    HttpRequest form = to("/goi/call").header("Content-Type", "application/x-www-form-urlencoded")
        .POST(HttpRequest.BodyPublishers.ofString("room=3&action=next")).build();
    assertEquals(403, BROWSER.send(form, HttpResponse.BodyHandlers.ofString()).statusCode());
    // A browser asks this first before it sends another website's header; only a permission would let it go on
    HttpResponse<String> question = BROWSER.send(to("/goi/call").header("Access-Control-Request-Headers", CallPage.CALL_HEADER)
        .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
    assertEquals(405, question.statusCode());
    assertTrue(question.headers().map().keySet().stream().noneMatch(name -> name.startsWith("access-control")));
    assertState("{\"rooms\":[0,0,0],\"next\":1}", get("/goi/state"));
    assertTrue(tv.drain(CallPatientResponse.class).isEmpty());
  }

  @Test
  @DisplayName("only addresses of the local network may use the page")
  void localOnly() throws Exception {
    for (String local : List.of("127.0.0.1", "192.168.1.20", "10.0.0.5", "172.16.3.4", "169.254.7.7", "::1", "fe80::1", "fd12::1")) {
      assertTrue(CallPage.isLocal(InetAddress.getByName(local)), local);
    }
    for (String outside : List.of("8.8.8.8", "113.160.0.1", "172.32.0.1", "192.169.1.1", "2001:db8::1")) {
      assertFalse(CallPage.isLocal(InetAddress.getByName(outside)), outside);
    }
  }

  @Test
  @DisplayName("the links shown on the server lead to addresses that the page accepts")
  void links() throws Exception {
    for (String link : CallPage.links(1999)) {
      URI uri = URI.create(link);
      assertEquals(1999, uri.getPort());
      assertEquals("/goi", uri.getPath());
      assertTrue(CallPage.isLocal(InetAddress.getByName(uri.getHost())) && !uri.getHost().startsWith("127."), link);
    }
  }

  @Test
  @DisplayName("requests that the page never sends are refused")
  void nonsense() throws Exception {
    for (String form : List.of("", "room=3", "action=next", "room=0&action=next", "room=4&action=next",
        "room=-1&action=next", "room=3&action=delete", "room=3&action=number", "room=3&action=number&number=0",
        "room=3&action=number&number=1000", "room=3&action=number&number=5x", "room=%zz&action=next",
        "room=3&action=next&x=" + "x".repeat(300))) {
      assertEquals(400, call(form).statusCode(), form);
    }
    assertEquals(405, get("/goi/call").statusCode());
    assertEquals(404, get("/goi/database").statusCode());
    assertTrue(tv.drain(CallPatientResponse.class).isEmpty());
  }
}
