package BsK.client.ui.component.common;

import com.formdev.flatlaf.ui.FlatScrollPaneBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Paint;
import javax.swing.JScrollPane;
import javax.swing.text.JTextComponent;

/** The frame around whatever can scroll: like the other fields around a text, and lighter around a table or list. */
final class FrameBorder extends FlatScrollPaneBorder {

    @Override
    protected Paint getBorderColor(Component c) {
        Paint color = super.getBorderColor(c);
        boolean text = c instanceof JScrollPane scroll && scroll.getViewport() != null
                && scroll.getViewport().getView() instanceof JTextComponent;
        return text || !Theme.FIELD_LINE.equals(color) ? color : new Color(190, 200, 215);
    }
}
