package BsK.server;

import BsK.client.ui.component.common.Theme;
import BsK.server.database.DatabaseManager;
import BsK.server.network.handler.CallPage;
import BsK.server.network.handler.ServerHandler;
import BsK.server.security.UserAccountBootstrap;
import BsK.server.service.CheckupTemplates;
import BsK.server.service.GoogleDriveServiceOAuth;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.epoll.Epoll;
import io.netty.channel.epoll.EpollEventLoopGroup;
import io.netty.channel.epoll.EpollServerSocketChannel;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.stream.ChunkedWriteHandler;
import java.awt.Color;
import java.awt.Font;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Properties;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class Server {
  private static int PORT;
  // public static Connection connection;
  public static GoogleDriveServiceOAuth googleDriveService;
  private static boolean googleDriveEnabled = true; // Can be configured
  private static String googleDriveRootFolderName = "BSK_Clinic_Patient_Files"; // Default
  public static String imageDbPath = "img_db"; // Default
  public static String checkupMediaBaseDir = "image/checkup_media"; // Default

    static {
        try {
            // Load configuration
            Properties props = new Properties();
            
            // First try to load from external config file
            File externalConfig = new File("config/config.properties");
            if (externalConfig.exists()) {
                try (var input = Files.newInputStream(externalConfig.toPath())) {
                    props.load(new InputStreamReader(input, StandardCharsets.UTF_8));
                    log.info("Loaded configuration from external file: {}", externalConfig.getAbsolutePath());
                }
            } else {
                // Fall back to internal config
                try (InputStream input = Server.class.getClassLoader().getResourceAsStream("config.properties")) {
                    if (input == null) {
                        log.error("Unable to find config.properties");
                        throw new RuntimeException("config.properties not found");
                    }
                    props.load(new InputStreamReader(input, StandardCharsets.UTF_8));
                    log.info("Loaded configuration from internal resources");
                }
            }
            
            // Get port configuration
            String portStr = props.getProperty("server.port");
            String addressStr = props.getProperty("server.address");
            
            // Log address configuration
            if (addressStr != null) {
                log.info("Server address configured as: {}", addressStr);
            } else {
                log.info("No server address configured, clients will need to use the correct address to connect");
            }
            
            // Get port configuration
            if (portStr != null) {
                PORT = Integer.parseInt(portStr);
                log.info("Using configured port: {}", PORT);
            } else {
                PORT = 1999;
                log.info("Using default port: {}", PORT);
            }
            if (isPortUsed(PORT)) { // before Google Drive and the database are opened
                sayAlreadyOpenAndClose();
            }

            // Get Google Drive configuration
            String driveEnabledStr = props.getProperty("google.drive.enabled");
            if (driveEnabledStr != null) {
                googleDriveEnabled = Boolean.parseBoolean(driveEnabledStr);
            }
            
            String driveRootFolderStr = props.getProperty("google.drive.root.folder");
            if (driveRootFolderStr != null && !driveRootFolderStr.trim().isEmpty()) {
                googleDriveRootFolderName = driveRootFolderStr.trim();
            }
            
            log.info("Google Drive integration enabled: {}", googleDriveEnabled);
            log.info("Google Drive root folder: {}", googleDriveRootFolderName);

            // Get Storage paths configuration
            String imageDbPathStr = props.getProperty("storage.image_db_path");
            if (imageDbPathStr != null && !imageDbPathStr.trim().isEmpty()) {
                imageDbPath = imageDbPathStr.trim();
            }

            String checkupMediaBaseDirStr = props.getProperty("storage.checkup_media_base_dir");
            if (checkupMediaBaseDirStr != null && !checkupMediaBaseDirStr.trim().isEmpty()) {
                checkupMediaBaseDir = checkupMediaBaseDirStr.trim();
            }

            log.info("Image DB path: {}", imageDbPath);
            log.info("Checkup media base dir: {}", checkupMediaBaseDir);

            // Directly use the provided database path
            //String dbPath = "database/BSK.db";
            //connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
            
            // Initialize Google Drive service if enabled
            initializeGoogleDriveService();
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize server", e);
        }
    }

    public static boolean isPortUsed(int port) {
        try (ServerSocket ignored = new ServerSocket(port)) {
            return false;
        } catch (BindException e) {
            return true;
        } catch (IOException e) {
            log.warn("Port {} could not be checked", port, e);
            return false; // the start itself will show what is wrong
        }
    }

    private static void sayAlreadyOpenAndClose() {
        log.error("Port {} is already used. This server closes.", PORT);
        Theme.install();
        JOptionPane.showOptionDialog(null, "Máy chủ đã được mở rồi.", "Máy chủ BSK", JOptionPane.DEFAULT_OPTION,
            JOptionPane.WARNING_MESSAGE, null, new String[] {"Đóng"}, "Đóng");
        System.exit(1);
    }

    private static void initializeGoogleDriveService() {
        if (!googleDriveEnabled) {
            log.info("Google Drive integration is disabled");
            googleDriveService = null;
            return;
        }

        try {
            log.info("Đang khởi tạo dịch vụ Google Drive OAuth...");
            googleDriveService = new GoogleDriveServiceOAuth(googleDriveRootFolderName);
            log.info("Dịch vụ Google Drive OAuth đã khởi tạo thành công");
            
            // Update dashboard if it exists
            if (ServerDashboard.getInstance() != null) {
                ServerDashboard.getInstance().updateGoogleDriveStatus(true, "Đã kết nối");
            }
            
        } catch (Exception e) {
            log.error("Không thể khởi tạo dịch vụ Google Drive OAuth: {}", e.getMessage());
            log.info("Máy chủ sẽ tiếp tục hoạt động mà không tích hợp Google Drive");
            log.info("Để khắc phục, hãy đảm bảo google-oauth-credentials.json được cấu hình đúng");
            googleDriveService = null;
            
            // Update dashboard if it exists
            if (ServerDashboard.getInstance() != null) {
                ServerDashboard.getInstance().updateGoogleDriveStatus(false, "Thất bại: " + e.getMessage());
            }
        }
    }

    /**
     * Manually retry Google Drive connection
     */
    public static void retryGoogleDriveConnection() {
        log.info("Đang thử kết nối lại Google Drive...");
        initializeGoogleDriveService();
    }

    /**
     * Check if Google Drive is connected
     */
    public static boolean isGoogleDriveConnected() {
        return googleDriveService != null;
    }

    /** Whether the clinic uses Google Drive at all; it may still be disconnected. */
    public static boolean isGoogleDriveEnabled() {
        return googleDriveEnabled;
    }

    /**
     * Get Google Drive service instance
     */
    public static GoogleDriveServiceOAuth getGoogleDriveService() {
        return googleDriveService;
    }

    /**
     * Get the current Google Drive root folder name
     */
    public static String getGoogleDriveRootFolderName() {
        return googleDriveRootFolderName;
    }

    /**
     * Update Google Drive root folder name and reinitialize service
     */
    public static void updateGoogleDriveRootFolder(String newRootFolderName) throws Exception {
        if (newRootFolderName == null || newRootFolderName.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên thư mục gốc không được để trống");
        }
        
        googleDriveRootFolderName = newRootFolderName.trim();
        log.info("Đang cập nhật thư mục gốc Google Drive thành: {}", googleDriveRootFolderName);
        
        // Save to configuration file
        saveGoogleDriveRootFolderToConfig(googleDriveRootFolderName);
        
        // Reinitialize Google Drive service with new root folder
        if (googleDriveEnabled) {
            initializeGoogleDriveService();
        }
    }

    /**
     * Save Google Drive root folder name to config file
     */
    private static void saveGoogleDriveRootFolderToConfig(String rootFolderName) {
        try {
            Properties props = new Properties();
            
            // Load existing properties
            File externalConfig = new File("config/config.properties");
            if (externalConfig.exists()) {
                try (var input = Files.newInputStream(externalConfig.toPath())) {
                    props.load(new InputStreamReader(input, StandardCharsets.UTF_8));
                }
            } else {
                try (InputStream input = Server.class.getClassLoader().getResourceAsStream("config.properties")) {
                    if (input != null) {
                        props.load(new InputStreamReader(input, StandardCharsets.UTF_8));
                    }
                }
            }
            
            // Update the root folder property
            props.setProperty("google.drive.root.folder", rootFolderName);
            
            // Create config directory if it doesn't exist
            File configDir = new File("config");
            if (!configDir.exists()) {
                configDir.mkdirs();
            }
            
            // Save to external config file
            try (var output = Files.newOutputStream(externalConfig.toPath())) {
                props.store(output, "BSK Server Configuration - Updated by Dashboard");
                log.info("Đã lưu cấu hình thư mục gốc Google Drive vào tệp cấu hình");
            }
            
        } catch (Exception e) {
            log.warn("Không thể lưu thư mục gốc Google Drive vào tệp cấu hình: {}", e.getMessage());
        }
    }

    private static String extractDatabaseFile() throws IOException {
        throw new UnsupportedOperationException("extractDatabaseFile is not used anymore. Database is read directly from the specified path.");
    }

    //public static Statement statement;

    static {
        try {
            // KHỞI TẠO CONNECTION POOL
            DatabaseManager.initialize();
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize server", e);
        }
    }

    public Server() throws SQLException {
    }

    private static void showGeneratedAdminPassword(ServerDashboard dashboard, String password) {
        JTextField passwordField = new JTextField(password);
        passwordField.setEditable(false);
        passwordField.setFont(Theme.font(Font.BOLD, 20)); // it is copied by hand
        Object[] message = {
            "Đã tạo tài khoản quản trị: " + UserAccountBootstrap.DEFAULT_ADMIN_USERNAME,
            "Mật khẩu chỉ hiển thị một lần. Hãy lưu lại trước khi đóng cửa sổ này:",
            passwordField
        };
        try {
            SwingUtilities.invokeAndWait(() -> JOptionPane.showMessageDialog(
                dashboard, message, "Tài khoản quản trị", JOptionPane.WARNING_MESSAGE));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while showing the admin password", e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Could not show the admin password", e);
        }
    }

    public static void main(String[] args) throws InterruptedException, SQLException {
        log.info("\n____   _____ _  __\n|  _ \\ / ____| |/\n| |_) | (___ | ' /\n|  _ < \\___ \\|  <\n| |_) |____) | . \\\n|____/|_____/|_|\\_\n");
        // Initialize and show server dashboard
        ServerDashboard dashboard = ServerDashboard.getInstance();
        dashboard.setVisible(true);
        dashboard.updateStatus("Đang khởi động...", Color.ORANGE);
        dashboard.updatePort(PORT);
        
        // Update Google Drive status on dashboard
        dashboard.updateGoogleDriveStatus(isGoogleDriveConnected(), 
            isGoogleDriveConnected() ? "Đã kết nối" : "Chưa kết nối");

        // Must exist before the first image: a missing folder is reported to the stations as an error.
        try {
          Files.createDirectories(Path.of(imageDbPath));
        } catch (IOException e) {
          log.error("Failed to create the image folder {}", imageDbPath, e);
          dashboard.addLog("Không tạo được thư mục ảnh: " + imageDbPath);
        }

        // Saving a visit needs the new columns, so they must exist before clients connect.
        try {
          int estimated = CheckupTemplates.prepareSchema();
          if (estimated > 0) {
            dashboard.addLog("Đã cập nhật cơ sở dữ liệu và gán loại siêu âm cho " + estimated + " lượt khám cũ.");
          }
        } catch (SQLException | RuntimeException e) {
          log.error("Failed to update the database. Server will not start.", e);
          dashboard.updateStatus("Lỗi cập nhật dữ liệu", Color.RED);
          dashboard.addLog("Không thể cập nhật cơ sở dữ liệu. Máy chủ chưa được khởi động.");
          return;
        }

        // Accounts must be ready before clients connect: login only accepts hashed passwords.
        try {
          UserAccountBootstrap.run(password -> showGeneratedAdminPassword(dashboard, password));
        } catch (SQLException | RuntimeException e) {
          log.error("Failed to prepare user accounts. Server will not start.", e);
          dashboard.updateStatus("Lỗi khởi tạo tài khoản", Color.RED);
          dashboard.addLog("Không thể khởi tạo tài khoản người dùng. Máy chủ chưa được khởi động.");
          return;
        }

        CallPage callPage = new CallPage();
        EventLoopGroup parentGroup =
            Epoll.isAvailable() ? new EpollEventLoopGroup() : new NioEventLoopGroup();
        EventLoopGroup childGroup =
            Epoll.isAvailable() ? new EpollEventLoopGroup() : new NioEventLoopGroup();
        try {
          ServerBootstrap bootstrap =
              new ServerBootstrap()
                  .group(parentGroup, childGroup)
                  .channel(
                      Epoll.isAvailable()
                          ? EpollServerSocketChannel.class
                          : NioServerSocketChannel.class)
                  .localAddress(new InetSocketAddress(PORT))
                  .childHandler(
                      new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) throws Exception {
                          ch.pipeline()
                              .addLast(new HttpServerCodec())
                              .addLast(new ChunkedWriteHandler())
                              .addLast(new HttpObjectAggregator(50  * 1024 * 1024))
                              .addLast(callPage)
                              .addLast(new WebSocketServerProtocolHandler("/", null, true, 50  * 1024 * 1024))
                              .addLast(new ServerHandler());
                        }
                      });

          ChannelFuture f = bootstrap.bind().sync();

          log.info("Server started on port {}", PORT);
          log.info("To connect, clients should use:");
          log.info(" - If on same machine: ws://localhost:{} or ws://127.0.0.1:{}", PORT, PORT);
          log.info(" - If on network: ws://<this-computer's-ip>:{}", PORT);
          
          // Update dashboard status to running
          dashboard.updateStatus("Đang chạy", Color.GREEN);
          dashboard.addLog("Máy chủ đã khởi động thành công trên cổng " + PORT);
          CallPage.links(PORT).stream().findFirst().ifPresent(link -> dashboard.addLog("Trang gọi số: " + link));
          if (isGoogleDriveConnected()) {
              dashboard.addLog("Google Drive: đã kết nối.");
          } else {
              dashboard.addLog(isGoogleDriveEnabled() ? "Google Drive: chưa kết nối." : "Google Drive: đang tắt.");
          }
          
          f.channel().closeFuture().sync();
        } catch (Exception e) {
          if (e instanceof BindException) { // another server was started at the same moment
            sayAlreadyOpenAndClose();
          }
          dashboard.updateStatus("Lỗi", Color.RED);
          dashboard.addLog("Lỗi máy chủ: " + e.getMessage());
          throw e;
        } finally {
          dashboard.updateStatus("Đang tắt", Color.ORANGE);
          dashboard.addLog("Máy chủ đang tắt...");
          
          // Close database connection pool gracefully (performs final WAL checkpoint)
          dashboard.addLog("Đang đóng kết nối database...");
          DatabaseManager.close();
          dashboard.addLog("Database đã đóng an toàn.");
          
          parentGroup.shutdownGracefully();
          childGroup.shutdownGracefully();
        }
    }

    /**
     * Backs up the database to Google Drive.
     * Creates a timestamped folder and uploads one complete snapshot as BSK.db.
     * 
     * The snapshot includes the newest records that are still only in the WAL file,
     * so no other database file is needed to restore it.
     * 
     * @throws IOException if the backup fails
     */
    public static void backupDatabaseToDrive() throws IOException {
        ServerDashboard dashboard = ServerDashboard.getInstance();

        if (!isGoogleDriveConnected() || googleDriveService == null) {
            dashboard.addLog("Không thể sao lưu cơ sở dữ liệu: Google Drive chưa kết nối.");
            throw new IOException("Google Drive chưa kết nối. Hãy bấm \"Kết nối lại\" rồi thử lại.");
        }

        // Verify main database file exists
        String dbPath = "database/BSK.db";
        java.io.File dbFile = new java.io.File(dbPath);

        if (!dbFile.exists()) {
            dashboard.addLog("Không thể sao lưu cơ sở dữ liệu: Không tìm thấy tệp tại " + dbPath);
            throw new IOException("Không tìm thấy tệp cơ sở dữ liệu: " + dbPath);
        }

        // Upload a complete snapshot to a timestamped folder
        dashboard.addLog("Đang sao lưu cơ sở dữ liệu (" + (dbFile.length() / (1024 * 1024)) + " MB) lên Google Drive...");
        String folderId = googleDriveService.backupCompleteDatabaseSet();
        
        dashboard.addLog("Đã sao lưu cơ sở dữ liệu lên Google Drive.");
        log.info("Database backup completed successfully. Folder ID: {}", folderId);
    }
}
