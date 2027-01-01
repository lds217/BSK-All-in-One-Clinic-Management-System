package BsK.client.ui.component.common;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.Callable;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Java2DFrameConverter;

/**
 * Plays a video without sound, again and again, as the clips of an ultrasound machine are looked at. It ends when it
 * is removed from its window.
 */
@Slf4j
public final class VideoPlayer extends JPanel {

  private static final Color SCREEN = new Color(17, 24, 39);
  private static final int STEPS = 1000;

  private final Callable<FFmpegFrameGrabber> source;
  private final Screen screen = new Screen();
  private final JButton playButton = Theme.plainButton("");
  private final JSlider slider = new JSlider(0, STEPS, 0);
  private final JLabel time = Theme.label("0:00", Font.BOLD, 15, Theme.INK);
  private boolean movingSlider; // by the program

  private final Object lock = new Object(); // for the next three
  private boolean paused;
  private boolean closed;
  private long seek = -1; // microseconds

  private volatile long length; // microseconds, 0 if unknown

  public VideoPlayer(File file) {
    this(() -> Videos.open(file));
  }

  public VideoPlayer(byte[] data) {
    this(() -> Videos.open(data));
  }

  private VideoPlayer(Callable<FFmpegFrameGrabber> source) {
    super(new BorderLayout(0, 8));
    this.source = source;
    setOpaque(false);
    playButton.setPreferredSize(Theme.fieldSize(52));
    playButton.setBorder(BorderFactory.createEmptyBorder());
    playButton.setFocusable(false);
    playButton.addActionListener(e -> pause(!isPaused()));
    slider.setOpaque(false);
    slider.setFocusable(false); // the arrow keys belong to the window
    slider.setVisible(false); // until the length is known
    slider.addChangeListener(e -> {
      if (!movingSlider) {
        synchronized (lock) {
          seek = length * slider.getValue() / STEPS;
          lock.notifyAll();
        }
      }
    });
    JPanel controls = Theme.transparent(new BorderLayout(10, 0));
    controls.add(playButton, BorderLayout.WEST);
    controls.add(slider, BorderLayout.CENTER);
    controls.add(time, BorderLayout.EAST);
    add(screen, BorderLayout.CENTER);
    add(controls, BorderLayout.SOUTH);
    screen.addMouseListener(new MouseAdapter() {
      @Override
      public void mousePressed(MouseEvent e) {
        pause(!isPaused());
      }
    });
    getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("SPACE"), "pause");
    getActionMap().put("pause", new AbstractAction() {
      @Override
      public void actionPerformed(ActionEvent e) {
        pause(!isPaused());
      }
    });
    showPaused(false);
  }

  /** Shows the video in a window of its own, until that is closed. */
  public static void show(Frame parent, File file) {
    JDialog dialog = new JDialog(parent, "Xem video - " + file.getName(), true);
    JPanel content = Theme.page(new BorderLayout());
    content.add(new VideoPlayer(file));
    dialog.setContentPane(content);
    dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
        JComponent.WHEN_IN_FOCUSED_WINDOW);
    Dimension size = Toolkit.getDefaultToolkit().getScreenSize();
    dialog.setSize(Math.min(1100, size.width * 9 / 10), Math.min(900, size.height * 85 / 100));
    dialog.setLocationRelativeTo(parent);
    dialog.setVisible(true);
  }

  @Override
  public void addNotify() {
    super.addNotify();
    synchronized (lock) {
      closed = false;
    }
    Thread thread = new Thread(this::play, "video-player");
    thread.setDaemon(true);
    thread.start();
  }

  @Override
  public void removeNotify() {
    synchronized (lock) {
      closed = true;
      lock.notifyAll();
    }
    super.removeNotify();
  }

  private boolean isPaused() {
    synchronized (lock) {
      return paused;
    }
  }

  private void pause(boolean pause) {
    synchronized (lock) {
      paused = pause;
      lock.notifyAll();
    }
    showPaused(pause);
  }

  private void showPaused(boolean pause) {
    playButton.setIcon(Icons.of(pause ? "play" : "pause", 20, Theme.INK));
    playButton.setToolTipText(pause ? "Phát (phím cách)" : "Tạm dừng (phím cách)");
  }

  // ----- On its own thread -----

  private void play() {
    try {
      while (!isClosed()) {
        try (FFmpegFrameGrabber grabber = source.call(); Java2DFrameConverter converter = new Java2DFrameConverter()) {
          grabber.start();
          length = Math.max(0, grabber.getLengthInTime());
          if (!playOnce(grabber, converter)) {
            throw new IOException("no pictures");
          }
        }
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (Exception | LinkageError e) {
      log.warn("Cannot play the video: {}", e.toString());
      SwingUtilities.invokeLater(() -> {
        screen.message = "Không phát được video này.";
        screen.repaint();
        playButton.setEnabled(false);
      });
    }
  }

  private boolean isClosed() {
    synchronized (lock) {
      return closed;
    }
  }

  /** Until the end of the video or until it is closed. False if it has no picture. */
  private boolean playOnce(FFmpegFrameGrabber grabber, Java2DFrameConverter converter) throws Exception {
    double rate = grabber.getVideoFrameRate();
    long step = rate >= 1 && rate <= 240 ? (long) (1e6 / rate) : 40_000;
    long last = -1;
    long startMicros = 0; // this picture was due at startNanos
    long startNanos = 0;
    boolean shown = false;
    while (true) {
      synchronized (lock) {
        if (closed) {
          return true;
        }
        if (seek >= 0) {
          grabber.setTimestamp(seek);
          seek = -1;
          last = -1;
        }
      }
      var frame = grabber.grabImage();
      if (frame == null) {
        return shown;
      }
      long micros = last >= 0 && frame.timestamp <= last ? last + step : frame.timestamp; // some files have no times
      BufferedImage picture = converter.convert(frame);
      picture = Videos.copy(picture, picture.getWidth(), picture.getHeight()); // the next one uses the same memory
      if (last < 0 || micros - last > 1_000_000) { // the first one, or a gap in the file
        startMicros = micros;
        startNanos = System.nanoTime();
      }
      last = micros;
      synchronized (lock) {
        long wait;
        while (!closed && seek < 0 && (wait = startNanos + (micros - startMicros) * 1000 - System.nanoTime()) > 1_000_000) {
          lock.wait(wait / 1_000_000);
        }
      }
      show(picture, micros);
      shown = true;
      synchronized (lock) {
        if (paused) {
          while (paused && !closed && seek < 0) {
            lock.wait();
          }
          startMicros = micros;
          startNanos = System.nanoTime();
        }
      }
    }
  }

  private void show(BufferedImage picture, long micros) {
    SwingUtilities.invokeLater(() -> {
      screen.picture = picture;
      screen.repaint();
      String passed = Videos.time(micros / 1_000_000 * 1_000_000); // not rounded up
      time.setText(passed + (length > 0 ? " / " + Videos.time(length) : ""));
      slider.setVisible(length > 0);
      if (length > 0 && !slider.getValueIsAdjusting()) {
        movingSlider = true;
        slider.setValue((int) Math.min(STEPS, micros * STEPS / length));
        movingSlider = false;
      }
    });
  }

  /** The picture as large as fits, never stretched. */
  private static final class Screen extends JComponent {
    private BufferedImage picture;
    private String message = "Đang mở video...";

    @Override
    protected void paintComponent(Graphics graphics) {
      Graphics2D g = (Graphics2D) graphics.create();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g.setColor(SCREEN);
      g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
      if (picture == null) {
        g.setFont(Theme.font(Font.PLAIN, 16));
        g.setColor(Color.WHITE);
        g.drawString(message, (getWidth() - g.getFontMetrics().stringWidth(message)) / 2, getHeight() / 2);
      } else {
        double scale = Math.min((getWidth() - 12.0) / picture.getWidth(), (getHeight() - 12.0) / picture.getHeight());
        int width = (int) (picture.getWidth() * scale);
        int height = (int) (picture.getHeight() * scale);
        if (width > 0 && height > 0) {
          g.drawImage(picture, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
        }
      }
      g.dispose();
    }
  }
}
