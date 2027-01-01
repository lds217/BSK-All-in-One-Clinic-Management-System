package BsK.client.ui.component.common.HistoryViewDialog;

import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.client.ui.component.SummaryPage.Ui;
import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.Theme;
import BsK.client.ui.component.common.VideoPlayer;
import BsK.common.packet.req.GetCheckupImageRequest;
import BsK.common.packet.req.GetImagesByCheckupIdReq;
import BsK.common.packet.req.GetOrderInfoByCheckupReq;
import BsK.common.packet.res.GetCheckupImageResponse;
import BsK.common.packet.res.GetImagesByCheckupIdRes;
import BsK.common.packet.res.GetOrderInfoByCheckupRes;
import BsK.common.util.date.DateUtils;
import BsK.common.util.network.NetworkUtil;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import lombok.extern.slf4j.Slf4j;

/** One earlier visit of a patient, only to look at: images and videos on the left, findings and prescription on the right. */
@Slf4j
public class HistoryViewDialog extends JDialog {

    private static final Color HIGHLIGHT = new Color(219, 234, 254);
    private static final Color SCREEN = new Color(17, 24, 39); // behind an ultrasound image
    private static final double IMAGE_SHARE = 0.38; // of the width; the findings need more
    private static final int ANSWER_MILLIS = 15_000;

    private final String checkupId;
    private String[][] medicinePrescription;
    private String[][] servicePrescription;

    private final List<BufferedImage> images = new ArrayList<>();
    private final List<String> videos = new ArrayList<>(); // names; shown after the images, each loaded when it is chosen
    private final List<Thumbnail> thumbnails = new ArrayList<>();
    private String awaitedVideo;
    private int selectedImage = -1;
    private boolean imagesAnswered;
    private boolean ordersAnswered;

    private final ImageView imageView = new ImageView();
    private final JPanel imageArea = Theme.transparent(new BorderLayout()); // the image or a video player
    private final JPanel thumbnailPanel = Theme.transparent(new FlowLayout(FlowLayout.LEFT, 8, 4));
    private final JLabel imageListTitle = title("Danh sách hình ảnh");
    private final JLabel imageNumber = Theme.label("", Font.BOLD, 15, Theme.MUTED);
    private final JButton previousImage = Ui.iconChoice("chevron-left");
    private final JButton nextImage = Ui.iconChoice("chevron-right");
    private final JPanel orders = new WidthOfView();
    private final JLabel totalCost = Theme.label("", Font.BOLD, 20, Theme.RED);

    private final Timer noAnswer = new Timer(ANSWER_MILLIS, e -> showMissingAnswers());
    private final ResponseListener<GetOrderInfoByCheckupRes> orderInfoListener = this::handleGetOrderInfoResponse;
    private final ResponseListener<GetImagesByCheckupIdRes> imagesListener = this::handleGetImagesResponse;
    private final ResponseListener<GetCheckupImageResponse> videoListener = this::handleVideoResponse;
    private final Timer noVideo = new Timer(60_000, e -> showNoVideo("Không tải được video. Hãy chọn lại."));

    public HistoryViewDialog(Frame parent, String checkupId, String patientName, String checkupDate, String suggestion,
            String diagnosis, String conclusion, String notes, String reCheckupDate, String doctorName, String customerHeight,
            String customerWeight, String heartRate, String bloodPressure) {
        super(parent, "Lịch sử khám - " + patientName, true);
        this.checkupId = checkupId;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        String[][] facts = {
            {"Ngày khám", date(checkupDate)}, {"Bác sĩ khám", text(doctorName)}, {"Ngày tái khám", date(reCheckupDate)},
            {"Mã khám", checkupId}, {"Chiều cao", withUnit(customerHeight, "cm")}, {"Cân nặng", withUnit(customerWeight, "kg")},
            {"Nhịp tim", withUnit(heartRate, "lần/phút")}, {"Huyết áp", withUnit(bloodPressure, "mmHg")}
        };
        JSplitPane left = Ui.split(JSplitPane.VERTICAL_SPLIT, createImagePanel(), createImageListPanel(), 1);
        JSplitPane right = Ui.split(JSplitPane.VERTICAL_SPLIT,
                createFindingsPanel(text(conclusion), notes, text(diagnosis), text(suggestion)), createOrdersPanel(), 0.52);
        JSplitPane both = Ui.split(JSplitPane.HORIZONTAL_SPLIT, left, right, IMAGE_SHARE);
        JPanel content = Theme.page(new BorderLayout(0, 12));
        content.add(createHeader(patientName, facts), BorderLayout.NORTH);
        content.add(both, BorderLayout.CENTER);
        setContentPane(content);
        addKeys();

        pack(); // the dividers can only be placed once the window is laid out
        Theme.size(this, 1860, 960);
        setMinimumSize(new Dimension(Math.min(1000, getWidth()), Math.min(640, getHeight())));
        setLocationRelativeTo(parent);
        validate();
        both.setDividerLocation(IMAGE_SHARE);
        validate();
        left.setDividerLocation(Math.max(150, left.getHeight() - 180)); // room for one row of small images
        right.setDividerLocation(0.52);

        showImage(-1);
        showOrders();
        ClientHandler.addResponseListener(GetOrderInfoByCheckupRes.class, orderInfoListener);
        ClientHandler.addResponseListener(GetImagesByCheckupIdRes.class, imagesListener);
        ClientHandler.addResponseListener(GetCheckupImageResponse.class, videoListener);
        noVideo.setRepeats(false);
        try {
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetOrderInfoByCheckupReq(checkupId));
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetImagesByCheckupIdReq(checkupId));
        } catch (RuntimeException e) {
            log.error("Could not ask for the details of checkup {}", checkupId, e);
        }
        noAnswer.setRepeats(false);
        noAnswer.start();
    }

    @Override
    public void dispose() {
        noAnswer.stop();
        noVideo.stop();
        ClientHandler.deleteListener(GetOrderInfoByCheckupRes.class, orderInfoListener);
        ClientHandler.deleteListener(GetImagesByCheckupIdRes.class, imagesListener);
        ClientHandler.deleteListener(GetCheckupImageResponse.class, videoListener);
        super.dispose();
    }

    private void addKeys() {
        bind("ESCAPE", this::dispose);
        bind("LEFT", () -> showImage(selectedImage - 1));
        bind("RIGHT", () -> showImage(selectedImage + 1));
    }

    private void bind(String key, Runnable action) {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getRootPane().getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    // --- Header ---

    private JPanel createHeader(String patientName, String[][] facts) {
        JButton close = Theme.shortcut(Theme.plainButton("Đóng"), "Esc");
        close.addActionListener(e -> dispose());
        JPanel title = Theme.transparent(new BorderLayout(12, 0));
        title.add(Theme.label(patientName, Font.BOLD, 24, Theme.INK), BorderLayout.CENTER);
        title.add(close, BorderLayout.EAST);

        JPanel row = Theme.transparent(new GridBagLayout());
        GridBagConstraints cell = new GridBagConstraints();
        cell.anchor = GridBagConstraints.WEST;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.insets = new Insets(0, 0, 0, 28);
        for (String[] fact : facts) {
            if (fact[1].isEmpty()) {
                continue; // most visits have no vitals
            }
            JLabel value = Theme.label(fact[1], Font.BOLD, 16, Theme.INK);
            value.setToolTipText(fact[1]);
            JPanel item = Theme.transparent(new GridLayout(2, 1));
            item.add(Theme.label(fact[0], Font.PLAIN, 14, Theme.MUTED));
            item.add(value);
            if (fact[0].startsWith("Bác sĩ")) {
                item.setMinimumSize(new Dimension(90, item.getPreferredSize().height)); // the only long one
            }
            row.add(item, cell);
        }
        cell.weightx = 1;
        row.add(Box.createHorizontalGlue(), cell);

        JPanel header = Ui.whitePanel(title, row);
        header.setPreferredSize(null);
        return header;
    }

    private static JLabel title(String text) {
        return Theme.label(text, Font.BOLD, 17, Theme.INK);
    }

    // --- Images ---

    private JPanel createImagePanel() {
        previousImage.addActionListener(e -> showImage(selectedImage - 1));
        nextImage.addActionListener(e -> showImage(selectedImage + 1));
        previousImage.setToolTipText("Ảnh trước (phím ←)");
        nextImage.setToolTipText("Ảnh sau (phím →)");
        JPanel buttons = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(previousImage);
        buttons.add(imageNumber);
        buttons.add(nextImage);
        JPanel top = Theme.transparent(new BorderLayout());
        top.add(title("Hình ảnh"), BorderLayout.WEST);
        top.add(buttons, BorderLayout.EAST);
        imageArea.add(imageView);
        return Ui.whitePanel(top, imageArea);
    }

    private JPanel createImageListPanel() {
        JScrollPane scroll = new JScrollPane(thumbnailPanel, JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getHorizontalScrollBar().setUnitIncrement(40);
        scroll.addMouseWheelListener(e -> scroll.getHorizontalScrollBar().setValue(
                scroll.getHorizontalScrollBar().getValue() + e.getWheelRotation() * 60));
        return Ui.whitePanel(imageListTitle, scroll);
    }

    private void handleGetImagesResponse(GetImagesByCheckupIdRes response) {
        if (!checkupId.equals(response.getCheckupId())) {
            return;
        }
        List<String> names = response.getImageNames() == null ? List.of() : response.getImageNames();
        List<byte[]> data = response.getImageDatas() == null ? List.of() : response.getImageDatas();
        List<BufferedImage> read = new ArrayList<>();
        List<Thumbnail> small = new ArrayList<>();
        for (int i = 0; i < Math.min(names.size(), data.size()); i++) { // large images take a while: not on the Swing thread
            try {
                BufferedImage image = data.get(i) == null ? null : ImageIO.read(new ByteArrayInputStream(data.get(i)));
                if (image == null) {
                    log.warn("{} of checkup {} is not an image", names.get(i), checkupId);
                    continue;
                }
                read.add(image);
                small.add(new Thumbnail(fit(image, Thumbnail.WIDTH, Thumbnail.HEIGHT), names.get(i)));
            } catch (IOException e) {
                log.error("Could not read image {}", names.get(i), e);
            }
        }
        List<String> videoNames = response.getVideoNames() == null ? List.of() : response.getVideoNames();
        for (int i = 0; i < videoNames.size(); i++) {
            small.add(new Thumbnail(null, "Video " + (i + 1)));
        }
        SwingUtilities.invokeLater(() -> {
            imagesAnswered = true;
            videos.clear();
            videos.addAll(videoNames);
            images.clear();
            images.addAll(read);
            thumbnails.clear();
            thumbnails.addAll(small);
            thumbnailPanel.removeAll();
            for (int i = 0; i < small.size(); i++) {
                int number = i;
                small.get(i).addActionListener(e -> showImage(number));
                thumbnailPanel.add(small.get(i));
            }
            imageListTitle.setText("Danh sách hình ảnh" + (read.isEmpty() ? "" : " (" + read.size() + ")")
                    + (videos.isEmpty() ? "" : " và video (" + videos.size() + ")"));
            thumbnailPanel.revalidate();
            thumbnailPanel.repaint();
            selectedImage = -1;
            showImage(small.isEmpty() ? -1 : 0);
        });
    }

    private void showImage(int number) {
        int count = images.size() + videos.size();
        if (count > 0 && (number < 0 || number >= count)) {
            return;
        }
        selectedImage = number;
        awaitedVideo = null;
        noVideo.stop();
        showInImageArea(imageView);
        if (number >= images.size()) {
            askForVideo(videos.get(number - images.size()));
        } else {
            imageView.show(number < 0 ? null : images.get(number), imagesAnswered ? "Lượt khám này không có hình ảnh" : "Đang tải hình ảnh...");
        }
        imageNumber.setText(count == 0 ? "" : number + 1 + " / " + count);
        previousImage.setVisible(count > 1);
        nextImage.setVisible(count > 1);
        previousImage.setEnabled(number > 0);
        nextImage.setEnabled(number < count - 1);
        for (int i = 0; i < thumbnails.size(); i++) {
            thumbnails.get(i).mark(i == number);
        }
        if (number >= 0) {
            thumbnailPanel.scrollRectToVisible(thumbnails.get(number).getBounds());
        }
    }

    private void showInImageArea(JComponent content) {
        if (imageArea.getComponentCount() == 0 || imageArea.getComponent(0) != content) {
            imageArea.removeAll(); // ends the video that is playing
            imageArea.add(content);
            imageArea.revalidate();
            imageArea.repaint();
        }
    }

    private void askForVideo(String name) {
        awaitedVideo = name;
        imageView.show(null, "Đang tải video...");
        noVideo.restart();
        try {
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetCheckupImageRequest(checkupId, name));
        } catch (RuntimeException e) {
            log.error("Could not ask for video {} of checkup {}", name, checkupId, e);
            showNoVideo("Không tải được video. Hãy chọn lại.");
        }
    }

    private void handleVideoResponse(GetCheckupImageResponse response) {
        SwingUtilities.invokeLater(() -> {
            if (!checkupId.equals(response.getCheckupId()) || !response.getImageName().equals(awaitedVideo)) {
                return; // another image was chosen meanwhile
            }
            if (!response.isSuccess() || response.getImageData() == null) {
                log.warn("No video {} of checkup {}: {}", awaitedVideo, checkupId, response.getMessage());
                showNoVideo("Không tải được video.");
                return;
            }
            awaitedVideo = null;
            noVideo.stop();
            showInImageArea(new VideoPlayer(response.getImageData()));
        });
    }

    private void showNoVideo(String message) {
        awaitedVideo = null;
        noVideo.stop();
        imageView.show(null, message);
    }

    /** The image as large as fits, never stretched. Halving it step by step keeps thin lines of large images. */
    private static BufferedImage fit(BufferedImage image, int width, int height) {
        double scale = Math.min((double) width / image.getWidth(), (double) height / image.getHeight());
        int w = Math.max(1, (int) (image.getWidth() * scale));
        int h = Math.max(1, (int) (image.getHeight() * scale));
        BufferedImage current = image;
        while (current.getWidth() / 2 > w && current.getHeight() / 2 > h) {
            current = scaled(current, current.getWidth() / 2, current.getHeight() / 2);
        }
        return scaled(current, w, h);
    }

    private static BufferedImage scaled(BufferedImage image, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, width, height, null);
        g.dispose();
        return result;
    }

    /** The large image. It follows the size of the window. */
    private static final class ImageView extends JComponent {
        private BufferedImage image;
        private BufferedImage fitted;
        private String message = "";

        void show(BufferedImage image, String message) {
            this.image = image;
            this.message = message;
            fitted = null;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(image == null ? Theme.FIELD_OFF : SCREEN);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            int width = getWidth() - 12;
            int height = getHeight() - 12;
            if (image == null) {
                g.setFont(Theme.font(Font.PLAIN, 16));
                g.setColor(Theme.MUTED);
                g.drawString(message, (getWidth() - g.getFontMetrics().stringWidth(message)) / 2, getHeight() / 2);
            } else if (width > 0 && height > 0) {
                if (fitted == null || fitted.getWidth() != width && fitted.getHeight() != height
                        || fitted.getWidth() > width || fitted.getHeight() > height) {
                    fitted = fit(image, width, height);
                }
                g.drawImage(fitted, (getWidth() - fitted.getWidth()) / 2, (getHeight() - fitted.getHeight()) / 2, null);
            }
            g.dispose();
        }
    }

    private static final class Thumbnail extends JButton {
        static final int WIDTH = 100;
        static final int HEIGHT = 75;

        private final BufferedImage small; // null for a video
        private final String name;
        private boolean marked;

        Thumbnail(BufferedImage small, String name) {
            this.small = small;
            this.name = name;
            setToolTipText(name);
            setPreferredSize(new Dimension(WIDTH + 6, HEIGHT + 6));
            setBorder(null);
            setContentAreaFilled(false);
            setFocusable(false); // the arrow keys belong to the whole window
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void mark(boolean marked) {
            this.marked = marked;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(marked ? Theme.ACCENT : getModel().isRollover() ? Theme.MUTED : Theme.LINE);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(SCREEN);
            g.fillRect(3, 3, WIDTH, HEIGHT);
            if (small == null) {
                Icons.of("play", 30, Color.WHITE).paintIcon(this, g, 3 + (WIDTH - 30) / 2, 12);
                ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setFont(Theme.font(Font.BOLD, 13));
                g.setColor(Color.WHITE);
                g.drawString(name, 3 + (WIDTH - g.getFontMetrics().stringWidth(name)) / 2, HEIGHT - 8);
                return;
            }
            g.drawImage(small, 3 + (WIDTH - small.getWidth()) / 2, 3 + (HEIGHT - small.getHeight()) / 2, null);
        }
    }

    // --- Findings ---

    private JPanel createFindingsPanel(String conclusion, String notes, String diagnosis, String suggestion) {
        JTextArea conclusionText = textArea(conclusion.isEmpty() ? "Không có kết luận" : conclusion);
        conclusionText.setFont(Theme.font(Font.BOLD, 18));
        conclusionText.setForeground(conclusion.isEmpty() ? Theme.MUTED : Theme.INK);
        conclusionText.setBorder(null);
        conclusionText.setOpaque(false);
        JPanel strip = new JPanel(new BorderLayout(0, 2)); // nearly every visit has one, so it is always visible
        strip.setBackground(HIGHLIGHT);
        strip.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 6, 0, 0, Theme.ACCENT),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        strip.add(Theme.label("KẾT LUẬN", Font.BOLD, 18, Theme.ACCENT), BorderLayout.NORTH);
        strip.add(conclusionText, BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT); // always in one row
        tabs.putClientProperty("JTabbedPane.tabInsets", new Insets(4, 12, 4, 12));
        tabs.putClientProperty("JTabbedPane.tabHeight", 40);
        tabs.setFocusable(false); // the arrow keys belong to the images
        String[] names = {"Nội dung", "Chẩn đoán", "Đề nghị"};
        JComponent[] contents = {notesPane(notes), textArea(diagnosis), textArea(suggestion)};
        boolean[] filled = {true, !diagnosis.isEmpty(), !suggestion.isEmpty()};
        for (int i = 0; i < names.length; i++) {
            JScrollPane scroll = new JScrollPane(contents[i], JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getVerticalScrollBar().setUnitIncrement(20);
            scroll.getHorizontalScrollBar().setUnitIncrement(20);
            tabs.addTab(names[i], null, scroll, filled[i] ? null : "Không có thông tin");
            tabs.setEnabledAt(i, filled[i]);
        }
        return Ui.whitePanel(strip, tabs);
    }

    private static JTextArea textArea(String text) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(Theme.CARD);
        area.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        area.setCaretPosition(0);
        return area;
    }

    private JComponent notesPane(String rtf) {
        if (text(rtf).isEmpty() || rtf.contains("\\cf0 null\\par")) {
            return textArea("Không có nội dung khám");
        }
        JTextPane pane = new JTextPane() {
            @Override
            public boolean getScrollableTracksViewportWidth() { // long lines are not broken, one can scroll to their end
                return getParent() == null || getUI().getPreferredSize(this).width <= getParent().getWidth();
            }
        };
        pane.setEditable(false);
        pane.setBackground(Theme.CARD);
        pane.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        pane.setContentType("text/rtf");
        try {
            pane.getEditorKit().read(new ByteArrayInputStream(rtf.getBytes()), pane.getDocument(), 0);
            pane.setCaretPosition(0);
            return pane;
        } catch (Exception e) {
            log.error("Could not show the findings of checkup {}", checkupId, e);
            return textArea("Không thể hiển thị nội dung khám (lỗi định dạng).");
        }
    }

    // --- Medicines and services ---

    private JPanel createOrdersPanel() {
        orders.setOpaque(false);
        JPanel body = Theme.transparent(new BorderLayout(0, 8));
        body.add(Theme.scroll(orders), BorderLayout.CENTER);
        JPanel total = Theme.transparent(new BorderLayout());
        total.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(8, 0, 0, 6)));
        total.add(title("Tổng cộng"), BorderLayout.WEST);
        total.add(totalCost, BorderLayout.EAST);
        body.add(total, BorderLayout.SOUTH);
        return Ui.whitePanel(title("Đơn thuốc và dịch vụ"), body);
    }

    private void handleGetOrderInfoResponse(GetOrderInfoByCheckupRes response) {
        if (!checkupId.equals(response.getCheckupId())) {
            return; // for the visit that is open in the form
        }
        SwingUtilities.invokeLater(() -> {
            ordersAnswered = true;
            medicinePrescription = response.getMedicinePrescription();
            servicePrescription = response.getServicePrescription();
            showOrders();
        });
    }

    private void showOrders() {
        orders.removeAll();
        double medicines = 0;
        double services = 0;
        List<JPanel> medicineRows = new ArrayList<>();
        List<JPanel> serviceRows = new ArrayList<>();
        for (String[] m : medicinePrescription == null ? new String[0][] : medicinePrescription) {
            if (m != null && m.length >= 10) {
                medicines += number(m[8]);
                medicineRows.add(orderRow(m[1], m[8], text(m[2]) + " " + text(m[3]) + priceOf(m[7]),
                        dose("Sáng", m[4]) + dose("Trưa", m[5]) + dose("Chiều", m[6]), m[9]));
            }
        }
        for (String[] s : servicePrescription == null ? new String[0][] : servicePrescription) {
            if (s != null && s.length >= 6) {
                services += number(s[4]);
                serviceRows.add(orderRow(s[1], s[4], "SL " + text(s[2]) + priceOf(s[3]), "", s[5]));
            }
        }
        addSection("Thuốc", medicineRows, medicines);
        addSection("Dịch vụ", serviceRows, services);
        if (medicineRows.isEmpty() && serviceRows.isEmpty()) {
            JLabel none = Theme.label(ordersAnswered ? "Không có thuốc hay dịch vụ" : "Đang tải...", Font.PLAIN, 15, Theme.MUTED);
            none.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
            orders.add(none);
        }
        totalCost.setText(ordersAnswered ? Ui.money(Math.round(medicines + services)) : "");
        orders.revalidate();
        orders.repaint();
    }

    private void addSection(String name, List<JPanel> rows, double cost) {
        if (rows.isEmpty()) {
            return;
        }
        JPanel heading = line(Theme.label(name + " (" + rows.size() + ")", Font.BOLD, 15, Theme.ACCENT),
                Theme.label(Ui.money(Math.round(cost)), Font.BOLD, 15, Theme.MUTED));
        heading.setBorder(BorderFactory.createEmptyBorder(orders.getComponentCount() == 0 ? 0 : 12, 0, 2, 0));
        orders.add(heading);
        rows.forEach(orders::add);
    }

    private static JPanel orderRow(String name, String cost, String amount, String doses, String note) {
        JLabel title = Theme.label(text(name), Font.BOLD, 15, Theme.INK);
        title.setToolTipText(text(name));
        JPanel row = Theme.transparent(null);
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(6, 0, 6, 0)));
        row.add(line(title, Theme.label(Ui.money(Math.round(number(cost))), Font.PLAIN, 15, Theme.INK)));
        String details = amount.trim() + doses;
        for (String detail : new String[] {details, text(note).isEmpty() ? "" : "Ghi chú: " + text(note)}) {
            if (!detail.isEmpty()) {
                JLabel label = Theme.label(detail, Font.PLAIN, 14, Theme.MUTED);
                label.setToolTipText(detail);
                row.add(line(label, null));
            }
        }
        return row;
    }

    /** One text line across the panel; a long text ends with "..." instead of pushing the amount out. */
    private static JPanel line(JLabel left, JLabel right) {
        JPanel line = Theme.transparent(new BorderLayout(12, 0));
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        line.add(left, BorderLayout.CENTER);
        if (right != null) {
            right.setHorizontalAlignment(SwingConstants.RIGHT);
            line.add(right, BorderLayout.EAST);
        }
        return line;
    }

    private static String priceOf(String price) {
        return number(price) == 0 ? "" : " × " + Ui.money(Math.round(number(price)));
    }

    private static String dose(String time, String amount) {
        return reading(amount).isEmpty() ? "" : "  ·  " + time + " " + text(amount);
    }

    private void showMissingAnswers() {
        if (!imagesAnswered) {
            imageView.show(null, "Máy chủ chưa gửi hình ảnh. Hãy đóng và mở lại.");
        }
        if (!ordersAnswered) {
            orders.removeAll();
            orders.add(Theme.label("Máy chủ chưa trả lời. Hãy đóng và mở lại.", Font.PLAIN, 15, Theme.MUTED));
            orders.revalidate();
            orders.repaint();
        }
    }

    /** As wide as the visible part, so only its height scrolls. */
    private static final class WidthOfView extends JPanel implements Scrollable {
        WidthOfView() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 20;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    // --- Values ---

    private static String text(String value) {
        return value == null || value.isBlank() || "null".equalsIgnoreCase(value.trim()) ? "" : value.trim();
    }

    /** A measured value, or "" if it was not taken: those are stored as 0 or 0/0. */
    public static String reading(String value) {
        String text = text(value);
        return text.matches("0*([.,]0*)?(/0*)?") ? "" : text;
    }

    private static String withUnit(String value, String unit) {
        return reading(value).isEmpty() ? "" : reading(value) + " " + unit;
    }

    private static double number(String value) {
        try {
            return Double.parseDouble(text(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Some dates come as text, others as milliseconds. */
    private static String date(String value) {
        String text = text(value);
        return text.matches("\\d{9,}") ? DateUtils.createVietnamDateFormat("dd/MM/yyyy").format(new Date(Long.parseLong(text)))
                : reading(text);
    }
}
