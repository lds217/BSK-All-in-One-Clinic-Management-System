package BsK.server.service;

import BsK.common.util.text.TextUtils;
import BsK.server.Server;
import BsK.server.database.DatabaseManager;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;

/** The Drive folders of patients and visits, known only by the ID saved in the database. If none is saved, a new one is created. */
@Slf4j
public final class DriveFolders {

  public record Folder(String id, String url) {}

  /** One patient always has the same lock, so two requests cannot create a folder twice. */
  private static final Object[] LOCKS = IntStream.range(0, 64).mapToObj(i -> new Object()).toArray();

  private DriveFolders() {}

  /** The folder of the visit if it has one, else null. */
  public static Folder findVisit(int checkupId) throws SQLException {
    return find("SELECT drive_folder_id, drive_url FROM Checkup WHERE checkup_id = ?", checkupId);
  }

  public static Folder patient(int patientId) throws IOException, SQLException {
    synchronized (LOCKS[Math.floorMod(patientId, LOCKS.length)]) {
      Folder existing = find("SELECT drive_folder_id, drive_url FROM Customer WHERE customer_id = ?", patientId);
      if (existing != null) {
        return existing;
      }
      String[] name = names("SELECT customer_last_name, customer_first_name FROM Customer WHERE customer_id = ?", patientId);
      GoogleDriveServiceOAuth drive = drive();
      String id = drive.createPatientFolder(String.valueOf(patientId),
          TextUtils.vietnameseToEnglishName((name[0] + " " + name[1]).trim()));
      Folder folder = new Folder(id, drive.getFolderSharingUrl(id));
      store("UPDATE Customer SET drive_url = ?, drive_folder_id = ? WHERE customer_id = ?", folder, patientId);
      log.info("Patient {} has the Google Drive folder {}", patientId, id);
      return folder;
    }
  }

  public static Folder visit(int checkupId) throws IOException, SQLException {
    Folder existing = findVisit(checkupId);
    if (existing != null) {
      return existing;
    }
    int patientId = Integer.parseInt(names("SELECT customer_id, '' FROM Checkup WHERE checkup_id = ?", checkupId)[0]);
    synchronized (LOCKS[Math.floorMod(patientId, LOCKS.length)]) {
      existing = findVisit(checkupId);
      if (existing != null) {
        return existing;
      }
      Folder patient = patient(patientId);
      String[] name = names("SELECT customer_last_name, customer_first_name FROM Customer WHERE customer_id = ?", patientId);
      GoogleDriveServiceOAuth drive = drive();
      String id = drive.createFolderUnderParent(patient.id(),
          TextUtils.createCheckupFolderNameWithId(checkupId, name[0], name[1]));
      Folder folder = new Folder(id, drive.getFolderSharingUrl(id));
      if (!store("UPDATE Checkup SET drive_url = ?, drive_folder_id = ? WHERE checkup_id = ?", folder, checkupId)) {
        throw new IOException("Checkup " + checkupId + " was deleted while its folder was created");
      }
      log.info("Checkup {} has the Google Drive folder {}", checkupId, id);
      return folder;
    }
  }

  private static GoogleDriveServiceOAuth drive() throws IOException {
    GoogleDriveServiceOAuth drive = Server.getGoogleDriveService();
    if (drive == null) {
      throw new IOException("Google Drive is not connected");
    }
    return drive;
  }

  private static Folder find(String sql, int id) throws SQLException {
    try (Connection conn = DatabaseManager.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
      stmt.setInt(1, id);
      try (ResultSet rs = stmt.executeQuery()) {
        if (!rs.next() || isBlank(rs.getString(1)) || isBlank(rs.getString(2))) {
          return null;
        }
        return new Folder(rs.getString(1), rs.getString(2));
      }
    }
  }

  private static String[] names(String sql, int id) throws IOException, SQLException {
    try (Connection conn = DatabaseManager.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
      stmt.setInt(1, id);
      try (ResultSet rs = stmt.executeQuery()) {
        if (!rs.next()) {
          throw new IOException("No patient or checkup with ID " + id);
        }
        return new String[] {text(rs.getString(1)), text(rs.getString(2))};
      }
    }
  }

  private static boolean store(String sql, Folder folder, int id) throws SQLException {
    try (Connection conn = DatabaseManager.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
      stmt.setString(1, folder.url());
      stmt.setString(2, folder.id());
      stmt.setInt(3, id);
      return stmt.executeUpdate() > 0;
    }
  }

  private static boolean isBlank(String text) {
    return text == null || text.isBlank();
  }

  private static String text(String text) {
    return text == null ? "" : text;
  }
}
