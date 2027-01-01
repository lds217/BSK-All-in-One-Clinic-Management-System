package BsK.common.util;

import java.util.Locale;

/** What the client and the server must agree on about the image and video files of a visit. */
public final class MediaFiles {

  /** One message can have 50 MB, and a file gets a third larger on its way. A larger one would end the connection. */
  public static final long MAX_VIDEO_BYTES = 30L * 1024 * 1024;

  private MediaFiles() {}

  public static boolean isVideo(String name) {
    return name.toLowerCase(Locale.ROOT).matches("(?s).*\\.(mp4|m4v|mov|avi|wmv|mkv|mpe?g|webm|3gp)");
  }

  /**
   * Files with the same key are the same one. An image can be a PNG on one side and a JPG on the other; a video is
   * never converted, and "a.mp4" is not "a.jpg".
   */
  public static String key(String name) {
    int dot = name.lastIndexOf('.');
    return (dot > 0 && !isVideo(name) ? name.substring(0, dot) : name).toLowerCase(Locale.ROOT);
  }
}
