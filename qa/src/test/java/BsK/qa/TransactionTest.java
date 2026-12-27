package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.server.database.DatabaseManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TransactionTest extends ServerTestBase {

  private static void insertDoctor(Connection c, String name) throws SQLException {
    try (PreparedStatement s = c.prepareStatement(
        "INSERT INTO Doctor(doctor_last_name,doctor_first_name) VALUES ('tx',?)")) {
      s.setString(1, name);
      s.addBatch();
      s.executeBatch();
    }
  }

  private static int doctors() {
    return TestServer.count("SELECT COUNT(*) FROM Doctor WHERE doctor_last_name='tx'");
  }

  @Test
  @DisplayName("a failing transaction leaves nothing, and its connection is reusable")
  void failureRollsBack() throws Exception {
    for (int i = 0; i < 15; i++) { // more than the pool size
      assertThrows(IllegalStateException.class, () -> DatabaseManager.inWriteTransaction(c -> {
        insertDoctor(c, "x");
        throw new IllegalStateException("test");
      }));
      assertThrows(SQLException.class, () -> DatabaseManager.inWriteTransaction(c -> {
        insertDoctor(c, "x");
        try (Statement s = c.createStatement()) {
          return s.execute("INSERT INTO no_such_table VALUES (1)");
        }
      }));
    }
    assertEquals(0, doctors());
    DatabaseManager.inWriteTransaction(c -> {
      insertDoctor(c, "y");
      return null;
    });
    assertEquals(1, doctors());
  }

  @Test
  @DisplayName("200 read-then-write transactions from 20 threads lose no update")
  void readThenWriteIsSafe() throws Exception {
    TestServer.insert("INSERT INTO DailyQueueCounter(date,shift,current_count) VALUES ('2000-01-01',0,0)");
    List<Callable<Integer>> work = new ArrayList<>();
    for (int i = 0; i < 200; i++) {
      work.add(() -> DatabaseManager.inWriteTransaction(c -> {
        try (Statement s = c.createStatement()) {
          int n;
          try (var rs = s.executeQuery("SELECT current_count FROM DailyQueueCounter")) {
            n = rs.getInt(1);
          }
          return s.executeUpdate("UPDATE DailyQueueCounter SET current_count=" + (n + 1));
        }
      }));
    }
    try (var threads = Executors.newFixedThreadPool(20)) {
      for (var f : threads.invokeAll(work)) {
        assertEquals(1, f.get());
      }
    }
    assertEquals(200, TestServer.count("SELECT current_count FROM DailyQueueCounter"));
  }
}
