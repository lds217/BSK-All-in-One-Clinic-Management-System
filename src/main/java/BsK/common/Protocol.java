package BsK.common;

/**
 * Version of the messages exchanged between client and server.
 *
 * <p>This is not the release number. Raise {@link #VERSION} by one only when a change to the packets
 * would break a client or server that does not have it: a packet type or enum value the other side
 * does not know, or a field that is renamed, removed or newly required. Adding an optional field is
 * safe and needs no change here.
 *
 * <p>Versions released before this check existed do not send a number, which is read as 0.
 */
public final class Protocol {

  public static final int VERSION = 6;

  private Protocol() {}

  public static boolean isCompatible(int otherVersion) {
    return otherVersion == VERSION;
  }
}
