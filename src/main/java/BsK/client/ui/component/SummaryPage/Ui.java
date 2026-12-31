package BsK.client.ui.component.SummaryPage;

import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.RoundedButtonUI;
import BsK.client.ui.component.common.RoundedPanel;
import BsK.client.ui.component.common.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;

/** Number formats and small components shared by the report page, the history window and the prenatal form. */
public final class Ui {

    private static final Color NOT_CHOSEN = new Color(226, 232, 240);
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

    /** One of several buttons of which one is chosen: gray until {@link #setSelected} makes it blue. */
    public static JButton choice(String text) {
        JButton button = new JButton(text);
        button.setUI(new RoundedButtonUI(NOT_CHOSEN, Theme.INK, 9));
        button.setFont(Theme.font(Font.BOLD, 15));
        button.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        return button;
    }

    /** The same with one of the {@link Icons} instead of a text. */
    public static JButton iconChoice(String icon) {
        JButton button = Theme.icon(choice(""), icon, 20);
        button.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        return button;
    }

    public static void setSelected(JButton button, boolean selected) {
        button.setBackground(selected ? Theme.ACCENT : NOT_CHOSEN);
        button.setForeground(selected ? Color.WHITE : Theme.INK);
        if (button.getIcon() instanceof Icons.Tinted icon) {
            button.setIcon(icon.in(button.getForeground()));
        }
    }

    public static JPanel whitePanel(JComponent header, JComponent body) {
        JPanel panel = whitePanel((String) null, body);
        panel.add(header, BorderLayout.NORTH);
        return panel;
    }

    public static JPanel whitePanel(String title, JComponent body) {
        JPanel panel = Theme.card(new JPanel(new BorderLayout(0, 8)), title);
        panel.add(body, BorderLayout.CENTER);
        // The layout weights alone decide the size, whatever the contents would like to have.
        panel.setPreferredSize(new Dimension(0, 0));
        panel.setMinimumSize(new Dimension(0, 0));
        return panel;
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

    /** White tile with one number and a line of explanation. Its colour is seen on the left and behind the icon. */
    static final class Card extends RoundedPanel {
        private static final int STRIP = 8;

        private final Color color;
        private final JLabel value = Theme.label("--", Font.BOLD, 30, Theme.INK);
        private final JLabel note = Theme.label(" ", Font.PLAIN, 14, Theme.MUTED);

        Card(String title, String icon, Color color) {
            super(14, Theme.CARD);
            this.color = color;
            RoundedPanel iconSquare = new RoundedPanel(10, color);
            iconSquare.setLayout(new BorderLayout());
            iconSquare.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            iconSquare.add(new JLabel(Icons.of(icon, 26, Theme.textOn(color))));
            JPanel corner = Theme.transparent(new BorderLayout());
            corner.add(iconSquare, BorderLayout.NORTH);
            JPanel texts = Theme.transparent(new BorderLayout());
            texts.add(Theme.label(title, Font.BOLD, 15, Theme.MUTED), BorderLayout.NORTH);
            texts.add(value, BorderLayout.CENTER);

            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(10, STRIP + 14, 10, 12));
            add(texts, BorderLayout.CENTER);
            add(corner, BorderLayout.EAST);
            add(note, BorderLayout.SOUTH);
        }

        void set(String value, String note) {
            this.value.setText(value);
            this.note.setText(note.isEmpty() ? " " : note);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.clipRect(0, 0, STRIP, getHeight());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
            g.dispose();
        }
    }
}
