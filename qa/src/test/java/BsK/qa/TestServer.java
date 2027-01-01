package BsK.qa;

import BsK.server.Server;
import BsK.server.ServerDashboard;
import BsK.server.database.DatabaseManager;
import BsK.server.network.handler.CallPage;
import BsK.server.network.handler.ServerHandler;
import BsK.server.security.PasswordHasher;
import BsK.server.service.CheckupTemplates;
import com.zaxxer.hikari.HikariDataSource;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.stream.ChunkedWriteHandler;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Runs the real server code (ServerHandler, DatabaseManager, SessionManager) on a random port with a
 * scratch database in the current directory. Only the Netty bootstrap is copied from Server.main,
 * because main also opens the dashboard window.
 */
final class TestServer {
  static final String ADMIN = "qa_admin";
  static final String USER = "qa_user";
  static final String PASSWORD = "qa-password";
  static final int ADMIN_ID = 1;
  static final int USER_ID = 2;

  private static final Path DB = Path.of("database", "BSK.db");
  private static final Path MARKER = Path.of("QA_SCRATCH_DIR");
  static final String CALL_PIN = "246810";
  /** Added to the clock of the calling page, to get past a lock. */
  static volatile long callPageNanos;

  private static int port = -1;
  private static String passwordHash;

  private TestServer() {}

  static synchronized int start() throws Exception {
    if (port != -1) {
      return port;
    }
    // Never run against a real installation: only an empty or previously marked folder is accepted.
    if (Files.exists(Path.of("pom.xml")) || (Files.exists(DB) && !Files.exists(MARKER))) {
      throw new IllegalStateException("Refusing to run in " + Path.of("").toAbsolutePath()
          + ": it may hold a real database. Use: mvn -f qa/pom.xml test");
    }
    Files.writeString(MARKER, "Scratch folder of the qa tests. Safe to delete.");
    Files.createDirectories(DB.getParent());
    Files.createDirectories(Path.of("config"));
    for (String suffix : new String[] {"", "-wal", "-shm"}) {
      Files.deleteIfExists(Path.of(DB + suffix));
    }
    Files.writeString(Path.of("config", "config.properties"),
        "server.address=127.0.0.1\nserver.port=0\ngoogle.drive.enabled=false\n"
            + "storage.image_db_path=img_db\n");
    createSchema();

    Class.forName(Server.class.getName()); // static initializers read the config and open the pool
    CheckupTemplates.prepareSchema();      // as Server.main does; schema.sql is from before these columns
    ServerDashboard.getInstance();         // created up front, as Server.main does; never shown

    CallPage callPage = new CallPage(CALL_PIN, () -> System.nanoTime() + callPageNanos);
    var channel = new ServerBootstrap()
        .group(new NioEventLoopGroup(1), new NioEventLoopGroup())
        .channel(NioServerSocketChannel.class)
        .childHandler(new ChannelInitializer<SocketChannel>() {
          @Override
          protected void initChannel(SocketChannel ch) {
            ch.pipeline()
                .addLast(new HttpServerCodec())
                .addLast(new ChunkedWriteHandler())
                .addLast(new HttpObjectAggregator(50 * 1024 * 1024))
                .addLast(callPage)
                .addLast(new WebSocketServerProtocolHandler("/", null, true, 50 * 1024 * 1024))
                .addLast(new ServerHandler());
          }
        })
        .bind(new InetSocketAddress("127.0.0.1", 0)).sync().channel();
    port = ((InetSocketAddress) channel.localAddress()).getPort();
    return port;
  }

  private static void createSchema() throws Exception {
    String sql;
    try (var in = TestServer.class.getResourceAsStream("/schema.sql")) {
      sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
    try (Connection c = open(); Statement s = c.createStatement()) {
      s.execute("PRAGMA journal_mode=WAL");
      for (String part : sql.replaceAll("(?m)^--.*$", "").split(";\\s*\\n")) {
        if (!part.isBlank()) {
          s.executeUpdate(part);
        }
      }
    }
    seed();
  }

  /** Empties every table and adds made-up accounts, doctor, medicines, services. */
  static void seed() throws SQLException {
    if (passwordHash == null) {
      passwordHash = PasswordHasher.hash(PASSWORD);
    }
    try (Connection c = open(); Statement s = c.createStatement()) {
      s.execute("BEGIN IMMEDIATE");
      for (String t : new String[] {"OrderItem", "MedicineOrder", "CheckupService", "Checkup", "Customer",
          "DailyQueueCounter", "CheckupTemplate", "Medicine", "Service", "Doctor", "User", "sqlite_sequence"}) {
        s.executeUpdate("DELETE FROM " + t);
      }
      s.executeUpdate("INSERT INTO User(user_id,user_name,last_name,first_name,password,role_name,deleted) VALUES "
          + "(1,'" + ADMIN + "','QA','Admin','" + passwordHash + "','ADMIN',0),"
          + "(2,'" + USER + "','QA','User','" + passwordHash + "','USER',0)");
      s.executeUpdate("INSERT INTO Doctor(doctor_id,doctor_last_name,doctor_first_name,deleted) VALUES (1,'Test','Doctor',0)");
      s.executeUpdate("INSERT INTO Medicine(med_id,med_name,med_unit,med_selling_price) VALUES (1,'MedA','v',1000),(2,'MedB','v',2000)");
      s.executeUpdate("INSERT INTO Service(service_id,service_name,service_cost,deleted) VALUES (1,'SerA',50000,0)");
      s.execute("COMMIT");
    }
  }

  /** A connection of the test itself, outside the server's pool. */
  static Connection open() throws SQLException {
    Connection c = DriverManager.getConnection("jdbc:sqlite:database/BSK.db");
    try (Statement s = c.createStatement()) {
      s.execute("PRAGMA busy_timeout=20000");
    }
    return c;
  }

  static String query(String sql, Object... args) {
    try (Connection c = open(); PreparedStatement s = c.prepareStatement(sql)) {
      for (int i = 0; i < args.length; i++) {
        s.setObject(i + 1, args[i]);
      }
      try (ResultSet rs = s.executeQuery()) {
        return rs.next() ? rs.getString(1) : null;
      }
    } catch (SQLException e) {
      throw new IllegalStateException(e);
    }
  }

  static int count(String sql, Object... args) {
    return Integer.parseInt(query(sql, args));
  }

  static int insert(String sql, Object... args) {
    try (Connection c = open(); PreparedStatement s = c.prepareStatement(sql)) {
      for (int i = 0; i < args.length; i++) {
        s.setObject(i + 1, args[i]);
      }
      s.executeUpdate();
      try (Statement k = c.createStatement(); ResultSet rs = k.executeQuery("SELECT last_insert_rowid()")) {
        return rs.getInt(1);
      }
    } catch (SQLException e) {
      throw new IllegalStateException(e);
    }
  }

  static int addPatient(String firstName, String phone) {
    return insert("INSERT INTO Customer(customer_first_name,customer_last_name,customer_dob,customer_number,"
        + "customer_address,customer_gender) VALUES (?,'QA',0,?,'Test street','Nam')", firstName, phone);
  }

  static int addCheckup(int customerId) {
    int id = insert("INSERT INTO Checkup(customer_id,doctor_id,checkup_type,status,queue_number,shift,checkup_date)"
        + " VALUES (?,1,'Khám','CHỜ KHÁM',1,0,?)", customerId, System.currentTimeMillis());
    int order = insert("INSERT INTO MedicineOrder(checkup_id,customer_id,processed_by) VALUES (?,?,2)", id, customerId);
    insert("UPDATE Checkup SET prescription_id=? WHERE checkup_id=?", order, id);
    return id;
  }

  static HikariDataSource pool() {
    try {
      Field f = DatabaseManager.class.getDeclaredField("dataSource");
      f.setAccessible(true);
      return (HikariDataSource) f.get(null);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Waits until the server has finished all database work, so one test cannot disturb the next. */
  static void awaitIdle() throws InterruptedException {
    long deadline = System.currentTimeMillis() + 120_000;
    int idleChecks = 0;
    while (idleChecks < 5) {
      if (System.currentTimeMillis() > deadline) {
        throw new IllegalStateException("Server still busy after 120 s");
      }
      var stats = pool().getHikariPoolMXBean();
      idleChecks = stats.getActiveConnections() == 0 && stats.getThreadsAwaitingConnection() == 0
          ? idleChecks + 1 : 0;
      Thread.sleep(20);
    }
  }

  /**
   * Stands for "another station is saving right now": holds SQLite's single write lock until
   * closed. The server is configured to wait up to 10 s for it, so a short hold must not fail anything.
   */
  static final class OtherWriter implements AutoCloseable {
    private final Connection connection;

    OtherWriter() throws SQLException {
      connection = open();
      try (Statement s = connection.createStatement()) {
        s.execute("BEGIN IMMEDIATE");
      }
    }

    @Override
    public void close() throws SQLException {
      try (Statement s = connection.createStatement()) {
        s.execute("COMMIT");
      }
      connection.close();
    }
  }
}
