package BsK.client.ui.component.common;

import lombok.extern.slf4j.Slf4j;

import javax.swing.ImageIcon;
import java.awt.Image;
import java.net.URL;

/**
 * Loads the UI images from {@code src/main/resources/assets}. They are packaged inside bsk.jar, so they
 * reach the clinic PCs with every update and do not depend on the working directory.
 */
@Slf4j
public final class Assets {

    private static Image background;

    private Assets() {}

    /** Icon from {@code assets/icon} in its original size, or null if it does not exist. */
    public static ImageIcon icon(String fileName) {
        return load("/assets/icon/" + fileName);
    }

    /** Icon from {@code assets/icon} scaled to size x size, or null if it does not exist. */
    public static ImageIcon icon(String fileName, int size) {
        ImageIcon icon = icon(fileName);
        return icon == null ? null
                : new ImageIcon(icon.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH));
    }

    /** Background of the landing, login and register pages (loaded once, as it is drawn on every repaint). */
    public static synchronized Image background() {
        if (background == null) {
            ImageIcon icon = load("/assets/img/landingpagebg.jpeg");
            background = icon == null ? null : icon.getImage();
        }
        return background;
    }

    private static ImageIcon load(String path) {
        URL url = Assets.class.getResource(path);
        if (url == null) {
            log.warn("Image not found in the application: {}", path);
            return null;
        }
        return new ImageIcon(url);
    }
}
