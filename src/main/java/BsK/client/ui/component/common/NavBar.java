package BsK.client.ui.component.common;

import BsK.client.LocalStorage;
import BsK.client.ui.component.MainFrame;
import BsK.client.ui.component.InfoPage.InfoDialog;
import BsK.client.ui.component.SettingsPage.SettingsDialog;
import BsK.client.ui.component.DataDialog.DataDialog;
import BsK.client.ui.component.CheckUpPage.CheckUpPage;
import BsK.client.ui.component.QueueViewPage.TvQueue;
import BsK.common.Error;
import BsK.common.packet.req.LogoutRequest;
import BsK.common.packet.req.GetCounterRequest;
import BsK.common.util.network.NetworkUtil;
import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.packet.res.ErrorResponse;
import BsK.common.packet.res.SetCounterResponse;
import BsK.common.packet.res.GetCounterResponse;
import lombok.extern.slf4j.Slf4j;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public class NavBar extends JPanel {

    private static final Color STATISTICS = new Color(30, 107, 180);
    private static final Color CHECKUP = new Color(52, 125, 20);
    private static final Color SETTINGS = new Color(91, 37, 167);
    private static final int TILE_HEIGHT = 58;

    private final MainFrame mainFrame;
    private final JPanel pageTiles;
    private final JPanel userPanel;
    private final JLabel titleLabel;
    private final Map<JButton, int[]> tileWidths = new HashMap<>(); // in a wide and in a narrow window
    private final int wideWidth; // what the bar needs to show everything in full size
    private boolean narrow;
    private JLabel shiftLabel;
    private JButton userButton;
    private int currentShift = 0; // 0 for morning, 1 for afternoon

    private final ResponseListener<ErrorResponse> errorResponseListener = this::handleErrorResponse;
    private final ResponseListener<SetCounterResponse> setCounterResponseListener = this::handleSetCounterResponse;
    private final ResponseListener<GetCounterResponse> getCounterResponseListener = this::handleGetCounterResponse;

    public NavBar(MainFrame mainFrame, String activePageTitle) {
        this.mainFrame = mainFrame;

        ClientHandler.addResponseListener(ErrorResponse.class, errorResponseListener);
        ClientHandler.addResponseListener(SetCounterResponse.class, setCounterResponseListener);
        ClientHandler.addResponseListener(GetCounterResponse.class, getCounterResponseListener);
        
        titleLabel = Theme.label(activePageTitle, Font.BOLD, 26, Theme.INK);
        pageTiles = createPageTiles(activePageTitle);
        userPanel = createUserPanel();
        setBackground(Theme.CARD);
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
        add(pageTiles);
        add(Box.createHorizontalGlue());
        add(titleLabel);
        add(Box.createHorizontalGlue());
        add(userPanel);
        setSizes();
        wideWidth = getPreferredSize().width;

        // Determine current shift and request counter
        currentShift = LocalStorage.currentShift;
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetCounterRequest(currentShift));
    }

    /** In a window that is too narrow everything gets a little smaller, otherwise the last items are cut off. */
    @Override
    public void doLayout() {
        if (narrow != getWidth() < wideWidth) {
            narrow = !narrow;
            setSizes();
        }
        super.doLayout();
    }

    private void setSizes() {
        int margin = narrow ? 6 : 20;
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(8, margin, 4, margin)));
        ((FlowLayout) pageTiles.getLayout()).setHgap(narrow ? 4 : 8);
        ((FlowLayout) userPanel.getLayout()).setHgap(narrow ? 4 : 10);
        titleLabel.setFont(Theme.font(Font.BOLD, narrow ? 20 : 26));
        tileWidths.forEach((tile, widths) -> {
            tile.setFont(Theme.font(Font.BOLD, narrow ? 13 : 14));
            tile.setPreferredSize(new Dimension(widths[narrow ? 1 : 0], TILE_HEIGHT));
        });
        boolean morning = LocalStorage.currentShift == 0;
        shiftLabel.setIcon(narrow ? null : Icons.of(morning ? "sun" : "moon", 22, morning ? Theme.ORANGE : Theme.INDIGO));
        userButton.setIcon(narrow ? null : Icons.of("user", 20, Theme.INK));
    }

    // ----- Left: the pages -----

    private JPanel createPageTiles(String activePageTitle) {
        JPanel tiles = Theme.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        addPageTile(tiles, "Thống kê", "dashboard", STATISTICS, activePageTitle, e -> showPage("DashboardPage"));
        addPageTile(tiles, "Thăm khám", "health-check", CHECKUP, activePageTitle, e -> showPage("CheckUpPage"));

        JPanel separator = new JPanel();
        separator.setBackground(Theme.LINE);
        separator.setPreferredSize(new Dimension(2, TILE_HEIGHT));
        tiles.add(separator);

        if (LocalStorage.isAdmin()) {
            addPageTile(tiles, "Báo cáo", "report", Theme.TEAL, activePageTitle, e -> showPage("SummaryPage"));
        }
        addPageTile(tiles, "Dữ liệu", "database", Theme.GOLD, activePageTitle, e -> showData());
        addPageTile(tiles, "Cài đặt", "settings", SETTINGS, activePageTitle, e -> new SettingsDialog(mainFrame).setVisible(true));
        addPageTile(tiles, "Thông tin", "info", Theme.SLATE, activePageTitle, e -> new InfoDialog().setVisible(true));
        return tiles;
    }

    /** The tile of the page that is open has a bar below it. */
    private void addPageTile(JPanel tiles, String text, String icon, Color color, String activePageTitle, ActionListener action) {
        JButton tile = createTile(text, icon, color, 94, 78);
        tile.addActionListener(action);
        JPanel marker = text.equals(activePageTitle) ? new RoundedPanel(2, color) : Theme.transparent(null);
        marker.setPreferredSize(new Dimension(0, 5));
        JPanel item = Theme.transparent(new BorderLayout(0, 4));
        item.add(tile, BorderLayout.CENTER);
        item.add(marker, BorderLayout.SOUTH);
        tiles.add(item);
    }

    /** A coloured button with its icon above the text. The Tab key stays among the fields of the page. */
    private JButton createTile(String text, String icon, Color color, int width, int narrowWidth) {
        JButton tile = Theme.iconAbove(Theme.button(text, color), icon, 24);
        tileWidths.put(tile, new int[] {width, narrowWidth});
        tile.setIconTextGap(2);
        tile.setBorder(BorderFactory.createEmptyBorder(3, 2, 3, 2));
        tile.setFocusable(false);
        return tile;
    }

    private void showPage(String page) {
        if (mainFrame.confirmLeavingPage()) {
            mainFrame.showPage(page);
        }
    }

    /** The data window works together with the check-up page, so that page is opened first. */
    private void showData() {
        if (!(mainFrame.getCurrentPage() instanceof CheckUpPage)) {
            mainFrame.showPage("CheckUpPage");
        }
        SwingUtilities.invokeLater(() ->
                new DataDialog(mainFrame, (CheckUpPage) mainFrame.getCurrentPage()).setVisible(true));
    }

    // ----- Right: the shift, the TV and the user -----

    private JPanel createUserPanel() {
        shiftLabel = Theme.label(LocalStorage.currentShift == 0 ? "Ca sáng" : "Ca chiều", Font.BOLD, 15, Theme.INK);
        JPanel panel = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panel.add(withTileHeight(shiftLabel, null));
        panel.add(createTvButton());
        panel.add(createUserButton());
        return panel;
    }

    /** As high as the tiles, and as wide as the part needs. */
    private static JPanel withTileHeight(JComponent part, JComponent below) {
        JPanel panel = new JPanel(new BorderLayout(0, 2)) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(super.getPreferredSize().width, TILE_HEIGHT);
            }
        };
        panel.setOpaque(false);
        panel.add(part, BorderLayout.CENTER);
        if (below != null) {
            panel.add(below, BorderLayout.SOUTH);
        }
        return panel;
    }

    private JPanel createUserButton() {
        userButton = Theme.plainButton("Chào, " + LocalStorage.username);
        userButton.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        userButton.setFocusable(false);
        userButton.addActionListener(e -> showUserMenu());

        String version = getClientVersion();
        JLabel versionLabel = Theme.label("Phiên bản " + version, Font.PLAIN, 12, Theme.MUTED);
        versionLabel.setHorizontalAlignment(SwingConstants.CENTER);
        return withTileHeight(userButton, "N/A".equals(version) ? null : versionLabel);
    }

    private void handleSetCounterResponse(SetCounterResponse response) {
        rememberCounter(response.getCounter(), response.getShift());
    }

    private void handleGetCounterResponse(GetCounterResponse response) {
        rememberCounter(response.getCounter(), response.getShift());
    }

    /** The largest STT of this shift; the window for adding a patient suggests the next one. */
    private void rememberCounter(int counter, int shift) {
        SwingUtilities.invokeLater(() -> {
            if (shift == currentShift) {
                LocalStorage.currentMaxQueueNumber = counter;
            }
        });
    }

    private void showUserMenu() {
        JPopupMenu popupMenu = new JPopupMenu();

        JMenuItem profileItem = createMenuItem("Hồ sơ cá nhân", "user", e ->
            JOptionPane.showMessageDialog(mainFrame, "Tính năng Hồ sơ cá nhân sắp ra mắt!", "Thông báo", JOptionPane.INFORMATION_MESSAGE));

        JMenuItem settingsItem = createMenuItem("Cài đặt", "settings", e -> new SettingsDialog(mainFrame).setVisible(true));

        JMenuItem logoutItem = createMenuItem("Đăng xuất", "log-out", e -> {
            if (!mainFrame.confirmLeavingPage()) {
                return;
            }
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new LogoutRequest());
            TvQueue.close();
            LocalStorage.username = null;
            LocalStorage.userId = -1;
            LocalStorage.role = null;
            mainFrame.showPage("LandingPage");
        });

        popupMenu.add(profileItem);
        popupMenu.add(settingsItem);
        popupMenu.addSeparator();
        popupMenu.add(logoutItem);
        popupMenu.show(userButton, userButton.getWidth() - popupMenu.getPreferredSize().width, userButton.getHeight() + 4);
    }

    private JMenuItem createMenuItem(String text, String icon, ActionListener action) {
        JMenuItem item = new JMenuItem(text, Icons.of(icon, 20, Theme.INK));
        item.addActionListener(action);
        return item;
    }

    /** Calls ticket numbers and switches the TV on. Shows on every page which number is in which room. */
    private JButton createTvButton() {
        JButton button = Theme.button(null, Theme.INDIGO);
        tileWidths.put(button, new int[] {150, 126});
        button.setLayout(new GridLayout(2, 1));
        button.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
        button.setFocusable(false);

        JLabel title = Theme.label("Màn hình TV", Font.BOLD, 14, Color.WHITE);
        title.setIcon(Icons.of("tv", 19, Color.WHITE));
        JLabel rooms = Theme.label("", Font.BOLD, 14, Color.WHITE);
        for (JLabel label : new JLabel[]{title, rooms}) {
            label.setHorizontalAlignment(SwingConstants.CENTER);
            button.add(label);
        }
        ClientHandler.addResponseListener(CallPatientResponse.class,
                call -> SwingUtilities.invokeLater(() -> rooms.setText(TvQueue.summary())));
        rooms.setText(TvQueue.summary());
        button.addActionListener(e -> TvQueue.showControls(mainFrame));
        return button;
    }

    private void handleErrorResponse(ErrorResponse response) {
        log.error("Error response: {}", response.getError());
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(mainFrame,
                response.getError().toString(), "Lỗi", JOptionPane.ERROR_MESSAGE));
    }

    /**
     * Cleans up resources, specifically unregistering network listeners.
     * This should be called when the NavBar is no longer needed (e.g., on logout).
     */
    public void cleanup() {
        ClientHandler.deleteListener(ErrorResponse.class, errorResponseListener);
        ClientHandler.deleteListener(SetCounterResponse.class, setCounterResponseListener);
        ClientHandler.deleteListener(GetCounterResponse.class, getCounterResponseListener);
        log.info("All NavBar listeners removed.");
    }

    private String getClientVersion() {
        try {
            String content = new String(Files.readAllBytes(Paths.get("version_client.json")));
            Pattern pattern = Pattern.compile("\"currentVersion\":\\s*\"([^\"]*)\"");
            Matcher matcher = pattern.matcher(content);
            if (matcher.find()) {
                return matcher.group(1);
            }
        } catch (IOException e) {
            log.error("Error reading client version file", e);
        }
        return "N/A";
    }
}