package BsK.qa;

import BsK.common.packet.Packet;
import BsK.common.packet.req.SaveCheckupRequest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

abstract class ServerTestBase {
  /** How long staff can reasonably wait for an answer. */
  static final Duration REPLY = Duration.ofSeconds(5);
  /** How long the simulated other station keeps the write lock. Far below the 10 s busy timeout. */
  static final long OTHER_WRITE_MS = 400;

  static final String[] MED_A = {"1", "MedA", "2", "v", "1", "0", "1", "1000", "2000", "after meal"};
  static final String[] MED_B = {"2", "MedB", "1", "v", "1", "1", "1", "2000", "2000", "before meal"};
  static final String[] SER_A = {"1", "SerA", "1", "50000", "50000", ""};

  private final List<TestClient> clients = new ArrayList<>();

  @BeforeEach
  void resetData() throws Exception {
    TestServer.start();
    TestServer.awaitIdle();
    TestServer.seed();
  }

  @AfterEach
  void disconnect() throws Exception {
    TestServer.awaitIdle();
    clients.forEach(TestClient::close);
    clients.clear();
  }

  TestClient admin() throws Exception {
    return station(TestServer.ADMIN);
  }

  TestClient user() throws Exception {
    return station(TestServer.USER);
  }

  TestClient guest() throws Exception {
    TestClient client = new TestClient(TestServer.start());
    clients.add(client);
    return client;
  }

  private TestClient station(String username) throws Exception {
    TestClient client = TestClient.login(TestServer.start(), username);
    clients.add(client);
    return client;
  }

  List<TestClient> users(int n) throws Exception {
    List<TestClient> result = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      result.add(user());
    }
    return result;
  }

  interface PacketFor {
    Packet get(int station);
  }

  /** Every station sends its packet at the same moment. */
  static void sendTogether(List<TestClient> stations, PacketFor packet) throws Exception {
    CyclicBarrier barrier = new CyclicBarrier(stations.size());
    ExecutorService threads = Executors.newFixedThreadPool(stations.size());
    try {
      List<Future<?>> sent = new ArrayList<>();
      for (int i = 0; i < stations.size(); i++) {
        int station = i;
        sent.add(threads.submit(() -> {
          Packet p = packet.get(station);
          barrier.await();
          stations.get(station).send(p);
          return null;
        }));
      }
      for (Future<?> f : sent) {
        f.get();
      }
    } finally {
      threads.shutdown();
    }
  }

  /** The full form that a station sends when "Lưu" is pressed. */
  static final class Form {
    final int checkupId;
    final int customerId;
    String diagnosis = "";
    String notes = "";
    String phone = "0900000001";
    String firstName = "Patient";
    Integer ultrasoundDoctorId = 1;
    String[][] medicines = {};
    String[][] services = {};
    Integer templateId;

    Form(int checkupId, int customerId) {
      this.checkupId = checkupId;
      this.customerId = customerId;
    }

    SaveCheckupRequest packet() {
      return new SaveCheckupRequest(checkupId, customerId, 1, ultrasoundDoctorId, System.currentTimeMillis(),
          "", diagnosis, notes, "ĐANG KHÁM", "Khám", "", null, false, firstName, "QA", 0L, "Nam",
          "Test street", phone, 60.0, 170.0, null, 80, "120/80", medicines, services, 0, templateId);
    }
  }
}
