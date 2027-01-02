package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PatientSearchTest extends ServerTestBase {

  private static int add(TestClient desk, String last, String first) throws Exception {
    AddPatientResponse added = desk.request(
        new AddPatientRequest(first, last, 0L, "0", "Test street", "Nữ", null, 0, true), AddPatientResponse.class);
    assertTrue(added.isSuccess(), added.getMessage());
    return added.getPatientId();
  }

  /** What the reception window finds, in the order shown. */
  private static List<String> reception(TestClient desk, String name) throws Exception {
    return Arrays.stream(desk.request(new GetRecentPatientRequest(name, null, 1, 20), GetRecentPatientResponse.class)
        .getPatientData()).map(row -> row[1]).toList();
  }

  /** What the admin's data window finds, in alphabetical order. */
  private static List<String> admin(TestClient admin, String name) throws Exception {
    GetCheckupDataRequest request = new GetCheckupDataRequest();
    request.setNameSearch(name);
    return Arrays.stream(admin.request(request, GetCheckupDataResponse.class).getCheckupData())
        .map(row -> row[2] + " " + row[3]).sorted().toList();
  }

  @Test
  @DisplayName("reception and admin find Vietnamese names by the start of each word, whatever the accents or case")
  void search() throws Exception {
    TestClient desk = user();
    TestClient admin = admin();
    String[][] names = {{"NGUYỄN VĂN", "DUY"}, {"Trần Thị", "Duyên"}, {"Đặng  Thị", "Đào"}, {"ĐẶNG THỊ", "LAN"}, {"Lê", "Ân"}};
    for (String[] name : names) {
      TestServer.addCheckup(add(desk, name[0], name[1]));
    }
    Object[][] cases = {
        {"Duy", List.of("NGUYỄN VĂN DUY", "Trần Thị Duyên")}, // the whole word first, although Duyên is newer
        {"Đào", List.of("Đặng  Thị Đào")}, {"đào", List.of("Đặng  Thị Đào")}, {"DAO", List.of("Đặng  Thị Đào")},
        {"Đặng", List.of("ĐẶNG THỊ LAN", "Đặng  Thị Đào")}, {"dang", List.of("ĐẶNG THỊ LAN", "Đặng  Thị Đào")},
        {"đặng thị đào", List.of("Đặng  Thị Đào")}, {" Đặng   Đ ", List.of("Đặng  Thị Đào", "ĐẶNG THỊ LAN")},
        {java.text.Normalizer.normalize("Nguyễn Duy", java.text.Normalizer.Form.NFD), List.of("NGUYỄN VĂN DUY")},
        {"an", List.of("Lê Ân")}, {"%", List.of()}, {"_", List.of()}, {"Hoa", List.of()}};
    for (Object[] c : cases) {
      List<?> expected = (List<?>) c[1];
      if (!c[0].equals(" Đặng   Đ ")) { // there both patients match equally, so the newest is first
        assertEquals(expected, reception(desk, (String) c[0]), "reception: " + c[0]);
      }
      assertEquals(expected.stream().map(Object::toString).sorted().toList(), admin(admin, (String) c[0]), "admin: " + c[0]);
    }
    assertEquals(5, reception(desk, " ").size(), "an empty box shows everyone");
    GetCheckupDataRequest general = new GetCheckupDataRequest();
    general.setSearchTerm("đào");
    assertEquals(1, admin.request(general, GetCheckupDataResponse.class).getCheckupData().length);
  }

  @Test
  @DisplayName("the patient with exactly the scanned number comes first, before newer numbers that contain it")
  void scannedNumber() throws Exception {
    TestClient desk = user();
    int first = add(desk, "Lê", "An");
    String id = String.valueOf(first);
    int containing = 0;
    for (int i = 0; i < 120 && containing < 4; i++) {
      containing += String.valueOf(add(desk, "Lê", "Bình")).contains(id) ? 1 : 0;
    }
    assertEquals(4, containing, "numbers that contain " + id);
    for (String name : new String[] {null, "Lê"}) {
      String[][] found = desk.request(new GetRecentPatientRequest(name, null, id, 1, 3), GetRecentPatientResponse.class).getPatientData();
      assertEquals(3, found.length);
      assertEquals(id, found[0][0]);
      assertTrue(Integer.parseInt(found[1][0]) > Integer.parseInt(found[2][0]), "then the newest first");
    }
  }

  @Test
  @DisplayName("a patient is found by the new name after a visit is saved or the patient is updated")
  void renamed() throws Exception {
    TestClient desk = user();
    int id = add(desk, "Lê", "Một");
    Form form = new Form(TestServer.addCheckup(id), id);
    form.firstName = "Đông";
    assertTrue(desk.request(form.packet(), SaveCheckupRes.class).isSuccess());
    assertEquals(List.of("QA Đông"), reception(desk, "dong"));
    assertEquals(List.of(), reception(desk, "Một"));

    assertTrue(desk.request(new AddPatientRequest("Yến", "Lê", 0L, "0900000001", "Test street", "Nữ", null, id, false),
        AddPatientResponse.class).isUpdated());
    assertEquals(List.of("Lê Yến"), reception(desk, "yen"));
    assertEquals(List.of(), reception(desk, "dong"));
  }
}
