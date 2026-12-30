package BsK.server;

import BsK.client.ui.component.common.RoundedButtonUI;
import BsK.client.ui.component.common.RoundedPanel;
import BsK.common.util.date.DateUtils;
import BsK.server.network.entity.ClientConnection;
import BsK.server.network.manager.SessionManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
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
import javax.swing.table.DefaultTableCellRenderer;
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

    private static final Color BACKGROUND = new Color(241, 245, 249);
    private static final Color INK = new Color(31, 41, 55);
    private static final Color MUTED = new Color(107, 114, 128);
    private static final Color LINE = new Color(229, 231, 235);
    private static final Color UNSELECTED = new Color(226, 232, 240);
    private static final Color BLUE = new Color(37, 99, 235);
    private static final Color GREEN = new Color(5, 150, 105);
    private static final Color ORANGE = new Color(217, 119, 6);
    private static final Color RED = new Color(220, 38, 38);
    private static final int MAX_LOG_LINES = 2000;
    private static final Path DATABASE = Path.of("database", "BSK.db");

    private static final AtomicInteger connectedClients = new AtomicInteger();
    private static ServerDashboard instance;

    private final SimpleDateFormat timeFormat = DateUtils.createVietnamDateFormat("HH:mm:ss"); // only on the Swing thread
    private final long startTime = System.currentTimeMillis();
    private long lastWarning;
    private int peakConnections;
    private int port;

    private final JLabel statusDot = label("●", Font.PLAIN, 20, ORANGE);
    private final JLabel statusLabel = label("Đang khởi động...", Font.BOLD, 18, INK);
    private final JLabel runningLabel = label(" ", Font.PLAIN, 12, MUTED);
    private final JButton backupButton = button("Sao lưu dữ liệu", BLUE, Color.WHITE);
    private final JButton folderButton = button("Mở thư mục...", UNSELECTED, INK);

    private final JLabel clientsLabel = label("0", Font.BOLD, 22, INK);
    private final JLabel peakLabel = label("Nhiều nhất: 0", Font.PLAIN, 12, MUTED);
    private final JLabel databaseLabel = label("--", Font.BOLD, 22, INK);
    private final JLabel backupLabel = label("Chưa sao lưu từ khi mở", Font.PLAIN, 12, MUTED);
    private final JLabel driveLabel = label("Đang kiểm tra...", Font.BOLD, 18, MUTED);
    private final JButton driveButton = linkButton("Kiểm tra lại");

    private final CardLayout tabs = new CardLayout();
    private final JPanel tabContent = transparent(tabs);
    private final JButton clientsTab = button("Máy con", UNSELECTED, INK);
    private final JButton logTab = button("Nhật ký", UNSELECTED, INK);
    private final JPanel logTools = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final JTextField searchField = new JTextField(14);
    private final JCheckBox autoScroll = new JCheckBox("Tự động cuộn", true);
    private final JTextPane logArea = new JTextPane();
    private final DefaultTableModel clientsModel = new DefaultTableModel(
            new String[] {"Phiên", "Địa chỉ IP", "Vai trò", "Đã kết nối", "Hoạt động cuối"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel systemLabel = label(" ", Font.PLAIN, 12, MUTED);

    private final Timer clientsTimer = new Timer(1000, e -> refreshNetworkTable());
    private final Timer systemTimer = new Timer(2000, e -> refreshSystem());
    private boolean backingUp;

    public static synchronized ServerDashboard getInstance() {
        if (instance == null) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                log.warn("The look of Windows is not available: {}", e.toString());
            }
            instance = new ServerDashboard();
        }
        return instance;
    }

    private ServerDashboard() {
        String version = getServerVersion();
        setTitle("Máy chủ BSK" + (version.isEmpty() ? "" : " - Phiên bản " + version));

        JPanel top = transparent(new BorderLayout(0, 10));
        top.add(createHeader(), BorderLayout.NORTH);
        top.add(createCards(), BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));
        content.add(top, BorderLayout.NORTH);
        content.add(createTabs(), BorderLayout.CENTER);
        content.add(systemLabel, BorderLayout.SOUTH);
        setContentPane(content);

        setSize(820, 560);
        setMinimumSize(new Dimension(700, 440));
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
        JPanel status = transparent(new FlowLayout(FlowLayout.LEFT, 6, 0));
        status.add(statusDot);
        status.add(statusLabel);
        JPanel left = transparent(new GridLayout(2, 1));
        left.add(status);
        runningLabel.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        left.add(runningLabel);

        backupButton.addActionListener(e -> backup());
        folderButton.setToolTipText("Mở thư mục dữ liệu, ảnh hoặc Google Drive");
        folderButton.addActionListener(e -> showFolders());
        JPanel buttons = transparent(new GridBagLayout()); // centred vertically
        GridBagConstraints cell = new GridBagConstraints();
        cell.insets = new Insets(0, 8, 0, 0);
        buttons.add(folderButton, cell);
        buttons.add(backupButton, cell);

        JPanel header = whitePanel(new BorderLayout());
        header.add(left, BorderLayout.CENTER);
        header.add(buttons, BorderLayout.EAST);
        return header;
    }

    private JPanel createCards() {
        driveButton.addActionListener(e -> reconnectDrive());
        JPanel cards = transparent(new GridLayout(1, 3, 10, 0));
        cards.add(card("Máy con đang kết nối", clientsLabel, peakLabel));
        cards.add(card("Cơ sở dữ liệu", databaseLabel, backupLabel));
        cards.add(card("Google Drive", driveLabel, driveButton));
        return cards;
    }

    private JPanel card(String title, JLabel value, Component note) {
        JPanel card = whitePanel(new BorderLayout(0, 2));
        card.add(label(title, Font.PLAIN, 12, MUTED), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.add(note, BorderLayout.SOUTH);
        card.setPreferredSize(new Dimension(0, 92));
        return card;
    }

    private JPanel createTabs() {
        clientsTab.addActionListener(e -> showTab(false));
        logTab.addActionListener(e -> showTab(true));
        JPanel buttons = transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(clientsTab);
        buttons.add(javax.swing.Box.createHorizontalStrut(8));
        buttons.add(logTab);

        searchField.setFont(font(Font.PLAIN, 13));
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
        autoScroll.setFont(font(Font.PLAIN, 13));
        autoScroll.setOpaque(false);
        JButton clear = linkButton("Xóa nhật ký");
        clear.addActionListener(e -> logArea.setText(""));
        logTools.add(label("Tìm:", Font.PLAIN, 13, MUTED));
        logTools.add(searchField);
        logTools.add(autoScroll);
        logTools.add(clear);

        JPanel bar = transparent(new BorderLayout());
        bar.add(buttons, BorderLayout.WEST);
        bar.add(logTools, BorderLayout.CENTER);

        logArea.setEditable(false);
        logArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        tabContent.add(scroll(createClientsTable()), "clients");
        tabContent.add(scroll(logArea), "log");
        showTab(false);

        JPanel panel = whitePanel(new BorderLayout(0, 10));
        panel.add(bar, BorderLayout.NORTH);
        panel.add(tabContent, BorderLayout.CENTER);
        return panel;
    }

    private JTable createClientsTable() {
        JTable table = new JTable(clientsModel);
        table.setFont(font(Font.PLAIN, 13));
        table.setForeground(INK);
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setGridColor(LINE);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(font(Font.BOLD, 13));
        table.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer padded = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, false, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, padded);
        table.getColumnModel().getColumn(0).setMaxWidth(80);
        return table;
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
            statusDot.setForeground(Color.GREEN.equals(color) ? GREEN : Color.RED.equals(color) ? RED : ORANGE);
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
        systemLabel.setForeground(lowDisk || lowMemory ? RED : MUTED);
        if ((lowDisk || lowMemory) && now - lastWarning > 600_000) {
            lastWarning = now;
            addLog(lowDisk ? "CẢNH BÁO: Ổ đĩa chỉ còn " + freeDisk + " GB." : "CẢNH BÁO: Máy chủ sắp hết bộ nhớ.");
        }
    }

    public void addLog(String message) {
        SwingUtilities.invokeLater(() -> {
            SimpleAttributeSet style = new SimpleAttributeSet();
            StyleConstants.setFontFamily(style, "Segoe UI");
            StyleConstants.setFontSize(style, 13);
            StyleConstants.setForeground(style, isProblem(message) ? RED : INK);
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
            driveLabel.setForeground(connected ? GREEN : enabled ? RED : MUTED);
            driveLabel.setToolTipText(statusMessage);
            driveButton.setText(connected ? "Kiểm tra lại" : "Kết nối lại");
            driveButton.setVisible(enabled);
        });
    }

    private void reconnectDrive() {
        driveLabel.setText("Đang kết nối...");
        driveLabel.setForeground(ORANGE);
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

    // --- Folders ---

    private void showFolders() {
        JPopupMenu menu = new JPopupMenu();
        menu.add("Cơ sở dữ liệu").addActionListener(e -> openFolder(DATABASE.getParent()));
        menu.add("Ảnh siêu âm").addActionListener(e -> openFolder(Path.of(Server.imageDbPath)));
        if (Server.isGoogleDriveConnected()) {
            menu.add("Google Drive (trang web)").addActionListener(e -> open("Google Drive", () -> Desktop.getDesktop().browse(
                    URI.create("https://drive.google.com/drive/folders/" + Server.getGoogleDriveService().getRootFolderId()))));
        }
        for (Component item : menu.getComponents()) {
            item.setFont(font(Font.PLAIN, 13));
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
        backupButton.setBackground(MUTED);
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
                backupButton.setBackground(BLUE);
                backupButton.setEnabled(true);
                backupLabel.setText(result == null ? "Đã sao lưu lúc " + timeFormat.format(new Date()).substring(0, 5) : "Sao lưu thất bại");
                backupLabel.setForeground(result == null ? GREEN : RED);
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

    // --- Small components ---

    private static Font font(int style, int size) {
        return new Font("Segoe UI", style, size);
    }

    private static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    private static JButton button(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setUI(new RoundedButtonUI(background, foreground, 10));
        button.setFont(font(Font.BOLD, 13));
        button.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        return button;
    }

    private static JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setFont(font(Font.PLAIN, 12));
        button.setForeground(BLUE);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private static void select(JButton button, boolean selected) {
        button.setBackground(selected ? BLUE : UNSELECTED);
        button.setForeground(selected ? Color.WHITE : INK);
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private static JPanel whitePanel(LayoutManager layout) {
        RoundedPanel panel = new RoundedPanel(15, Color.WHITE, false);
        panel.setLayout(layout);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        return panel;
    }

    private static JScrollPane scroll(Component content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        return scroll;
    }
}
