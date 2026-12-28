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
  @DisplayName("an image the server no longer has leaves the visit but is not lost; videos are not touched")
  void deletedOnServer() throws IOException {
    file("a.jpg");
    file("b.jpg");
    file("VID_7_x.mp4");
    var result = VisitImages.compare(dir, removed, List.of("a.jpg", "c.jpg"));
    assertEquals(List.of("c.jpg"), result.toDownload());
    assertEquals(1, result.removed());
    assertEquals(Set.of("a.jpg", "VID_7_x.mp4"), names(dir));
    assertEquals(Set.of("b.jpg"), names(removed));
  }

  @Test
  @DisplayName("an image waiting for its upload is kept; once the server had it, a delete there counts")
  void waitingForUpload() throws IOException {
    VisitImages.markForUpload(dir.resolve("a.jpg"));
    Path image = file("a.jpg");
    var result = VisitImages.compare(dir, removed, List.of());
    assertEquals(List.of(image), result.toUpload());
    assertTrue(Files.exists(image));

    assertEquals(List.of(), VisitImages.compare(dir, removed, List.of("a.jpg")).toUpload());
    assertEquals(Set.of("a.jpg"), names(dir));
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
  void savesAsJpg() throws IOException {
    var png = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB), "png", png);
    VisitImages.save(dir, "a.png", png.toByteArray());
    assertThrows(IOException.class, () -> VisitImages.save(dir, "b.png", new byte[] {1, 2}));
    assertEquals(Set.of("a.jpg"), names(dir));
    assertEquals(4, ImageIO.read(dir.resolve("a.jpg").toFile()).getWidth());
  }
}
