package BsK.client.ui.component.common;

import com.formdev.flatlaf.ui.FlatTabbedPaneUI;
import com.formdev.flatlaf.ui.FlatUIUtils;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;

/** Tabs that look like the tabs of folders: each has an outline, and the open one is filled with blue. */
public class TabsUI extends FlatTabbedPaneUI {
    private static final int GAP = 6; // between two tabs
    private static final int LOWER = 3; // a tab that is not open is this much lower
    private static final int ARC = 14;

    public static ComponentUI createUI(JComponent pane) {
        return new TabsUI();
    }

    @Override
    protected void paintTabBackground(Graphics graphics, int placement, int index, int x, int y, int width, int height, boolean selected) {
        Graphics2D g = (Graphics2D) graphics.create();
        FlatUIUtils.setRenderingHints(g);
        int top = selected ? y : y + LOWER;
        g.clipRect(x, y, width, height); // cuts off the lower corners
        RoundRectangle2D shape = new RoundRectangle2D.Double(x + 0.5, top + 0.5, width - GAP - 1, y + height - top + ARC, ARC, ARC);
        boolean enabled = tabPane.isEnabledAt(index);
        g.setColor(selected ? Theme.ACCENT : !enabled ? Theme.FIELD_OFF : index == getRolloverTab() ? Theme.SELECTED : Theme.HEADER);
        g.fill(shape);
        g.setColor(selected ? Theme.ACCENT : enabled ? Theme.FIELD_LINE : Theme.LINE);
        g.draw(shape);
        g.dispose();
    }

    @Override
    protected void paintTabBorder(Graphics g, int placement, int index, int x, int y, int width, int height, boolean selected) {
        // drawn with the background
    }

    @Override
    protected void paintTabSelection(Graphics g, int placement, int x, int y, int width, int height, int index) {
        // the open tab is filled instead of underlined
    }

    @Override
    protected Color getTabForeground(int placement, int index, boolean selected) {
        return !tabPane.isEnabledAt(index) ? Theme.MUTED : selected ? Color.WHITE : Theme.INK;
    }

    @Override
    protected void paintIcon(Graphics g, int placement, int index, Icon icon, Rectangle bounds, boolean selected) {
        super.paintIcon(g, placement, index,
                icon instanceof Icons.Tinted tinted ? tinted.in(getTabForeground(placement, index, selected)) : icon, bounds, selected);
    }

    @Override
    protected Insets getTabInsets(int placement, int index) {
        Insets insets = super.getTabInsets(placement, index);
        return new Insets(insets.top, insets.left, insets.bottom, insets.right + GAP);
    }
}
