package BsK.client.ui.component.SummaryPage;

import BsK.client.ui.component.common.Theme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.List;
import java.util.function.LongFunction;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.ToolTipManager;

/** Column chart over time. Each column may be a stack of several series. */
class ColumnChart extends JComponent {

    record Series(String name, Color color) {}

    /** One value per series. */
    record Column(String label, String fullLabel, long[] values) {
        long total() {
            return Arrays.stream(values).sum();
        }
    }

    private static final int MAX_BAR = 36;
    private static final int LEFT = 62;
    private static final int TOP = 24;
    private static final int BOTTOM = 26;

    private final List<Series> series;
    private final LongFunction<String> shortFormat;
    private final LongFunction<String> fullFormat;
    private List<Column> columns = List.of();
    private String message = "";

    ColumnChart(LongFunction<String> shortFormat, LongFunction<String> fullFormat, Series... series) {
        this.series = List.of(series);
        this.shortFormat = shortFormat;
        this.fullFormat = fullFormat;
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    /** The message is shown instead of the chart if all values are zero. */
    void show(List<Column> columns, String message) {
        this.columns = columns;
        this.message = message;
        repaint();
    }

    JPanel legend() {
        JPanel legend = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 14, 4));
        for (Series s : series) {
            JLabel item = Theme.label(s.name(), Font.PLAIN, 15, Theme.INK);
            item.setIcon(new Swatch(s.color()));
            legend.add(item);
        }
        return legend;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        if (max() == 0 || e.getX() < LEFT || e.getX() >= getWidth()) {
            return null;
        }
        Column c = columns.get(Math.min(columns.size() - 1, (int) ((e.getX() - LEFT) / slot())));
        StringBuilder text = new StringBuilder("<html><b>" + c.fullLabel() + ": " + fullFormat.apply(c.total()) + "</b>");
        for (int i = 0; series.size() > 1 && i < series.size(); i++) {
            text.append("<br>").append(series.get(i).name()).append(": ").append(fullFormat.apply(c.values()[i]));
        }
        return text + "</html>";
    }

    private double slot() {
        return (getWidth() - LEFT) / (double) columns.size();
    }

    private long max() {
        return columns.stream().mapToLong(Column::total).max().orElse(0);
    }

    /** Smallest of 1, 2, 5, 10, 20, 50... that needs at most four steps. */
    private static long gridStep(long max) {
        for (long power = 1; ; power *= 10) {
            for (int factor : new int[] {1, 2, 5}) {
                if (max <= 4 * factor * power) {
                    return factor * power;
                }
            }
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        long max = max();
        if (max == 0) {
            g.setFont(Theme.font(Font.PLAIN, 16));
            g.setColor(Theme.MUTED);
            centered(g, message, getWidth() / 2.0, getHeight() / 2);
            g.dispose();
            return;
        }

        g.setFont(Theme.font(Font.PLAIN, 13));
        FontMetrics fm = g.getFontMetrics();
        long step = gridStep(max);
        long top = (max + step - 1) / step * step;
        int base = getHeight() - BOTTOM;
        double scale = (base - TOP) / (double) top;

        g.setStroke(new BasicStroke(1));
        for (long value = 0; value <= top; value += step) {
            int y = (int) Math.round(base - value * scale);
            g.setColor(Theme.LINE);
            g.drawLine(LEFT, y, getWidth(), y);
            g.setColor(Theme.MUTED);
            String text = shortFormat.apply(value);
            g.drawString(text, LEFT - 8 - fm.stringWidth(text), y + fm.getAscent() / 2 - 1);
        }

        double slot = slot();
        double bar = Math.min(MAX_BAR, slot * 0.7);
        int labelWidth = columns.stream().mapToInt(c -> fm.stringWidth(c.label())).max().orElse(0) + 8;
        int every = (int) Math.ceil(labelWidth / slot);
        int totalWidth = columns.stream().mapToInt(c -> fm.stringWidth(shortFormat.apply(c.total()))).max().orElse(0);
        for (int i = 0; i < columns.size(); i++) {
            Column column = columns.get(i);
            double middle = LEFT + slot * (i + 0.5);
            double y = paintBar(g, column, middle - bar / 2, base, bar, scale);
            if (i % every == 0) {
                g.setColor(Theme.MUTED);
                centered(g, column.label(), middle, base + fm.getAscent() + 5);
            }
            if (column.total() > 0 && totalWidth + 4 <= slot) { // all columns or none
                g.setColor(Theme.INK);
                centered(g, shortFormat.apply(column.total()), middle, (int) y - 5);
            }
        }
        g.dispose();
    }

    /** Draws the series on top of each other and returns the top of the column. */
    private double paintBar(Graphics2D g, Column column, double x, double base, double width, double scale) {
        double top = base - column.total() * scale;
        Shape oldClip = g.getClip();
        // Rounded at the top only: the lower corners lie below the base line and are cut off.
        g.clip(new Rectangle2D.Double(x, top, width, base - top));
        g.clip(new RoundRectangle2D.Double(x, top, width, base - top + 8, 8, 8));
        double y = base;
        for (int i = 0; i < series.size(); i++) {
            double height = column.values()[i] * scale;
            if (height > 0) {
                double gap = y < base && height > 3 ? 2 : 0; // white line between two series
                g.setColor(series.get(i).color());
                g.fill(new Rectangle2D.Double(x, y - height, width, height - gap));
                y -= height;
            }
        }
        g.setClip(oldClip);
        return top;
    }

    private static void centered(Graphics2D g, String text, double middle, int y) {
        g.drawString(text, (float) (middle - g.getFontMetrics().stringWidth(text) / 2.0), y);
    }

    private record Swatch(Color color) implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(color);
            g.fillRect(x, y, getIconWidth(), getIconHeight());
        }

        @Override
        public int getIconWidth() {
            return 14;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }
    }
}
