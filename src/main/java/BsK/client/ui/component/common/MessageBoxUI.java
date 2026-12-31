package BsK.client.ui.component.common;

import com.formdev.flatlaf.ui.FlatOptionPaneUI;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.KeyEvent;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.plaf.ComponentUI;

/** Message boxes. Enter presses the button that has the focus, so "Không" is not taken for "Có". */
public final class MessageBoxUI extends FlatOptionPaneUI {

    public static ComponentUI createUI(JComponent c) {
        return new MessageBoxUI();
    }

    @Override
    protected void addButtonComponents(Container container, Object[] buttons, int initialIndex) {
        super.addButtonComponents(container, buttons, initialIndex);
        for (Component child : container.getComponents()) {
            if (child instanceof JButton button) {
                button.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "pressed");
                button.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0, true), "released");
            }
        }
    }
}
