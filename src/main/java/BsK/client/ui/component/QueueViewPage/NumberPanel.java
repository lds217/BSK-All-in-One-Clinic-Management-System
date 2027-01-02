package BsK.client.ui.component.QueueViewPage;

import BsK.client.LocalStorage;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.util.date.DateUtils;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The TV: the clinic and the time on top, the number called into each room, and what to do first below. The whole waiting room sees it, so it
 * shows nothing else about a patient. Fits any screen size.
 */
class NumberPanel extends JPanel {
    private static final Color BACKGROUND = new Color(238, 241, 245);
    static final Color NAVY = new Color(21, 44, 84);
    private static final Color GOLD = new Color(201, 162, 75);
    private static final Color SOFT_WHITE = new Color(214, 222, 235);
    private static final Color BORDER = new Color(200, 207, 217);
    private static final Color CALLED = new Color(176, 28, 36);
    private static final Color FREE = new Color(128, 138, 152);
    private static final Color FLASH = new Color(255, 236, 179);

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", Locale.forLanguageTag("vi"));
    private static final String NOTICE = "VUI LÒNG LẤY PHIẾU SỐ Ở TRƯỚC";
    private static final int FLASH_MS = 500;
    private static final int FLASHES = 12;

    private final Timer clock = new Timer(1000, e -> repaint());
    private final Timer flashTimer = new Timer(FLASH_MS, e -> nextFlash());
    private int flashingRoom;
    private int flashesLeft;

    NumberPanel() {
        setBackground(BACKGROUND);
    }

    /** What is added here (the small buttons of the window) is at the right end of the notice, beside its text. */
    @Override
    public void doLayout() {
        int notice = noticeHeight();
        for (Component part : getComponents()) {
            Dimension size = part.getPreferredSize();
            part.setBounds(getWidth() - size.width - notice / 8, getHeight() - (notice + size.height) / 2, size.width, size.height);
        }
    }

    private int noticeHeight() {
        return getHeight() * 12 / 100;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        clock.start();
    }

    @Override
    public void removeNotify() {
        clock.stop();
        stopFlashing();
        super.removeNotify();
    }

    /** A new call blinks for a few seconds, also when the same number is called again. */
    void flash(int room) {
        flashingRoom = room;
        flashesLeft = FLASHES;
        flashTimer.restart();
        repaint();
    }

    void stopFlashing() {
        flashTimer.stop();
        flashesLeft = 0;
    }

    private void nextFlash() {
        if (--flashesLeft <= 0) {
            stopFlashing();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();
        int gap = Math.max(8, height / 27);
        int header = height * 25 / 100;
        paintHeader(g, width, header, gap);
        int notice = noticeHeight();
        paintNotice(g, new Rectangle(0, height - notice, width, notice));

        int cardWidth = (width - gap * (TvQueue.ROOMS + 1)) / TvQueue.ROOMS;
        for (int room = 1; room <= TvQueue.ROOMS; room++) {
            int x = gap + (room - 1) * (cardWidth + gap);
            paintRoom(g, room, new Rectangle(x, header + gap, cardWidth, height - header - notice - 2 * gap));
        }
        g.dispose();
    }

    /** The clinic as on the printed forms on the left, the time on the right. */
    private static void paintHeader(Graphics2D g, int width, int height, int margin) {
        g.setColor(NAVY);
        g.fillRect(0, 0, width, height);
        int line = Math.max(3, height / 36);
        g.setColor(GOLD);
        g.fillRect(0, height - line, width, line);

        int clockWidth = width * 24 / 100;
        int clinicWidth = width - clockWidth - 3 * margin;
        g.setColor(GOLD);
        paintText(g, LocalStorage.ClinicPrefix, Font.BOLD, height * 17 / 100, SwingConstants.LEFT,
                new Rectangle(margin, height * 7 / 100, clinicWidth, height * 21 / 100));
        g.setColor(Color.WHITE);
        paintText(g, LocalStorage.ClinicName, Font.BOLD, height * 27 / 100, SwingConstants.LEFT,
                new Rectangle(margin, height * 27 / 100, clinicWidth, height * 34 / 100));
        g.setColor(SOFT_WHITE);
        paintText(g, labelled("Địa chỉ: ", LocalStorage.ClinicAddress), Font.PLAIN, height * 11 / 100, SwingConstants.LEFT,
                new Rectangle(margin, height * 62 / 100, clinicWidth, height * 15 / 100));
        paintText(g, labelled("Điện thoại: ", LocalStorage.ClinicPhone), Font.PLAIN, height * 11 / 100, SwingConstants.LEFT,
                new Rectangle(margin, height * 77 / 100, clinicWidth, height * 15 / 100));

        LocalDateTime now = DateUtils.getCurrentVietnamDateTime();
        int clockX = width - margin - clockWidth;
        g.setColor(new Color(255, 255, 255, 60));
        g.fillRect(clockX - margin / 2, height * 16 / 100, Math.max(1, line / 3), height * 66 / 100);
        g.setColor(Color.WHITE);
        paintText(g, now.format(TIME), Font.BOLD, height * 42 / 100, SwingConstants.CENTER,
                new Rectangle(clockX, height * 10 / 100, clockWidth, height * 50 / 100));
        g.setColor(SOFT_WHITE);
        paintText(g, now.format(DATE), Font.PLAIN, height * 14 / 100, SwingConstants.CENTER,
                new Rectangle(clockX, height * 62 / 100, clockWidth, height * 20 / 100));
    }

    /** For everyone who just came in. */
    private static void paintNotice(Graphics2D g, Rectangle area) {
        g.setColor(GOLD);
        g.fillRect(area.x, area.y, area.width, area.height);
        g.setColor(NAVY);
        paintText(g, NOTICE, Font.BOLD, area.height * 56 / 100, SwingConstants.CENTER, area);
    }

    private static String labelled(String label, String text) {
        return text == null || text.isBlank() ? null : label + text;
    }

    private void paintRoom(Graphics2D g, int room, Rectangle area) {
        CallPatientResponse call = TvQueue.inRoom(room);
        boolean lit = call != null && room == flashingRoom && flashesLeft % 2 == 1;
        int title = area.height * 21 / 100;
        int round = area.height * 6 / 100; // of the corners

        g.setColor(NAVY);
        g.fillRoundRect(area.x, area.y, area.width, title + round, round, round);
        g.setColor(lit ? FLASH : Color.WHITE);
        g.fillRoundRect(area.x, area.y + title, area.width, area.height - title, round, round);
        g.fillRect(area.x, area.y + title, area.width, round); // only the lower corners of this half are round
        g.setColor(BORDER);
        g.setStroke(new BasicStroke(Math.max(1f, area.height / 300f)));
        g.drawRoundRect(area.x, area.y, area.width, area.height, round, round);

        g.setColor(Color.WHITE);
        paintText(g, "PHÒNG " + room, Font.BOLD, title * 58 / 100, SwingConstants.CENTER,
                new Rectangle(area.x, area.y, area.width, title));
        Rectangle body = new Rectangle(area.x, area.y + title, area.width, area.height - title);
        if (call == null) {
            g.setColor(FREE);
            paintText(g, "TRỐNG", Font.PLAIN, body.height * 24 / 100, SwingConstants.CENTER, body);
            return;
        }
        int caption = body.height * 20 / 100;
        g.setColor(NAVY);
        paintText(g, "MỜI SỐ", Font.BOLD, caption * 55 / 100, SwingConstants.CENTER,
                new Rectangle(body.x, body.y + caption / 5, body.width, caption));
        g.setColor(CALLED);
        paintText(g, call.getQueueNumber(), Font.BOLD, body.height * 78 / 100, SwingConstants.CENTER,
                new Rectangle(body.x, body.y + caption * 7 / 10, body.width, body.height - caption * 7 / 10));
    }

    /** One line in the middle of the area's height, smaller than asked if it would be too wide. */
    private static void paintText(Graphics2D g, String text, int style, int size, int alignment, Rectangle area) {
        if (text == null || text.isBlank()) {
            return;
        }
        Font font = new Font("Segoe UI", style, Math.max(8, size));
        int available = area.width * 94 / 100;
        int needed = g.getFontMetrics(font).stringWidth(text);
        if (needed > available) {
            font = font.deriveFont((float) font.getSize() * available / needed);
        }
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        int x = alignment == SwingConstants.LEFT ? area.x : area.x + (area.width - metrics.stringWidth(text)) / 2;
        g.drawString(text, x, area.y + (area.height - metrics.getHeight()) / 2 + metrics.getAscent());
    }
}
