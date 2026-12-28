package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SaveCheckupTest extends ServerTestBase {

  private static int items(int checkup) {
    return TestServer.count("SELECT COUNT(*) FROM OrderItem WHERE checkup_id=?", checkup);
  }

  @Test
  @DisplayName("8 stations saving 8 different visits at once lose nothing")
  void differentVisitsTogether() throws Exception {
    List<TestClient> stations = users(8);
    List<Form> forms = new ArrayList<>();
    for (int i = 0; i < 8; i++) {
      int patient = TestServer.addPatient("P" + i, "090000000" + i);
      Form f = new Form(TestServer.addCheckup(patient), patient);
      f.medicines = new String[][] {MED_A, MED_B};
      f.services = new String[][] {SER_A};
      forms.add(f);
    }
    for (int round = 0; round < 5; round++) {
      for (int i = 0; i < 8; i++) {
        forms.get(i).diagnosis = "r" + round + "-s" + i;
      }
      sendTogether(stations, i -> forms.get(i).packet());
      for (int i = 0; i < 8; i++) {
        SaveCheckupRes r = stations.get(i).require(SaveCheckupRes.class);
        assertTrue(r.isSuccess(), r.getMessage());
        int id = forms.get(i).checkupId;
        assertEquals("r" + round + "-s" + i, TestServer.query("SELECT diagnosis FROM Checkup WHERE checkup_id=?", id));
        assertEquals(2, items(id));
        assertEquals(1, TestServer.count("SELECT COUNT(*) FROM CheckupService WHERE checkup_id=?", id));
      }
    }
  }

  @Test
  @DisplayName("simultaneous saves of one visit never mix (diagnosis and prescription from one station)")
  void savesOfOneVisitDoNotMix() throws Exception {
    List<TestClient> stations = users(8);
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    for (int round = 0; round < 10; round++) {
      sendTogether(stations, i -> {
        Form f = new Form(checkup, patient);
        f.diagnosis = "station" + i;
        String[] med = MED_A.clone();
        med[9] = "station" + i;
        f.medicines = new String[][] {med, med};
        return f.packet();
      });
      for (TestClient s : stations) {
        assertTrue(s.require(SaveCheckupRes.class).isSuccess());
      }
      assertEquals(2, items(checkup));
      assertEquals(1, TestServer.count("SELECT COUNT(*) FROM MedicineOrder WHERE checkup_id=?", checkup));
      assertEquals(2, TestServer.count("SELECT COUNT(*) FROM OrderItem o JOIN Checkup c ON c.checkup_id=o.checkup_id "
          + "AND c.prescription_id=o.prescription_id AND c.diagnosis=o.notes"));
    }
  }

  @Test
  @DisplayName("a prescription reply names its visit, so an old visit's reply cannot be taken for today's")
  void orderInfoNamesItsVisit() throws Exception {
    TestClient station = user();
    int patient = TestServer.addPatient("P", "0900000001");
    Form old = new Form(TestServer.addCheckup(patient), patient);
    old.medicines = new String[][] {MED_A};
    Form today = new Form(TestServer.addCheckup(patient), patient);
    today.medicines = new String[][] {MED_A, MED_B};
    today.services = new String[][] {SER_A};
    for (Form form : List.of(old, today)) {
      assertTrue(station.request(form.packet(), SaveCheckupRes.class).isSuccess());
    }
    for (Form form : List.of(today, old, today)) {
      GetOrderInfoByCheckupRes reply = station.request(
          new GetOrderInfoByCheckupReq(String.valueOf(form.checkupId)), GetOrderInfoByCheckupRes.class);
      assertEquals(String.valueOf(form.checkupId), reply.getCheckupId());
      assertEquals(form.medicines.length, reply.getMedicinePrescription().length);
      assertEquals(form == today ? 1 : 0, reply.getServicePrescription().length);
    }
  }

  @Test
  @DisplayName("saving before medicines and services are loaded keeps them; an empty list still deletes them")
  void notLoadedPrescriptionIsKept() throws Exception {
    TestClient station = user();
    int patient = TestServer.addPatient("P", "0900000001");
    Form form = new Form(TestServer.addCheckup(patient), patient);
    form.medicines = new String[][] {MED_A, MED_B};
    form.services = new String[][] {SER_A};
    assertTrue(station.request(form.packet(), SaveCheckupRes.class).isSuccess());
    String[] tables = {"MedicineOrder", "OrderItem", "CheckupService"};
    List<String> stored = new ArrayList<>();
    for (String table : tables) {
      stored.add(rows(table, "checkup_id", form.checkupId));
    }
    String prescription = "SELECT prescription_id FROM Checkup WHERE checkup_id=?";
    String prescriptionId = TestServer.query(prescription, form.checkupId);

    form.medicines = null;
    form.services = null;
    form.diagnosis = "changed";
    assertTrue(station.request(form.packet(), SaveCheckupRes.class).isSuccess());
    assertEquals("changed", TestServer.query("SELECT diagnosis FROM Checkup WHERE checkup_id=?", form.checkupId));
    for (int i = 0; i < tables.length; i++) {
      assertEquals(stored.get(i), rows(tables[i], "checkup_id", form.checkupId));
    }
    assertEquals(prescriptionId, TestServer.query(prescription, form.checkupId));

    form.medicines = new String[0][]; // one list can be known while the other is not
    assertTrue(station.request(form.packet(), SaveCheckupRes.class).isSuccess());
    assertEquals(0, items(form.checkupId));
    assertEquals(stored.get(2), rows("CheckupService", "checkup_id", form.checkupId));
    form.services = new String[0][];
    assertTrue(station.request(form.packet(), SaveCheckupRes.class).isSuccess());
    assertEquals("", rows("CheckupService", "checkup_id", form.checkupId));
  }

  /** All rows of a table for one visit or patient, every column as name=type:value. */
  private static String rows(String table, String key, int id) throws Exception {
    StringBuilder out = new StringBuilder();
    try (var c = TestServer.open(); var s = c.createStatement()) {
      List<String> parts = new ArrayList<>();
      try (var rs = s.executeQuery("SELECT name FROM pragma_table_info('" + table + "') ORDER BY cid")) {
        while (rs.next()) {
          String n = "\"" + rs.getString(1) + "\"";
          parts.add("'" + rs.getString(1) + "=' || typeof(" + n + ") || ':' || ifnull(" + n + ", '')");
        }
      }
      try (var rs = s.executeQuery("SELECT " + String.join(" || '; ' || ", parts) + " FROM " + table
          + " WHERE " + key + "=" + id + " ORDER BY rowid")) {
        while (rs.next()) {
          out.append(rs.getString(1)).append('\n');
        }
      }
    }
    return out.toString();
  }

  @Test
  @DisplayName("a normal full save stores exactly the sent values in every column")
  void fullSaveStoresEveryColumn() throws Exception {
    TestClient station = user();
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    String customerUpdated = TestServer.query("SELECT last_updated FROM Customer WHERE customer_id=?", patient);
    String today = TestServer.query("SELECT current_date");
    long visitDate = System.currentTimeMillis();

    for (Integer ultrasoundDoctor : new Integer[] {1, null}) { // null: none selected
      SaveCheckupRes r = station.request(new SaveCheckupRequest(checkup, patient, 1, ultrasoundDoctor, visitDate,
          "nghỉ ngơi", "viêm họng", "{\\rtf1 ghi chú}", "ĐÃ KHÁM", "THAI", "ổn định", 1900000000000L, true,
          "Ánh", "Nguyễn Thị", 946659600000L, "Nữ", "12 Lê Lợi, Phường 1, Huế", "0911222333", 51.5, 158.0,
          "012345678901", 77, "115/75", new String[][] {MED_A, MED_B}, new String[][] {SER_A}, 0, null),
          SaveCheckupRes.class);
      assertTrue(r.isSuccess(), r.getMessage());
      assertEquals("Lưu thông tin khám bệnh thành công.", r.getMessage());

      int order = TestServer.count("SELECT MAX(prescription_id) FROM MedicineOrder");
      int item = TestServer.count("SELECT MIN(order_item_id) FROM OrderItem");
      int service = TestServer.count("SELECT MAX(order_id) FROM CheckupService");
      assertAll(
          () -> assertEquals("customer_id=integer:" + patient + "; customer_first_name=text:Ánh; "
              + "customer_gender=text:Nữ; customer_dob=integer:946659600000; customer_bloodtype=text:; "
              + "customer_number=text:0911222333; customer_email=text:; "
              + "customer_address=text:12 Lê Lợi, Phường 1, Huế; insurance_info=null:; last_updated=text:"
              + customerUpdated + "; customer_last_name=text:Nguyễn Thị; cccd_ddcn=text:012345678901; "
              + "drive_url=text:; drive_folder_id=text:\n", rows("Customer", "customer_id", patient)),
          () -> assertEquals("checkup_date=integer:" + visitDate + "; checkup_id=integer:" + checkup
              + "; customer_id=integer:" + patient + "; doctor_id=integer:1; checkup_Fee=null:; "
              + "suggestion=text:nghỉ ngơi; diagnosis=text:viêm họng; prescription_id=text:" + order
              + "; notes=text:{\\rtf1 ghi chú}; status=text:ĐÃ KHÁM; checkup_type=text:THAI; "
              + "conclusion=text:ổn định; reCheckupDate=integer:1900000000000; customer_weight=real:51.5; "
              + "customer_height=integer:158; heart_beat=integer:77; blood_pressure=text:115/75; drive_url=text:; "
              + "drive_folder_id=text:; doctor_ultrasound_id=" + (ultrasoundDoctor == null ? "null:" : "integer:1")
              + "; queue_number=integer:1; remind_date=text:; shift=integer:0; template_id=null:; template_estimated=integer:0\n",
              rows("Checkup", "checkup_id", checkup)),
          () -> assertEquals("datetime=text:" + today + "; prescription_id=integer:" + order + "; checkup_id=integer:"
              + checkup + "; customer_id=integer:" + patient + "; total_amount=integer:4000; payment_method=null:; "
              + "status=text:Pending; payment_status=text:Unpaid; processed_by=integer:2; notes=null:\n",
              rows("MedicineOrder", "checkup_id", checkup)),
          () -> assertEquals("prescription_id=integer:" + order + "; order_item_id=integer:" + item
              + "; med_id=integer:1; quantity_ordered=integer:2; dosage=text:Sáng 1, Trưa 0, Chiều 1; "
              + "duration=null:; price_per_unit=integer:1000; total_price=integer:2000; checkup_id=integer:" + checkup
              + "; notes=text:after meal\n"
              + "prescription_id=integer:" + order + "; order_item_id=integer:" + (item + 1)
              + "; med_id=integer:2; quantity_ordered=integer:1; dosage=text:Sáng 1, Trưa 1, Chiều 1; "
              + "duration=null:; price_per_unit=integer:2000; total_price=integer:2000; checkup_id=integer:" + checkup
              + "; notes=text:before meal\n", rows("OrderItem", "checkup_id", checkup)),
          () -> assertEquals("checkup_date=text:" + today + "; checkup_id=integer:" + checkup
              + "; service_id=integer:1; order_id=integer:" + service + "; quantity=integer:1; "
              + "total_cost=integer:50000; status=null:; notes=text:\n",
              rows("CheckupService", "checkup_id", checkup)));
    }
  }

  @Test
  @DisplayName("when two stations save one visit, the last save wins completely")
  void lastSaveWins() throws Exception {
    TestClient doctor = user();
    TestClient reception = user();
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    // Both stations open the same visit, then each changes something else.
    Form doctorForm = new Form(checkup, patient);
    Form receptionForm = new Form(checkup, patient);
    doctorForm.diagnosis = "important finding";
    doctorForm.medicines = new String[][] {MED_A};
    receptionForm.phone = "0999999999";

    assertTrue(doctor.request(doctorForm.packet(), SaveCheckupRes.class).isSuccess());
    assertTrue(reception.request(receptionForm.packet(), SaveCheckupRes.class).isSuccess());

    // The result must be exactly the last form, not a mix.
    assertEquals("", TestServer.query("SELECT diagnosis FROM Checkup WHERE checkup_id=?", checkup));
    assertEquals(0, items(checkup));
    assertEquals("0999999999", TestServer.query("SELECT customer_number FROM Customer WHERE customer_id=?", patient));
  }

  @Test
  @DisplayName("saving a visit that was deleted meanwhile must fail and leave nothing behind")
  void saveAfterDelete() throws Exception {
    TestClient admin = admin();
    TestClient doctor = user();
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    Form f = new Form(checkup, patient);
    f.medicines = new String[][] {MED_A};
    f.services = new String[][] {SER_A};
    assertTrue(admin.request(new DeleteCheckupRequest(checkup, 0), DeleteCheckupResponse.class).isSuccess());

    f.firstName = "Changed";
    SaveCheckupRes r = doctor.request(f.packet(), SaveCheckupRes.class);

    assertEquals("P", TestServer.query("SELECT customer_first_name FROM Customer"), "patient data was changed");
    int orphans = items(checkup) + TestServer.count("SELECT COUNT(*) FROM MedicineOrder WHERE checkup_id=?", checkup)
        + TestServer.count("SELECT COUNT(*) FROM CheckupService WHERE checkup_id=?", checkup);
    assertAll(
        () -> assertFalse(r.isSuccess(), "Doctor is told '" + r.getMessage() + "' but the visit is gone"),
        () -> assertEquals(0, orphans, "orphan prescription/service rows"));
  }

  @Test
  @DisplayName("a save that fails half-way changes nothing (atomic rollback)")
  void failedSaveIsRolledBack() throws Exception {
    TestClient station = user();
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    Form good = new Form(checkup, patient);
    good.diagnosis = "good";
    good.medicines = new String[][] {MED_A, MED_B};
    assertTrue(station.request(good.packet(), SaveCheckupRes.class).isSuccess());

    Form bad = new Form(checkup, patient);
    bad.diagnosis = "bad";
    bad.firstName = "Changed";
    bad.services = new String[][] {{"1", "SerA", "not a number", "1", "1", ""}}; // fails in the last step
    station.send(bad.packet());
    station.await(SaveCheckupRes.class, REPLY);
    TestServer.awaitIdle();

    assertEquals("good", TestServer.query("SELECT diagnosis FROM Checkup WHERE checkup_id=?", checkup));
    assertEquals("Patient", TestServer.query("SELECT customer_first_name FROM Customer"));
    assertEquals(2, items(checkup));
  }

  @Test
  @DisplayName("a save without an ultrasound doctor must be answered (saved or refused)")
  void saveWithoutUltrasoundDoctorIsAnswered() throws Exception {
    TestClient station = user();
    int patient = TestServer.addPatient("P", "0900000001");
    Form f = new Form(TestServer.addCheckup(patient), patient);
    f.ultrasoundDoctorId = null; // CheckUpPage.handleSave sends null when none is selected
    station.send(f.packet());
    assertNotNull(station.await(SaveCheckupRes.class, REPLY), "No answer: the save failed and staff see no error");
  }

  @Test
  @DisplayName("a save with an invalid number must be answered with an error")
  void saveWithBadNumberIsAnswered() throws Exception {
    TestClient station = user();
    int patient = TestServer.addPatient("P", "0900000001");
    Form f = new Form(TestServer.addCheckup(patient), patient);
    f.services = new String[][] {{"1", "SerA", "", "1", "1", ""}};
    station.send(f.packet());
    SaveCheckupRes r = station.await(SaveCheckupRes.class, REPLY);
    assertNotNull(r, "No answer: the save failed and staff see no error");
    assertFalse(r.isSuccess());
  }

  @Test
  @DisplayName("text containing '|' must not shift the columns of the waiting list")
  void pipeInTextKeepsColumns() throws Exception {
    TestClient station = user();
    int patient = TestServer.addPatient("P", "0900000001");
    Form f = new Form(TestServer.addCheckup(patient), patient);
    f.diagnosis = "left|right";
    assertTrue(station.request(f.packet(), SaveCheckupRes.class).isSuccess());
    String[] row = station.request(new GetCheckUpQueueRequest(0), GetCheckUpQueueResponse.class).getQueue()[0];
    assertEquals(String.valueOf(patient), row[9], "patient ID column (status column holds '" + row[8] + "')");
  }

  @Test
  @DisplayName("saving a visit must keep who created its order (processed_by)")
  void saveKeepsProcessedBy() throws Exception {
    TestClient station = user();
    int patient = TestServer.addPatient("P", "0900000001");
    Form f = new Form(TestServer.addCheckup(patient), patient);
    f.medicines = new String[][] {MED_A};
    assertTrue(station.request(f.packet(), SaveCheckupRes.class).isSuccess());
    assertEquals("2", TestServer.query("SELECT processed_by FROM MedicineOrder"));
  }

  @Test
  @DisplayName("9 stations saving at the same moment are all answered within 5 s")
  void nineStationsTogether() throws Exception {
    assertAllAnswered(9);
  }

  @Test
  @DisplayName("12 stations saving at the same moment must all be answered within 5 s")
  void twelveStationsTogether() throws Exception {
    // The pool has 10 connections and each save needs a second one for the broadcast.
    assertAllAnswered(12);
  }

  private void assertAllAnswered(int count) throws Exception {
    List<TestClient> stations = users(count);
    List<Form> forms = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      int patient = TestServer.addPatient("P" + i, "09000000" + (10 + i));
      forms.add(new Form(TestServer.addCheckup(patient), patient));
    }
    long start = System.nanoTime();
    sendTogether(stations, i -> forms.get(i).packet());
    int late = 0;
    for (TestClient s : stations) {
      long left = REPLY.toMillis() - (System.nanoTime() - start) / 1_000_000;
      if (s.await(SaveCheckupRes.class, Duration.ofMillis(Math.max(left, 0))) == null) {
        late++;
      }
    }
    TestServer.awaitIdle();
    long total = (System.nanoTime() - start) / 1_000_000_000;
    assertEquals(0, late, "stations without an answer after 5 s (server recovered after " + total + " s)");
  }
}
