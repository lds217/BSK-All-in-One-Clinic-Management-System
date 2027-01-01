package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.Error;
import BsK.common.packet.Packet;
import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import java.sql.Connection;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Accounts, medicines, services, doctors: user name rules and the lists that the server sends back. */
class AdminDataTest extends ServerTestBase {

  private static final Packet NAME_TAKEN = new ErrorResponse(Error.USERNAME_EXISTS);

  private static AddUserRequest add(String name, boolean deleted) {
    return new AddUserRequest(name, "secret", "L", "F", "USER", deleted);
  }

  private static EditUserRequest edit(int id, String name, String password, boolean deleted) {
    return new EditUserRequest(String.valueOf(id), name, password, "L", "Edited", "USER", deleted);
  }

  private static int account(String name, boolean deleted) {
    return TestServer.insert("INSERT INTO User(user_name,last_name,first_name,password,role_name,deleted) "
        + "SELECT ?,'L','F',password,'USER',? FROM User WHERE user_id=1", name, deleted ? 1 : 0);
  }

  private static int active(String name) {
    return TestServer.count("SELECT COUNT(*) FROM User WHERE user_name=? AND deleted=0", name);
  }

  /** The answer to an account request: the new list or an error, whichever comes first. */
  private static Packet answer(TestClient admin) {
    long deadline = System.nanoTime() + REPLY.toNanos();
    while (System.nanoTime() < deadline) {
      Packet p = admin.await(GetAllUserInfoResponse.class, Duration.ofMillis(20));
      if (p == null) {
        p = admin.await(ErrorResponse.class, Duration.ofMillis(20));
      }
      if (p != null) {
        return p;
      }
    }
    return fail("no answer within " + REPLY.toSeconds() + " s");
  }

  private static void assertAccepted(TestClient admin, Packet request) {
    admin.send(request);
    assertInstanceOf(GetAllUserInfoResponse.class, answer(admin), request.toString());
  }

  private static void assertNameTaken(TestClient admin, Packet request) {
    admin.send(request);
    assertEquals(NAME_TAKEN, answer(admin), request.toString());
  }

  // ---- the clinic ----

  @Test
  @DisplayName("the clinic's details saved by an admin reach all stations and stay one row")
  void saveClinic() throws Exception {
    TestClient admin = admin();
    TestClient other = user();
    TestServer.insert("DELETE FROM Clinic");
    TestServer.insert("INSERT INTO Clinic(name,address,phone,prefix) VALUES ('Old','Old','1','P')");
    for (String name : List.of("BS. Nguyễn Thị Mẫu", "O'Brien; DROP TABLE Clinic")) {
      admin.send(new SaveClinicInfoRequest(" " + name + " ", "1 Đường Hòa", "0911111111", ""));
      ClinicInfoResponse saved = new ClinicInfoResponse(name, "1 Đường Hòa", "0911111111", "");
      assertEquals(saved, other.await(ClinicInfoResponse.class, REPLY));
      assertEquals(saved, admin.await(ClinicInfoResponse.class, REPLY));
      assertEquals(new SaveClinicInfoResponse(true, null), admin.await(SaveClinicInfoResponse.class, REPLY));
      assertEquals(1, TestServer.count("SELECT COUNT(*) FROM Clinic"));
      other.send(new ClinicInfoRequest()); // as at the next login
      assertEquals(saved, other.await(ClinicInfoResponse.class, REPLY));
    }
  }

  @Test
  @DisplayName("a new database without clinic gets its row")
  void firstClinic() throws Exception {
    TestClient admin = admin();
    TestServer.insert("DELETE FROM Clinic");
    admin.send(new SaveClinicInfoRequest("New", "", "", ""));
    assertTrue(admin.await(SaveClinicInfoResponse.class, REPLY).isSuccess());
    assertEquals("New", TestServer.query("SELECT name FROM Clinic"));
    assertEquals(1, TestServer.count("SELECT COUNT(*) FROM Clinic"));
  }

  @Test
  @DisplayName("the clinic cannot be changed by other accounts, nor lose its name")
  void clinicRefused() throws Exception {
    TestServer.insert("DELETE FROM Clinic");
    TestServer.insert("INSERT INTO Clinic(name,address,phone,prefix) VALUES ('Old','A','1','P')");
    TestClient user = user();
    user.send(new SaveClinicInfoRequest("X", "", "", ""));
    assertFalse(user.await(SaveClinicInfoResponse.class, REPLY).isSuccess());
    TestClient admin = admin();
    for (String name : new String[] {"  ", null, "x".repeat(201)}) {
      admin.send(new SaveClinicInfoRequest(name, "", "", ""));
      assertFalse(admin.await(SaveClinicInfoResponse.class, REPLY).isSuccess());
    }
    assertEquals("Old/A/1/P", TestServer.query("SELECT name||'/'||address||'/'||phone||'/'||prefix FROM Clinic"));
  }

  // ---- user names ----

  @Test
  @DisplayName("adding an account with the name of an active account is refused with a clear error")
  void addWithTakenName() throws Exception {
    TestClient admin = admin();
    assertNameTaken(admin, add(TestServer.USER, false));
    assertEquals(2, TestServer.count("SELECT COUNT(*) FROM User"));
    assertAccepted(admin, add("someone_new", false));
    assertEquals(1, active("someone_new"));
  }

  @Test
  @DisplayName("renaming an account to the name of an active account is refused and changes nothing")
  void renameToTakenName() throws Exception {
    TestClient admin = admin();
    int id = account("other", false);
    for (String password : new String[] {"", "new-password"}) {
      assertNameTaken(admin, edit(id, TestServer.USER, password, false));
    }
    assertEquals("other/F", TestServer.query("SELECT user_name||'/'||first_name FROM User WHERE user_id=?", id));
    assertEquals(TestServer.query("SELECT password FROM User WHERE user_id=1"),
        TestServer.query("SELECT password FROM User WHERE user_id=?", id));
  }

  @Test
  @DisplayName("an account can be edited while keeping its name, with or without a new password")
  void editKeepsOwnName() throws Exception {
    TestClient admin = admin();
    String oldHash = TestServer.query("SELECT password FROM User WHERE user_id=2");
    assertAccepted(admin, edit(2, TestServer.USER, "", false));
    assertEquals("Edited", TestServer.query("SELECT first_name FROM User WHERE user_id=2"));
    assertEquals(oldHash, TestServer.query("SELECT password FROM User WHERE user_id=2"));
    assertAccepted(admin, edit(2, TestServer.USER, "changed", false));
    assertNotEquals(oldHash, TestServer.query("SELECT password FROM User WHERE user_id=2"));
    assertAccepted(admin, edit(2, "free_name", "", false));
    assertEquals(1, active("free_name"));
  }

  @Test
  @DisplayName("the name of a deleted account can be used again")
  void nameOfDeletedAccountIsFree() throws Exception {
    TestClient admin = admin();
    account("former", true);
    account("former2", true);
    assertAccepted(admin, add("former", false));
    assertAccepted(admin, edit(2, "former2", "", false));
    assertEquals(1, active("former"));
    assertEquals(1, active("former2"));
  }

  @Test
  @DisplayName("an account that ends up deleted may have any name; bringing it back needs a free name")
  void deletedAccountMayShareName() throws Exception {
    TestClient admin = admin();
    int id = account("other", false);
    assertAccepted(admin, add(TestServer.USER, true));
    assertAccepted(admin, edit(id, TestServer.USER, "", true));
    assertAccepted(admin, edit(id, TestServer.USER, "", true));
    assertNameTaken(admin, edit(id, TestServer.USER, "", false));
    assertEquals(1, active(TestServer.USER));
    assertAccepted(admin, edit(id, "other", "", false));
    assertEquals(1, active("other"));
  }

  @Test
  @DisplayName("accounts that already share a name from before can still be edited, and separated")
  void oldDuplicatesStayEditable() throws Exception {
    TestClient admin = admin();
    int id = account(TestServer.USER, false);
    assertAccepted(admin, edit(id, TestServer.USER, "", false));
    assertAccepted(admin, edit(id, "separated", "", false));
    assertNameTaken(admin, edit(id, TestServer.USER, "", false));
  }

  @Test
  @DisplayName("invalid account ID and empty password still give 'invalid input'")
  void invalidInput() throws Exception {
    TestClient admin = admin();
    Packet invalid = new ErrorResponse(Error.INVALID_INPUT);
    admin.send(new EditUserRequest("abc", "x", "", "L", "F", "USER", false));
    assertEquals(invalid, answer(admin));
    admin.send(new AddUserRequest("x", "", "L", "F", "USER", false));
    assertEquals(invalid, answer(admin));
  }

  @Test
  @DisplayName("two admins using the same new name at once: exactly one succeeds")
  void twoAdminsAtOnce() throws Exception {
    List<TestClient> admins = List.of(admin(), admin());
    int[] ids = {account("a", false), account("b", false)};
    for (int round = 0; round < 8; round++) {
      String added = "added" + round;
      sendTogether(admins, i -> add(added, false));
      assertOneWinner(admins, added);
      String renamed = "renamed" + round;
      sendTogether(admins, i -> edit(ids[i], renamed, "", false));
      assertOneWinner(admins, renamed);
      String mixed = "mixed" + round;
      sendTogether(admins, i -> i == 0 ? add(mixed, false) : edit(ids[1], mixed, "pw", false));
      assertOneWinner(admins, mixed);
    }
  }

  private static void assertOneWinner(List<TestClient> admins, String name) {
    List<Packet> answers = admins.stream().map(AdminDataTest::answer).toList();
    assertEquals(1, answers.stream().filter(NAME_TAKEN::equals).count(), name + ": " + answers);
    assertEquals(1, answers.stream().filter(GetAllUserInfoResponse.class::isInstance).count());
    assertEquals(1, active(name));
  }

  // ---- columns of the lists ----

  @Test
  @DisplayName("every list has the expected columns; missing values arrive as the text \"null\"")
  void columns() throws Exception {
    assertLists("/");
  }

  @Test
  @DisplayName("a '|' in any text field does not move the columns of any list")
  void columnsWithPipe() throws Exception {
    assertLists("|");
  }

  @Test
  @DisplayName("text that is only '|' or ends with '|' arrives unchanged")
  void columnsWithPipeAtTheEnd() throws Exception {
    TestServer.insert("INSERT INTO Service(service_id,service_name,service_cost,deleted) VALUES (2,'|',1,0),(3,'x||',2,1)");
    assertRows(rows(new String[] {"1", "SerA", "50000", "0"}, new String[] {"2", "|", "1", "0"},
        new String[] {"3", "x||", "2", "1"}), user().request(new GetSerInfoRequest(), GetSerInfoResponse.class).getSerInfo());
  }

  private void assertLists(String x) throws Exception {
    String t = "a" + x + "b";
    TestServer.insert("INSERT INTO Doctor(doctor_id,doctor_last_name,doctor_first_name,deleted) VALUES (2,?,?,1),(3,'','',0)",
        "L" + t, "F" + t);
    TestServer.insert("INSERT INTO Medicine(med_id,med_name,med_company,med_description,med_unit,med_selling_price,"
        + "preferred_note,supplement,deleted,route) VALUES (3,?,?,?,?,1500.5,?,1,1,?),"
        + "(4,'M',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL)", "M" + t, "C" + t, "D" + t, "U" + t, "N" + t, "R" + t);
    TestServer.insert("INSERT INTO Service(service_id,service_name,service_cost,deleted) VALUES (2,?,10.5,1),(3,NULL,NULL,NULL),(4,'',0,0)",
        "S" + t);
    String hash = TestServer.query("SELECT password FROM User WHERE user_id=1");
    TestServer.insert("INSERT INTO User(user_id,user_name,last_name,first_name,password,role_name,deleted) VALUES "
        + "(3,?,?,?,?,'USER',1),(4,'n',NULL,'','p','USER',NULL)", "u" + t, "L" + t, "F" + t, hash);
    TestServer.insert("INSERT INTO Customer(customer_id,customer_last_name,customer_first_name,customer_dob,customer_number,"
        + "customer_address,customer_gender,cccd_ddcn,drive_url) VALUES (1,?,?,0,?,?,'Nam','012345678901',?),"
        + "(2,'QA','P',0,'',NULL,NULL,NULL,NULL)", "L" + t, "F" + t, "0" + x + "9", "A" + t, "http" + t);
    long now = System.currentTimeMillis();
    TestServer.insert("INSERT INTO Checkup(checkup_id,checkup_date,customer_id,doctor_id,suggestion,diagnosis,notes,status,"
        + "checkup_type,conclusion,reCheckupDate,customer_weight,customer_height,heart_beat,blood_pressure,"
        + "doctor_ultrasound_id,queue_number,shift,template_id,template_estimated) VALUES (1,?,1,2,?,?,?,?,?,?,86400000,60.5,170,80,?,1,7,0,28,1),"
        + "(2,?,2,1,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,NULL,0),"
        + "(3,?,2,1,'','','','','','','',0,0,0,'','',123,0,33,0)",
        now, "SG" + t, "DG" + t, "NO" + t, "ST" + t, "TY" + t, "CO" + t, "1" + x + "2", now, now);
    String today = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
        .format(Instant.ofEpochMilli(now));

    TestClient admin = admin();
    TestClient desk = user();

    List<List<String>> queue = rows(
        new String[] {"1", today, "L" + t, "F" + t, "L" + t + " F" + t, "SG" + t, "DG" + t, "NO" + t, "ST" + t, "1",
            "0" + x + "9", "A" + t, "60.5", "170", "Nam", "0", "TY" + t, "CO" + t, "86400000", "012345678901", "80",
            "1" + x + "2", "http" + t, "1", "07", "28"},
        new String[] {"2", today, "QA", "P", "Test Doctor", "null", "null", "null", "null", "2",
            "", "null", "null", "null", "null", "0", "null", "null", "null", "", "null",
            "null", "", "null", "00", ""},
        new String[] {"3", today, "QA", "P", "Test Doctor", "", "", "", "", "2",
            "", "null", "0", "0", "null", "0", "", "", "", "", "0",
            "", "", "", "123", "33"});
    assertRows(queue, desk.request(new GetCheckUpQueueRequest(0), GetCheckUpQueueResponse.class).getQueue());
    desk.drain(GetCheckUpQueueUpdateResponse.class);
    assertRows(queue, desk.request(new GetCheckUpQueueUpdateRequest(0), GetCheckUpQueueUpdateResponse.class).getQueue());

    assertRows(rows(new String[] {"Test Doctor", "1", "0"}, new String[] {"L" + t + " F" + t, "2", "1"},
            new String[] {" ", "3", "0"}),
        desk.request(new GetDoctorGeneralInfo(), GetDoctorGeneralInfoResponse.class).getDoctorsName());
    assertRows(rows(new String[] {"1", "Test", "Doctor", "0"}, new String[] {"2", "L" + t, "F" + t, "1"},
            new String[] {"3", "", "", "0"}),
        desk.request(new GetDoctorInfoRequest(), GetDoctorInfoResponse.class).getDoctorInfo());
    assertRows(rows(new String[] {"1", "L" + t + " F" + t, "1970", "0" + x + "9", "A" + t, "Nam", "0", "012345678901"},
            new String[] {"2", "QA P", "1970", "", "null", "null", "0", ""}),
        desk.request(new GetRecentPatientRequest(1, 20), GetRecentPatientResponse.class).getPatientData());
    assertRows(rows(new String[] {"1", "SerA", "50000", "0"}, new String[] {"2", "S" + t, "10.5", "1"},
            new String[] {"3", "null", "null", "0"}, new String[] {"4", "", "0", "0"}),
        desk.request(new GetSerInfoRequest(), GetSerInfoResponse.class).getSerInfo());
    assertRows(rows(new String[] {"1", "MedA", "", "", "v", "1000", "", "0", "0", ""},
            new String[] {"2", "MedB", "", "", "v", "2000", "", "0", "0", ""},
            new String[] {"3", "M" + t, "C" + t, "D" + t, "U" + t, "1500.5", "N" + t, "1", "1", "R" + t},
            new String[] {"4", "M", "", "", "null", "null", "", "0", "0", ""}),
        desk.request(new GetMedInfoRequest(), GetMedInfoResponse.class).getMedInfo());
    assertRows(rows(new String[] {"1", TestServer.ADMIN, "QA", "Admin", hash, "ADMIN", "0"},
            new String[] {"2", TestServer.USER, "QA", "User", hash, "USER", "0"},
            new String[] {"3", "u" + t, "L" + t, "F" + t, hash, "USER", "1"},
            new String[] {"4", "n", "null", "", "p", "USER", "0"}),
        admin.request(new GetAllUserInfoRequest(), GetAllUserInfoResponse.class).getUserInfo());
  }

  private static List<List<String>> rows(String[]... rows) {
    return Arrays.stream(rows).map(Arrays::asList).sorted(Comparator.comparing(Object::toString)).toList();
  }

  /** Same rows and columns; row order is left out because not every query sorts. */
  private static void assertRows(List<List<String>> expected, String[][] actual) {
    assertEquals(expected, rows(actual));
  }

  // ---- every add/edit answers with the new list ----

  /** Each admin change (and the reminder), with the type of list it must answer with. */
  private static Map<Packet, Class<? extends Packet>> changes(int checkup) {
    Map<Packet, Class<? extends Packet>> m = new LinkedHashMap<>();
    m.put(new AddMedicineRequest("new med", "c", "d", "v", 1.0, "n", false, false, "r"), GetMedInfoResponse.class);
    m.put(new EditMedicineRequest("1", "edited med", "c", "d", "v", 1.0, "n", false, false, "r"), GetMedInfoResponse.class);
    m.put(new AddServiceRequest("new ser", 1.0, false), GetSerInfoResponse.class);
    m.put(new EditServiceRequest("1", "edited ser", 1.0, false), GetSerInfoResponse.class);
    m.put(new AddDoctorRequest("new", "doc", false), GetDoctorInfoResponse.class);
    m.put(new EditDoctorRequest("1", "edited", "doc", false), GetDoctorInfoResponse.class);
    m.put(add("new_user", false), GetAllUserInfoResponse.class);
    m.put(edit(2, "edited_user", "", false), GetAllUserInfoResponse.class);
    m.put(new AddRemindDateRequest(String.valueOf(checkup)), GetRecheckUpListResponse.class);
    return m;
  }

  /** Text to look for in each of those lists; "Chưa đặt" (no reminder) must be gone from the last one. */
  private static final List<String> VISIBLE = List.of("new med", "edited med", "new ser", "edited ser", "new", "edited",
      "new_user", "edited_user", "Chưa đặt");

  private static String[][] list(Packet p) {
    return switch (p) {
      case GetMedInfoResponse r -> r.getMedInfo();
      case GetSerInfoResponse r -> r.getSerInfo();
      case GetDoctorInfoResponse r -> r.getDoctorInfo();
      case GetAllUserInfoResponse r -> r.getUserInfo();
      case GetRecheckUpListResponse r -> r.getRecheckUpList();
      default -> throw new IllegalArgumentException(p.toString());
    };
  }

  private static int checkupWithRecheck() {
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    TestServer.insert("UPDATE Checkup SET reCheckupDate=? WHERE checkup_id=?",
        System.currentTimeMillis() + Duration.ofDays(2).toMillis(), checkup);
    return checkup;
  }

  private static void assertEachAnswersWithNewList(TestClient admin, int checkup) {
    int i = 0;
    for (var change : changes(checkup).entrySet()) {
      admin.send(change.getKey());
      Packet reply = admin.await(change.getValue(), REPLY);
      assertNotNull(reply, "no list after " + change.getKey());
      String text = VISIBLE.get(i++);
      boolean shown = Arrays.stream(list(reply)).flatMap(Arrays::stream).anyMatch(text::equals);
      if (reply instanceof GetRecheckUpListResponse) {
        assertEquals(1, list(reply).length);
        assertFalse(shown, "the reminder that was just set must be in the list");
      } else {
        assertTrue(shown, "the change is not in the list after " + change.getKey());
      }
      assertTrue(admin.drain(change.getValue()).isEmpty(), "list sent twice");
    }
    assertTrue(admin.drain(ErrorResponse.class).isEmpty());
  }

  @Test
  @DisplayName("every add/edit answers once with a list that already holds the change")
  void changeAnswersWithNewList() throws Exception {
    assertEachAnswersWithNewList(admin(), checkupWithRecheck());
  }

  @Test
  @DisplayName("an add/edit needs only one database connection (9 of the 10 are in use here)")
  void changeNeedsOneConnection() throws Exception {
    TestClient admin = admin();
    int checkup = checkupWithRecheck();
    TestServer.awaitIdle();
    List<Connection> busy = new ArrayList<>();
    try {
      for (int i = 0; i < 9; i++) {
        busy.add(TestServer.pool().getConnection());
      }
      assertEachAnswersWithNewList(admin, checkup);
    } finally {
      for (Connection c : busy) {
        c.close();
      }
    }
  }

  @Test
  @DisplayName("editing something that does not exist sends no list")
  void editOfMissingRowSendsNothing() throws Exception {
    TestClient admin = admin();
    admin.send(new EditMedicineRequest("99", "x", "", "", "v", 1.0, "", false, false, ""));
    admin.send(new EditServiceRequest("99", "x", 1.0, false));
    admin.send(new EditDoctorRequest("99", "x", "x", false));
    admin.send(edit(99, "x", "", false));
    admin.send(new AddRemindDateRequest("99"));
    Thread.sleep(500);
    TestServer.awaitIdle();
    for (Class<? extends Packet> type : List.of(GetMedInfoResponse.class, GetSerInfoResponse.class,
        GetDoctorInfoResponse.class, GetAllUserInfoResponse.class, GetRecheckUpListResponse.class, ErrorResponse.class)) {
      assertTrue(admin.drain(type).isEmpty(), type.getSimpleName());
    }
  }

  @Test
  @DisplayName("a database error on add/edit gives one error and no list")
  void failedChangeSendsOnlyError() throws Exception {
    TestClient admin = admin();
    Packet error = new ErrorResponse(Error.SQL_EXCEPTION);
    for (Packet p : List.of(new AddMedicineRequest(null, "", "", "v", 1.0, "", false, false, ""),
        new EditMedicineRequest("1", null, "", "", "v", 1.0, "", false, false, ""),
        new AddDoctorRequest("x", null, false), new EditDoctorRequest("1", "x", null, false),
        new AddUserRequest("x", "pw", "L", "F", "NO_SUCH_ROLE", false),
        new EditUserRequest("2", "x", "", "L", "F", "NO_SUCH_ROLE", false))) {
      assertEquals(error, admin.request(p, ErrorResponse.class), p.toString());
    }
    Thread.sleep(300);
    for (Class<? extends Packet> type : List.of(GetMedInfoResponse.class, GetDoctorInfoResponse.class,
        GetAllUserInfoResponse.class, ErrorResponse.class)) {
      assertTrue(admin.drain(type).isEmpty(), type.getSimpleName());
    }
    assertEquals(1, active(TestServer.USER));
  }

  @Test
  @DisplayName("the user screen shows the real status, and editing a hidden account keeps it hidden")
  void hiddenAccountStaysHidden() throws Exception {
    TestClient admin = admin();
    TestServer.insert("INSERT INTO User(user_id,user_name,first_name,password,role_name,deleted) VALUES (3,'qa_hidden','H','x','USER',1)");
    var list = admin.request(new GetAllUserInfoRequest(), GetAllUserInfoResponse.class).getUserInfo();
    // The same checks as in UserManagementPanel: "0" is shown as active, "1" ticks the "hidden" box.
    assertEquals("0", new BsK.common.entity.User(list[0]).getDeleted());
    var hidden = new BsK.common.entity.User(list[2]);
    boolean ticked = "1".equals(hidden.getDeleted());
    admin.request(new EditUserRequest("3", "qa_hidden", "", "", "Renamed", "USER", ticked), GetAllUserInfoResponse.class);
    assertEquals("Renamed1", TestServer.query("SELECT first_name||deleted FROM User WHERE user_id=3"));
  }
}
