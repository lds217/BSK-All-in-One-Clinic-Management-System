package BsK.client;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;

/**
 * Empties the folder of the ultrasound machine when the app starts. The machine makes a folder for every exam, and
 * with thousands of them finding new images gets slow. Images and videos of a visit were moved out of it before.
 */
@Slf4j
public final class UltrasoundFolder {

  /** Newer ones stay: the app may be restarted while the machine still uses the folder of a patient. */
  public static final long OLD_MILLIS = TimeUnit.HOURS.toMillis(8);

  /** Nobody wants these emptied, whatever was chosen in the settings. */
  private static final Set<String> PERSONAL =
      Set.of("desktop", "documents", "downloads", "pictures", "videos", "music", "onedrive");

  /** The saved images of BSK, also those of another computer. */
  private static final Set<String> SAVED_IMAGES = Set.of("img_db", "checkup_media");

  private static volatile boolean clearing;

  private UltrasoundFolder() {}

  /** Until this ends, old files in the folder are about to be removed. */
  public static boolean isClearing() {
    return clearing;
  }

  /**
   * In the background, as the first time there can be very many folders.
   *
   * @param serverImages the image folder of the server, if it runs on this computer
   */
  static void clearLater(String serverImages) {
    clearing = true; // before the exam page can look into the folder
    Thread thread = new Thread(() -> {
      try { // a setting that is not a valid path must not keep the app from starting
        Path folder = Path.of(LocalStorage.ULTRASOUND_FOLDER_PATH);
        List<Path> keep = List.of(Path.of(""), Path.of(System.getProperty("user.home")));
        List<Path> data = List.of(Path.of("database"), Path.of(serverImages), Path.of(LocalStorage.checkupMediaBaseDir));
        clear(folder, keep, data, System.currentTimeMillis() - OLD_MILLIS, UltrasoundFolder::toRecycleBin);
      } catch (Exception e) {
        log.error("Could not clear the ultrasound folder {}", LocalStorage.ULTRASOUND_FOLDER_PATH, e);
      } finally {
        clearing = false;
      }
    }, "clear-ultrasound-folder");
    thread.setDaemon(true);
    thread.start();
  }

  /**
   * Removes what has not changed since the given time. Empty folders are deleted; whatever holds a file was never
   * filed under a patient, so it goes to the recycle bin, and stays if that is not possible.
   *
   * @param keep folders that must not be inside the cleared one
   * @param data folders that must not be inside the cleared one, nor hold it
   * @return how many files and folders were removed
   */
  public static int clear(Path folder, List<Path> keep, List<Path> data, long before, Predicate<File> recycle)
      throws IOException {
    if (!Files.isDirectory(folder)) {
      return 0;
    }
    Path real = folder.toRealPath();
    if (!isSafe(real, keep) || !isSafe(real, data) || isInside(real, data)) {
      log.warn("{} is not only for ultrasound images and is not cleared", real);
      return 0;
    }
    int removed = clearOld(real, before, recycle);
    log.info("Removed {} old files and folders from {}", removed, real);
    return removed;
  }

  private static boolean isSafe(Path folder, List<Path> keep) throws IOException {
    if (folder.getFileName() == null || PERSONAL.contains(folder.getFileName().toString().toLowerCase(Locale.ROOT))) {
      return false; // a whole drive has no name
    }
    for (Path path : keep) {
      Path existing = path.toAbsolutePath().normalize();
      while (!Files.exists(existing) && existing.getParent() != null) { // one that is still to be made
        existing = existing.getParent();
      }
      if (Files.exists(existing) && existing.toRealPath().startsWith(folder)) {
        return false;
      }
    }
    return true;
  }

  private static boolean isInside(Path folder, List<Path> data) throws IOException {
    for (Path name : folder) {
      if (SAVED_IMAGES.contains(name.toString().toLowerCase(Locale.ROOT))) {
        return true;
      }
    }
    for (Path path : data) {
      if (Files.exists(path) && folder.startsWith(path.toRealPath())) {
        return true;
      }
    }
    return false;
  }

  private static int clearOld(Path folder, long before, Predicate<File> recycle) throws IOException {
    List<Path> entries = new ArrayList<>();
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
      stream.forEach(entries::add);
    }
    int removed = 0;
    for (Path entry : entries) {
      try {
        List<Path> all;
        try (Stream<Path> files = Files.walk(entry)) {
          all = files.sorted(Comparator.reverseOrder()).toList(); // what is inside a folder comes before it
        }
        boolean isOld = true;
        boolean isEmpty = true;
        boolean isLink = false;
        for (Path path : all) {
          var attributes = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
          isOld &= Math.max(attributes.creationTime().toMillis(), attributes.lastModifiedTime().toMillis()) < before;
          isEmpty &= attributes.isDirectory();
          isLink |= attributes.isSymbolicLink() || attributes.isOther(); // leads to files somewhere else
        }
        if (isLink) {
          continue;
        }
        if (!isOld) {
          if (Files.isDirectory(entry)) { // for example a folder per year
            removed += clearOld(entry, before, recycle);
          }
        } else if (isEmpty) {
          for (Path path : all) {
            Files.delete(path); // fails if an image has just arrived in it
          }
          removed++;
        } else if (recycle.test(entry.toFile())) {
          removed++;
        } else {
          log.warn("{} could not be moved to the recycle bin and stays", entry);
        }
      } catch (Exception e) { // in use, for example; tried again at the next start
        log.warn("{} stays in the ultrasound folder: {}", entry, e.toString());
      }
    }
    return removed;
  }

  private static boolean toRecycleBin(File file) {
    return Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MOVE_TO_TRASH)
        && Desktop.getDesktop().moveToTrash(file);
  }
}
