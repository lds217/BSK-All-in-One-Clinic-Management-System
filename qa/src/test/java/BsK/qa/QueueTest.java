package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class QueueTest extends ServerTestBase {

  private static AddCheckupRequest checkup(int customerId, int queueNumber) {
    return new AddCheckupRequest(customerId, 1, TestServer.USER_ID, "Khám", "CHỜ KHÁM", queueNumber, 0);
  }

  @Test
  @DisplayName("40 simultaneous check-ins get queue numbers 1..40, none repeated or skipped")
  void automaticNumbersAreUnique() throws Exception {
    List<TestClient> desks = users(8);
    List<Integer> numbers = new ArrayList<>();
    for (int round = 0; round < 5; round++) {
      int roundPatient = TestServer.addPatient("R", "0911" + round); // the same one again is a double click
      sendTogether(desks, i -> checkup(roundPatient, -1));
      for (TestClient desk : desks) {
        AddCheckupResponse r = desk.require(AddCheckupResponse.class);
        assertTrue(r.isSuccess(), r.getError());
        numbers.add(r.getQueueNumber());
      }
    }
    assertEquals(IntStream.rangeClosed(1, 40).boxed().toList(), numbers.stream().sorted().toList());
    assertEquals(40, TestServer.count("SELECT current_count FROM DailyQueueCounter"));
    assertEquals(40, TestServer.count("SELECT COUNT(*) FROM Checkup c JOIN MedicineOrder m "
        + "ON m.checkup_id=c.checkup_id AND m.prescription_id=c.prescription_id"));
  }

  @Test
  @DisplayName("check-in with a chosen number must wait for another station's save, not fail")
  void chosenNumberWaitsForOtherWriter() throws Exception {
    TestClient desk = user();
    int patient = TestServer.addPatient("A", "0900000001");
    try (var other = new TestServer.OtherWriter()) {
      desk.send(checkup(patient, 50));
      Thread.sleep(OTHER_WRITE_MS);
    }
    AddCheckupResponse r = desk.require(AddCheckupResponse.class);
    assertTrue(r.isSuccess(), "Check-in refused: " + r.getError());
  }

  @Test
  @DisplayName("8 desks checking in different patients with chosen numbers at once must all succeed")
  void chosenNumbersTogether() throws Exception {
    List<TestClient> desks = users(8);
    int patient = TestServer.addPatient("A", "0900000001");
    List<String> failures = new ArrayList<>();
    for (int round = 0; round < 5; round++) {
      int base = 100 * (round + 1);
      sendTogether(desks, i -> checkup(patient, base + i));
      for (TestClient desk : desks) {
        AddCheckupResponse r = desk.require(AddCheckupResponse.class);
        if (!r.isSuccess()) {
          failures.add(r.getError());
        }
      }
    }
    assertEquals(0, failures.size(), failures.size() + " of 40 check-ins refused, e.g. "
        + failures.stream().findFirst().orElse(""));
  }

  @Test
  @DisplayName("setting the counter from several desks at once must never move it backwards")
  void counterNeverGoesBack() throws Exception {
    List<TestClient> desks = users(8);
    List<String> wrong = new ArrayList<>();
    for (int round = 1; round <= 10; round++) {
      int base = round * 100;
      try (var other = new TestServer.OtherWriter()) {
        sendTogether(desks, i -> new SetCounterRequest(base + i, 0));
        Thread.sleep(150); // all desks have now read the old counter
      }
      TestServer.awaitIdle();
      int counter = TestServer.count("SELECT current_count FROM DailyQueueCounter");
      if (counter != base + 7) {
        wrong.add("highest " + (base + 7) + " but stored " + counter);
      }
    }
    assertTrue(wrong.isEmpty(), wrong.size() + " of 10 rounds wrong: " + wrong);
  }

  @Test
  @DisplayName("after simultaneous check-ins the last broadcast must be the current state")
  void lastBroadcastIsCurrent() throws Exception {
    List<TestClient> desks = users(8);
    TestClient tv = user();
    int patient = TestServer.addPatient("A", "0900000001");
    // Same amount of history as a clinic in use: the queue query reads all of it.
    TestServer.insert("WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i+1 FROM n WHERE i<20000) "
        + "INSERT INTO Checkup(customer_id,doctor_id,shift,checkup_date) SELECT ?,1,0,i*1000000 FROM n", patient);
    List<String> stale = new ArrayList<>();
    int rounds = 40;
    for (int round = 1; round <= rounds; round++) {
      int roundPatient = TestServer.addPatient("R", "0911" + round); // the same one again is a double click
      sendTogether(desks, i -> checkup(roundPatient, -1));
      for (TestClient desk : desks) {
        assertTrue(desk.require(AddCheckupResponse.class).isSuccess());
      }
      TestServer.awaitIdle();
      Thread.sleep(100);
      List<GetCheckUpQueueUpdateResponse> lists = tv.drain(GetCheckUpQueueUpdateResponse.class);
      assertEquals(8, lists.size(), "one broadcast per check-in");
      int shown = lists.get(7).getQueue().length;
      List<SetCounterResponse> counters = tv.drain(SetCounterResponse.class);
      int counter = counters.get(counters.size() - 1).getCounter();
      if (shown != round * 8 || counter != round * 8) {
        stale.add("real " + round * 8 + ", list shows " + shown + ", counter shows " + counter);
      }
    }
    assertTrue(stale.isEmpty(), stale.size() + " of " + rounds + " rounds left the TV out of date: "
        + stale.stream().limit(5).toList());
  }

  @Test
  @DisplayName("a double click on 'add to queue' must not queue the patient twice")
  void doubleClickQueuesOnce() throws Exception {
    TestClient desk = user();
    int patient = TestServer.addPatient("A", "0900000001");
    desk.send(checkup(patient, -1));
    desk.send(checkup(patient, -1));
    desk.require(AddCheckupResponse.class);
    desk.require(AddCheckupResponse.class);
    assertEquals(1, TestServer.count("SELECT COUNT(*) FROM Checkup WHERE customer_id=?", patient),
        "waiting entries for one patient");
  }

  @Test
  @DisplayName("check-in for a patient or doctor that does not exist must be refused")
  void unknownPatientIsRefused() throws Exception {
    TestClient desk = user();
    AddCheckupResponse r = desk.request(checkup(999_999, -1), AddCheckupResponse.class);
    assertFalse(r.isSuccess(), "Server said OK and used queue number " + r.getQueueNumber()
        + ", but the visit is invisible in the queue");
    int patient = TestServer.addPatient("A", "0900000001");
    assertFalse(desk.request(new AddCheckupRequest(patient, 999, TestServer.USER_ID, "Khám", "CHỜ KHÁM", -1, 0),
        AddCheckupResponse.class).isSuccess());
    assertEquals(0, TestServer.count("SELECT (SELECT COUNT(*) FROM Checkup)+(SELECT COUNT(*) FROM DailyQueueCounter)"));
  }

  @Test
  @DisplayName("two patients can be given the same chosen number")
  void sameChosenNumberIsAccepted() throws Exception {
    TestClient desk = user();
    int a = TestServer.addPatient("A", "0900000001");
    int b = TestServer.addPatient("B", "0900000002");
    assertTrue(desk.request(checkup(a, 5), AddCheckupResponse.class).isSuccess());
    assertTrue(desk.request(checkup(b, 5), AddCheckupResponse.class).isSuccess());
    assertEquals(2, TestServer.count("SELECT COUNT(*) FROM Checkup WHERE queue_number=5"));
  }

  @Test
  @DisplayName("a patient whose visit was just deleted can be added again immediately")
  void addAgainAfterDelete() throws Exception {
    TestClient admin = admin();
    int patient = TestServer.addPatient("A", "0900000001");
    assertTrue(admin.request(checkup(patient, -1), AddCheckupResponse.class).isSuccess());
    int visit = TestServer.count("SELECT checkup_id FROM Checkup");
    assertTrue(admin.request(new DeleteCheckupRequest(visit, 0), DeleteCheckupResponse.class).isSuccess());
    assertTrue(admin.request(checkup(patient, -1), AddCheckupResponse.class).isSuccess());
    assertEquals(1, TestServer.count("SELECT COUNT(*) FROM Checkup"));
  }

  @Test
  @DisplayName("one patient can still be queued twice on purpose (another type of visit)")
  void twoTypesOfVisit() throws Exception {
    TestClient desk = user();
    int patient = TestServer.addPatient("A", "0900000001");
    desk.request(checkup(patient, -1), AddCheckupResponse.class);
    desk.request(new AddCheckupRequest(patient, 1, TestServer.USER_ID, "Siêu âm", "CHỜ KHÁM", -1, 0),
        AddCheckupResponse.class);
    assertEquals(2, TestServer.count("SELECT COUNT(DISTINCT queue_number) FROM Checkup"));
  }
}
