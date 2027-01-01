package BsK.client.ui.component.common;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;

/** Reads videos with the FFmpeg that is part of the app, so no player has to be installed. */
@Slf4j
public final class Videos {

  private static final int PREVIEW_WIDTH = 480;

  /** The first picture of a video and how long it is; 0 if the file does not say. */
  public record Preview(BufferedImage picture, long micros) {}

  /** File with its size and time -> its preview; empty if it cannot be read, null while it is being read. */
  private static final Map<String, Optional<Preview>> previews = new LinkedHashMap<>() {
    @Override
    protected boolean removeEldestEntry(Map.Entry<String, Optional<Preview>> eldest) {
      return size() > 60;
    }
  };
  private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
    Thread thread = new Thread(task, "video-previews");
    thread.setDaemon(true);
    return thread;
  });

  private Videos() {}

  static FFmpegFrameGrabber open(File file) {
    return new FFmpegFrameGrabber(file);
  }

  static FFmpegFrameGrabber open(byte[] data) {
    return new FFmpegFrameGrabber(new ByteArrayInputStream(data));
  }

  /** Null if the file is not a complete video. Takes a moment: not for the Swing thread. */
  public static Preview preview(File file) {
    try (FFmpegFrameGrabber grabber = open(file); Java2DFrameConverter converter = new Java2DFrameConverter()) {
      avutil.av_log_set_level(avutil.AV_LOG_FATAL); // an unfinished file is no error worth a page of text
      grabber.start();
      Frame frame = grabber.grabImage();
      BufferedImage picture = frame == null ? null : converter.convert(frame);
      if (picture == null) {
        return null;
      }
      int width = Math.min(PREVIEW_WIDTH, picture.getWidth());
      int height = Math.max(1, picture.getHeight() * width / picture.getWidth());
      return new Preview(copy(picture, width, height), Math.max(0, grabber.getLengthInTime()));
    } catch (Exception | LinkageError e) {
      log.debug("Cannot read video {}: {}", file, e.toString());
      return null;
    }
  }

  /**
   * The preview if it has already been read, empty if the video cannot be read. If it is null, the video is read in
   * the background and whenReady runs on the Swing thread after that.
   */
  public static Optional<Preview> previewLater(File file, Runnable whenReady) {
    String key = file.getAbsolutePath() + "|" + file.length() + "|" + file.lastModified();
    synchronized (previews) {
      if (previews.containsKey(key)) {
        return previews.get(key);
      }
      previews.put(key, null);
    }
    WORKER.execute(() -> {
      Optional<Preview> preview = Optional.ofNullable(preview(file));
      synchronized (previews) {
        previews.put(key, preview);
      }
      SwingUtilities.invokeLater(whenReady);
    });
    return null;
  }

  static BufferedImage copy(BufferedImage image, int width, int height) {
    BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = result.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    g.drawImage(image, 0, 0, width, height, null);
    g.dispose();
    return result;
  }

  public static String time(long micros) {
    long seconds = Math.round(micros / 1e6);
    return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
  }
}
