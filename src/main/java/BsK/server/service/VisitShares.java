package BsK.server.service;

import BsK.common.packet.req.VisitShareRequest;
import BsK.common.packet.req.VisitShareRequest.Action;
import BsK.common.packet.res.VisitShareResponse;
import BsK.common.util.MediaFiles;
import BsK.server.Server;
import com.google.api.client.googleapis.json.GoogleJsonResponseException;
import com.google.api.services.drive.model.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;

/**
 * Sends the printed result of a visit and its images to Google Drive and tells the station whether it worked. They
 * replace what the last print sent, but only once all of them have arrived. Everything else on Drive is left alone
 * until the doctor clears the visit. A repeated request gets the first answer and does nothing twice.
 */
@Slf4j
public final class VisitShares {

  private static final String NOT_CONNECTED = "Google Drive chưa kết nối trên máy chủ.";
  private static final String NOTHING_THERE = "Lượt khám này không còn tệp nào do phần mềm gửi trên Google Drive.";
  private static final String REPORT_NAME = "report.pdf";
  private static final int ATTEMPTS = 4;
  private static long firstPauseMillis = 2_000; // doubles after every attempt; tests shorten it

  private static final Map<String, CompletableFuture<VisitShareResponse>> answers = newest(1000);
  /** Checkup ID -> its last print or clearing. An older one that is still being tried must not undo it. */
  private static final Map<String, Print> lastPrints = newest(5000);
  private static final ExecutorService LINKS = threads("drive-links");
  private static final ExecutorService UPLOADS = threads("drive-uploads");
  /** One visit always has the same lock, so two prints at once cannot send an image twice. */
  private static final Object[] LOCKS = IntStream.range(0, 64).mapToObj(i -> new Object()).toArray();

  private record Print(String station, long seq) {}

  /** A reason the doctor can read, which trying again would not change. */
  private static final class NotPossible extends Exception {
    NotPossible(String message) {
      super(message);
    }
  }

  private VisitShares() {}

  public static synchronized CompletableFuture<VisitShareResponse> answer(VisitShareRequest request) {
    if (request.getStation() == null || request.getAction() == null || request.getCheckupId() == null
        || !request.getCheckupId().matches("\\d{1,9}") || !areNamesOf(request.getCheckupId(), request.getImageNames())
        || request.getAction() == Action.SHARE && !isPdf(request.getReport())) {
      log.warn("Refused share request {}", request);
      return CompletableFuture.completedFuture(answer(request, false, "", "Yêu cầu không hợp lệ."));
    }
    String key = request.getStation() + " " + request.getSeq();
    CompletableFuture<VisitShareResponse> known = answers.get(key);
    if (known != null) {
      return known;
    }
    boolean isQuestion = request.getAction() == Action.LINK || request.getAction() == Action.FIND;
    if (!isQuestion) {
      lastPrints.merge(request.getCheckupId(), new Print(request.getStation(), request.getSeq()), (last, print) ->
          last.station().equals(print.station()) && last.seq() > print.seq() ? last : print);
    }
    CompletableFuture<VisitShareResponse> result = isQuestion
        ? CompletableFuture.supplyAsync(() -> link(request), LINKS)
        : CompletableFuture.supplyAsync(() -> share(request), UPLOADS);
    answers.put(key, result);
    return result;
  }

  private static synchronized boolean isLastPrint(VisitShareRequest request) {
    Print last = lastPrints.get(request.getCheckupId());
    return last == null || last.equals(new Print(request.getStation(), request.getSeq()));
  }

  private static VisitShareResponse link(VisitShareRequest request) {
    if (request.getAction() == Action.FIND) {
      return find(request);
    }
    if (!Server.isGoogleDriveEnabled()) {
      return answer(request, false, "", "Google Drive đang tắt trên máy chủ.");
    }
    try {
      int checkupId = Integer.parseInt(request.getCheckupId());
      DriveFolders.Folder folder = DriveFolders.findVisit(checkupId);
      if (folder == null) {
        if (!Server.isGoogleDriveConnected()) {
          return answer(request, false, "", NOT_CONNECTED);
        }
        folder = DriveFolders.visit(checkupId);
      }
      return answer(request, true, folder.url(), "");
    } catch (Exception e) {
      log.error("No Google Drive link for checkup {}", request.getCheckupId(), e);
      return answer(request, false, "", "Không tạo được thư mục trên Google Drive.");
    }
  }

  private static VisitShareResponse find(VisitShareRequest request) {
    try {
      DriveFolders.Folder folder = DriveFolders.findVisit(Integer.parseInt(request.getCheckupId()));
      return folder == null ? answer(request, true, "", "Lượt khám này chưa có thư mục trên Google Drive.")
          : answer(request, true, folder.url(), "");
    } catch (SQLException e) {
      log.error("Could not look up the Google Drive folder of checkup {}", request.getCheckupId(), e);
      return answer(request, false, "", "Máy chủ không đọc được dữ liệu.");
    }
  }

  /** Answers when everything is on Drive, or cleared there, or when it did not work after several attempts. */
  private static VisitShareResponse share(VisitShareRequest request) {
    boolean clear = request.getAction() == Action.CLEAR;
    String reason = "";
    long pause = firstPauseMillis;
    for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
      try {
        String missing;
        synchronized (LOCKS[Math.floorMod(request.getCheckupId().hashCode(), LOCKS.length)]) {
          if (!isLastPrint(request)) {
            if (clear) {
              return answer(request, false, "", "Phiếu vừa được in lại nên không xóa.");
            }
            log.info("Checkup {} was printed again, the older print is not sent", request.getCheckupId());
            return answer(request, true, "", "");
          }
          if (clear) {
            return answer(request, true, "", clear(Integer.parseInt(request.getCheckupId())));
          }
          missing = replace(request.getCheckupId(), request.getImageNames(), request.getReport());
        }
        if (missing == null) {
          return answer(request, true, "", "");
        }
        reason = (MediaFiles.isVideo(missing) ? "Video " : "Ảnh ") + missing + " chưa có trên máy chủ.";
        log.warn("Checkup {}, attempt {}: {} is not on the server", request.getCheckupId(), attempt, missing);
      } catch (NotPossible e) {
        reason = e.getMessage();
        break;
      } catch (IOException | SQLException | RuntimeException e) {
        reason = (clear ? "Không xóa được trên" : "Không gửi được lên") + " Google Drive. Kiểm tra internet của máy chủ.";
        log.warn("Checkup {}, attempt {}: {} on Google Drive failed", request.getCheckupId(), attempt, request.getAction(), e);
      }
      if (attempt < ATTEMPTS) {
        try {
          Thread.sleep(pause);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          break;
        }
        pause *= 2;
      }
    }
    log.error("Checkup {}, {} failed: {}", request.getCheckupId(), request.getAction(), reason);
    return answer(request, false, "", reason);
  }

  /**
   * Sends what is not on Drive yet, then removes what the last print sent and this one does not have. If an image is
   * not on the server, its name is returned and nothing is removed; else null.
   */
  private static String replace(String checkupId, List<String> names, byte[] report)
      throws IOException, SQLException, NotPossible {
    GoogleDriveServiceOAuth drive = Server.getGoogleDriveService();
    if (!Server.isGoogleDriveEnabled() || drive == null) {
      throw new NotPossible(NOT_CONNECTED);
    }
    DriveFolders.Folder folder = DriveFolders.visit(Integer.parseInt(checkupId));
    if (!drive.folderExists(folder.id())) {
      throw new NotPossible("Thư mục của lượt khám đã bị xóa trên Google Drive. Hãy khôi phục từ Thùng rác của Drive.");
    }
    List<File> onDrive = drive.listFiles(folder.id());
    Set<String> wanted = new HashSet<>(); // file IDs
    String missing = null;
    for (String name : names) {
      Path image = stored(checkupId, name);
      if (image == null) {
        missing = name;
        continue;
      }
      send(drive, folder.id(), onDrive, image.getFileName().toString(), Files.readAllBytes(image), wanted);
    }
    send(drive, folder.id(), onDrive, REPORT_NAME, report, wanted);
    if (missing != null) {
      return missing;
    }
    for (File file : onDrive) {
      if (GoogleDriveServiceOAuth.isPrinted(file) && !wanted.contains(file.getId())) {
        trash(drive, file);
      }
    }
    return null;
  }

  /** Empties the folder of the visit, also of what older versions sent. Returns what the doctor should know, or "". */
  private static String clear(int checkupId) throws IOException, SQLException, NotPossible {
    GoogleDriveServiceOAuth drive = Server.getGoogleDriveService();
    if (!Server.isGoogleDriveEnabled() || drive == null) {
      throw new NotPossible(NOT_CONNECTED);
    }
    DriveFolders.Folder folder = DriveFolders.findVisit(checkupId);
    if (folder == null) {
      return NOTHING_THERE;
    }
    if (!drive.folderExists(folder.id())) { // or it belongs to another account, so do not claim that it is empty
      throw new NotPossible("Không tìm thấy thư mục của lượt khám bằng tài khoản Google Drive này. Hãy kiểm tra trực tiếp trên Drive.");
    }
    List<File> files = drive.listFiles(folder.id());
    for (File file : files) {
      trash(drive, file);
    }
    log.info("Cleared {} files of checkup {} on Google Drive", files.size(), checkupId);
    return files.isEmpty() ? NOTHING_THERE : "";
  }

  private static void trash(GoogleDriveServiceOAuth drive, File file) throws IOException {
    try {
      drive.moveToTrash(file.getId());
    } catch (GoogleJsonResponseException e) {
      if (e.getStatusCode() != 404) { // else somebody has just deleted it by hand
        throw e;
      }
    }
  }

  private static void send(GoogleDriveServiceOAuth drive, String folderId, List<File> onDrive, String name, byte[] data,
      Set<String> wanted) throws IOException {
    String md5 = md5(data);
    List<File> same = onDrive.stream()
        .filter(file -> name.equals(file.getName()) && md5.equals(file.getMd5Checksum())).toList();
    if (same.isEmpty()) {
      drive.uploadPrinted(folderId, name, data);
    } else {
      wanted.add(same.get(0).getId());
    }
  }

  private static boolean isPdf(byte[] data) {
    return data != null && data.length > 4 && new String(data, 0, 4, StandardCharsets.US_ASCII).equals("%PDF");
  }

  /** The image or video on the server; stations know every image as JPG, whatever it is stored as. */
  private static Path stored(String checkupId, String name) throws IOException {
    Path dir = Path.of(Server.imageDbPath, checkupId);
    if (!Files.isDirectory(dir)) {
      return null;
    }
    try (Stream<Path> files = Files.list(dir)) {
      List<Path> same = files.filter(file -> MediaFiles.key(file.getFileName().toString()).equals(MediaFiles.key(name))
          && (MediaFiles.isVideo(name)
              || file.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(jpg|jpeg|png|gif|bmp)"))).toList();
      return same.stream().filter(file -> file.getFileName().toString().equals(name)).findFirst()
          .orElse(same.isEmpty() ? null : same.get(0));
    }
  }

  private static String md5(byte[] data) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(data));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Plain file names of this visit only, so no other file or patient can be shared. */
  private static boolean areNamesOf(String checkupId, List<String> names) {
    return names != null && names.stream().allMatch(name -> name != null && !name.isBlank()
        && name.chars().noneMatch(c -> c < ' ' || "/\\:".indexOf(c) >= 0)
        && (!name.matches("[^_]*_\\d+(_.*)?") || name.split("_")[1].equals(checkupId)));
  }

  private static VisitShareResponse answer(VisitShareRequest request, boolean success, String url, String message) {
    return new VisitShareResponse(request.getStation(), request.getSeq(), success, url, message);
  }

  private static <V> Map<String, V> newest(int size) {
    return new LinkedHashMap<>() {
      @Override
      protected boolean removeEldestEntry(Map.Entry<String, V> eldest) {
        return size() > size;
      }
    };
  }

  private static ExecutorService threads(String name) {
    return Executors.newFixedThreadPool(4, task -> {
      Thread thread = new Thread(task, name);
      thread.setDaemon(true);
      return thread;
    });
  }
}
