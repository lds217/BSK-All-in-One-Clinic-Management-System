package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PatientTest extends ServerTestBase {

  private static AddPatientRequest patient(String phone) {
    return new AddPatientRequest("Patient" + phone, "QA", 0L, phone, "Test street", "Nam", null);
  }

  @Test
  @DisplayName("the same phone number is refused when the first registration is already finished")
  void duplicatePhoneIsRefused() throws Exception {
    TestClient desk = user();
    assertTrue(desk.request(patient("0911111111"), AddPatientResponse.class).isSuccess());
    assertFalse(desk.request(patient("0911111111"), AddPatientResponse.class).isSuccess());
    assertEquals(1, TestServer.count("SELECT COUNT(*) FROM Customer"));
  }

  private static final String CCCD = "079123456789";

  private static AddPatientRequest person(String last, String first, String dob, String phone, String cccd,
      int overwrite, boolean createAnyway) {
    long millis = LocalDate.parse(dob).atStartOfDay(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant().toEpochMilli();
    return new AddPatientRequest(first, last, millis, phone, "New street", "Nữ", cccd, overwrite, createAnyway);
  }

  private static AddPatientResponse add(TestClient desk, String last, String first, String dob, String phone,
      String cccd) throws Exception {
    return desk.request(person(last, first, dob, phone, cccd, 0, false), AddPatientResponse.class);
  }

  private static int patients() {
    return TestServer.count("SELECT COUNT(*) FROM Customer");
  }

  @Test
  @DisplayName("the same phone asks first, then replaces the patient's data and keeps the visits and CCCD")
  void samePhoneOverwrites() throws Exception {
    TestClient desk = user();
    TestClient other = user();
    int id = add(desk, "Nguyễn Văn", "An", "1980-05-01", "0911111111", CCCD).getPatientId();
    int visit = TestServer.addCheckup(id);
    for (String phone : new String[] {"0911111111", "+84911111111", "0911 111 111", "0911.111.111"}) {
      AddPatientResponse asked = add(desk, "Trần Thị", "Bình", "1990-01-02", phone, null);
      assertFalse(asked.isSuccess());
      assertEquals(id, asked.getMatches().get(0).getPatientId());
      assertTrue(asked.getMatches().get(0).isSamePhone());
      assertFalse(asked.getMatches().get(0).isSameNameAndBirthYear());
    }
    assertEquals("An", TestServer.query("SELECT customer_first_name FROM Customer"), "changed before the answer");

    // The same phone can never become a second patient.
    assertFalse(desk.request(person("Trần Thị", "Bình", "1990-01-02", "0911111111", null, 0, true),
        AddPatientResponse.class).isSuccess());

    AddPatientResponse done = desk.request(person("Trần Thị", "Bình", "1990-01-02", "0911111111", "0", id, false),
        AddPatientResponse.class);
    assertTrue(done.isSuccess(), done.getMessage());
    assertTrue(done.isUpdated());
    assertEquals(id, done.getPatientId());
    assertEquals(1, patients());
    assertEquals("Trần Thị|Bình|Nữ|New street|" + CCCD, TestServer.query("SELECT customer_last_name||'|'||"
        + "customer_first_name||'|'||customer_gender||'|'||customer_address||'|'||cccd_ddcn FROM Customer"));
    assertEquals(id, TestServer.count("SELECT customer_id FROM Checkup WHERE checkup_id=?", visit));
    var queue = other.require(GetCheckUpQueueUpdateResponse.class);
    assertTrue(java.util.Arrays.deepToString(queue.getQueue()).contains("Bình"), "queue at the other station");
  }

  @Test
  @DisplayName("the same name and birth year asks, whatever the accents, case or spaces, and can be added anyway")
  void sameNameAndBirthYear() throws Exception {
    TestClient desk = user();
    int id = add(desk, "Nguyễn Thị", "Đào", "1980-01-01", "0911111111", null).getPatientId();
    String decomposed = java.text.Normalizer.normalize("Nguyễn Thị", java.text.Normalizer.Form.NFD);
    String[][] same = {{"Nguyễn Thị", "Đào"}, {"NGUYỄN THỊ", "ĐÀO"}, {"nguyen thi", "dao"}, {decomposed, "Đào"},
        {"Nguyễn  Thị ", "Đào"}, {"Nguyễn", "Thị Đào"}};
    for (String[] name : same) {
      AddPatientResponse asked = add(desk, name[0], name[1], "1980-12-31", "0922222222", null);
      assertFalse(asked.isSuccess(), name[0] + " " + name[1]);
      assertEquals(id, asked.getMatches().get(0).getPatientId());
      assertTrue(asked.getMatches().get(0).isSameNameAndBirthYear());
    }
    assertEquals(1, patients());
    assertTrue(add(desk, "Nguyễn Thị", "Đào", "1979-12-31", "0933333333", null).isSuccess(), "other birth year");
    assertTrue(add(desk, "Nguyễn Thị", "Đảo Anh", "1980-01-01", "0944444444", null).isSuccess(), "other name");
    AddPatientResponse created = desk.request(
        person("Nguyễn Thị", "Đào", "1980-06-06", "0922222222", null, 0, true), AddPatientResponse.class);
    assertTrue(created.isSuccess(), created.getMessage());
    assertFalse(created.isUpdated());
    assertEquals(4, patients());
  }

  @Test
  @DisplayName("the same CCCD asks, but blank and zero placeholders for CCCD or phone never match")
  void sameCccd() throws Exception {
    TestClient desk = user();
    int id = add(desk, "Lê", "Một", "1970-01-01", "0911111111", CCCD).getPatientId();
    AddPatientResponse asked = add(desk, "Lê", "Hai", "1971-01-01", "0922222222", " " + CCCD + " ");
    assertFalse(asked.isSuccess());
    assertEquals(id, asked.getMatches().get(0).getPatientId());
    assertTrue(asked.getMatches().get(0).isSameCccd());
    assertFalse(desk.request(person("Lê", "Hai", "1971-01-01", "0922222222", CCCD, 0, true),
        AddPatientResponse.class).isSuccess(), "the same CCCD can never become a second patient");

    String[] blanks = {"0", "000000000000", "", null, "0"};
    for (int i = 0; i < blanks.length; i++) {
      // Older versions stored the placeholder itself.
      TestServer.insert("INSERT INTO Customer(customer_first_name,customer_last_name,customer_dob,customer_number,"
          + "cccd_ddcn) VALUES (?,'Old',0,'0',?)", "O" + i, blanks[i]);
      AddPatientResponse added = add(desk, "Lê", "Khác" + i, "1972-01-01", "0", blanks[i]);
      assertTrue(added.isSuccess(), added.getMessage());
    }
    assertEquals(11, patients());
  }

  @Test
  @DisplayName("an update is refused for an unrelated patient, or when the phone or CCCD belongs to a third one")
  void overwriteIsChecked() throws Exception {
    TestClient desk = user();
    int a = add(desk, "Lê", "Một", "1970-01-01", "0911111111", null).getPatientId();
    int b = add(desk, "Lê", "Hai", "1971-01-01", "0922222222", CCCD).getPatientId();
    AddPatientRequest[] refused = {
        person("Lê", "Ba", "1972-01-01", "0933333333", null, a, false),
        person("Lê", "Ba", "1972-01-01", "0911111111", null, b, false),
        person("Lê", "Ba", "1972-01-01", "0911111111", CCCD, a, false),
        person("Lê", "Ba", "1972-01-01", "0911111111", CCCD, b, false),
        person("Lê", "Ba", "1972-01-01", "0933333333", null, 9999, false)};
    for (AddPatientRequest request : refused) {
      AddPatientResponse answer = desk.request(request, AddPatientResponse.class);
      assertFalse(answer.isSuccess());
      assertFalse(answer.getMessage().isBlank());
    }
    assertEquals(2, patients());
    assertEquals(0, TestServer.count("SELECT COUNT(*) FROM Customer WHERE customer_first_name='Ba'"));
  }

  @Test
  @DisplayName("40 different patients registered at once are all saved with different IDs")
  void differentPatientsTogether() throws Exception {
    List<TestClient> desks = users(8);
    for (int round = 0; round < 5; round++) {
      int r = round;
      sendTogether(desks, i -> patient("09" + r + "000000" + i));
      for (TestClient desk : desks) {
        assertTrue(desk.require(AddPatientResponse.class).isSuccess());
      }
    }
    assertEquals(40, TestServer.count("SELECT COUNT(DISTINCT customer_number) FROM Customer"));
    assertEquals(40, TestServer.count("SELECT COUNT(*) FROM Customer"));
  }

  @Test
  @DisplayName("the same patient registered at two desks at the same moment must be stored once")
  void samePatientTogether() throws Exception {
    List<TestClient> desks = users(2);
    int rounds = 20;
    int duplicated = 0;
    for (int round = 0; round < rounds; round++) {
      String phone = "0922" + (100000 + round);
      sendTogether(desks, i -> patient(phone));
      for (TestClient desk : desks) {
        desk.require(AddPatientResponse.class);
      }
      if (TestServer.count("SELECT COUNT(*) FROM Customer WHERE customer_number=?", phone) > 1) {
        duplicated++;
      }
    }
    assertEquals(0, duplicated, "patients stored twice, out of " + rounds);
  }

  @Test
  @DisplayName("the same name and birth year registered at two desks at once is stored once, the other desk is asked")
  void sameNameTogether() throws Exception {
    List<TestClient> desks = users(2);
    for (int round = 0; round < 10; round++) {
      int r = round;
      sendTogether(desks, i -> person("Trần", "Văn" + r, "1985-03-0" + (i + 1), "09" + i + "550000" + r, null, 0, false));
      AddPatientResponse a = desks.get(0).require(AddPatientResponse.class);
      AddPatientResponse b = desks.get(1).require(AddPatientResponse.class);
      assertTrue(a.isSuccess() ^ b.isSuccess(), "exactly one desk adds the patient");
      AddPatientResponse added = a.isSuccess() ? a : b;
      AddPatientResponse asked = a.isSuccess() ? b : a;
      assertEquals(added.getPatientId(), asked.getMatches().get(0).getPatientId());
      assertEquals(round + 1, patients());
    }
  }

  @Test
  @DisplayName("one patient updated at several desks at once ends up with the complete data of one desk")
  void updatesTogether() throws Exception {
    List<TestClient> desks = users(4);
    int id = add(desks.get(0), "Lê", "Một", "1970-01-01", "0911111111", null).getPatientId();
    for (int round = 0; round < 5; round++) {
      sendTogether(desks, i -> person("Last" + i, "First" + i, "199" + i + "-01-01", "0911111111", null, id, false));
      for (TestClient desk : desks) {
        AddPatientResponse answer = desk.require(AddPatientResponse.class);
        assertTrue(answer.isSuccess(), answer.getMessage());
      }
      String saved = TestServer.query("SELECT customer_last_name||' '||customer_first_name||' '||"
          + "strftime('%Y', customer_dob / 1000, 'unixepoch', '+7 hours') FROM Customer");
      assertTrue(saved.matches("Last(\\d) First\\1 199\\1"), saved);
      assertEquals(1, patients());
    }
  }

  @Test
  @DisplayName("a phone number stored with spaces, dots or +84 is recognised as the same number")
  void storedPhoneFormats() throws Exception {
    TestClient desk = user();
    String[] stored = {"0911 000 000", "0911.000.001", "+84911000002", "+84 911-000-003", "84911000004"};
    for (int i = 0; i < stored.length; i++) {
      TestServer.insert("INSERT INTO Customer(customer_first_name,customer_last_name,customer_dob,customer_number) "
          + "VALUES (?,'Old',0,?)", "O" + i, stored[i]);
      AddPatientResponse asked = add(desk, "Lê", "Mới", "1990-01-01", "091100000" + i, null);
      assertFalse(asked.isSuccess(), stored[i]);
      assertTrue(asked.getMatches().get(0).isSamePhone(), stored[i]);
    }
    assertEquals(stored.length, patients());
  }

  @Test
  @DisplayName("a request from an older client, without the new fields, adds a new patient and never overwrites")
  void olderClient() throws Exception {
    var json = com.google.gson.JsonParser.parseString(BsK.common.packet.PacketSerializer.GSON.toJson(
        person("Lê", "Một", "1970-01-01", "0911111111", null, 7, true), BsK.common.packet.Packet.class)).getAsJsonObject();
    String text = json.toString().replaceAll(",\"(overwritePatientId|createAnyway)\":(\\d+|true)", "");
    assertFalse(text.contains("overwritePatientId") || text.contains("createAnyway"), text);
    var old = (AddPatientRequest) BsK.common.packet.PacketSerializer.GSON.fromJson(text, BsK.common.packet.Packet.class);
    assertEquals(person("Lê", "Một", "1970-01-01", "0911111111", null, 0, false), old);
    TestClient desk = user();
    assertTrue(desk.request(old, AddPatientResponse.class).isSuccess());
    AddPatientResponse refused = desk.request(old, AddPatientResponse.class);
    assertFalse(refused.isSuccess());
    assertTrue(refused.getMessage().contains("Lê Một"), "the older client shows only this text");
  }
}
