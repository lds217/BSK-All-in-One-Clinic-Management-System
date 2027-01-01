package BsK.client.ui.component.CheckUpPage;

import BsK.client.LocalStorage;
import BsK.client.network.handler.ClientHandler;
import BsK.client.ui.component.common.Videos;
import BsK.common.packet.Packet;
import BsK.common.packet.req.DeleteCheckupImageRequest;
import BsK.common.packet.req.GetCheckupImageRequest;
import BsK.common.packet.req.SyncCheckupImagesRequest;
import BsK.common.packet.req.UploadCheckupImageRequest;
import BsK.common.packet.res.GetCheckupImageResponse;
import BsK.common.packet.res.SyncCheckupImagesResponse;
import BsK.common.packet.res.UploadCheckupImageResponse;
import BsK.common.util.MediaFiles;
import BsK.common.util.network.NetworkUtil;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import lombok.extern.slf4j.Slf4j;

/**
 * Keeps the images and videos on this station the same as on the server; "image" means both here. The server sends the
 * list of a visit when the visit is opened, and to every station when one of its images is added or deleted. Works for
 * the whole app, whichever screen is shown.
 */
@Slf4j
public final class VisitImageSync {

  /** Told when the images of a visit have changed on this station. */
  interface Listener {
    void imagesChanged(String checkupId, int downloading);
  }

  /** Does everything here one after another, so a delete is never overtaken by the upload of the same image. */
  private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
    Thread thread = new Thread(task, "visit-images");
    thread.setDaemon(true);
    return thread;
  });

  private static final Set<String> requested = new HashSet<>(); // of the open visit; used by the worker only
  /** Images this run of the app has sent, or will send itself because they are just being saved. */
  private static final Set<String> sent = ConcurrentHashMap.newKeySet();
  private static List<String> onServer; // of the open visit, null until it is known; used by the worker only
  private static volatile String openCheckupId;
  private static volatile Listener listener;

  private VisitImageSync() {}

  /** Images are only downloaded for the open visit. */
  static void open(String checkupId, Listener newListener) {
    openCheckupId = checkupId;
    listener = newListener;
    work(() -> {
      requested.clear();
      onServer = null;
    });
    refresh(checkupId);
  }

  static void close() {
    openCheckupId = null;
  }

  /** Asks for the current list of the visit. */
  static void refresh(String checkupId) {
    send(new SyncCheckupImagesRequest(checkupId));
  }

  /**
   * Call this before the image is written, and upload after it. A list that arrives in between must not start a
   * second upload: it could send a half-written file, and the server would keep both as different images.
   */
  static void prepareUpload(Path file) throws IOException {
    sent.add(uploadName(file));
    VisitImages.markForUpload(file);
  }

  /** Uploads an image that is marked for it. If image is null, it is read from the file. */
  static void upload(String checkupId, Path file, BufferedImage image) {
    work(() -> uploadNow(checkupId, file, image));
  }

  /** Uploads images that were copied by hand into the folder of the open visit. */
  static void uploadCopied(String checkupId) {
    work(() -> {
      if (onServer == null || !checkupId.equals(openCheckupId)) {
        return;
      }
      List<Path> copied = VisitImages.takeOverCopied(folder(checkupId), checkupId, onServer);
      for (Path file : copied) {
        uploadNow(checkupId, file, null);
      }
      if (!copied.isEmpty()) {
        changed(checkupId, 0);
      }
    });
  }

  /** Deletes the image of this visit, never one of the visit it may have been copied from. */
  static void delete(String checkupId, Path file) throws IOException {
    String name = file.getFileName().toString();
    try {
      VisitImages.unmark(file);
      Files.deleteIfExists(file); // an upload that has not started yet finds no file and is skipped
    } finally {
      work(() -> {
        if (onServer != null && !onServer.contains(name) && !VisitImages.isNamedAfter(checkupId, name)) {
          return; // copied by hand and not uploaded yet
        }
        send(new DeleteCheckupImageRequest(checkupId, name));
      });
    }
  }

  public static void onServerList(SyncCheckupImagesResponse response) {
    if (!response.isSuccess() || response.getImageNames() == null) {
      return;
    }
    String checkupId = response.getCheckupId();
    List<String> names = response.getImageNames();
    work(() -> {
      Path dir = folder(checkupId);
      boolean open = checkupId.equals(openCheckupId);
      if (!open && !Files.isDirectory(dir)) {
        return; // never opened on this station
      }
      if (open) {
        onServer = names;
      }
      VisitImages.takeOverCopied(dir, checkupId, names);
      var result = VisitImages.compare(dir, Path.of(LocalStorage.checkupMediaBaseDir, "da_xoa_tren_server", checkupId), names);
      int downloading = 0;
      if (open) {
        requested.retainAll(result.toDownload());
        for (String name : result.toDownload()) {
          if (requested.add(name)) {
            send(new GetCheckupImageRequest(checkupId, name));
            downloading++;
          }
        }
      }
      for (Path file : result.toUpload()) {
        if (!sent.contains(uploadName(file))) { // left over from an earlier run of the app
          uploadNow(checkupId, file, null);
        }
      }
      if (downloading > 0 || result.removed() > 0) {
        changed(checkupId, downloading);
      }
    });
  }

  public static void onImage(GetCheckupImageResponse response) {
    work(() -> {
      // Not requested any more if another visit was opened or the image was deleted meanwhile
      if (!response.getCheckupId().equals(openCheckupId) || !requested.remove(response.getImageName())) {
        return;
      }
      if (!response.isSuccess() || response.getImageData() == null) {
        log.warn("No image {} for checkup {}: {}", response.getImageName(), response.getCheckupId(), response.getMessage());
        return;
      }
      VisitImages.save(folder(response.getCheckupId()), response.getImageName(), response.getImageData());
      changed(response.getCheckupId(), 0);
    });
  }

  public static void onUploaded(UploadCheckupImageResponse response) {
    if (!response.isSuccess()) {
      work(() -> sent.remove(response.getFileName())); // tried again with the next list
    }
  }

  private static void uploadNow(String checkupId, Path file, BufferedImage image) throws IOException {
    String name = uploadName(file);
    sent.remove(name); // if this fails, it is tried again with the next list
    if (!Files.exists(file)) {
      log.info("Image {} was deleted before its upload", file);
      VisitImages.unmark(file);
      return;
    }
    byte[] data = MediaFiles.isVideo(name) ? readVideo(file) : readAsJpg(file, image);
    if (data == null) {
      return; // stays on this station and is never taken for one the server has deleted
    }
    send(new UploadCheckupImageRequest(checkupId, data, name));
    sent.add(name);
    log.info("Sent image {} for checkup {}", name, checkupId);
  }

  private static byte[] readVideo(Path file) throws IOException {
    if (Files.size(file) > MediaFiles.MAX_VIDEO_BYTES) {
      log.warn("Video {} is too large for the server: {} bytes", file, Files.size(file));
      return null;
    }
    if (Videos.preview(file.toFile()) == null) { // for example the app was closed while recording
      log.warn("Video {} cannot be played, not uploaded", file);
      return null;
    }
    return Files.readAllBytes(file);
  }

  private static byte[] readAsJpg(Path file, BufferedImage image) throws IOException {
    BufferedImage content = image != null ? image : ImageIO.read(file.toFile());
    if (content == null) {
      log.warn("Could not read image for upload: {}", file);
      return null;
    }
    ByteArrayOutputStream jpg = new ByteArrayOutputStream();
    if (!ImageIO.write(content, "jpg", jpg)) {
      log.warn("Could not convert image to JPG for upload: {}", file);
      return null;
    }
    return jpg.toByteArray();
  }

  private static String uploadName(Path file) {
    return VisitImages.sharedName(file.getFileName().toString());
  }

  private static Path folder(String checkupId) {
    return Path.of(LocalStorage.checkupMediaBaseDir, checkupId);
  }

  private static void changed(String checkupId, int downloading) {
    Listener current = listener;
    if (current != null) {
      current.imagesChanged(checkupId, downloading);
    }
  }

  private static void send(Packet packet) {
    NetworkUtil.sendPacket(ClientHandler.ctx.channel(), packet);
  }

  private interface Task {
    void run() throws Exception;
  }

  private static void work(Task task) {
    WORKER.execute(() -> {
      try {
        task.run();
      } catch (Exception e) {
        log.error("Image work failed", e);
      }
    });
  }
}
