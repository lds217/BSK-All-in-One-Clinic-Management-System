package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.req.GetSummaryRequest;
import BsK.common.packet.req.GetSummaryRequest.Grouping;
import BsK.common.packet.res.GetSummaryResponse;
import BsK.common.packet.res.GetSummaryResponse.TemplateUse;
import BsK.common.packet.res.SaveCheckupRes;
import BsK.server.service.CheckupTemplates;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The template of a visit: saved when chosen, estimated from the text for old visits. */
class TemplateTest extends ServerTestBase {

  private static final long LAST_YEAR = System.currentTimeMillis() - 365L * 24 * 3600 * 1000;
  private static final String FOUR_D = "Khảo sát hình thái thai nhi bốn chiều: hộp sọ, não thất, cột sống, bốn buồng tim, dạ dày, bàng quang";
  private static final String THYROID = "Tuyến giáp: thùy phải kích thước, thùy trái kích thước, eo giáp, nhu mô đồng nhất, không thấy nhân";

  @BeforeEach
  void templates() {
    for (int id : new int[] {28, 34}) {
      TestServer.insert("INSERT INTO CheckupTemplate(template_id,template_name,template_title,photo_num,content) VALUES (?,?,'t',4,?)",
          id, id == 28 ? "4D" : "Thyroid", rtf(id == 28 ? FOUR_D : THYROID));
    }
  }

  /** As the client's editor writes it. */
  private static String rtf(String text) {
    StringBuilder s = new StringBuilder("{\\rtf1\\ansi{\\fonttbl{\\f0\\fnil Arial;}}\\f0\\fs32 ");
    text.chars().forEach(c -> s.append(c < 128 ? String.valueOf((char) c) : "\\u" + c + "?"));
    return s + "\\par}";
  }

  private static int visit(long time, String notes) {
    return TestServer.insert("INSERT INTO Checkup(checkup_date,customer_id,doctor_id,doctor_ultrasound_id,notes) VALUES (?,1,1,1,?)",
        time, notes);
  }

  private static String template(int checkup) {
    return TestServer.query("SELECT COALESCE(template_id,'none')||'/'||template_estimated FROM Checkup WHERE checkup_id=?", checkup);
  }

  @Test
  @DisplayName("the chosen template is saved; saving again without choosing one keeps it")
  void saved() throws Exception {
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    assertEquals("none/0", template(checkup));
    Form form = new Form(checkup, patient);
    for (Integer chosen : new Integer[] {28, null, 34}) {
      form.templateId = chosen;
      assertTrue(user().request(form.packet(), SaveCheckupRes.class).isSuccess());
      assertEquals((chosen == null ? 28 : chosen) + "/0", template(checkup));
    }
    form.templateId = 0; // "no template"
    assertTrue(user().request(form.packet(), SaveCheckupRes.class).isSuccess());
    assertEquals("none/0", template(checkup));
  }

  @Test
  @DisplayName("the data list sends the template of a visit to the form")
  void sentToForm() throws Exception {
    assertEquals(1, TestServer.addPatient("P", "0900000001")); // the patient of visit()
    TestServer.insert("UPDATE Checkup SET template_id=28, template_estimated=1 WHERE checkup_id=?", visit(LAST_YEAR, "a"));
    int without = visit(LAST_YEAR, "b");
    var request = new BsK.common.packet.req.GetCheckupDataRequest();
    request.setPage(1);
    request.setPageSize(20);
    var visits = java.util.Arrays.stream(admin().request(request, BsK.common.packet.res.GetCheckupDataResponse.class).getCheckupData())
        .map(BsK.common.entity.Patient::new).toList();
    assertEquals(2, visits.size());
    for (var v : visits) {
      boolean none = v.getCheckupId().equals(String.valueOf(without));
      assertEquals(none ? "/0" : "28/1", v.getTemplateId() + "/" + v.getTemplateEstimated());
    }
  }

  @Test
  @DisplayName("choosing a template replaces an estimate, saving without one keeps it an estimate")
  void savedOverEstimate() throws Exception {
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    TestServer.insert("UPDATE Checkup SET template_id=28, template_estimated=1 WHERE checkup_id=?", checkup);
    Form form = new Form(checkup, patient);
    assertTrue(user().request(form.packet(), SaveCheckupRes.class).isSuccess());
    assertEquals("28/1", template(checkup));
    form.templateId = 28;
    assertTrue(user().request(form.packet(), SaveCheckupRes.class).isSuccess());
    assertEquals("28/0", template(checkup));
  }

  /** Back to the table of the previous version. */
  private static void dropColumns() {
    TestServer.insert("ALTER TABLE Checkup DROP COLUMN template_id");
    TestServer.insert("ALTER TABLE Checkup DROP COLUMN template_estimated");
  }

  private static int columns() {
    return TestServer.count("SELECT COUNT(*) FROM pragma_table_info('Checkup') WHERE name LIKE 'template%'");
  }

  @Test
  @DisplayName("without the columns, existing visits get the template whose text fits best; unclear ones stay empty")
  void firstStart() throws Exception {
    dropColumns();
    int fourD = visit(LAST_YEAR, rtf(FOUR_D + " bình thường, tuổi thai 24 tuần"));
    int thyroid = visit(LAST_YEAR, rtf(THYROID.replace("đồng nhất", "không đều")));
    int plain = visit(System.currentTimeMillis(), THYROID);
    int free = visit(LAST_YEAR, rtf("Bệnh nhân khỏe mạnh, hẹn khám lại sau ba tháng, uống thuốc đều đặn mỗi ngày"));
    int empty = visit(LAST_YEAR, "");
    String notes = TestServer.query("SELECT group_concat(notes||checkup_date) FROM Checkup");

    assertEquals(3, CheckupTemplates.prepareSchema());
    assertEquals(List.of("28/1", "34/1", "34/1", "none/0", "none/0"),
        java.util.stream.Stream.of(fourD, thyroid, plain, free, empty).map(TemplateTest::template).toList());
    assertEquals(notes, TestServer.query("SELECT group_concat(notes||checkup_date) FROM Checkup"));
    assertTrue(Files.size(Path.of("database", "backup", "BSK-before-template-id.db")) > 0);
  }

  @Test
  @DisplayName("with the columns, a start changes nothing, also not visits without a template")
  void laterStart() throws Exception {
    int visit = visit(LAST_YEAR, rtf(FOUR_D));
    assertEquals(0, CheckupTemplates.prepareSchema());
    assertEquals("none/0", template(visit));
    assertEquals(2, columns());
  }

  @Test
  @DisplayName("if the first start fails halfway, nothing is changed and the next start does it all")
  void failedFirstStart() throws Exception {
    dropColumns();
    int first = visit(LAST_YEAR, rtf(FOUR_D));
    int second = visit(LAST_YEAR, rtf(THYROID));
    TestServer.insert("CREATE TRIGGER fail BEFORE UPDATE ON Checkup WHEN OLD.checkup_id = " + second
        + " BEGIN SELECT RAISE(ABORT, 'test failure'); END");
    try {
      assertThrows(java.sql.SQLException.class, CheckupTemplates::prepareSchema);
      assertEquals(0, columns());
    } finally {
      TestServer.insert("DROP TRIGGER fail");
      assertEquals(2, CheckupTemplates.prepareSchema());
    }
    assertEquals("28/1", template(first));
    assertEquals("34/1", template(second));
  }

  @Test
  @DisplayName("the report counts templates per ultrasound doctor, also deleted ones")
  void report() throws Exception {
    int estimated = visit(LAST_YEAR, "");
    int chosen = visit(LAST_YEAR, "");
    int deleted = visit(LAST_YEAR, "");
    TestServer.insert("UPDATE Checkup SET template_id=28, template_estimated=1 WHERE checkup_id=?", estimated);
    TestServer.insert("UPDATE Checkup SET template_id=28 WHERE checkup_id=?", chosen);
    TestServer.insert("UPDATE Checkup SET template_id=99, doctor_ultrasound_id=NULL WHERE checkup_id=?", deleted);
    assertEquals(List.of(new TemplateUse(28, "4D", 1, "Test Doctor", 2, 1), new TemplateUse(99, "", 0, "", 1, 0)),
        admin().request(new GetSummaryRequest(0, Long.MAX_VALUE, 0, 0, Grouping.MONTH), GetSummaryResponse.class).getTemplates());
  }
}
