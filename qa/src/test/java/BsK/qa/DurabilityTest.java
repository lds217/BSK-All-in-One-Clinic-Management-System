package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import BsK.server.database.DatabaseManager;
import BsK.server.service.GoogleDriveServiceOAuth;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.testing.http.MockHttpTransport;
import com.google.api.client.testing.http.MockLowLevelHttpResponse;
import com.google.api.services.drive.Drive;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DurabilityTest extends ServerTestBase {

  @Test
  @DisplayName("every pooled connection uses synchronous=EXTRA, busy_timeout=10 s and WAL")
  void connectionSettings() throws Exception {
    List<Connection> all = new ArrayList<>();
    try {
      for (int i = 0; i < 10; i++) {
        Connection c = DatabaseManager.getConnection();
        all.add(c);
        try (Statement s = c.createStatement()) {
          assertEquals("3", one(s, "PRAGMA synchronous"));
          assertEquals("10000", one(s, "PRAGMA busy_timeout"));
          assertEquals("wal", one(s, "PRAGMA journal_mode"));
        }
      }
    } finally {
      for (Connection c : all) {
        c.close();
      }
    }
  }

  @Test
  @DisplayName("killing the server while 4 stations work loses no confirmed record and leaves no half record")
  void serverKilledWhileWriting(@TempDir Path dir) throws Exception {
    ProcessBuilder pb = new ProcessBuilder(
        Path.of(System.getProperty("java.home"), "bin", "java").toString(), CrashServer.class.getName());
    pb.environment().put("CLASSPATH",
        System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")));
    Path portFile = dir.resolve("port");
    pb.directory(dir.toFile()).redirectErrorStream(true).redirectOutput(dir.resolve("out.txt").toFile());
    Process server = pb.start();
    try {
      for (int i = 0; i < 300 && !Files.exists(portFile); i++) {
        assertTrue(server.isAlive(), () -> read(dir.resolve("out.txt")));
        Thread.sleep(100);
      }
      int port = Integer.parseInt(Files.readString(portFile));
      Set<Integer> confirmedPatients = ConcurrentHashMap.newKeySet();
      Set<Integer> confirmedNumbers = ConcurrentHashMap.newKeySet();
      List<Thread> stations = new ArrayList<>();
      for (int s = 0; s < 4; s++) {
        int station = s;
        TestClient client = TestClient.login(port, TestServer.USER);
        stations.add(Thread.startVirtualThread(() -> {
          try {
            for (int i = 0; ; i++) {
              var p = client.request(new AddPatientRequest("P" + station + "x" + i, "QA", 0L, "09" + station + (1000000 + i), "", "Nam", null),
                  AddPatientResponse.class);
              confirmedPatients.add(p.getPatientId());
              var c = client.request(new AddCheckupRequest(p.getPatientId(), 1, 2, "Khám", "CHỜ KHÁM", -1, 0),
                  AddCheckupResponse.class);
              confirmedNumbers.add(c.getQueueNumber());
            }
          } catch (Throwable expectedWhenKilled) {
            // The connection breaks when the server is killed.
          }
        }));
      }
      for (int i = 0; i < 300 && confirmedNumbers.size() < 100; i++) {
        Thread.sleep(100);
      }
      server.destroyForcibly().waitFor(10, TimeUnit.SECONDS);
      Thread.sleep(500);
      assertTrue(confirmedNumbers.size() >= 100, "only " + confirmedNumbers.size() + " check-ins before the kill");

      try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + dir.resolve("database/BSK.db"));
          Statement s = c.createStatement()) {
        assertEquals("ok", one(s, "PRAGMA integrity_check"));
        for (int id : Set.copyOf(confirmedPatients)) {
          assertEquals("1", one(s, "SELECT COUNT(*) FROM Customer WHERE customer_id=" + id));
        }
        for (int number : Set.copyOf(confirmedNumbers)) {
          assertEquals("1", one(s, "SELECT COUNT(*) FROM Checkup WHERE queue_number=" + number));
        }
        assertEquals("0", one(s, "SELECT COUNT(*) FROM Checkup c WHERE NOT EXISTS (SELECT 1 FROM MedicineOrder m "
            + "WHERE m.checkup_id=c.checkup_id AND m.prescription_id=c.prescription_id)"), "half-saved visits");
      }
    } finally {
      server.destroyForcibly().waitFor(10, TimeUnit.SECONDS);
      // Windows can keep the files of a killed process locked for some seconds; JUnit deletes the folder at once.
      for (String file : List.of("out.txt", "database/BSK.db-wal", "database/BSK.db-shm", "database/BSK.db")) {
        for (int i = 0; i < 300; i++) {
          try {
            Files.deleteIfExists(dir.resolve(file));
            break;
          } catch (IOException stillLocked) {
            Thread.sleep(100);
          }
        }
      }
    }
  }

  @Test
  @DisplayName("a database backup must contain the records saved just before it")
  void backupContainsLatestRecords(@TempDir Path backup) throws Exception {
    TestClient desk = user();
    assertTrue(DatabaseManager.checkpointWAL("TRUNCATE"));
    for (int i = 0; i < 20; i++) {
      assertTrue(desk.request(new AddPatientRequest("P" + i, "QA", 0L, "093000000" + i, "", "Nam", null),
          AddPatientResponse.class).isSuccess());
    }
    long walBytes = Files.size(Path.of("database/BSK.db-wal"));
    fakeDrive(backup).backupCompleteDatabaseSet();
    Files.deleteIfExists(backup.resolve("BSK.db-shm")); // rebuilt by SQLite when restoring
    try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + backup.resolve("BSK.db"));
        Statement s = c.createStatement()) {
      assertEquals("20", one(s, "SELECT COUNT(*) FROM Customer"),
          "patients in the restored backup (the WAL file with them was " + walBytes / 1024 + " KB)");
    }
  }

  @Test
  @DisplayName("a backup taken while 4 stations save is complete, sound, and blocks nobody")
  void backupWhileStationsSave(@TempDir Path backup) throws Exception {
    // About 40 MB of templates, so that the snapshot takes long enough to overlap with many saves.
    TestServer.insert("WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i+1 FROM n WHERE i<10000) "
        + "INSERT INTO CheckupTemplate(template_name,template_title,photo_num,content) "
        + "SELECT 'T'||i, 'T', 1, hex(randomblob(2000)) FROM n");
    Set<Integer> patients = ConcurrentHashMap.newKeySet();
    Set<Integer> numbers = ConcurrentHashMap.newKeySet();
    AtomicBoolean stop = new AtomicBoolean();
    ExecutorService threads = Executors.newFixedThreadPool(4);
    List<Future<?>> stations = new ArrayList<>();
    FolderDrive drive = fakeDrive(backup);
    try {
      for (int s = 0; s < 4; s++) {
        int station = s;
        TestClient client = user();
        stations.add(threads.submit(() -> {
          for (int i = 0; !stop.get(); i++) {
            var p = client.request(new AddPatientRequest("P" + station + "x" + i, "QA", 0L, "09" + station + (1000000 + i), "", "Nam", null),
                AddPatientResponse.class);
            assertTrue(p.isSuccess(), p.getMessage());
            patients.add(p.getPatientId());
            var c = client.request(new AddCheckupRequest(p.getPatientId(), 1, 2, "Khám", "CHỜ KHÁM", -1, 0),
                AddCheckupResponse.class);
            assertTrue(c.isSuccess(), c.getError());
            numbers.add(c.getQueueNumber());
            // Every check-in sends the whole queue to all stations. Without a pause a fast machine makes
            // over 1000 of them here, and the server then needs minutes to send everything.
            Thread.sleep(100);
          }
          return null;
        }));
      }
      for (int i = 0; i < 300 && numbers.size() < 40; i++) {
        Thread.sleep(50);
      }
      assertTrue(numbers.size() >= 40, "only " + numbers.size() + " check-ins before the backup");
      Set<Integer> patientsBefore = Set.copyOf(patients);
      Set<Integer> numbersBefore = Set.copyOf(numbers);
      drive.beforeUpload = () -> drive.savedAtUpload = numbers.size();
      drive.backupCompleteDatabaseSet();
      stop.set(true);
      for (Future<?> f : stations) {
        f.get(30, TimeUnit.SECONDS); // fails if any save was refused or unanswered
      }
      System.out.println("Check-ins saved before the backup: " + numbersBefore.size() + ", when the snapshot was done: "
          + drive.savedAtUpload);
      assertTrue(drive.savedAtUpload > numbersBefore.size(), "nobody could save while the snapshot was made");

      try (var files = Files.list(backup)) {
        assertEquals(List.of("BSK.db"), files.map(f -> f.getFileName().toString()).toList());
      }
      try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + backup.resolve("BSK.db"));
          Statement s = c.createStatement()) {
        assertEquals("ok", one(s, "PRAGMA integrity_check"));
        assertEquals("10000", one(s, "SELECT COUNT(*) FROM CheckupTemplate"));
        for (int id : patientsBefore) {
          assertEquals("1", one(s, "SELECT COUNT(*) FROM Customer WHERE customer_id=" + id));
        }
        for (int number : numbersBefore) {
          assertEquals("1", one(s, "SELECT COUNT(*) FROM Checkup WHERE queue_number=" + number));
        }
        assertEquals("0", one(s, "SELECT COUNT(*) FROM Checkup c WHERE NOT EXISTS (SELECT 1 FROM MedicineOrder m "
            + "WHERE m.checkup_id=c.checkup_id AND m.prescription_id=c.prescription_id)"), "half-saved visits");
      }
    } finally {
      stop.set(true);
      threads.shutdown();
      threads.awaitTermination(30, TimeUnit.SECONDS);
    }
  }

  @Test
  @DisplayName("the temporary copy of the patient data is gone after a successful and a failed upload")
  void backupLeavesNoTemporaryFiles(@TempDir Path backup) throws Exception {
    FolderDrive ok = fakeDrive(backup);
    ok.backupCompleteDatabaseSet();
    assertNotNull(ok.uploaded);
    assertFalse(Files.exists(ok.uploaded.getParent()), "left after success: " + ok.uploaded);

    FolderDrive refused = fakeDrive(backup);
    refused.beforeUpload = () -> {
      throw new IllegalStateException("refused");
    };
    assertEquals("refused", assertThrows(IOException.class, refused::backupCompleteDatabaseSet).getMessage());
    assertFalse(Files.exists(refused.uploaded.getParent()), "left after a refused upload: " + refused.uploaded);

    // The real upload code; the connection breaks while the file is being sent.
    FolderDrive broken = fakeDrive(backup);
    broken.useRealUpload = true;
    shortPauses();
    IOException lost = assertThrows(IOException.class, broken::backupCompleteDatabaseSet);
    assertTrue(lost.getMessage().contains("Mất kết nối"), lost.getMessage());
    assertEquals("connection lost", lost.getCause().getMessage());
    assertEquals(List.of("folder"), broken.trashed, "the empty backup folder is removed");
    assertFalse(Files.exists(broken.uploaded.getParent()), "left after a broken connection: " + broken.uploaded);
  }

  @Test
  @DisplayName("an upload whose connection breaks again and again continues where it stopped, and arrives complete")
  void uploadContinues(@TempDir Path dir) throws Exception {
    byte[] data = new byte[11 * 1024 * 1024 + 123];
    new java.util.Random(1).nextBytes(data);
    Path file = Files.write(dir.resolve("BSK.db"), data);
    var arrived = new java.io.ByteArrayOutputStream();
    List<String> requests = new ArrayList<>();
    var transport = new MockHttpTransport() {
      @Override
      public com.google.api.client.http.LowLevelHttpRequest buildRequest(String method, String url) {
        return new com.google.api.client.testing.http.MockLowLevelHttpRequest(url) {
          @Override
          public com.google.api.client.http.LowLevelHttpResponse execute() throws IOException {
            var response = new MockLowLevelHttpResponse().setContentType("application/json");
            if (!method.equals("PUT")) {
              requests.add(method);
              return response.addHeader("Location", "http://localhost/upload").setContent("{\"files\":[]}");
            }
            String range = getFirstHeaderValue("Content-Range");
            requests.add(range);
            boolean question = range.startsWith("bytes */");
            int n = requests.size();
            if (!question) {
              var body = new java.io.ByteArrayOutputStream();
              getStreamingContent().writeTo(body);
              assertEquals(arrived.size(), Integer.parseInt(range.replaceAll("bytes (\\d+)-.*", "$1")), "continues at the right place");
              boolean breaks = n % 2 == 1; // after a part of it has arrived
              arrived.write(body.toByteArray(), 0, breaks ? Math.min(body.size(), 1_310_720) : body.size());
              if (breaks) {
                throw new IOException("Error writing request body to server");
              }
            } else if (n % 5 == 0) {
              return response.setStatusCode(503).setContent("{}");
            }
            if (arrived.size() == data.length) {
              return response.setContent("{\"id\":\"done\"}");
            }
            response.setStatusCode(308);
            return arrived.size() == 0 ? response : response.addHeader("Range", "bytes=0-" + (arrived.size() - 1));
          }
        };
      }
    };
    FolderDrive drive = fakeDrive(dir);
    set(drive, transport);
    shortPauses();
    drive.useRealUpload = true;
    assertEquals("done", drive.uploadFileToFolder("folder", file.toFile(), "BSK.db"));
    assertArrayEquals(data, arrived.toByteArray());
    assertEquals(1, requests.stream().filter("POST"::equals).count(), "one file is created, not several: " + requests);
    assertTrue(requests.stream().filter(r -> r.startsWith("bytes */")).count() >= 3, "it did break: " + requests);
  }

  private static void shortPauses() throws Exception {
    Field pause = GoogleDriveServiceOAuth.class.getDeclaredField("firstUploadPauseMillis");
    pause.setAccessible(true);
    pause.setInt(null, 1);
  }

  private static void set(GoogleDriveServiceOAuth drive, MockHttpTransport transport) throws Exception {
    Field service = GoogleDriveServiceOAuth.class.getDeclaredField("driveService");
    service.setAccessible(true);
    service.set(drive, new Drive.Builder(transport, GsonFactory.getDefaultInstance(), null).setApplicationName("qa").build());
  }

  @Test
  @DisplayName("the snapshot works with special characters in the path, never overwrites, and leaves the pool clean")
  void snapshotPathAndPool(@TempDir Path dir) throws Exception {
    Path target = Files.createDirectories(dir.resolve("Bác sĩ Đạt O'Neil #1 %20 診所")).resolve("BSK.db");
    DatabaseManager.writeSnapshot(target);
    try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + target); Statement s = c.createStatement()) {
      assertEquals("2", one(s, "SELECT COUNT(*) FROM User"));
    }
    long size = Files.size(target);
    for (int i = 0; i < 12; i++) { // more often than the pool has connections
      assertThrows(SQLException.class, () -> DatabaseManager.writeSnapshot(target));
    }
    assertEquals(size, Files.size(target));
    DatabaseManager.inWriteTransaction(conn -> null);
    assertEquals(0, TestServer.pool().getHikariPoolMXBean().getActiveConnections());
  }

  /** The real backup code; only the uploads go to a folder instead of Google. */
  static class FolderDrive extends GoogleDriveServiceOAuth {
    Path target;
    Path uploaded;
    Runnable beforeUpload;
    int savedAtUpload;
    boolean useRealUpload;
    List<String> trashed;

    @Override
    public void moveToTrash(String id) {
      trashed.add(id);
    }

    @Override
    public String uploadFileToFolder(String folderId, File file, String name) throws IOException {
      uploaded = file.toPath();
      if (beforeUpload != null) {
        beforeUpload.run();
      }
      if (useRealUpload) {
        return super.uploadFileToFolder(folderId, file, name);
      }
      try (var in = Files.newInputStream(file.toPath())) {
        Files.copy(in, target.resolve(name));
      }
      return name;
    }
  }

  private static FolderDrive fakeDrive(Path target) throws Exception {
    // The constructor signs in to Google, so it is skipped.
    Field unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
    unsafeField.setAccessible(true);
    FolderDrive drive = (FolderDrive) ((sun.misc.Unsafe) unsafeField.get(null)).allocateInstance(FolderDrive.class);
    drive.target = target;
    drive.trashed = new ArrayList<>();
    // Answers every folder lookup with an existing folder; an upload starts, then loses its connection.
    var transport = new MockHttpTransport() {
      @Override
      public com.google.api.client.http.LowLevelHttpRequest buildRequest(String method, String url) {
        if (method.equals("PUT")) {
          return new com.google.api.client.testing.http.MockLowLevelHttpRequest(url) {
            @Override
            public com.google.api.client.http.LowLevelHttpResponse execute() throws IOException {
              throw new IOException("connection lost");
            }
          };
        }
        return new com.google.api.client.testing.http.MockLowLevelHttpRequest(url)
            .setResponse(new MockLowLevelHttpResponse().setContentType("application/json")
                .addHeader("Location", "http://localhost/upload")
                .setContent("{\"files\":[{\"id\":\"folder\"}]}"));
      }
    };
    set(drive, transport);
    return drive;
  }

  private static String one(Statement s, String sql) throws Exception {
    try (ResultSet rs = s.executeQuery(sql)) {
      return rs.next() ? rs.getString(1) : null;
    }
  }

  private static String read(Path p) {
    try {
      return Files.readString(p);
    } catch (IOException e) {
      return e.toString();
    }
  }
}
