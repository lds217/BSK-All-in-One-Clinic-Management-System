package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.Protocol;
import BsK.common.packet.Packet;
import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import BsK.server.network.manager.SessionManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SecurityTest extends ServerTestBase {

  private static String data() {
    return TestServer.query("SELECT (SELECT COUNT(*) FROM Customer)||'/'||(SELECT COUNT(*) FROM Checkup)||'/'||"
        + "(SELECT group_concat(user_name||role_name||deleted) FROM User)||'/'||"
        + "(SELECT group_concat(med_name||med_selling_price) FROM Medicine)||'/'||"
        + "(SELECT group_concat(service_name||service_cost) FROM Service)||'/'||(SELECT COUNT(*) FROM Doctor)");
  }

  private static List<Packet> adminOnly(int checkup) {
    return List.of(
        new DeleteCheckupRequest(checkup, 0),
        new AddUserRequest("intruder", "x", "x", "x", "ADMIN", false),
        new EditUserRequest("2", TestServer.USER, "", "QA", "User", "ADMIN", false),
        new AddMedicineRequest("X", "", "", "v", 1.0, "", false, false, ""),
        new EditMedicineRequest("1", "X", "", "", "v", 1.0, "", false, false, ""),
        new AddServiceRequest("X", 1.0, false),
        new EditServiceRequest("1", "X", 1.0, false),
        new AddDoctorRequest("X", "X", false),
        new GetAllUserInfoRequest());
  }

  @Test
  @DisplayName("without login nothing can be read or changed, and no broadcasts are received")
  void guestCanDoNothing() throws Exception {
    TestClient guest = guest();
    TestClient desk = user();
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    String before = data();
    adminOnly(checkup).forEach(guest::send);
    guest.send(new AddPatientRequest("X", "X", 0L, "0911111111", "", "Nam", null));
    guest.send(new Form(checkup, patient).packet());
    guest.send(new GetCheckUpQueueRequest(0));
    desk.request(new Form(checkup, patient).packet(), SaveCheckupRes.class); // triggers broadcasts
    assertNull(guest.await(Packet.class, Duration.ofSeconds(1)), "guest received data");
    assertEquals(before, data());
  }

  @Test
  @DisplayName("a USER account cannot do any admin action")
  void userCannotDoAdminActions() throws Exception {
    TestClient user = user();
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    String before = data();
    adminOnly(checkup).forEach(user::send);
    Thread.sleep(1000);
    TestServer.awaitIdle();
    assertEquals(before, data());
    assertTrue(user.drain(GetAllUserInfoResponse.class).isEmpty());
  }

  @Test
  @DisplayName("wrong password, SQL injection and image path traversal are refused")
  void simpleAttacksAreRefused() throws Exception {
    TestClient guest = guest();
    for (String name : List.of(TestServer.ADMIN, "' OR 1=1 --")) {
      guest.request(new LoginRequest(name, "wrong", 0, Protocol.VERSION), ErrorResponse.class);
    }
    TestClient user = user();
    for (String name : List.of("../evil.jpg", "..\\evil.jpg", "C:evil.jpg")) {
      assertFalse(user.request(new UploadCheckupImageRequest("1", new byte[] {1}, name),
          UploadCheckupImageResponse.class).isSuccess());
    }
    assertFalse(user.request(new UploadCheckupImageRequest("..", new byte[] {1}, "evil.jpg"),
        UploadCheckupImageResponse.class).isSuccess());
    assertFalse(Files.exists(Path.of("evil.jpg")));
  }

  @Test
  @DisplayName("two accounts with the same user name must be refused")
  void duplicateUserName() throws Exception {
    TestClient admin = admin();
    admin.send(new AddUserRequest(TestServer.USER, "another", "x", "x", "USER", false));
    admin.await(GetAllUserInfoResponse.class, REPLY);
    assertEquals(1, TestServer.count("SELECT COUNT(*) FROM User WHERE user_name=?", TestServer.USER));
  }

  @Test
  @DisplayName("a station that closes normally must disappear from the server's session list")
  void closedStationIsForgotten() throws Exception {
    Thread.sleep(500);
    int before = SessionManager.getAllConnections().size();
    for (int i = 0; i < 3; i++) {
      TestClient.login(TestServer.start(), TestServer.USER).close();
    }
    Thread.sleep(2000);
    assertEquals(before, SessionManager.getAllConnections().size(), "sessions after 3 stations came and left");
  }
}
