package BsK.client.ui.component.common;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/** A panel with round corners, filled with its background colour. White ones also get a thin line around them. */
public class RoundedPanel extends JPanel {
    private static final Color LINE = new Color(211, 218, 229);

    private final int cornerRadius;

    public RoundedPanel(int radius, Color fillColor) {
        this.cornerRadius = radius;
        setBackground(fillColor);
        setOpaque(false); // the parent shows around the corners
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        float round = 2f * cornerRadius;
        g.setColor(getBackground());
        g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), round, round));
        if (Color.WHITE.equals(getBackground())) {
            g.setColor(LINE);
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, round, round));
        }
        g.dispose();
    }
}
