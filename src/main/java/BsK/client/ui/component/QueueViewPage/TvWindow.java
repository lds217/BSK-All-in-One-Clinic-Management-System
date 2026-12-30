package BsK.client.ui.component.QueueViewPage;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Fills the screen the program is not on. With a single screen it is a normal window. */
class TvWindow extends JFrame {
    private final NumberPanel numberPanel = new NumberPanel();

    TvWindow(Window app, Runnable onClosed) {
        super("Màn hình chờ TV");
        setContentPane(numberPanel);

        GraphicsConfiguration otherScreen = otherScreen(app);
        if (otherScreen != null) {
            setUndecorated(true);
            setBounds(otherScreen.getBounds());
            setAutoRequestFocus(false); // the staff keep typing where they are
        } else {
            setSize(1280, 720);
            setLocationRelativeTo(null);
        }

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                onClosed.run();
            }
        });
        numberPanel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        numberPanel.getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
    }

    void open() {
        setVisible(true);
        toFront();
    }

    void announce(int room) {
        numberPanel.flash(room);
    }

    private static GraphicsConfiguration otherScreen(Window app) {
        GraphicsDevice own = app.getGraphicsConfiguration().getDevice();
        for (GraphicsDevice screen : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
            if (!screen.equals(own)) {
                return screen.getDefaultConfiguration();
            }
        }
        return null;
    }
}
