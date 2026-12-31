package BsK.client.ui.component.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.plaf.UIResource;

/** A check box that is large enough to see and to hit. */
final class CheckIcon implements Icon, UIResource {
    private static final int SIZE = 22;

    @Override
    public void paintIcon(Component c, Graphics graphics, int x, int y) {
        AbstractButton box = (AbstractButton) c;
        boolean on = box.isEnabled();
        boolean active = on && (box.isFocusOwner() || box.getModel().isRollover());
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        boolean checked = box.isSelected();
        g.setColor(!on ? checked ? Theme.FIELD_LINE : Theme.FIELD_OFF : checked ? Theme.ACCENT : Color.WHITE);
        g.fill(new RoundRectangle2D.Float(x + 1, y + 1, SIZE - 2, SIZE - 2, 10, 10));
        g.setColor(active ? RoundedButtonUI.shade(Theme.ACCENT, 0.2f) : checked && on ? Theme.ACCENT : on ? Theme.FIELD_LINE : Theme.LINE);
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Float(x + 1.5f, y + 1.5f, SIZE - 3, SIZE - 3, 9, 9));
        if (checked) {
            Path2D tick = new Path2D.Float();
            tick.moveTo(x + 6, y + 11.5);
            tick.lineTo(x + 9.7, y + 15);
            tick.lineTo(x + 16, y + 7.5);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(tick);
        }
        g.dispose();
    }

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }
}
