package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.Packet;
import BsK.common.packet.PacketSerializer;
import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeleteAndImageTest extends ServerTestBase {

  @Test
  @DisplayName("deleting a visit removes its rows and images")
  void deleteRemovesEverything() throws Exception {
    TestClient admin = admin();
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    Path image = image(checkup);
    assertTrue(admin.request(new DeleteCheckupRequest(checkup, 0), DeleteCheckupResponse.class).isSuccess());
    assertFalse(Files.exists(image));
    assertEquals(0, TestServer.count("SELECT (SELECT COUNT(*) FROM Checkup)+(SELECT COUNT(*) FROM MedicineOrder)"));
  }

  @Test
  @DisplayName("if deleting a visit fails, its images must still be there")
  void failedDeleteKeepsImages() throws Exception {
    TestClient admin = admin();
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    Path image = image(checkup);
    deleteDuringOtherWrite(admin, checkup);
    boolean visitExists = TestServer.count("SELECT COUNT(*) FROM Checkup WHERE checkup_id=?", checkup) == 1;
    assertEquals(visitExists, Files.exists(image),
        "visit still in database: " + visitExists + ", images on disk: " + Files.exists(image));
  }

  @Test
  @DisplayName("deleting a visit must wait for another station's save, not fail")
  void deleteWaitsForOtherWriter() throws Exception {
    TestClient admin = admin();
    int patient = TestServer.addPatient("P", "0900000001");
    int checkup = TestServer.addCheckup(patient);
    Packet reply = deleteDuringOtherWrite(admin, checkup);
    assertInstanceOf(DeleteCheckupResponse.class, reply, "Delete refused: " + reply);
  }

  @Test
  @DisplayName("two different images with the same name must not silently replace each other")
  void sameImageNameTogether() throws Exception {
    // Names are IMG_<visit>_<yyyyMMdd_HHmmss>.jpg, with or without milliseconds.
    List<TestClient> stations = users(2);
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    String name = "IMG_" + checkup + "_20260101_080000.jpg";
    sendTogether(stations, i -> new UploadCheckupImageRequest("" + checkup, new byte[] {(byte) i, 1, 2}, name));
    int accepted = 0;
    for (TestClient s : stations) {
      accepted += s.require(UploadCheckupImageResponse.class).isSuccess() ? 1 : 0;
    }
    try (var files = Files.list(Path.of("img_db", "" + checkup))) {
      assertEquals(accepted, files.count(), "images on disk, after " + accepted + " uploads were confirmed");
    }
  }

  @Test
  @DisplayName("free name is kept, a repeated upload adds nothing, other content gets a suffix")
  void imageNameRules() throws Exception {
    TestClient station = user();
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    Path dir = Path.of("img_db", "" + checkup);
    String base = "IMG_" + checkup + "_20260101_080000";
    byte[][] uploads = {{1, 1}, {1, 1}, {2, 2}, {3, 3, 3}, {2, 2}};
    for (byte[] data : uploads) {
      UploadCheckupImageResponse reply = station.request(
          new UploadCheckupImageRequest("" + checkup, data, base + ".jpg"), UploadCheckupImageResponse.class);
      assertTrue(reply.isSuccess(), reply.getMessage());
      assertEquals(base + ".jpg", reply.getFileName(), "the reply must keep the client's name");
    }
    try (var files = Files.list(dir)) {
      assertEquals(List.of(base + ".jpg", base + "_2.jpg", base + "_3.jpg"),
          files.map(f -> f.getFileName().toString()).sorted().toList());
    }
    assertArrayEquals(uploads[0], Files.readAllBytes(dir.resolve(base + ".jpg")));
    assertArrayEquals(uploads[2], Files.readAllBytes(dir.resolve(base + "_2.jpg")));
    assertArrayEquals(uploads[3], Files.readAllBytes(dir.resolve(base + "_3.jpg")));
  }

  @Test
  @DisplayName("a 3 MB image arrives unchanged both ways and is sent as Base64, at most 1.4 times its size")
  void largeImage() throws Exception {
    TestClient station = user();
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    String name = "IMG_" + checkup + "_20260101_090000.jpg";
    byte[] data = new byte[3_000_001];
    new java.util.Random(1).nextBytes(data);
    Packet upload = new UploadCheckupImageRequest("" + checkup, data, name);
    assertTrue(PacketSerializer.GSON.toJson(upload).length() < data.length * 1.4);
    assertTrue(station.request(upload, UploadCheckupImageResponse.class).isSuccess());
    assertArrayEquals(data, Files.readAllBytes(Path.of("img_db", "" + checkup, name)));

    assertArrayEquals(data, station.request(
        new GetCheckupImageRequest("" + checkup, name), GetCheckupImageResponse.class).getImageData());
    List<byte[]> all = station.request(
        new GetImagesByCheckupIdReq("" + checkup), GetImagesByCheckupIdRes.class).getImageDatas();
    assertEquals(1, all.size());
    assertArrayEquals(data, all.get(0));
    assertNull(station.request(new GetCheckupImageRequest("" + checkup, "missing.jpg"),
        GetCheckupImageResponse.class).getImageData(), "no image stays null");
  }

  @Test
  @DisplayName("an SQL error in the last step of a delete leaves all rows and images")
  void sqlErrorKeepsRowsAndImages() throws Exception {
    TestClient admin = admin();
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    Path image = image(checkup);
    String rows = "SELECT (SELECT COUNT(*) FROM Checkup)+(SELECT COUNT(*) FROM MedicineOrder)"
        + "+(SELECT COUNT(*) FROM OrderItem)+(SELECT COUNT(*) FROM CheckupService)";
    int before = TestServer.count(rows);
    try (var c = TestServer.open(); var s = c.createStatement()) {
      s.execute("CREATE TRIGGER qa_no_delete BEFORE DELETE ON Checkup BEGIN SELECT RAISE(ABORT, 'qa'); END");
      try {
        admin.request(new DeleteCheckupRequest(checkup, 0), ErrorResponse.class);
      } finally {
        s.execute("DROP TRIGGER qa_no_delete");
      }
    }
    assertEquals(before, TestServer.count(rows));
    assertTrue(Files.exists(image));
  }

  @Test
  @DisplayName("every station gets the new image list after an upload, a delete and the delete of the visit")
  void imageChangesReachAllStations() throws Exception {
    TestClient admin = admin();
    TestClient other = user();
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    String name = "IMG_" + checkup + "_20260101_080000.jpg";

    admin.send(new UploadCheckupImageRequest("" + checkup, new byte[] {1}, name));
    assertEquals(List.of(name), imageList(other, checkup));
    other.send(new DeleteCheckupImageRequest("" + checkup, name));
    assertEquals(List.of(), imageList(other, checkup));
    assertEquals(List.of(name), imageList(admin, checkup));
    assertEquals(List.of(), imageList(admin, checkup));

    Path image = image(checkup);
    admin.send(new DeleteCheckupRequest(checkup, 0));
    assertEquals(List.of(), imageList(other, checkup));
    assertFalse(Files.exists(image));
  }

  @Test
  @DisplayName("stations keep images as JPG: deleting x.jpg deletes the stored x.png, but only if there is no x.jpg")
  void deleteFindsOtherExtension() throws Exception {
    TestClient station = user();
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    Path jpg = image(checkup);
    String base = jpg.getFileName().toString().replace(".jpg", "");
    Path png = Files.write(jpg.resolveSibling(base + ".png"), new byte[] {1});
    Path similar = Files.write(jpg.resolveSibling(base + "1.png"), new byte[] {1});
    var delete = new DeleteCheckupImageRequest("" + checkup, base + ".jpg");

    assertTrue(station.request(delete, DeleteCheckupImageResponse.class).isSuccess());
    assertFalse(Files.exists(jpg));
    assertTrue(Files.exists(png));
    assertTrue(station.request(delete, DeleteCheckupImageResponse.class).isSuccess());
    assertFalse(Files.exists(png));
    assertTrue(Files.exists(similar));
  }

  @Test
  @DisplayName("a video is stored, listed, sent and deleted like an image, and never confused with the image of its name")
  void videos() throws Exception {
    TestClient station = user();
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    Path jpg = image(checkup);
    String image = jpg.getFileName().toString();
    String video = image.replace(".jpg", ".mp4");
    byte[] data = new byte[1_000_003];
    new java.util.Random(2).nextBytes(data);
    assertTrue(station.request(new UploadCheckupImageRequest("" + checkup, data, video),
        UploadCheckupImageResponse.class).isSuccess());
    assertEquals(java.util.Set.of(image, video), java.util.Set.copyOf(imageList(station, checkup)));
    assertArrayEquals(data, station.request(new GetCheckupImageRequest("" + checkup, video),
        GetCheckupImageResponse.class).getImageData());

    var all = station.request(new GetImagesByCheckupIdReq("" + checkup), GetImagesByCheckupIdRes.class);
    assertEquals(List.of(image), all.getImageNames());
    assertEquals(1, all.getImageDatas().size(), "videos are not sent with all images");
    assertEquals(List.of(video), all.getVideoNames());

    var delete = new DeleteCheckupImageRequest("" + checkup, video);
    assertTrue(station.request(delete, DeleteCheckupImageResponse.class).isSuccess());
    assertFalse(Files.exists(jpg.resolveSibling(video)));
    assertTrue(station.request(delete, DeleteCheckupImageResponse.class).isSuccess());
    assertTrue(Files.exists(jpg), "deleting the video again must not delete the image");
    Files.write(jpg.resolveSibling(video), data);
    for (int i = 0; i < 2; i++) {
      station.request(new DeleteCheckupImageRequest("" + checkup, image), DeleteCheckupImageResponse.class);
    }
    assertTrue(Files.exists(jpg.resolveSibling(video)), "nor the other way round");
  }

  @Test
  @DisplayName("the largest video a station may send arrives unchanged both ways and the connection stays open")
  void largestVideo() throws Exception {
    TestClient station = user();
    int checkup = TestServer.addCheckup(TestServer.addPatient("P", "0900000001"));
    String name = "ultrasound_" + checkup + "_20260101_080000_000.mp4";
    byte[] data = new byte[(int) BsK.common.util.MediaFiles.MAX_VIDEO_BYTES];
    new java.util.Random(3).nextBytes(data);
    assertTrue(station.request(new UploadCheckupImageRequest("" + checkup, data, name),
        UploadCheckupImageResponse.class).isSuccess());
    assertArrayEquals(data, station.request(new GetCheckupImageRequest("" + checkup, name),
        GetCheckupImageResponse.class).getImageData());
  }

  @Test
  @DisplayName("a missing image disk is an error, not a visit without images")
  void missingImageDisk() throws Exception {
    TestClient station = user();
    assertFalse(station.request(new SyncCheckupImagesRequest("1"), SyncCheckupImagesResponse.class).isSuccess());
    Files.createDirectories(Path.of("img_db"));
    var reply = station.request(new SyncCheckupImagesRequest("1"), SyncCheckupImagesResponse.class);
    assertTrue(reply.isSuccess());
    assertEquals(List.of(), reply.getImageNames());
  }

  private static List<String> imageList(TestClient station, int checkup) {
    var list = station.require(SyncCheckupImagesResponse.class);
    assertTrue(list.isSuccess(), list.getMessage());
    assertEquals("" + checkup, list.getCheckupId());
    return list.getImageNames();
  }

  private static Path image(int checkup) throws Exception {
    Path image = Path.of("img_db", "" + checkup, "IMG_" + checkup + "_20260101_070000.jpg");
    Files.createDirectories(image.getParent());
    return Files.write(image, new byte[] {1, 2, 3});
  }

  /** Returns DeleteCheckupResponse on success, ErrorResponse on failure. */
  private static Packet deleteDuringOtherWrite(TestClient admin, int checkup) throws Exception {
    try (var other = new TestServer.OtherWriter()) {
      admin.send(new DeleteCheckupRequest(checkup, 0));
      Thread.sleep(OTHER_WRITE_MS);
    }
    TestServer.awaitIdle();
    DeleteCheckupResponse ok = admin.await(DeleteCheckupResponse.class, java.time.Duration.ofSeconds(1));
    return ok != null ? ok : admin.require(ErrorResponse.class);
  }

  @org.junit.jupiter.api.BeforeEach
  void removeImages() throws Exception {
    Path root = Path.of("img_db");
    if (Files.exists(root)) {
      try (var walk = Files.walk(root)) {
        for (Path p : walk.sorted(java.util.Comparator.reverseOrder()).toList()) {
          Files.delete(p);
        }
      }
    }
  }
}
