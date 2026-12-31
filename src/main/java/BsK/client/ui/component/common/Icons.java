package BsK.client.ui.component.common;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import lombok.extern.slf4j.Slf4j;

/**
 * The icons of the buttons in any size and colour, sharp on every screen. They are the line drawings of assets/icon:
 * each is a picture (medicine.png) or a line of lines.txt.
 */
@Slf4j
public final class Icons {
    private static final String FOLDER = "/assets/icon/";
    private static final int GRID = 24; // the drawings of lines.txt are 24 x 24
    private static final Map<String, Path2D> LINES = readLines();
    private static final Map<String, Image> PICTURES = new ConcurrentHashMap<>(); // in the sizes and colours already used

    private Icons() {
    }

    public static Tinted of(String name, int size, Color color) {
        return new Tinted(name, size, color);
    }

    /** An icon in one colour. */
    public record Tinted(String name, int size, Color color) implements Icon {

        /** The same icon in another colour. */
        public Tinted in(Color other) {
            return new Tinted(name, size, other);
        }

        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            Path2D lines = LINES.get(name);
            if (lines != null) {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g.translate(x, y);
                g.scale(size / (double) GRID, size / (double) GRID);
                g.setColor(color);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(lines);
            } else {
                int pixels = Math.max(1, (int) Math.round(size * g.getTransform().getScaleX()));
                Image picture = PICTURES.computeIfAbsent(name + pixels + color, key -> picture(name, pixels, color));
                g.drawImage(picture, x, y, size, size, null);
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }

    /** The picture without its empty edges, scaled and in this colour. */
    private static Image picture(String name, int size, Color color) {
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        URL url = Icons.class.getResource(FOLDER + name + ".png");
        if (url == null) {
            log.warn("Icon not found in the application: {}", name);
            return result;
        }
        try {
            BufferedImage original = ImageIO.read(url);
            Rectangle drawn = drawnPart(original);
            double scale = (double) size / Math.max(drawn.width, drawn.height);
            int width = Math.max(1, (int) Math.round(drawn.width * scale));
            int height = Math.max(1, (int) Math.round(drawn.height * scale));
            Image small = new ImageIcon(original.getSubimage(drawn.x, drawn.y, drawn.width, drawn.height)
                    .getScaledInstance(width, height, Image.SCALE_SMOOTH)).getImage();
            Graphics2D g = result.createGraphics();
            g.drawImage(small, (size - width) / 2, (size - height) / 2, null);
            g.setComposite(AlphaComposite.SrcIn);
            g.setColor(color);
            g.fillRect(0, 0, size, size);
            g.dispose();
        } catch (IOException e) {
            log.warn("Icon cannot be read: {}", name, e);
        }
        return result;
    }

    private static Rectangle drawnPart(BufferedImage image) {
        Rectangle part = null;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) >>> 24 > 40) {
                    if (part == null) {
                        part = new Rectangle(x, y, 1, 1);
                    } else {
                        part.add(new Rectangle(x, y, 1, 1));
                    }
                }
            }
        }
        return part == null ? new Rectangle(image.getWidth(), image.getHeight()) : part;
    }

    /** One drawing in each line: its name, "=", and the commands M, L, C and Z of SVG with absolute numbers. */
    private static Map<String, Path2D> readLines() {
        Map<String, Path2D> drawings = new HashMap<>();
        try (InputStream in = Icons.class.getResourceAsStream(FOLDER + "lines.txt")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                int equals = line.indexOf('=');
                if (equals > 0 && !line.startsWith("#")) {
                    drawings.put(line.substring(0, equals), path(new StringTokenizer(line.substring(equals + 1))));
                }
            }
        } catch (IOException e) {
            log.warn("The line icons cannot be read", e);
        }
        return drawings;
    }

    private static Path2D path(StringTokenizer parts) {
        Path2D path = new Path2D.Double();
        while (parts.hasMoreTokens()) {
            switch (parts.nextToken()) {
                case "M" -> path.moveTo(next(parts), next(parts));
                case "L" -> path.lineTo(next(parts), next(parts));
                case "C" -> path.curveTo(next(parts), next(parts), next(parts), next(parts), next(parts), next(parts));
                default -> path.closePath();
            }
        }
        return path;
    }

    private static double next(StringTokenizer parts) {
        return Double.parseDouble(parts.nextToken());
    }
}
