package BsK.client.ui.component.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;

/** Paints a filled button with round corners: its icon, its text and, if it has one, the key that does the same. */
public class RoundedButtonUI extends BasicButtonUI {

    /** Client property with the name of a key, e.g. "F8". It is drawn as a small white key. */
    public static final String SHORTCUT = "BsK.shortcut";

    private static final Color OFF = new Color(222, 228, 237);
    private static final Color OFF_TEXT = new Color(84, 98, 120);
    private static final Color KEY_TEXT = new Color(31, 41, 55);
    private static final Color KEY_ON_WHITE = new Color(211, 221, 236);
    private static final Color FOCUS = new Color(29, 95, 204);
    private static final int KEY_GAP = 10;

    private final int cornerRadius;
    private final Color backgroundColor;
    private final Color foregroundColor;
    private final Color borderColor;
    private FocusListener focusListener;
    private boolean reachedByKey; // only then the button shows that it has the focus

    public RoundedButtonUI(Color backgroundColor, Color foregroundColor, int cornerRadius) {
        this(backgroundColor, foregroundColor, null, cornerRadius);
    }

    public RoundedButtonUI(Color backgroundColor, Color foregroundColor, Color borderColor, int cornerRadius) {
        this.backgroundColor = backgroundColor;
        this.foregroundColor = foregroundColor;
        this.borderColor = borderColor;
        this.cornerRadius = cornerRadius;
    }

    /** The colour mixed with black. */
    public static Color shade(Color color, float black) {
        return new Color(Math.round(color.getRed() * (1 - black)), Math.round(color.getGreen() * (1 - black)),
                Math.round(color.getBlue() * (1 - black)), color.getAlpha());
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        AbstractButton button = (AbstractButton) c;
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setBorderPainted(false);
        button.setBackground(backgroundColor);
        button.setForeground(foregroundColor);
        button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        button.setIconTextGap(8);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void installListeners(AbstractButton button) {
        super.installListeners(button);
        focusListener = new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (e.getCause() != FocusEvent.Cause.ACTIVATION) { // when the window comes back, nothing changes
                    reachedByKey = e.getCause() != FocusEvent.Cause.MOUSE_EVENT;
                }
            }
        };
        button.addFocusListener(focusListener);
    }

    @Override
    protected void uninstallListeners(AbstractButton button) {
        super.uninstallListeners(button);
        button.removeFocusListener(focusListener);
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        Dimension size = super.getPreferredSize(c);
        AbstractButton button = (AbstractButton) c;
        if (size != null && hasKeyBesideText(button)) {
            size.width += keyWidth(button) + KEY_GAP;
        }
        return size;
    }

    @Override
    public void paint(Graphics graphics, JComponent c) {
        AbstractButton button = (AbstractButton) c;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        int width = button.getWidth();
        int height = button.getHeight();
        paintSurface(g, button, width, height);

        Insets insets = button.getInsets();
        Rectangle space = new Rectangle(insets.left, insets.top, width - insets.left - insets.right, height - insets.top - insets.bottom);
        String key = key(button);
        if (key != null) {
            int keyWidth = keyWidth(button);
            if (hasKeyBesideText(button)) {
                space.width -= keyWidth + KEY_GAP;
                paintKey(g, button, key, space.x + space.width + KEY_GAP, (height - keyHeight(button)) / 2, keyWidth);
            } else {
                paintKey(g, button, key, width - keyWidth - 6, 6, keyWidth);
            }
        }
        paintContent(g, button, space);
        g.dispose();
    }

    private void paintSurface(Graphics2D g, AbstractButton button, int width, int height) {
        ButtonModel model = button.getModel();
        Color fill = button.getBackground();
        if (!button.isEnabled()) {
            fill = OFF;
        } else if (fill.getAlpha() == 0) {
            fill = model.isRollover() ? new Color(255, 255, 255, 50) : null;
        } else if (model.isArmed() && model.isPressed()) {
            fill = shade(fill, isLight(fill) ? 0.14f : 0.3f);
        } else if (model.isRollover()) {
            fill = shade(fill, isLight(fill) ? 0.06f : 0.16f);
        }
        float round = 2f * cornerRadius;
        if (fill != null) {
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Float(0, 0, width, height, round, round));
        }
        if (borderColor != null && button.isEnabled()) {
            g.setColor(borderColor);
            g.setStroke(new BasicStroke(1.5f));
            g.draw(new RoundRectangle2D.Float(0.75f, 0.75f, width - 1.5f, height - 1.5f, round - 1.5f, round - 1.5f));
        }
        if (button.isFocusOwner() && reachedByKey) {
            g.setColor(isLight(button.getBackground()) ? FOCUS : Color.WHITE);
            g.setStroke(new BasicStroke(2f));
            g.draw(new RoundRectangle2D.Float(3, 3, width - 6, height - 6, round - 6, round - 6));
        }
    }

    private void paintContent(Graphics2D g, AbstractButton button, Rectangle space) {
        FontMetrics metrics = button.getFontMetrics(button.getFont());
        Icon icon = iconToPaint(button);
        Rectangle iconSpace = new Rectangle();
        Rectangle textSpace = new Rectangle();
        String text = button.getText() == null ? "" : button.getText();
        text = SwingUtilities.layoutCompoundLabel(button, metrics, text, icon, button.getVerticalAlignment(), button.getHorizontalAlignment(),
                button.getVerticalTextPosition(), button.getHorizontalTextPosition(), space, iconSpace, textSpace,
                text.isEmpty() ? 0 : button.getIconTextGap());
        if (icon != null) {
            icon.paintIcon(button, g, iconSpace.x, iconSpace.y);
        }
        g.setFont(button.getFont());
        g.setColor(button.isEnabled() ? button.getForeground() : OFF_TEXT);
        View html = (View) button.getClientProperty(BasicHTML.propertyKey);
        if (html != null) {
            html.paint(g, textSpace);
        } else if (!text.isEmpty()) {
            BasicGraphicsUtils.drawString(button, g, text, textSpace.x, textSpace.y + metrics.getAscent());
        }
    }

    private static Icon iconToPaint(AbstractButton button) {
        Icon icon = button.getIcon();
        if (icon == null || button.isEnabled()) {
            return icon;
        }
        return icon instanceof Icons.Tinted tinted ? tinted.in(OFF_TEXT) : button.getDisabledIcon();
    }

    // ----- The small key -----

    private static String key(AbstractButton button) {
        return (String) button.getClientProperty(SHORTCUT);
    }

    private static boolean hasKeyBesideText(AbstractButton button) {
        return key(button) != null && !(button.getIcon() != null && button.getVerticalTextPosition() == SwingConstants.BOTTOM);
    }

    private static Font keyFont(AbstractButton button) {
        return button.getFont().deriveFont(Font.BOLD, 13f);
    }

    private static int keyWidth(AbstractButton button) {
        return button.getFontMetrics(keyFont(button)).stringWidth(key(button)) + 12;
    }

    private static int keyHeight(AbstractButton button) {
        return button.getFontMetrics(keyFont(button)).getHeight() + 2;
    }

    private static void paintKey(Graphics2D g, AbstractButton button, String key, int x, int y, int width) {
        Font font = keyFont(button);
        FontMetrics metrics = button.getFontMetrics(font);
        Color fill = Color.WHITE.equals(button.getBackground()) && button.isEnabled() ? KEY_ON_WHITE : Color.WHITE;
        g.setColor(new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), button.isEnabled() ? 235 : 170));
        g.fill(new RoundRectangle2D.Float(x, y, width, keyHeight(button), 9, 9));
        g.setColor(button.isEnabled() ? KEY_TEXT : OFF_TEXT);
        g.setFont(font);
        BasicGraphicsUtils.drawString(button, g, key, x + (width - metrics.stringWidth(key)) / 2f, y + 1 + metrics.getAscent());
    }

    /** Too light for white text. */
    static boolean isLight(Color color) {
        return color.getRed() * 0.3 + color.getGreen() * 0.59 + color.getBlue() * 0.11 > 150;
    }
}
