package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.req.*;
import BsK.common.packet.req.VisitShareRequest.Action;
import BsK.common.packet.res.*;
import BsK.server.Server;
import BsK.server.service.VisitShares;
import BsK.server.service.GoogleDriveServiceOAuth;
import com.google.api.services.drive.model.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** A printed result replaces the one before on Google Drive, nothing else changes there, and failures are reported. */
class VisitShareTest extends ServerTestBase {
  private static final String PDF = "report.pdf";
  private static final AtomicInteger SEQ = new AtomicInteger();

  /** Google Drive in memory. */
  static class MemoryDrive extends GoogleDriveServiceOAuth {
    record Stored(String folder, String name, byte[] data, boolean printed) {}

    Map<String, Stored> files;
    AtomicInteger ids;
    AtomicInteger calls;
    volatile boolean offline;
    volatile int failures; // this many uploads break off
    volatile boolean trashed;
    volatile boolean clearing;
    volatile CountDownLatch uploadStarted;
    volatile CountDownLatch finishUpload;

    void put(String folder, String name, int... data) {
      byte[] bytes = new byte[data.length];
      for (int i = 0; i < data.length; i++) {
        bytes[i] = (byte) data[i];
      }
      files.put("f" + ids.incrementAndGet(), new Stored(folder, name, bytes, false));
    }

    Set<String> names(String folder) {
      Set<String> names = new TreeSet<>();
      files.values().stream().filter(file -> file.folder().equals(folder)).forEach(file -> names.add(file.name()));
      return names;
    }

    @Override
    public void uploadPrinted(String folder, String name, byte[] data) throws IOException {
      check();
      if (failures > 0) {
        failures--;
        throw new IOException("broke off");
      }
      if (uploadStarted != null) {
        uploadStarted.countDown();
        try {
          finishUpload.await(20, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
          throw new IOException(e);
        }
      }
      files.put("f" + ids.incrementAndGet(), new Stored(folder, name, data, true));
    }

    @Override
    public List<File> listFiles(String folder) throws IOException {
      check();
      return files.entrySet().stream().filter(e -> e.getValue().folder().equals(folder)).map(e -> {
        try {
          File file = new File().setId(e.getKey()).setName(e.getValue().name()).setMd5Checksum(
              HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(e.getValue().data())));
          return e.getValue().printed() ? file.setAppProperties(Map.of("bskPrinted", "1")) : file;
        } catch (Exception x) {
          throw new IllegalStateException(x);
        }
      }).toList();
    }

    @Override
    public void deleteFile(String id) {
      throw new AssertionError("nothing may be deleted on Drive");
    }

    @Override
    public void moveToTrash(String id) throws IOException {
      check();
      assertTrue(files.remove(id).printed() || clearing, "only printed files may be replaced");
    }

    @Override
    public boolean folderExists(String id) throws IOException {
      check();
      return !trashed;
    }

    @Override
    public String createPatientFolder(String id, String name) throws IOException {
      check();
      return "P" + id + "-" + ids.incrementAndGet();
    }

    @Override
    public String createFolderUnderParent(String parent, String name) throws IOException {
      check();
      return parent + "/" + name + "-" + ids.incrementAndGet();
    }

    @Override
    public String getFolderSharingUrl(String id) {
      return "https://drive/" + id;
    }

    private void check() throws IOException {
      calls.incrementAndGet();
      if (offline) {
        throw new IOException("offline");
      }
    }
  }

  private MemoryDrive drive;

  @BeforeEach
  void connect() throws Exception {
    Field unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); // the constructor signs in to Google
    unsafe.setAccessible(true);
    drive = (MemoryDrive) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(MemoryDrive.class);
    drive.files = new ConcurrentHashMap<>();
    drive.ids = new AtomicInteger();
    drive.calls = new AtomicInteger();
    set(Server.class, "googleDriveEnabled", true);
    set(VisitShares.class, "firstPauseMillis", 20L);
    Server.googleDriveService = drive;
  }

  @AfterEach
  void disconnect() throws Exception {
    Server.googleDriveService = null;
    set(Server.class, "googleDriveEnabled", false);
  }

  private static void set(Class<?> type, String field, Object value) throws Exception {
    Field f = type.getDeclaredField(field);
    f.setAccessible(true);
    f.set(null, value);
  }

  private static int visit(String folder) {
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    if (folder != null) {
      TestServer.insert("UPDATE Checkup SET drive_folder_id=?, drive_url=? WHERE checkup_id=?", folder, "https://drive/" + folder, checkup);
    }
    return checkup;
  }

  private static String name(int checkup, int n) {
    return "IMG_" + checkup + "_20260101_080000_00" + n + ".jpg";
  }

  private static String upload(TestClient station, int checkup, int n) throws Exception {
    assertTrue(station.request(new UploadCheckupImageRequest("" + checkup, new byte[] {(byte) n}, name(checkup, n)),
        UploadCheckupImageResponse.class).isSuccess());
    return name(checkup, n);
  }

  private static void deleteImage(TestClient station, int checkup, String name) throws Exception {
    assertTrue(station.request(new DeleteCheckupImageRequest("" + checkup, name), DeleteCheckupImageResponse.class).isSuccess());
  }

  private static VisitShareRequest request(Action action, int checkup, String... names) {
    return new VisitShareRequest("station", SEQ.incrementAndGet(), "" + checkup, action, List.of(names), pdf("a"));
  }

  private static byte[] pdf(String text) {
    return ("%PDF-" + text).getBytes(java.nio.charset.StandardCharsets.UTF_8);
  }

  private static VisitShareResponse send(TestClient station, Action action, int checkup, String... names) throws Exception {
    var request = request(action, checkup, names);
    var answer = station.request(request, VisitShareResponse.class);
    assertEquals(request.getSeq(), answer.getSeq());
    assertEquals("station", answer.getStation());
    return answer;
  }

  @Test
  @DisplayName("taking images sends nothing; printing sends the result and the ticked images in place of the last print, and leaves everything else alone")
  void lastPrintReplaces() throws Exception {
    TestClient station = user();
    int checkup = visit("A");
    drive.put("A", "old.jpg", 9);
    String one = upload(station, checkup, 1);
    String two = upload(station, checkup, 2);
    String three = upload(station, checkup, 3);
    assertEquals("https://drive/A", send(station, Action.LINK, checkup).getUrl());
    assertEquals(Set.of("old.jpg"), drive.names("A"));

    assertTrue(send(station, Action.SHARE, checkup, one, two).isSuccess());
    assertEquals(Set.of("old.jpg", one, two, PDF), drive.names("A"), "on Drive as soon as the station is told so");
    int files = drive.ids.get();
    assertTrue(send(station, Action.SHARE, checkup, one, two).isSuccess());
    assertEquals(files, drive.ids.get(), "the same files are not sent again");
    assertTrue(send(station, Action.SHARE, checkup, two, three).isSuccess());
    assertEquals(Set.of("old.jpg", two, three, PDF), drive.names("A"));

    var changed = new VisitShareRequest("station", SEQ.incrementAndGet(), "" + checkup, Action.SHARE, List.of(), pdf("new"));
    assertTrue(station.request(changed, VisitShareResponse.class).isSuccess());
    assertEquals(Set.of("old.jpg", PDF), drive.names("A"), "printed without images");
    assertArrayEquals(pdf("new"), drive.files.values().stream().filter(f -> f.name().equals(PDF)).findFirst().orElseThrow().data());
    assertEquals(2, drive.files.size(), "one result, not two");
  }

  @Test
  @DisplayName("a marked video goes to Drive with the result, and never its image in place of it")
  void video() throws Exception {
    TestClient station = user();
    int checkup = visit("V");
    String image = upload(station, checkup, 1);
    String video = image.replace(".jpg", ".mp4");
    assertFalse(send(station, Action.SHARE, checkup, video).isSuccess(), "not on the server yet");
    assertFalse(drive.names("V").contains(image));
    assertTrue(station.request(new UploadCheckupImageRequest("" + checkup, new byte[] {7, 7}, video),
        UploadCheckupImageResponse.class).isSuccess());
    assertTrue(send(station, Action.SHARE, checkup, image, video).isSuccess());
    assertEquals(Set.of(image, video, PDF), drive.names("V"));
    assertTrue(send(station, Action.SHARE, checkup, image).isSuccess());
    assertEquals(Set.of(image, PDF), drive.names("V"), "printed again without the video");
  }

  @Test
  @DisplayName("deleting an image or a visit at the clinic does not touch Drive")
  void deletingLeavesDrive() throws Exception {
    TestClient admin = admin();
    int checkup = visit("B");
    String one = upload(admin, checkup, 1);
    assertTrue(send(admin, Action.SHARE, checkup, one).isSuccess());
    int calls = drive.calls.get();
    deleteImage(admin, checkup, one);
    assertFalse(Files.exists(Path.of("img_db", "" + checkup, one)));
    assertTrue(admin.request(new DeleteCheckupRequest(checkup, 0), DeleteCheckupResponse.class).isSuccess());
    assertEquals("0", TestServer.query("SELECT COUNT(*) FROM Checkup WHERE checkup_id=?", checkup));
    Thread.sleep(200);
    assertEquals(Set.of(one, PDF), drive.names("B"));
    assertEquals(calls, drive.calls.get());
  }

  @Test
  @DisplayName("a short failure is tried again; a lasting one is reported, and trying again later sends only what is missing")
  void failures() throws Exception {
    TestClient station = user();
    int checkup = visit("C");
    String one = upload(station, checkup, 1);
    String two = upload(station, checkup, 2);
    drive.failures = 3;
    assertTrue(send(station, Action.SHARE, checkup, one).isSuccess(), "works at the fourth attempt");
    assertEquals(Set.of(one, PDF), drive.names("C"));

    drive.offline = true;
    VisitShareResponse failed = send(station, Action.SHARE, checkup, two);
    assertFalse(failed.isSuccess());
    assertTrue(failed.getMessage().contains("internet"), failed.getMessage());
    drive.offline = false;
    int files = drive.ids.get();
    Thread.sleep(300);
    assertEquals(Set.of(one, PDF), drive.names("C"), "the last print stays, and nothing goes on in the background after the failure was reported");
    assertTrue(send(station, Action.SHARE, checkup, two).isSuccess());
    assertEquals(files + 1, drive.ids.get(), "only the new image");
    assertEquals(Set.of(two, PDF), drive.names("C"));

    drive.trashed = true;
    assertTrue(send(station, Action.SHARE, checkup, one).getMessage().contains("Thùng rác"));
    Server.googleDriveService = null;
    failed = send(station, Action.SHARE, checkup, one);
    assertFalse(failed.isSuccess());
    assertTrue(failed.getMessage().contains("chưa kết nối"), failed.getMessage());
  }

  @Test
  @DisplayName("an older print that is still being tried, or arrives late, does not replace a newer one")
  void olderPrint() throws Exception {
    List<TestClient> stations = users(2);
    int checkup = visit("F");
    String one = upload(stations.get(0), checkup, 1);
    String two = upload(stations.get(0), checkup, 2);
    var late = request(Action.SHARE, checkup, one);
    set(VisitShares.class, "firstPauseMillis", 400L);
    drive.offline = true;
    stations.get(0).send(request(Action.SHARE, checkup, one));
    Thread.sleep(150);
    drive.offline = false;
    assertTrue(send(stations.get(1), Action.SHARE, checkup, two).isSuccess());
    assertTrue(stations.get(0).require(VisitShareResponse.class).isSuccess());
    assertEquals(Set.of(two, PDF), drive.names("F"));
    stations.get(0).request(late, VisitShareResponse.class);
    assertEquals(Set.of(two, PDF), drive.names("F"));
  }

  @Test
  @DisplayName("clearing removes everything of this visit only, keeps the link and the clinic's images, and printing sends again")
  void clear() throws Exception {
    TestClient station = user();
    int checkup = visit("G");
    drive.clearing = true;
    drive.put("G", "old.jpg", 9);
    drive.put("H", "other.jpg", 9);
    String one = upload(station, checkup, 1);
    assertTrue(send(station, Action.SHARE, checkup, one).isSuccess());
    drive.offline = true;
    VisitShareResponse failed = send(station, Action.CLEAR, checkup);
    assertFalse(failed.isSuccess());
    assertTrue(failed.getMessage().contains("Không xóa được"), failed.getMessage());
    drive.offline = false;
    assertEquals(Set.of("old.jpg", one, PDF), drive.names("G"));

    VisitShareResponse cleared = send(station, Action.CLEAR, checkup);
    assertTrue(cleared.isSuccess());
    assertEquals("", cleared.getMessage());
    assertEquals(Set.of(), drive.names("G"));
    assertEquals(Set.of("other.jpg"), drive.names("H"));
    assertTrue(Files.exists(Path.of("img_db", "" + checkup, one)));
    assertEquals("https://drive/G", send(station, Action.LINK, checkup).getUrl());
    assertTrue(send(station, Action.CLEAR, checkup).getMessage().contains("không còn tệp nào"));
    assertTrue(send(station, Action.SHARE, checkup, one).isSuccess());
    assertEquals(Set.of(one, PDF), drive.names("G"));

    drive.trashed = true; // or the folder of another account: never reported as cleared
    assertFalse(send(station, Action.CLEAR, checkup).isSuccess());
    drive.trashed = false;
    int never = visit(null);
    assertTrue(send(station, Action.CLEAR, never).isSuccess());
    assertEquals("", TestServer.query("SELECT COALESCE(drive_folder_id, '') FROM Checkup WHERE checkup_id=?", never), "no folder is created");
    Server.googleDriveService = null;
    assertTrue(send(station, Action.CLEAR, checkup).getMessage().contains("chưa kết nối"));
  }

  @Test
  @DisplayName("a print that is uploading, still being tried, or late does not come back after clearing; clearing does not remove a newer print")
  void clearAndPrint() throws Exception {
    List<TestClient> stations = users(2);
    int checkup = visit("I");
    drive.clearing = true;
    String one = upload(stations.get(0), checkup, 1);
    var late = request(Action.SHARE, checkup, one);
    drive.finishUpload = new CountDownLatch(1);
    drive.uploadStarted = new CountDownLatch(1);
    stations.get(0).send(request(Action.SHARE, checkup, one));
    assertTrue(drive.uploadStarted.await(10, TimeUnit.SECONDS));
    stations.get(1).send(request(Action.CLEAR, checkup));
    Thread.sleep(150);
    drive.finishUpload.countDown();
    assertTrue(stations.get(1).require(VisitShareResponse.class).isSuccess());
    stations.get(0).require(VisitShareResponse.class);
    assertEquals(Set.of(), drive.names("I"));

    set(VisitShares.class, "firstPauseMillis", 400L);
    drive.offline = true;
    stations.get(0).send(request(Action.SHARE, checkup, one));
    Thread.sleep(150);
    drive.offline = false;
    assertTrue(send(stations.get(0), Action.CLEAR, checkup).isSuccess());
    stations.get(0).require(VisitShareResponse.class); // the older print has given up
    assertEquals(late.getSeq(), stations.get(0).request(late, VisitShareResponse.class).getSeq());
    assertEquals(Set.of(), drive.names("I"));

    drive.offline = true;
    stations.get(1).send(request(Action.CLEAR, checkup));
    Thread.sleep(150);
    drive.offline = false;
    assertTrue(send(stations.get(0), Action.SHARE, checkup, one).isSuccess());
    assertFalse(stations.get(1).require(VisitShareResponse.class).isSuccess());
    assertEquals(Set.of(one, PDF), drive.names("I"));
  }

  @Test
  @DisplayName("a request repeated during the upload is answered with the same result and uploads nothing twice; two prints at once neither")
  void repeatedRequests() throws Exception {
    List<TestClient> stations = users(2);
    int checkup = visit("D");
    String one = upload(stations.get(0), checkup, 1);
    drive.finishUpload = new CountDownLatch(1);
    drive.uploadStarted = new CountDownLatch(1);
    var share = request(Action.SHARE, checkup, one);
    var other = request(Action.SHARE, checkup, one);
    sendTogether(stations, i -> i == 0 ? share : other);
    assertTrue(drive.uploadStarted.await(10, TimeUnit.SECONDS));
    sendTogether(stations, i -> i == 0 ? share : other);
    drive.finishUpload.countDown();
    for (TestClient station : stations) {
      assertTrue(station.require(VisitShareResponse.class).isSuccess());
      assertTrue(station.require(VisitShareResponse.class).isSuccess());
    }
    assertEquals(2, drive.files.size(), "one image, one result");
  }

  @Test
  @DisplayName("an image still on its way to the server is waited for; one that never comes is reported; other visits' images are refused")
  void missingImages() throws Exception {
    TestClient station = user();
    TestClient second = users(1).get(0);
    int checkup = visit("E");
    set(VisitShares.class, "firstPauseMillis", 300L);
    second.send(request(Action.SHARE, checkup, name(checkup, 1)));
    Thread.sleep(100);
    String one = upload(station, checkup, 1);
    assertTrue(second.require(VisitShareResponse.class).isSuccess());
    assertEquals(Set.of(one, PDF), drive.names("E"));

    set(VisitShares.class, "firstPauseMillis", 20L);
    String two = upload(station, checkup, 2);
    VisitShareResponse failed = send(station, Action.SHARE, checkup, name(checkup, 7), two);
    assertFalse(failed.isSuccess());
    assertTrue(failed.getMessage().contains(name(checkup, 7)), failed.getMessage());
    assertEquals(Set.of(one, two, PDF), drive.names("E"), "the others are sent, and nothing is removed while one is missing");
    var noPdf = new VisitShareRequest("station", SEQ.incrementAndGet(), "" + checkup, Action.SHARE, List.of(), new byte[] {1, 2, 3, 4, 5});
    assertFalse(station.request(noPdf, VisitShareResponse.class).isSuccess());
    assertFalse(send(station, Action.SHARE, checkup, name(checkup + 1, 1)).isSuccess());
    assertFalse(send(station, Action.SHARE, checkup, "../" + checkup + "/x.jpg").isSuccess());
  }

  @Test
  @DisplayName("a visit without a folder gets one, only one, also if several stations ask; an existing one is not touched")
  void links() throws Exception {
    List<TestClient> stations = users(4);
    int checkup = visit(null);
    sendTogether(stations, i -> new VisitShareRequest("station" + i, 1, "" + checkup, Action.LINK, List.of(), null));
    String url = null;
    for (TestClient station : stations) {
      String answer = station.require(VisitShareResponse.class).getUrl();
      assertTrue(answer.contains("/Checkup_" + checkup + "_"), answer);
      assertTrue(url == null || url.equals(answer), "two folders for one visit");
      url = answer;
    }
    assertEquals(url, TestServer.query("SELECT drive_url FROM Checkup WHERE checkup_id=?", checkup));
    assertEquals(2, drive.ids.get(), "one folder for the patient, one for the visit");

    int calls = drive.calls.get();
    assertEquals("https://drive/G", send(stations.get(0), Action.LINK, visit("G")).getUrl());
    drive.offline = true;
    assertEquals(url, send(stations.get(0), Action.LINK, checkup).getUrl(), "known links work without Drive");
    assertEquals(calls, drive.calls.get());
    assertFalse(send(stations.get(0), Action.LINK, visit(null)).isSuccess());
    set(Server.class, "googleDriveEnabled", false);
    assertFalse(send(stations.get(0), Action.LINK, checkup).isSuccess(), "Drive is switched off");
  }

  @Test
  @DisplayName("looking for the folder of a visit creates nothing, asks Drive nothing and does not stop a print")
  void find() throws Exception {
    TestClient station = users(1).get(0);
    int without = visit(null);
    VisitShareResponse none = send(station, Action.FIND, without);
    assertTrue(none.isSuccess());
    assertEquals("", none.getUrl());
    assertFalse(none.getMessage().isEmpty(), "the doctor is told");
    assertEquals("", TestServer.query("SELECT drive_url FROM Checkup WHERE checkup_id=?", without), "nothing is saved");

    int with = visit("F");
    drive.offline = true;
    set(Server.class, "googleDriveEnabled", false);
    assertEquals("https://drive/F", send(station, Action.FIND, with).getUrl(), "known without Drive");
    assertEquals(0, drive.calls.get());
    assertEquals(0, drive.ids.get());

    drive.offline = false;
    set(Server.class, "googleDriveEnabled", true);
    drive.uploadStarted = new CountDownLatch(1);
    drive.finishUpload = new CountDownLatch(1);
    VisitShareRequest print = request(Action.SHARE, with);
    station.send(print);
    assertTrue(drive.uploadStarted.await(10, TimeUnit.SECONDS));
    assertEquals("https://drive/F", send(station, Action.FIND, with).getUrl(), "answered during the upload");
    drive.finishUpload.countDown();
    assertTrue(station.require(VisitShareResponse.class).isSuccess());
    assertEquals(Set.of(PDF), drive.names("F"));
  }
}
