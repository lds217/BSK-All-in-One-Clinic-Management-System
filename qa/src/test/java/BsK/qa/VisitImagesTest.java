package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.client.ui.component.CheckUpPage.VisitImages;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VisitImagesTest {
  @TempDir Path root;
  private Path dir;
  private Path removed;

  @BeforeEach
  void folders() throws IOException {
    dir = Files.createDirectories(root.resolve("7"));
    removed = root.resolve("removed").resolve("7");
  }

  private Path file(String name) throws IOException {
    return Files.write(dir.resolve(name), new byte[] {1});
  }

  private static Set<String> names(Path dir) throws IOException {
    try (var files = Files.list(dir)) {
      return files.map(f -> f.getFileName().toString()).collect(Collectors.toSet());
    }
  }

  @Test
  @DisplayName("an image or video the server no longer has leaves the visit but is not lost")
  void deletedOnServer() throws IOException {
    file("a.jpg");
    file("IMG_7_b.jpg");
    file("a.mp4");
    file("ultrasound_7_b.avi");
    var result = VisitImages.compare(dir, removed, List.of("a.jpg", "c.jpg", "a.mp4", "c.mp4"));
    assertEquals(List.of("c.jpg", "c.mp4"), result.toDownload());
    assertEquals(2, result.removed());
    assertEquals(Set.of("a.jpg", "a.mp4"), names(dir));
    assertEquals(Set.of("IMG_7_b.jpg", "ultrasound_7_b.avi"), names(removed));
  }

  @Test
  @DisplayName("a video and an image of one name are two files, and a video keeps its format and content")
  void videoIsNotItsImage() throws IOException {
    file("a.jpg");
    assertEquals(List.of("a.mp4"), VisitImages.compare(dir, removed, List.of("a.jpg", "a.mp4")).toDownload());
    VisitImages.save(dir, "a.mp4", new byte[] {1, 2, 3});
    assertArrayEquals(new byte[] {1, 2, 3}, Files.readAllBytes(dir.resolve("a.mp4")));
    assertThrows(IOException.class, () -> VisitImages.save(dir, "b.mp4", new byte[0]));
    assertEquals(Set.of("a.jpg", "a.mp4"), names(dir));
    assertEquals("x.AVI", VisitImages.sharedName("x.AVI"));
    assertEquals("x.jpg", VisitImages.sharedName("x.png"));
  }

  @Test
  @DisplayName("webcam videos of older versions are uploaded, not taken for deleted; a deleted one does not come back")
  void oldWebcamVideo() throws IOException {
    file("VID_7_20260101_080000.mp4");
    file("VID_7_20260101_080000_123.mp4"); // of this version, and deleted on the server
    List<Path> taken = VisitImages.takeOverCopied(dir, "7", List.of());
    assertEquals(1, taken.size());
    String name = taken.get(0).getFileName().toString();
    assertTrue(name.matches("VID_7_\\d{8}_\\d{6}_\\d{3}\\.mp4"), name);
    var result = VisitImages.compare(dir, removed, List.of());
    assertEquals(taken, result.toUpload());
    assertEquals(Set.of("VID_7_20260101_080000_123.mp4"), names(removed));

    VisitImages.compare(dir, removed, List.of(name)); // the server has it now
    assertEquals(List.of(), VisitImages.takeOverCopied(dir, "7", List.of()));
    assertEquals(1, VisitImages.compare(dir, removed, List.of()).removed(), "deleted on another station");
  }

  @Test
  @DisplayName("an image waiting for its upload is kept; once the server had it, a delete there counts")
  void waitingForUpload() throws IOException {
    VisitImages.markForUpload(dir.resolve("IMG_7_a.jpg"));
    Path image = file("IMG_7_a.jpg");
    var result = VisitImages.compare(dir, removed, List.of());
    assertEquals(List.of(image), result.toUpload());
    assertTrue(Files.exists(image));

    assertEquals(List.of(), VisitImages.compare(dir, removed, List.of("IMG_7_a.jpg")).toUpload());
    assertEquals(Set.of("IMG_7_a.jpg"), names(dir));
    assertEquals(1, VisitImages.compare(dir, removed, List.of()).removed());
    assertEquals(Set.of(), names(dir));
  }

  @Test
  @DisplayName("PNG and JPG of one name are the same image; formats the gallery cannot show are downloaded as JPG")
  void otherExtension() throws IOException {
    file("a.jpg");
    file("b.bmp");
    Files.createFile(dir.resolve("c.jpg")); // broken copy
    var result = VisitImages.compare(dir, removed, List.of("a.png", "b.jpg", "c.jpg"));
    assertEquals(List.of("b.jpg", "c.jpg"), result.toDownload());
    assertEquals(0, result.removed());
  }

  @Test
  @DisplayName("images copied in by hand get a name of this visit and are uploaded, never moved away")
  void copiedByHand() throws IOException {
    file("IMG_7_1.jpg");
    file("ultrasound_70_1.jpg");
    file("ultrasound_70_1.jpg.uploading"); // copied along
    file("IMG_70_2.jpg");
    file("my photo.PNG");
    file("scan.jpg");
    var onServer = List.of("IMG_7_1.jpg", "scan.jpg");

    assertEquals(3, VisitImages.takeOverCopied(dir, "7", onServer).size());
    assertEquals(List.of(), VisitImages.takeOverCopied(dir, "7", onServer));
    var result = VisitImages.compare(dir, removed, onServer);
    assertEquals(3, result.toUpload().size());
    assertEquals(0, result.removed());
    assertTrue(result.toUpload().stream().allMatch(f -> VisitImages.isNamedAfter("7", f.getFileName().toString())));
    assertEquals(1, result.toUpload().stream().filter(f -> f.getFileName().toString().startsWith("ultrasound_7_")).count());
    assertEquals(8, names(dir).size(), "5 images and 3 markers");
  }

  @Test
  @DisplayName("a copied file that could not be renamed yet, because it is in use, is not taken for deleted")
  void copiedButInUse() throws IOException {
    file("scan.jpg");
    file("IMG_70_2.jpg");
    file("VID_7_20260101_080000.mp4");
    var result = VisitImages.compare(dir, removed, List.of());
    assertEquals(0, result.removed());
    assertEquals(List.of(), result.toUpload());
    assertEquals(3, names(dir).size());
  }

  @Test
  void savesAsJpg() throws IOException {
    var png = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB), "png", png);
    VisitImages.save(dir, "a.png", png.toByteArray());
    assertThrows(IOException.class, () -> VisitImages.save(dir, "b.png", new byte[] {1, 2}));
    assertEquals(Set.of("a.jpg"), names(dir));
    assertEquals(4, ImageIO.read(dir.resolve("a.jpg").toFile()).getWidth());
  }
}
