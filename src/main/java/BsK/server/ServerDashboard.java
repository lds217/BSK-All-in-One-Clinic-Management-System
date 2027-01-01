package BsK.server;

import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.RoundedPanel;
import BsK.client.ui.component.common.Theme;
import BsK.common.util.date.DateUtils;
import BsK.server.network.entity.ClientConnection;
import BsK.server.network.handler.CallPage;
import BsK.server.network.manager.SessionManager;
import BsK.server.util.QRCodeGenerator;
import com.google.zxing.WriterException;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Document;
import javax.swing.text.Element;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import lombok.extern.slf4j.Slf4j;

/** The window of the server: whether it runs, who is connected, backups, and the log. Closing it stops the server. */
@Slf4j
public class ServerDashboard extends JFrame {

    private static final Color UNSELECTED = new Color(226, 232, 240);
    private static final int MAX_LOG_LINES = 2000;
    private static final Path DATABASE = Path.of("database", "BSK.db");

    private static final AtomicInteger connectedClients = new AtomicInteger();
    private static ServerDashboard instance;

    private final SimpleDateFormat timeFormat = DateUtils.createVietnamDateFormat("HH:mm:ss"); // only on the Swing thread
    private final long startTime = System.currentTimeMillis();
    private long lastWarning;
    private int peakConnections;
    private int port;

    private final JLabel statusIcon = new JLabel(Icons.of("clock", 40, Theme.ORANGE));
    private final JLabel statusLabel = Theme.label("Đang khởi động...", Font.BOLD, 24, Theme.INK);
    private final JLabel runningLabel = Theme.label(" ", Font.PLAIN, 15, Theme.MUTED);
    private final JButton backupButton = Theme.icon(Theme.button("Sao lưu dữ liệu", Theme.ACCENT), "upload-cloud", 20);
    private final JButton folderButton = Theme.icon(Theme.plainButton("Mở thư mục..."), "folder", 20);

    private final JLabel clientsLabel = Theme.label("0", Font.BOLD, 26, Theme.INK);
    private final JLabel peakLabel = Theme.label("Nhiều nhất: 0", Font.PLAIN, 15, Theme.MUTED);
    private final JLabel databaseLabel = Theme.label("--", Font.BOLD, 26, Theme.INK);
    private final JLabel backupLabel = Theme.label("Chưa sao lưu từ khi mở", Font.PLAIN, 15, Theme.MUTED);
    private final JLabel driveLabel = Theme.label("Đang kiểm tra...", Font.BOLD, 20, Theme.MUTED);
    private final JButton driveButton = Theme.plainButton("Kiểm tra lại");

    private final CardLayout tabs = new CardLayout();
    private final JPanel tabContent = Theme.transparent(tabs);
    private final JButton clientsTab = Theme.button("Máy con", UNSELECTED);
    private final JButton logTab = Theme.button("Nhật ký", UNSELECTED);
    private final JPanel logTools = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final JTextField searchField = Theme.search(new JTextField(), "Tìm trong nhật ký");
    private final JCheckBox autoScroll = new JCheckBox("Tự động cuộn", true);
    private final JTextPane logArea = new JTextPane();
    private final DefaultTableModel clientsModel = new DefaultTableModel(
            new String[] {"Phiên", "Địa chỉ IP", "Vai trò", "Đã kết nối", "Hoạt động cuối"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel systemLabel = Theme.label(" ", Font.PLAIN, 15, Theme.MUTED);

    private final Timer clientsTimer = new Timer(1000, e -> refreshNetworkTable());
    private final Timer systemTimer = new Timer(2000, e -> refreshSystem());
    private boolean backingUp;

    public static synchronized ServerDashboard getInstance() {
        if (instance == null) {
            Theme.install();
            UIManager.put("Button.defaultButtonFollowsFocus", true); // Enter presses the button that has the focus
            instance = new ServerDashboard();
        }
        return instance;
    }

    private ServerDashboard() {
        String version = getServerVersion();
        setTitle("Máy chủ BSK" + (version.isEmpty() ? "" : " - Phiên bản " + version));

        JPanel top = Theme.transparent(new BorderLayout(0, 12));
        top.add(createHeader(), BorderLayout.NORTH);
        top.add(createCards(), BorderLayout.CENTER);

        JPanel content = Theme.page(new BorderLayout(0, 12));
        content.add(top, BorderLayout.NORTH);
        content.add(createTabs(), BorderLayout.CENTER);
        content.add(createFooter(), BorderLayout.SOUTH);
        setContentPane(content);

        Theme.size(this, 1000, 700);
        setMinimumSize(new Dimension(880, 560));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmExit();
            }
        });

        refreshSystem();
        clientsTimer.start();
        systemTimer.start();
    }

    // --- Layout ---

    private JPanel createHeader() {
        JPanel texts = Theme.transparent(new GridLayout(2, 1));
        texts.add(statusLabel);
        texts.add(runningLabel);

        backupButton.addActionListener(e -> backup());
        folderButton.setToolTipText("Mở thư mục dữ liệu, ảnh hoặc Google Drive");
        folderButton.addActionListener(e -> showFolders());
        JPanel buttons = Theme.transparent(new GridBagLayout()); // centred vertically
        GridBagConstraints cell = new GridBagConstraints();
        cell.insets = new Insets(0, 8, 0, 0);
        buttons.add(folderButton, cell);
        buttons.add(backupButton, cell);

        JPanel header = Theme.card(new JPanel(new BorderLayout(14, 0)), null);
        header.add(statusIcon, BorderLayout.WEST);
        header.add(texts, BorderLayout.CENTER);
        header.add(buttons, BorderLayout.EAST);
        return header;
    }

    private JPanel createCards() {
        driveButton.addActionListener(e -> reconnectDrive());
        driveButton.setBorder(BorderFactory.createEmptyBorder(4, 14, 4, 14)); // no higher than the texts of the other cards
        JPanel drive = Theme.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        drive.add(driveButton);
        JPanel cards = Theme.transparent(new GridLayout(1, 3, 12, 0));
        cards.add(card("Máy con đang kết nối", "monitor", Theme.ACCENT, clientsLabel, peakLabel));
        cards.add(card("Cơ sở dữ liệu", "database", Theme.PURPLE, databaseLabel, backupLabel));
        cards.add(card("Google Drive", "google-drive", Theme.GREEN, driveLabel, drive));
        return cards;
    }

    private JPanel card(String title, String icon, Color color, JLabel value, Component note) {
        JPanel square = new RoundedPanel(14, color);
        square.setLayout(new BorderLayout());
        square.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        square.add(new JLabel(Icons.of(icon, 32, Theme.textOn(color))));
        JPanel left = Theme.transparent(new GridBagLayout()); // centred vertically
        left.add(square);
        JPanel texts = Theme.transparent(new BorderLayout(0, 2));
        texts.add(Theme.label(title, Font.BOLD, 15, Theme.MUTED), BorderLayout.NORTH);
        texts.add(value, BorderLayout.CENTER);
        texts.add(note, BorderLayout.SOUTH);

        JPanel card = Theme.card(new JPanel(new BorderLayout(14, 0)), null);
        card.add(left, BorderLayout.WEST);
        card.add(texts, BorderLayout.CENTER);
        return card;
    }

    private JPanel createTabs() {
        clientsTab.addActionListener(e -> showTab(false));
        logTab.addActionListener(e -> showTab(true));
        JButton clear = Theme.icon(Theme.plainButton("Xóa nhật ký"), "trash-2", 18);
        clear.addActionListener(e -> logArea.setText(""));
        for (JButton button : List.of(clientsTab, logTab, clear)) {
            button.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        }
        JPanel buttons = Theme.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(clientsTab);
        buttons.add(javax.swing.Box.createHorizontalStrut(8));
        buttons.add(logTab);

        searchField.setPreferredSize(Theme.fieldSize(240));
        searchField.setToolTipText("Tìm trong nhật ký");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                highlight();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                highlight();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        autoScroll.setOpaque(false);
        logTools.add(searchField);
        logTools.add(autoScroll);
        logTools.add(clear);

        JPanel bar = Theme.transparent(new BorderLayout());
        bar.add(buttons, BorderLayout.WEST);
        bar.add(logTools, BorderLayout.CENTER);

        logArea.setEditable(false);
        logArea.setBackground(Theme.CARD);
        logArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createEmptyBorder());
        logScroll.getVerticalScrollBar().setUnitIncrement(20);
        tabContent.add(new JScrollPane(createClientsTable()), "clients");
        tabContent.add(logScroll, "log");
        showTab(false);

        JPanel panel = Theme.card(new JPanel(new BorderLayout(0, 10)), null);
        panel.add(bar, BorderLayout.NORTH);
        panel.add(tabContent, BorderLayout.CENTER);
        return panel;
    }

    private JTable createClientsTable() {
        JTable table = new JTable(clientsModel);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(0).setMaxWidth(100);
        return table;
    }

    private JPanel createFooter() {
        JButton callPage = Theme.plainButton("Trang gọi số");
        callPage.setFont(Theme.font(Font.PLAIN, 14));
        callPage.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        callPage.setToolTipText("Địa chỉ và mã QR của trang gọi số, cho máy không cài BSK");
        callPage.addActionListener(e -> showCallPage());
        JPanel footer = Theme.transparent(new BorderLayout());
        footer.add(systemLabel, BorderLayout.CENTER);
        footer.add(callPage, BorderLayout.EAST);
        return footer;
    }

    private void showTab(boolean showLog) {
        tabs.show(tabContent, showLog ? "log" : "clients");
        logTools.setVisible(showLog);
        select(clientsTab, !showLog);
        select(logTab, showLog);
    }

    // --- State shown in the window; may be called from any thread ---

    public void updateStatus(String status, Color color) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText(status);
            statusIcon.setIcon(Color.GREEN.equals(color) ? Icons.of("check-circle", 40, Theme.GREEN)
                    : Color.RED.equals(color) ? Icons.of("alert-triangle", 40, Theme.RED) : Icons.of("clock", 40, Theme.ORANGE));
            if (Color.RED.equals(color)) {
                showTab(true); // it says why
            }
        });
    }

    public void updatePort(int port) {
        SwingUtilities.invokeLater(() -> {
            this.port = port;
            refreshSystem();
        });
    }

    public static void incrementClients() {
        connectedClients.incrementAndGet();
        updateClientCount();
    }

    public static void decrementClients() {
        connectedClients.updateAndGet(clients -> Math.max(0, clients - 1));
        updateClientCount();
    }

    private static void updateClientCount() {
        ServerDashboard dashboard = instance;
        if (dashboard != null) {
            SwingUtilities.invokeLater(() -> {
                int clients = connectedClients.get();
                dashboard.peakConnections = Math.max(dashboard.peakConnections, clients);
                dashboard.clientsLabel.setText(String.valueOf(clients));
                dashboard.peakLabel.setText("Nhiều nhất: " + dashboard.peakConnections);
                dashboard.refreshNetworkTable();
            });
        }
    }

    /** Changes only what is different, so a selected row stays selected. */
    public void refreshNetworkTable() {
        SwingUtilities.invokeLater(() -> {
            List<ClientConnection> clients = SessionManager.getAllConnections().stream()
                    .sorted(Comparator.comparingInt(ClientConnection::getSessionId)).toList();
            clientsModel.setRowCount(clients.size());
            for (int row = 0; row < clients.size(); row++) {
                ClientConnection client = clients.get(row);
                Object[] values = {client.getSessionId(), client.getIpAddress(), roleName(client.getUserRole()),
                        client.getConnectionDuration(), client.getLastActivityDuration()};
                for (int column = 0; column < values.length; column++) {
                    if (!values[column].equals(clientsModel.getValueAt(row, column))) {
                        clientsModel.setValueAt(values[column], row, column);
                    }
                }
            }
        });
    }

    private static String roleName(String role) {
        return switch (role == null ? "GUEST" : role.toUpperCase(java.util.Locale.ROOT)) {
            case "GUEST" -> "Chưa đăng nhập";
            case "ADMIN" -> "Quản trị";
            case "DOCTOR" -> "Bác sĩ";
            case "NURSE" -> "Điều dưỡng";
            case "RECEPTIONIST" -> "Lễ tân";
            default -> role;
        };
    }

    private void refreshSystem() {
        long now = System.currentTimeMillis();
        long seconds = (now - startTime) / 1000;
        runningLabel.setText((port == 0 ? "" : "Cổng " + port + "  ·  ")
                + String.format("Đã chạy %02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60));

        long databaseSize = DATABASE.toFile().length();
        databaseLabel.setText(databaseSize == 0 ? "--" : (databaseSize >> 20) + " MB");

        Runtime runtime = Runtime.getRuntime();
        long usedMemory = runtime.totalMemory() - runtime.freeMemory();
        double cpu = ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean system
                ? Math.max(0, system.getCpuLoad()) * 100 : 0;
        long freeDisk = new File(".").getAbsoluteFile().getUsableSpace() >> 30;
        boolean lowDisk = freeDisk < 5;
        boolean lowMemory = usedMemory > runtime.maxMemory() * 0.9;
        systemLabel.setText(String.format("CPU %.0f%%  ·  RAM %d / %d MB  ·  Ổ đĩa còn %d GB%s", cpu, usedMemory >> 20,
                runtime.maxMemory() >> 20, freeDisk, lowDisk ? " - sắp đầy!" : ""));
        systemLabel.setForeground(lowDisk || lowMemory ? Theme.RED : Theme.MUTED);
        if ((lowDisk || lowMemory) && now - lastWarning > 600_000) {
            lastWarning = now;
            addLog(lowDisk ? "CẢNH BÁO: Ổ đĩa chỉ còn " + freeDisk + " GB." : "CẢNH BÁO: Máy chủ sắp hết bộ nhớ.");
        }
    }

    public void addLog(String message) {
        SwingUtilities.invokeLater(() -> {
            SimpleAttributeSet style = new SimpleAttributeSet();
            StyleConstants.setFontFamily(style, "Segoe UI");
            StyleConstants.setFontSize(style, 14);
            StyleConstants.setForeground(style, isProblem(message) ? Theme.RED : Theme.INK);
            Document document = logArea.getDocument();
            try {
                document.insertString(document.getLength(), "[" + timeFormat.format(new Date()) + "] " + message + "\n", style);
                Element lines = document.getDefaultRootElement();
                if (lines.getElementCount() > MAX_LOG_LINES) {
                    document.remove(0, lines.getElement(lines.getElementCount() - MAX_LOG_LINES).getStartOffset());
                }
            } catch (BadLocationException e) {
                log.error("Error adding log message", e);
            }
            if (autoScroll.isSelected()) {
                logArea.setCaretPosition(document.getLength());
            }
        });
    }

    private static boolean isProblem(String message) {
        return message.startsWith("CẢNH BÁO") || message.startsWith("Lỗi") || message.startsWith("Không")
                || message.startsWith("Từ chối")
                || message.contains("thất bại");
    }

    private void highlight() {
        logArea.getHighlighter().removeAllHighlights();
        String wanted = searchField.getText().toLowerCase();
        if (wanted.isBlank()) {
            return;
        }
        try {
            Document document = logArea.getDocument();
            String text = document.getText(0, document.getLength()).toLowerCase();
            int last = -1;
            for (int i = text.indexOf(wanted); i >= 0; i = text.indexOf(wanted, i + wanted.length())) {
                logArea.getHighlighter().addHighlight(i, i + wanted.length(), new DefaultHighlighter.DefaultHighlightPainter(Color.YELLOW));
                last = i;
            }
            if (last >= 0) {
                logArea.setCaretPosition(last); // the newest one
            }
        } catch (BadLocationException e) {
            log.error("Error searching the log", e);
        }
    }

    // --- Google Drive ---

    public void updateGoogleDriveStatus(boolean connected, String statusMessage) {
        boolean enabled = Server.isGoogleDriveEnabled(); // not on the Swing thread: Server may still be starting
        SwingUtilities.invokeLater(() -> {
            driveLabel.setText(connected ? "Đã kết nối" : enabled ? "Chưa kết nối" : "Đang tắt");
            driveLabel.setForeground(connected ? Theme.GREEN : enabled ? Theme.RED : Theme.MUTED);
            driveLabel.setToolTipText(statusMessage);
            driveButton.setText(connected ? "Kiểm tra lại" : "Kết nối lại");
            driveButton.setVisible(enabled);
        });
    }

    private void reconnectDrive() {
        driveLabel.setText("Đang kết nối...");
        driveLabel.setForeground(Theme.MUTED);
        driveButton.setEnabled(false);
        new Thread(() -> {
            try {
                Server.retryGoogleDriveConnection(); // also shows the result
                addLog(Server.isGoogleDriveConnected() ? "Google Drive: đã kết nối." : "Không kết nối được Google Drive.");
            } finally {
                SwingUtilities.invokeLater(() -> driveButton.setEnabled(true));
            }
        }, "drive-reconnect").start();
    }

    // --- Page that calls numbers from a PC without the client ---

    private void showCallPage() {
        List<String> links = CallPage.links(port); // every time anew: the router may have given another address
        if (links.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Máy chủ chưa kết nối mạng nội bộ.", "Trang gọi số", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JTextField link = new JTextField(links.get(0)); // can be copied
        link.setEditable(false);
        link.setFont(Theme.font(Font.BOLD, 20));
        link.setHorizontalAlignment(JTextField.CENTER);
        JPanel content = Theme.transparent(new BorderLayout(0, 10));
        content.add(Theme.label("Mở địa chỉ này trên máy cần gọi số, hoặc quét mã QR:", Font.PLAIN, 15, Theme.INK), BorderLayout.NORTH);
        content.add(link, BorderLayout.CENTER);
        JPanel below = Theme.transparent(new BorderLayout(0, 8));
        try {
            below.add(new JLabel(new ImageIcon(QRCodeGenerator.generateQRCodeImage(links.get(0), 220, 220))), BorderLayout.NORTH);
        } catch (WriterException e) {
            log.error("Could not draw the QR code", e); // the address is enough
        }
        below.add(Theme.label("Máy hoặc điện thoại phải dùng chung mạng với máy chủ.", Font.PLAIN, 14, Theme.MUTED), BorderLayout.CENTER);
        if (links.size() > 1) {
            below.add(Theme.label("<html>Nếu không mở được, hãy thử:<br>" + String.join("<br>", links.subList(1, links.size())) + "</html>",
                    Font.PLAIN, 14, Theme.MUTED), BorderLayout.SOUTH);
        }
        content.add(below, BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, content, "Trang gọi số", JOptionPane.PLAIN_MESSAGE);
    }

    // --- Folders ---

    private void showFolders() {
        JPopupMenu menu = new JPopupMenu();
        menu.add("Cơ sở dữ liệu").addActionListener(e -> openFolder(DATABASE.getParent()));
        menu.add("Ảnh siêu âm").addActionListener(e -> openFolder(Path.of(Server.imageDbPath)));
        if (Server.isGoogleDriveConnected()) {
            menu.add("Google Drive (trang web)").addActionListener(e -> open("Google Drive", () -> Desktop.getDesktop().browse(
                    URI.create("https://drive.google.com/drive/folders/" + Server.getGoogleDriveService().getRootFolderId()))));
        }
        menu.show(folderButton, 0, folderButton.getHeight() + 2);
    }

    private void openFolder(Path folder) {
        open(folder.toString(), () -> Desktop.getDesktop().open(folder.toAbsolutePath().toFile()));
    }

    private interface Opening {
        void run() throws IOException;
    }

    private void open(String name, Opening opening) {
        new Thread(() -> {
            try {
                opening.run();
            } catch (IOException | RuntimeException e) {
                log.error("Could not open {}", name, e);
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Không mở được: " + name,
                        "Mở thư mục", JOptionPane.WARNING_MESSAGE));
            }
        }, "open-folder").start();
    }

    // --- Backup and exit ---

    /** Uploads the database to Google Drive. */
    private void backup() {
        backingUp = true;
        backupButton.setText("Đang sao lưu...");
        backupButton.setEnabled(false);
        new Thread(() -> {
            Throwable problem = null;
            try {
                Server.backupDatabaseToDrive();
            } catch (IOException | RuntimeException | java.lang.Error e) {
                log.error("Database backup failed", e);
                addLog("Sao lưu thất bại: " + reason(e));
                problem = e;
            }
            Throwable result = problem;
            SwingUtilities.invokeLater(() -> {
                backingUp = false;
                backupButton.setText("Sao lưu dữ liệu");
                backupButton.setEnabled(true);
                backupLabel.setText(result == null ? "Đã sao lưu lúc " + timeFormat.format(new Date()).substring(0, 5) : "Sao lưu thất bại");
                backupLabel.setForeground(result == null ? Theme.GREEN : Theme.RED);
                if (result == null) {
                    JOptionPane.showMessageDialog(this, "Đã sao lưu cơ sở dữ liệu lên Google Drive.", "Sao lưu", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "Sao lưu thất bại.\n" + reason(result), "Sao lưu", JOptionPane.ERROR_MESSAGE);
                }
            });
        }, "database-backup").start();
    }

    private static String reason(Throwable error) {
        return error.getMessage() == null ? error.toString() : error.getMessage();
    }

    private void confirmExit() {
        int clients = connectedClients.get();
        String question = "Bạn có chắc muốn tắt máy chủ?\n\nTất cả máy con sẽ bị ngắt kết nối"
                + (clients == 0 ? "." : " (" + clients + " máy đang kết nối).")
                + (backingUp ? "\nBản sao lưu đang chạy sẽ bị hủy." : "");
        String[] options = {"Có", "Không"};
        int choice = JOptionPane.showOptionDialog(this, question, "Tắt máy chủ", JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        if (choice == 0) {
            System.exit(0); // the shutdown hook closes the database
        }
    }

    @Override
    public void dispose() {
        clientsTimer.stop();
        systemTimer.stop();
        super.dispose();
    }

    private static String getServerVersion() {
        try {
            Matcher matcher = Pattern.compile("\"currentVersion\":\\s*\"([^\"]*)\"").matcher(Files.readString(Paths.get("version_server.json")));
            return matcher.find() ? matcher.group(1) : "";
        } catch (IOException e) {
            log.info("No server version file: {}", e.toString());
            return "";
        }
    }

    private static void select(JButton button, boolean selected) {
        button.setBackground(selected ? Theme.ACCENT : UNSELECTED);
        button.setForeground(selected ? Color.WHITE : Theme.INK);
    }
}
