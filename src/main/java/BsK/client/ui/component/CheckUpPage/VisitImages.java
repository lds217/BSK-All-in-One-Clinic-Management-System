package BsK.client.ui.component.CheckUpPage;

import BsK.common.util.MediaFiles;
import BsK.common.util.date.DateUtils;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.imageio.ImageIO;
import lombok.extern.slf4j.Slf4j;

/**
 * This station's copies of the images and videos of a visit; "image" means both here. The server decides which images exist; the only ones it may not
 * know are those still to be uploaded, which have an empty marker file next to them.
 */
@Slf4j
public final class VisitImages {

  private static final String MARKER = ".uploading";

  /** What is left to do after the folder was compared with the server's list. */
  public record Comparison(List<String> toDownload, List<Path> toUpload, int removed) {}

  private VisitImages() {}

  /** Call this before the image is written, so that it is never taken for one the server has deleted. */
  public static void markForUpload(Path image) throws IOException {
    Files.write(marker(image), new byte[0]);
  }

  public static void unmark(Path image) throws IOException {
    Files.deleteIfExists(marker(image));
  }

  /** The app puts the visit into every image name, as in IMG_123_20260101_080000_000.jpg. */
  public static boolean isNamedAfter(String checkupId, String name) {
    String[] parts = name.split("_");
    return parts.length > 2 && parts[1].equals(checkupId);
  }

  /**
   * Takes over images that somebody copied into the folder by hand, for example from another visit: they get a name of
   * this visit, because the server refuses others, and are marked for upload. Returns the new files.
   * Webcam videos of older versions were never sent to the server and count as copied, too.
   */
  public static List<Path> takeOverCopied(Path dir, String checkupId, Collection<String> onServer) throws IOException {
    Set<String> serverKeys = keys(onServer);
    List<Path> copied = new ArrayList<>(images(dir));
    copied.removeIf(file -> !isCopied(checkupId, file.getFileName().toString())
        || serverKeys.contains(key(file.getFileName().toString())));
    copied.sort(null);
    List<Path> result = new ArrayList<>();
    long time = System.currentTimeMillis();
    var format = DateUtils.createVietnamDateFormat("yyyyMMdd_HHmmss_SSS");
    for (Path file : copied) {
      String name = file.getFileName().toString();
      String prefix = name.startsWith("ultrasound_") ? "ultrasound_" : MediaFiles.isVideo(name) ? "VID_" : "IMG_";
      Path target;
      do {
        target = dir.resolve(prefix + checkupId + "_" + format.format(new Date(time++)) + name.substring(name.lastIndexOf('.')));
      } while (Files.exists(target));
      markForUpload(target);
      try {
        Files.move(file, target);
        unmark(file); // copied along with the image
        result.add(target);
        log.info("Image {} was copied into visit {}, now {}", name, checkupId, target.getFileName());
      } catch (IOException e) { // still being copied
        unmark(target);
        log.info("Image {} cannot be taken over yet: {}", file, e.toString());
      }
    }
    return result;
  }

  private static boolean isCopied(String checkupId, String name) {
    return !isNamedAfter(checkupId, name) || name.matches("VID_\\d+_\\d{8}_\\d{6}\\.mp4"); // new ones have milliseconds
  }

  /**
   * Compares the folder of a visit with the server's list. An image that is neither on the server nor waiting for its
   * upload was deleted there. It is moved to removedDir and not deleted: older versions did not mark their uploads,
   * so it could be the only copy.
   */
  public static Comparison compare(Path dir, Path removedDir, Collection<String> onServer) throws IOException {
    Set<String> serverKeys = keys(onServer);
    Set<String> shown = new HashSet<>();
    List<Path> toUpload = new ArrayList<>();
    int removed = 0;

    for (Path file : images(dir)) {
      String name = file.getFileName().toString();
      if (serverKeys.contains(key(name))) {
        unmark(file);
        if ((name.toLowerCase(Locale.ROOT).matches(".*\\.(jpe?g|png|gif)") || MediaFiles.isVideo(name)) && Files.size(file) > 0) {
          shown.add(key(name));
        }
      } else if (Files.exists(marker(file))) {
        toUpload.add(file);
      } else if (!isCopied(dir.getFileName().toString(), name)) { // else it was in use and is taken over later
        try {
          Files.createDirectories(removedDir);
          Files.move(file, removedDir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
          removed++;
          log.info("Image {} is not on the server any more, moved to {}", name, removedDir);
        } catch (IOException e) {
          log.warn("Could not move {} away, trying again with the next list", file, e);
        }
      }
    }
    List<String> toDownload = onServer.stream().filter(name -> !shown.contains(key(name))).toList();
    return new Comparison(toDownload, toUpload, removed);
  }

  /** Saves an image from the server as JPG, a video as it is. */
  public static void save(Path dir, String serverName, byte[] data) throws IOException {
    if (MediaFiles.isVideo(serverName)) {
      if (data.length == 0) {
        throw new IOException("Empty video: " + serverName);
      }
      Files.createDirectories(dir);
      Path unfinished = dir.resolve(Path.of(serverName).getFileName() + ".tmp");
      try {
        Files.write(unfinished, data);
        Files.move(unfinished, dir.resolve(Path.of(serverName).getFileName()), StandardCopyOption.REPLACE_EXISTING);
      } finally {
        Files.deleteIfExists(unfinished);
      }
      return;
    }
    BufferedImage image = ImageIO.read(new ByteArrayInputStream(data));
    if (image == null) {
      throw new IOException("Unknown image format: " + serverName);
    }
    Files.createDirectories(dir);
    String name = Path.of(sharedName(serverName)).getFileName().toString();
    Path unfinished = dir.resolve(name + ".tmp");
    try {
      if (!ImageIO.write(image, "JPG", unfinished.toFile())) {
        throw new IOException("Cannot be saved as JPG: " + serverName);
      }
      Files.move(unfinished, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(unfinished);
    }
  }

  /** The name a file has on all stations: an image is always sent and saved as JPG, a video stays what it is. */
  public static String sharedName(String name) {
    return MediaFiles.isVideo(name) ? name : withoutExtension(name) + ".jpg";
  }

  private static List<Path> images(Path dir) throws IOException {
    List<Path> images = new ArrayList<>();
    if (Files.isDirectory(dir)) {
      try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
        for (Path file : files) {
          if (file.toString().toLowerCase(Locale.ROOT).matches("(?s).*\\.(jpe?g|png|gif|bmp|tiff?)")
              || MediaFiles.isVideo(file.toString())) {
            images.add(file);
          }
        }
      }
    }
    return images;
  }

  private static Path marker(Path image) {
    return image.resolveSibling(image.getFileName() + MARKER);
  }

  private static String key(String name) {
    return MediaFiles.key(name);
  }

  private static Set<String> keys(Collection<String> names) {
    Set<String> keys = new HashSet<>();
    names.forEach(name -> keys.add(key(name)));
    return keys;
  }

  private static String withoutExtension(String name) {
    int dot = name.lastIndexOf('.');
    return dot > 0 ? name.substring(0, dot) : name;
  }
}
