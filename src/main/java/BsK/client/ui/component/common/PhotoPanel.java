package BsK.client.ui.component.common;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

/** The photo behind the start, login and register pages, dark enough for what stands on it. */
public final class PhotoPanel extends JPanel {
    private static final Color TINT = new Color(13, 31, 66, 185);

    private BufferedImage scaled; // for the present size, as it is drawn at every blink of a cursor above it

    public PhotoPanel() {
        super(new GridBagLayout());
        setBackground(new Color(13, 31, 66));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (scaled == null || scaled.getWidth() != getWidth() || scaled.getHeight() != getHeight()) {
            scaled = scale();
        }
        g.drawImage(scaled, 0, 0, null);
    }

    /** Fills the panel; what does not fit is cut off instead of squeezed. */
    private BufferedImage scale() {
        BufferedImage result = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        Image photo = Assets.background();
        if (photo != null) {
            double factor = Math.max((double) getWidth() / photo.getWidth(null), (double) getHeight() / photo.getHeight(null));
            int width = (int) Math.ceil(photo.getWidth(null) * factor);
            int height = (int) Math.ceil(photo.getHeight(null) * factor);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(photo, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
        }
        g.setColor(photo == null ? getBackground() : TINT);
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
        return result;
    }
}
