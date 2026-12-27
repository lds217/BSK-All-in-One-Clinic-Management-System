package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PatientTest extends ServerTestBase {

  private static AddPatientRequest patient(String phone) {
    return new AddPatientRequest("Patient", "QA", 0L, phone, "Test street", "Nam", null);
  }

  @Test
  @DisplayName("the same phone number is refused when the first registration is already finished")
  void duplicatePhoneIsRefused() throws Exception {
    TestClient desk = user();
    assertTrue(desk.request(patient("0911111111"), AddPatientResponse.class).isSuccess());
    assertFalse(desk.request(patient("0911111111"), AddPatientResponse.class).isSuccess());
    assertEquals(1, TestServer.count("SELECT COUNT(*) FROM Customer"));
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
}
