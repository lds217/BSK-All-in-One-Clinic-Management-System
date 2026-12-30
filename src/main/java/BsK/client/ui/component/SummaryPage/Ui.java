package BsK.client.ui.component.SummaryPage;

import BsK.client.ui.component.common.RoundedButtonUI;
import BsK.client.ui.component.common.RoundedPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;

/** Colours, number formats and small components shared by the report page and the history window. */
public final class Ui {

    public static final Color INK = new Color(31, 41, 55);
    public static final Color MUTED = new Color(107, 114, 128);
    public static final Color LINE = new Color(229, 231, 235);
    public static final Color ACCENT = new Color(59, 130, 246);
    public static final Color UNSELECTED = new Color(226, 232, 240);
    static final Color PURPLE = new Color(139, 92, 246);
    static final Color GREEN = new Color(16, 185, 129);
    static final Color ORANGE = new Color(245, 158, 11);

    private static final Color GRIP = new Color(148, 163, 184);

    private Ui() {
    }

    static String number(long value) {
        return String.format(Locale.GERMANY, "%,d", value); // 21.572, as in Vietnamese
    }

    public static String money(long value) {
        return number(value) + " đ";
    }

    /** Short form for the chart: 1,5 tr = 1.500.000. */
    static String shortMoney(long value) {
        String text = value >= 1_000_000_000 ? String.format(Locale.GERMANY, "%.1f tỷ", value / 1e9)
                : value >= 1_000_000 ? String.format(Locale.GERMANY, "%.1f tr", value / 1e6)
                : value >= 1_000 ? String.format(Locale.GERMANY, "%.0f k", value / 1e3) : String.valueOf(value);
        return text.replace(",0 ", " ");
    }

    static String percent(long part, long total) {
        return (total == 0 ? 0 : Math.round(100.0 * part / total)) + "%";
    }

    public static Font font(int style, int size) {
        return new Font("Segoe UI", style, size);
    }

    public static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    public static JButton button(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setUI(new RoundedButtonUI(background, foreground, 10));
        button.setFont(font(Font.BOLD, 13));
        button.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        return button;
    }

    public static void setSelected(JButton button, boolean selected) {
        button.setBackground(selected ? ACCENT : UNSELECTED);
        button.setForeground(selected ? Color.WHITE : INK);
    }

    public static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public static JPanel whitePanel(JComponent header, JComponent body) {
        RoundedPanel panel = new RoundedPanel(15, Color.WHITE, false);
        panel.setLayout(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        panel.add(header, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);
        // The layout weights alone decide the size, whatever the contents would like to have.
        panel.setPreferredSize(new Dimension(0, 0));
        panel.setMinimumSize(new Dimension(0, 0));
        return panel;
    }

    public static JPanel whitePanel(String title, JComponent body) {
        return whitePanel(label(title, Font.BOLD, 18, INK), body);
    }

    /** Two parts with a divider between them that can be dragged. The weight is the first part's share of the space. */
    public static JSplitPane split(int orientation, JComponent first, JComponent second, double weight) {
        JSplitPane split = new JSplitPane(orientation, true, first, second);
        split.setUI(new BasicSplitPaneUI() {
            @Override
            public BasicSplitPaneDivider createDefaultDivider() {
                return new BasicSplitPaneDivider(this) {
                    @Override
                    public void paint(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(GRIP);
                        boolean upright = orientation == JSplitPane.HORIZONTAL_SPLIT;
                        int width = upright ? 4 : 40;
                        int height = upright ? 40 : 4;
                        g.fillRoundRect((getWidth() - width) / 2, (getHeight() - height) / 2, width, height, 4, 4);
                        g.dispose();
                    }
                };
            }
        });
        split.setDividerSize(16);
        split.setBorder(null);
        split.setOpaque(false);
        split.setResizeWeight(weight);
        return split;
    }

    /** Lets a component scroll without a frame or background of its own. */
    public static JScrollPane scroll(JComponent content) {
        JScrollPane scroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setViewportBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6)); // keeps text off the scroll bar
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        return scroll;
    }

    /** Coloured tile with one number and a line of explanation. */
    static final class Card extends RoundedPanel {
        private final JLabel value = label("--", Font.BOLD, 30, INK);
        private final JLabel note = label(" ", Font.PLAIN, 12, INK);

        Card(String title, Color color) {
            super(15, color, true);
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
            value.setHorizontalAlignment(SwingConstants.CENTER);
            note.setHorizontalAlignment(SwingConstants.CENTER);
            add(label(title, Font.BOLD, 14, INK), BorderLayout.NORTH);
            add(value, BorderLayout.CENTER);
            add(note, BorderLayout.SOUTH);
        }

        void set(String value, String note) {
            this.value.setText(value);
            this.note.setText(note.isEmpty() ? " " : note);
        }
    }
}
