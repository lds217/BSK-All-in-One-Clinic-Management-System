package BsK.server.service;

import BsK.server.database.DatabaseManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * Remembers which template (4D, first trimester, thyroid...) each visit was written from.
 *
 * <p>Checkup.template_id is the template the doctor chose. When the column is added, the visits that already
 * exist get the template whose text fits best, marked with template_estimated = 1. This happens only once. To
 * undo the estimates: UPDATE Checkup SET template_id = NULL, template_estimated = 0 WHERE template_estimated = 1.
 */
@Slf4j
public final class CheckupTemplates {

    /** Copy of the database from before the change. */
    static final Path BACKUP = Path.of("database", "backup", "BSK-before-template-id.db");

    private CheckupTemplates() {
    }

    /**
     * If the Checkup table does not have the template columns yet: backs up the database, adds them and
     * estimates the templates of the existing visits. Otherwise does nothing. Must run before clients connect.
     *
     * <p>The columns and the estimates are saved together or not at all, so after a failure or a power cut
     * the columns are still missing and the next start does everything again.
     *
     * @return the number of visits that got an estimated template
     */
    public static int prepareSchema() throws SQLException {
        try (Connection conn = DatabaseManager.getConnection(); Statement stmt = conn.createStatement()) {
            if (hasColumns(stmt)) {
                return 0;
            }
            backup(stmt);
        } catch (IOException e) {
            throw new SQLException("Could not back up the database, so it was not changed", e);
        }
        int estimated = DatabaseManager.inWriteTransaction(conn -> {
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("ALTER TABLE Checkup ADD COLUMN template_id INTEGER");
                stmt.executeUpdate("ALTER TABLE Checkup ADD COLUMN template_estimated BOOLEAN DEFAULT 0");
            }
            return estimateExisting(conn);
        });
        log.info("Added the template columns to the Checkup table and estimated the template of {} visits", estimated);
        return estimated;
    }

    private static boolean hasColumns(Statement stmt) throws SQLException {
        try (ResultSet rs = stmt.executeQuery(
                "SELECT 1 FROM pragma_table_info('Checkup') WHERE name = 'template_estimated'")) {
            return rs.next();
        }
    }

    /** Writes a complete copy next to the database. An unfinished copy never gets the final name. */
    private static void backup(Statement stmt) throws SQLException, IOException {
        if (Files.exists(BACKUP)) {
            return;
        }
        Files.createDirectories(BACKUP.getParent());
        Path unfinished = BACKUP.resolveSibling(BACKUP.getFileName() + ".tmp");
        Files.deleteIfExists(unfinished);
        stmt.execute("VACUUM INTO '" + unfinished.toString().replace("'", "''") + "'");
        Files.move(unfinished, BACKUP, StandardCopyOption.ATOMIC_MOVE);
        log.info("Database backed up to {}", BACKUP.toAbsolutePath());
    }

    private static int estimateExisting(Connection conn) throws SQLException {
        TemplateMatcher matcher = new TemplateMatcher();
        Map<Integer, Integer> estimates = new HashMap<>(); // visit -> template
        try (Statement stmt = conn.createStatement()) {
            try (ResultSet rs = stmt.executeQuery("SELECT template_id, content FROM CheckupTemplate ORDER BY template_id")) {
                while (rs.next()) {
                    matcher.add(rs.getInt(1), rs.getString(2));
                }
            }
            try (ResultSet rs = stmt.executeQuery("SELECT checkup_id, notes FROM Checkup WHERE notes <> ''")) {
                while (rs.next()) {
                    Integer templateId = matcher.match(rs.getString(2));
                    if (templateId != null) {
                        estimates.put(rs.getInt(1), templateId);
                    }
                }
            }
        }
        try (PreparedStatement stmt = conn.prepareStatement(
                "UPDATE Checkup SET template_id = ?, template_estimated = 1 WHERE checkup_id = ?")) {
            for (Map.Entry<Integer, Integer> estimate : estimates.entrySet()) {
                stmt.setInt(1, estimate.getValue());
                stmt.setInt(2, estimate.getKey());
                stmt.executeUpdate();
            }
        }
        return estimates.size();
    }
}
