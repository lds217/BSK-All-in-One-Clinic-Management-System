package BsK.client.ui.component.common;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

/** Shows the state of a visit as a coloured label, e.g. blue for "ĐANG KHÁM". */
public final class StatusCell extends DefaultTableCellRenderer {
    private static final int LEFT = 8;
    private static final int PADDING = 11;

    private Color fill;
    private int height;

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
        super.getTableCellRendererComponent(table, value, selected, false, row, column);
        fill = switch (getText()) {
            case "ĐÃ KHÁM" -> Theme.GREEN;
            case "ĐANG KHÁM" -> Theme.ACCENT;
            case "CHỜ KHÁM" -> Theme.ORANGE;
            default -> null;
        };
        if (fill != null) {
            int size = Math.max(14, table.getFont().getSize() - 3);
            height = size + 12;
            setFont(Theme.font(Font.BOLD, size));
            setForeground(Theme.textOn(fill));
            setBorder(BorderFactory.createEmptyBorder(0, LEFT + PADDING, 0, 0));
        }
        return this;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (fill != null) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = Math.min(getWidth() - LEFT - 2, getFontMetrics(getFont()).stringWidth(getText()) + 2 * PADDING);
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Float(LEFT, (getHeight() - height) / 2f, width, height, height, height));
            g.dispose();
        }
        super.paintComponent(graphics);
    }

    @Override
    public boolean isOpaque() {
        return fill == null && super.isOpaque();
    }
}
