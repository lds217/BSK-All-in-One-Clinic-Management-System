package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.Error;
import BsK.common.packet.req.GetSummaryRequest;
import BsK.common.packet.req.GetSummaryRequest.Grouping;
import BsK.common.packet.res.ErrorResponse;
import BsK.common.packet.res.GetSummaryResponse;
import BsK.common.packet.res.GetSummaryResponse.Column;
import BsK.common.packet.res.GetSummaryResponse.DoctorDay;
import BsK.common.packet.res.GetSummaryResponse.DoctorSummary;
import BsK.common.packet.res.GetSummaryResponse.FrequentPatient;
import BsK.common.packet.res.GetSummaryResponse.Item;
import BsK.common.packet.res.GetSummaryResponse.PatientSummary;
import BsK.common.packet.res.GetSummaryResponse.Totals;
import BsK.common.packet.res.GetSummaryResponse.TypeCount;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The report page: visits, doctors, patients, services and medicines of a period. */
class SummaryTest extends ServerTestBase {

  private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

  private static long at(String dateTime) {
    return LocalDateTime.parse(dateTime).atZone(VIETNAM).toInstant().toEpochMilli();
  }

  private static long start(String day) {
    return at(day + "T00:00");
  }

  private static long end(String day) {
    return start(LocalDate.parse(day).plusDays(1).toString());
  }

  private static GetSummaryRequest days(String first, String last, Grouping grouping) {
    return new GetSummaryRequest(start(first), end(last), 0, 0, grouping);
  }

  private static int visit(String time, int customer, int doctor, Integer ultrasound, String type, Integer shift, Object recheck) {
    return TestServer.insert("INSERT INTO Checkup(checkup_date,customer_id,doctor_id,doctor_ultrasound_id,checkup_type,"
        + "status,shift,reCheckupDate) VALUES (?,?,?,?,?,'CHỜ KHÁM',?,?)", at(time), customer, doctor, ultrasound, type, shift, recheck);
  }

  private static void service(int checkup, int id, int quantity, int amount) {
    TestServer.insert("INSERT INTO CheckupService(checkup_id,service_id,quantity,total_cost) VALUES (?,?,?,?)",
        checkup, id, quantity, amount);
  }

  private static void medicine(int checkup, int id, int quantity, int amount) {
    TestServer.insert("INSERT INTO OrderItem(checkup_id,med_id,quantity_ordered,total_price) VALUES (?,?,?,?)",
        checkup, id, quantity, amount);
  }

  @BeforeEach
  void visits() {
    TestServer.insert("INSERT INTO Doctor(doctor_id,doctor_last_name,doctor_first_name,deleted) VALUES "
        + "(2,'Second','Doctor',0),(3,'Former','Doctor',1),(4,'Former','Unused',1)");
    TestServer.insert("INSERT INTO Customer(customer_id,customer_last_name,customer_first_name,customer_dob,customer_number) VALUES "
        + "(1,'One','A',?,'0901'),(2,'Two','B',?,'0902'),(3,'Three','C',?,'0903'),(4,'Four','D',?,'0904')",
        start("1996-03-03"), start("1996-03-02"), start("2030-01-01"), start("1950-01-01"));
    int evening = visit("2026-03-01T23:59:59", 1, 1, 1, "THAI", 1, start("2026-03-02")); // the evening before
    int midnight = visit("2026-03-02T00:00:00", 1, 1, 2, "THAI", 0, "");                 // saved visits are at midnight
    int again = visit("2026-03-02T17:30:00", 1, 1, 1, "PHỤ KHOA", 1, start("2026-03-05")); // same patient, never came back
    visit("2026-03-02T23:59:59", 2, 1, null, "KHÁC", null, null);
    visit("2026-03-04T08:00:00", 3, 3, 2, "BỆNH", 0, start("2099-01-01"));               // former doctor, former type
    visit("2026-04-01T00:00:00", 4, 2, 2, "THAI", 0, null);                              // the next month
    service(evening, 1, 1, 70000);
    service(midnight, 1, 2, 100000);
    service(again, 1, 1, 50000);
    medicine(midnight, 1, 10, 10000);
    medicine(midnight, 2, 1, 2000);
    medicine(again, 2, 3, 6000);
  }

  private GetSummaryResponse ask(GetSummaryRequest request) throws Exception {
    GetSummaryResponse response = admin().request(request, GetSummaryResponse.class);
    assertEquals(request, response.getRequest());
    return response;
  }

  @Test
  @DisplayName("a day runs from midnight to midnight in Vietnam and is split by shift")
  void day() throws Exception {
    GetSummaryResponse r = ask(days("2026-03-02", "2026-03-02", Grouping.SHIFT));
    assertEquals(new Totals(3, 2, 1, 1, 2, 150000, 2, 18000), r.getTotals());
    assertNull(r.getPrevious());
    assertEquals(new TypeCount(1, 1, 1), r.getVisits());
    assertArrayEquals(new int[] {1, 1, 1}, r.getShifts());
    assertEquals(Map.of("0", new Column(new TypeCount(1, 0, 0), 0, 100000, 12000),
        "1", new Column(new TypeCount(0, 1, 0), 0, 50000, 6000),
        "?", new Column(new TypeCount(0, 0, 1), 1, 0, 0)), r.getColumns());
  }

  @Test
  @DisplayName("the period to compare with gets the same totals")
  void previous() throws Exception {
    GetSummaryResponse r = ask(new GetSummaryRequest(start("2026-03-02"), end("2026-03-02"),
        start("2026-03-01"), end("2026-03-01"), Grouping.SHIFT));
    assertEquals(new Totals(1, 1, 1, 1, 1, 70000, 0, 0), r.getPrevious());
  }

  @Test
  @DisplayName("exams and ultrasounds are counted per doctor; a former doctor is listed only with visits")
  void doctors() throws Exception {
    TestServer.insert("UPDATE Checkup SET template_id=28 WHERE doctor_ultrasound_id=2 AND shift=0 AND checkup_date=?",
        at("2026-03-02T00:00:00"));
    TypeCount none = new TypeCount();
    assertEquals(List.of(
            new DoctorSummary(1, "Test Doctor", false, new TypeCount(1, 1, 1), new TypeCount(0, 1, 0),
                Map.of("2026-03-02", new DoctorDay(new TypeCount(1, 1, 1), new TypeCount(0, 1, 0), Map.of()))),
            new DoctorSummary(2, "Second Doctor", false, none, new TypeCount(1, 0, 1),
                Map.of("2026-03-02", new DoctorDay(none, new TypeCount(1, 0, 0), Map.of(28, 1)),
                    "2026-03-04", new DoctorDay(none, new TypeCount(0, 0, 1), Map.of()))),
            new DoctorSummary(3, "Former Doctor", true, new TypeCount(0, 0, 1), none,
                Map.of("2026-03-04", new DoctorDay(new TypeCount(0, 0, 1), none, Map.of())))),
        ask(days("2026-03-02", "2026-03-08", Grouping.DAY)).getDoctors());
  }

  @Test
  @DisplayName("returning patients, kept re-checks and ages")
  void patients() throws Exception {
    PatientSummary p = ask(days("2026-03-01", "2026-03-31", Grouping.DAY)).getPatients();
    assertEquals(1, p.getRepeatPatients());
    assertEquals(2, p.getAppointments()); // due 2 March and 5 March
    assertEquals(1, p.getKeptAppointments());
    assertArrayEquals(new int[] {0, 1, 1, 0, 0, 1}, p.getAges()); // 29, 30 on that day, born in the future
    assertEquals(List.of(new FrequentPatient(1, "One A", "0901", 1996, 3, 3, at("2026-03-02T17:30:00"))), p.getFrequent());
    assertEquals(0, ask(days("2099-01-01", "2099-01-01", Grouping.SHIFT)).getPatients().getAppointments()); // not due yet
  }

  @Test
  @DisplayName("services and medicines are summed per item, most used first")
  void items() throws Exception {
    TestServer.insert("UPDATE Medicine SET deleted=1 WHERE med_id=1");
    GetSummaryResponse r = ask(days("2026-03-01", "2026-03-31", Grouping.DAY));
    assertEquals(List.of(new Item("SerA", "", false, 3, 4, 220000)), r.getServices());
    assertEquals(List.of(new Item("MedB", "v", false, 2, 4, 8000), new Item("MedA", "v", true, 1, 10, 10000)),
        r.getMedicines());
  }

  @Test
  @DisplayName("weeks and months are split by day, all time by month")
  void grouping() throws Exception {
    assertEquals(List.of("2026-03-01", "2026-03-02", "2026-03-04"),
        List.copyOf(ask(days("2026-03-01", "2026-03-31", Grouping.DAY)).getColumns().keySet()));
    GetSummaryResponse all = ask(new GetSummaryRequest(0, Long.MAX_VALUE, 0, 0, Grouping.MONTH));
    assertEquals(List.of("2026-03", "2026-04"), List.copyOf(all.getColumns().keySet()));
    assertEquals(4, all.getTotals().getNewPatients());
    assertEquals(6, all.getTotals().getVisits());
  }

  @Test
  @DisplayName("a period without visits gives zeros and the current doctors")
  void empty() throws Exception {
    GetSummaryResponse r = ask(days("2020-01-01", "2020-01-01", Grouping.SHIFT));
    assertEquals(new Totals(), r.getTotals());
    assertTrue(r.getColumns().isEmpty());
    assertEquals(List.of(1, 2), r.getDoctors().stream().map(DoctorSummary::getDoctorId).toList());
  }

  @Test
  @DisplayName("only an admin gets the report")
  void adminOnly() throws Exception {
    assertEquals(new ErrorResponse(Error.ACCESS_DENIED),
        user().request(days("2026-03-02", "2026-03-02", Grouping.SHIFT), ErrorResponse.class));
  }

  @Test
  @DisplayName("an admin who loses the role or the account loses the report at once, without a new login")
  void formerAdmin() throws Exception {
    TestClient admin = admin();
    GetSummaryRequest request = days("2026-03-02", "2026-03-02", Grouping.SHIFT);
    assertEquals(3, admin.request(request, GetSummaryResponse.class).getTotals().getVisits());
    for (String change : new String[] {"role_name='USER'", "deleted=1"}) {
      TestServer.insert("UPDATE User SET " + change + " WHERE user_name=?", TestServer.ADMIN);
      try {
        assertEquals(new ErrorResponse(Error.ACCESS_DENIED), admin.request(request, ErrorResponse.class));
      } finally {
        TestServer.insert("UPDATE User SET role_name='ADMIN', deleted=0 WHERE user_name=?", TestServer.ADMIN);
      }
    }
  }
}
