package BsK.client.ui.component.common;

import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.BasicGraphicsUtils;

/**
 * Makes a panel look like a white card with round corners, with its title inside at the top. It replaces the old
 * titled frames, so the layout of the panels stays as it was. The panel must not be opaque.
 */
public final class CardBorder extends AbstractBorder {
    private static final int RADIUS = 14;
    private static final Font TITLE = Theme.font(Font.BOLD, 17);

    private final String title;
    private final int space; // between the edge and the contents

    public CardBorder(String title) {
        this(title, Theme.isLowScreen() ? 8 : 12);
    }

    public CardBorder(String title, int space) {
        this.title = title;
        this.space = space;
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        int top = title == null ? space : space + c.getFontMetrics(TITLE).getHeight() + space / 2;
        insets.set(top, space, space, space);
        return insets;
    }

    @Override
    public void paintBorder(Component c, Graphics graphics, int x, int y, int width, int height) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Theme.CARD);
        g.fill(new RoundRectangle2D.Float(x, y, width, height, 2 * RADIUS, 2 * RADIUS));
        g.setColor(Theme.LINE);
        g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1, height - 1, 2 * RADIUS, 2 * RADIUS));
        if (title != null) {
            FontMetrics metrics = c.getFontMetrics(TITLE);
            g.setColor(Theme.ACCENT);
            g.fill(new RoundRectangle2D.Float(x + space, y + space + 3, 5, metrics.getHeight() - 6, 5, 5));
            g.setColor(Theme.INK);
            g.setFont(TITLE);
            BasicGraphicsUtils.drawString((JComponent) c, g, title, x + space + 13, y + space + metrics.getAscent());
        }
        g.dispose();
    }
}
