package BsK.client.ui.component.SummaryPage;

import BsK.client.ui.component.common.Theme;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.Scrollable;
import javax.swing.ToolTipManager;

/**
 * Rows of name, bar and value. Rows that do not fit are left out, so the most important ones come first;
 * inside a scroll pane all rows are shown.
 */
class BarList extends JComponent implements Scrollable {

    record Row(String name, long value, Color color) {}

    private static final int MIN_ROW = 24;
    private static final int MAX_ROW = 40;
    private static final int SCROLLED_ROW = 30;
    private static final Font PLAIN = Theme.font(Font.PLAIN, 15);
    private static final Font BOLD = Theme.font(Font.BOLD, 15);

    private final boolean showShare;
    private List<Row> rows = List.of();
    private long total;
    private String message = "";

    /** With showShare, bars and percentages are parts of the total; otherwise the longest bar is the largest value. */
    BarList(boolean showShare) {
        this.showShare = showShare;
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    /** The message is shown if there are no rows. */
    void show(List<Row> rows, long total, String message) {
        this.rows = rows;
        this.total = total;
        this.message = message;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(0, Math.max(1, rows.size()) * SCROLLED_ROW);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return SCROLLED_ROW;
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
        return getParent().getHeight() > getPreferredSize().height; // use the free space if everything fits
    }

    private int visibleRows() {
        return Math.min(rows.size(), Math.max(1, getHeight() / MIN_ROW));
    }

    private int rowHeight() {
        return Math.min(MAX_ROW, getHeight() / visibleRows());
    }

    private String valueText(Row row) {
        return Ui.number(row.value()) + (showShare ? " (" + Ui.percent(row.value(), total) + ")" : "");
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        if (rows.isEmpty() || getHeight() < MIN_ROW) {
            return null;
        }
        int index = e.getY() / rowHeight();
        return index < visibleRows() ? rows.get(index).name() + ": " + valueText(rows.get(index)) : null;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(PLAIN);
        if (rows.isEmpty()) {
            g.setColor(Theme.MUTED);
            g.drawString(message, 0, g.getFontMetrics().getAscent() + 4);
            g.dispose();
            return;
        }
        FontMetrics fm = g.getFontMetrics();
        FontMetrics boldMetrics = g.getFontMetrics(BOLD);
        List<Row> visible = rows.subList(0, visibleRows());
        int nameWidth = Math.min(getWidth() * 45 / 100,
                visible.stream().mapToInt(r -> fm.stringWidth(r.name())).max().orElse(0));
        int valueWidth = visible.stream().mapToInt(r -> boldMetrics.stringWidth(valueText(r))).max().orElse(0);
        int barX = nameWidth + 12;
        int barWidth = Math.max(0, getWidth() - barX - valueWidth - 12);
        long full = showShare ? total : visible.stream().mapToLong(Row::value).max().orElse(0);

        for (int i = 0; i < visible.size(); i++) {
            Row row = visible.get(i);
            int middle = rowHeight() * i + rowHeight() / 2;
            int baseline = middle + fm.getAscent() / 2 - 2;
            g.setColor(Theme.INK);
            g.setFont(PLAIN);
            g.drawString(shorten(row.name(), fm, nameWidth), 0, baseline);
            g.setFont(BOLD);
            g.drawString(valueText(row), getWidth() - boldMetrics.stringWidth(valueText(row)), baseline);
            g.setColor(Theme.LINE);
            g.fillRoundRect(barX, middle - 5, barWidth, 10, 10, 10);
            g.setColor(row.color());
            g.fillRoundRect(barX, middle - 5, full == 0 ? 0 : (int) Math.round((double) barWidth * row.value() / full), 10, 10, 10);
        }
        g.dispose();
    }

    private static String shorten(String text, FontMetrics fm, int width) {
        if (fm.stringWidth(text) <= width) {
            return text;
        }
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end) + "…") > width) {
            end--;
        }
        return text.substring(0, end).stripTrailing() + "…";
    }
}
