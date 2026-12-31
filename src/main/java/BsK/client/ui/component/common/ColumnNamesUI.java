package BsK.client.ui.component.common;

import com.formdev.flatlaf.ui.FlatTableHeaderUI;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.plaf.ComponentUI;
import javax.swing.table.JTableHeader;

/** The names of the columns stand to the left, above the text they belong to. */
public final class ColumnNamesUI extends FlatTableHeaderUI {

    public static ComponentUI createUI(JComponent c) {
        return new ColumnNamesUI();
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        if (((JTableHeader) c).getDefaultRenderer() instanceof JLabel name) {
            name.setHorizontalAlignment(SwingConstants.LEADING);
        }
    }
}
