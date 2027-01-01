package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.client.UltrasoundFolder;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UltrasoundFolderTest {
  private static final long NOW = System.currentTimeMillis();
  private static final long LIMIT = NOW - UltrasoundFolder.OLD_MILLIS;

  @TempDir Path root;
  private Path folder;
  private final List<String> recycled = new ArrayList<>();

  @BeforeEach
  void folder() throws IOException {
    folder = Files.createDirectories(root.resolve("ANH SIEU AM"));
  }

  private Path file(String name) throws IOException {
    Path file = folder.resolve(name);
    Files.createDirectories(file.getParent());
    return Files.write(file, new byte[] {1});
  }

  private static void age(Path path, long hours) throws IOException {
    FileTime time = FileTime.fromMillis(NOW - hours * 3_600_000);
    Files.getFileAttributeView(path, BasicFileAttributeView.class).setTimes(time, null, time);
  }

  private void ageAll(Path start, long hours) throws IOException {
    try (var files = Files.walk(start)) {
      for (Path path : files.sorted(java.util.Comparator.reverseOrder()).toList()) {
        age(path, hours);
      }
    }
  }

  private int clear(List<Path> keep) throws IOException {
    return UltrasoundFolder.clear(folder, keep, List.of(), LIMIT, this::recycle);
  }

  private boolean recycle(File file) {
    recycled.add(file.getName());
    return true;
  }

  private Set<String> left() throws IOException {
    try (var files = Files.walk(folder)) {
      return files.filter(path -> !path.equals(folder))
          .map(path -> folder.relativize(path).toString().replace('\\', '/')).collect(Collectors.toSet());
    }
  }

  @Test
  @DisplayName("old empty exam folders are deleted, what was never filed goes to the recycle bin")
  void clearsOld() throws IOException {
    Files.createDirectories(folder.resolve("exam1/images"));
    file("exam2/a.mp4");
    file("b.jpg");
    ageAll(folder, 20);
    assertEquals(3, clear(List.of()));
    assertEquals(Set.of("exam2", "b.jpg"), Set.copyOf(recycled));
    assertEquals(Set.of("exam2", "exam2/a.mp4", "b.jpg"), left(), "only the recycle bin takes files away");
    assertTrue(Files.isDirectory(folder));
  }

  @Test
  @DisplayName("a restart during the day keeps the folders and files in use, also inside an old folder")
  void keepsNew() throws IOException {
    Files.createDirectories(folder.resolve("2026/old"));
    Files.createDirectories(folder.resolve("2026/now"));
    Files.createDirectories(folder.resolve("empty now"));
    Path late = file("old exam/new.avi");
    file("copied.jpg");
    ageAll(folder, 20);
    for (String name : List.of("2026/now", "empty now")) {
      age(folder.resolve(name), 1);
    }
    age(late, 1);
    // Only its creation is new: a copied file keeps its old date
    Files.getFileAttributeView(folder.resolve("copied.jpg"), BasicFileAttributeView.class)
        .setTimes(null, null, FileTime.fromMillis(NOW));
    assertEquals(1, clear(List.of()));
    assertEquals(Set.of("2026", "2026/now", "empty now", "old exam", "old exam/new.avi", "copied.jpg"), left());
    assertEquals(List.of(), recycled);
  }

  @Test
  @DisplayName("a folder that holds the app, the saved images or personal files is never cleared")
  void wrongFolder() throws IOException {
    file("old/a.jpg");
    ageAll(folder, 20);
    assertEquals(0, clear(List.of(folder)));
    assertEquals(0, clear(List.of(folder.resolve("image/checkup_media"))));
    Path desktop = Files.createDirectories(root.resolve("Desktop"));
    age(Files.write(desktop.resolve("a.txt"), new byte[] {1}), 20);
    assertEquals(0, UltrasoundFolder.clear(desktop, List.of(), List.of(), LIMIT, this::recycle));
    assertEquals(0, UltrasoundFolder.clear(root.getRoot(), List.of(), List.of(), LIMIT, this::recycle));
    assertEquals(0, UltrasoundFolder.clear(root.resolve("missing"), List.of(), List.of(), LIMIT, this::recycle));
    assertEquals(List.of(), recycled);
    assertEquals(1, clear(List.of(root)), "beside them it is");
  }

  @Test
  @DisplayName("the database and the saved images are never cleared, whatever folder was chosen")
  void savedData() throws IOException {
    List<Path> data = List.of(root.resolve("database"), root.resolve("server images"), root.resolve("station images"));
    for (String name : List.of("database", "server images", "server images/12", "station images/12", "img_db",
        "IMG_DB/12", "image/checkup_media", "image/checkup_media/12")) {
      Path chosen = Files.createDirectories(root.resolve(name));
      Files.write(chosen.resolve("a.jpg"), new byte[] {1});
      ageAll(chosen, 20);
      assertEquals(0, UltrasoundFolder.clear(chosen, List.of(), data, LIMIT, this::recycle), name);
    }
    assertEquals(0, UltrasoundFolder.clear(root, List.of(), data, LIMIT, this::recycle), "the folder that holds them");
    assertEquals(List.of(), recycled);
    file("old.jpg");
    ageAll(folder, 20);
    // On other computers there is no folder of the server
    List<Path> missing = List.of(root.resolve("database"), root.resolve("not here"), root.resolve("station images"));
    assertEquals(1, UltrasoundFolder.clear(folder, List.of(root), missing, LIMIT, this::recycle), "beside them it is");
  }

  @Test
  @DisplayName("files the recycle bin does not take stay, and the rest is still cleared")
  void noRecycleBin() throws IOException {
    file("a/a.mp4");
    Files.createDirectories(folder.resolve("b"));
    ageAll(folder, 20);
    assertEquals(1, UltrasoundFolder.clear(folder, List.of(), List.of(), LIMIT, file -> false));
    assertEquals(Set.of("a", "a/a.mp4"), left());
  }
}
