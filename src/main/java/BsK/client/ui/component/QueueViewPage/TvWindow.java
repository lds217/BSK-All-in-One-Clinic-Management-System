package BsK.client.ui.component.QueueViewPage;

import BsK.client.ui.component.common.Icons;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * The TV as a normal window or over a whole screen. In both, all other windows can be used as before. It opens over the
 * whole screen if there is one that the program is not on. Patients see it, so its buttons are small icons that only show
 * up for a moment when the mouse moves there.
 */
class TvWindow extends JFrame {
    private static final Dimension WINDOW = new Dimension(1280, 766);
    private static final int BUTTONS_MS = 4000;

    private final Window app;
    private final NumberPanel numberPanel = new NumberPanel();
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
    private final JButton soundButton = iconButton(() -> TvQueue.setSoundOn(!TvQueue.isSoundOn()));
    private final JButton fullScreenButton = iconButton(TvQueue::toggleFullScreen);
    private final JButton closeButton = iconButton(this::dispose);
    private final Timer hideButtons = new Timer(BUTTONS_MS, e -> hideButtons());
    private boolean fullScreen;
    private Point mouse;

    TvWindow(Window app, Runnable onClosed) {
        super("Màn hình chờ TV");
        this.app = app;
        hideButtons.setRepeats(false);

        show(closeButton, "x", "Tắt màn hình TV");
        buttons.setOpaque(false);
        buttons.add(soundButton);
        buttons.add(fullScreenButton);
        buttons.add(closeButton);
        numberPanel.add(buttons);
        setContentPane(numberPanel);
        numberPanel.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (!e.getLocationOnScreen().equals(mouse)) { // not if only the buttons came or went
                    mouse = e.getLocationOnScreen();
                    showButtons();
                }
            }
        });

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (!isDisplayable()) { // it also comes when the window changes to the whole screen or back
                    hideButtons.stop();
                    onClosed.run();
                }
            }
        });
        onKey(KeyEvent.VK_F11, TvQueue::toggleFullScreen);
        onKey(KeyEvent.VK_ESCAPE, () -> {
            if (fullScreen) {
                TvQueue.toggleFullScreen();
            } else {
                dispose();
            }
        });
    }

    private static JButton iconButton(Runnable action) {
        JButton button = new JButton();
        button.setContentAreaFilled(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        button.setFocusable(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> action.run());
        return button;
    }

    private static void show(JButton button, String icon, String meaning) {
        button.setIcon(Icons.of(icon, 24, NumberPanel.NAVY));
        button.setToolTipText(meaning);
    }

    private void onKey(int key, Runnable action) {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key, 0), key);
        getRootPane().getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    void open() {
        GraphicsConfiguration other = otherScreen();
        setAutoRequestFocus(other == null); // on another screen, the staff keep typing where they are
        place(other != null, other == null ? app.getGraphicsConfiguration() : other);
    }

    void setFullScreen(boolean on) {
        GraphicsConfiguration screen = getGraphicsConfiguration();
        if (on && screen.getDevice().equals(app.getGraphicsConfiguration().getDevice()) && otherScreen() != null) {
            screen = otherScreen(); // does not cover the program if it can be avoided
        }
        setAutoRequestFocus(isFocused());
        dispose(); // Java can only add or remove the title bar of a closed window
        place(on, screen);
    }

    private void place(boolean on, GraphicsConfiguration screen) {
        fullScreen = on;
        setExtendedState(NORMAL);
        setUndecorated(on);
        Rectangle area = screen.getBounds();
        if (!on) {
            int width = Math.min(WINDOW.width, area.width * 9 / 10);
            int height = Math.min(WINDOW.height, area.height * 9 / 10);
            area = new Rectangle(area.x + (area.width - width) / 2, area.y + (area.height - height) / 2, width, height);
        }
        setBounds(area);
        refresh();
        PointerInfo pointer = MouseInfo.getPointerInfo();
        mouse = pointer == null ? null : pointer.getLocation(); // the window opening under a resting mouse is no move
        if (on) {
            buttons.setVisible(false);
        } else {
            showButtons(); // once, so that the staff know them
        }
        setVisible(true);
        toFront();
    }

    boolean isFullScreen() {
        return fullScreen;
    }

    private void showButtons() {
        buttons.setVisible(true);
        hideButtons.restart();
    }

    private void hideButtons() {
        if (buttons.getMousePosition(true) != null) {
            hideButtons.restart();
        } else {
            buttons.setVisible(false);
        }
    }

    void refresh() {
        show(fullScreenButton, fullScreen ? "minimize" : "maximize", fullScreen ? "Thu nhỏ (Esc)" : "Toàn màn hình (F11)");
        boolean soundOn = TvQueue.isSoundOn();
        show(soundButton, soundOn ? "volume-2" : "volume-x", soundOn ? "Tắt giọng đọc số" : "Bật giọng đọc số");
        repaint();
    }

    void announce(int room) {
        numberPanel.flash(room);
    }

    /** A screen that the program is not on, or null. */
    private GraphicsConfiguration otherScreen() {
        GraphicsDevice own = app.getGraphicsConfiguration().getDevice();
        for (GraphicsDevice screen : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
            if (!screen.equals(own)) {
                return screen.getDefaultConfiguration();
            }
        }
        return null;
    }
}
