package BsK.server.network.util;

import BsK.common.packet.Packet;
import BsK.common.util.network.NetworkUtil;
import BsK.server.network.entity.User;
import BsK.server.network.manager.SessionManager;
import io.netty.channel.Channel;
import java.util.function.Predicate;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class UserUtil {
  public static void sendPacket(int sessionId, Packet packet) {
    String channel = SessionManager.getChannelBySessionId(sessionId);
    if (channel == null) return;
    var user = SessionManager.getUserByChannel(channel);
    if (user == null) return;

    NetworkUtil.sendPacket(user.getChannel(), packet);
  }

  /**
   * Sends a packet to every session that has logged in. Connections that have not logged in
   * (or have logged out) are skipped, because broadcasts can carry patient details.
   */
  public static void broadcastToAuthenticated(Packet packet) {
    broadcast(packet, User::isAuthenticated);
  }

  /** Sends a packet to every TV without a login. It must not carry anything about a patient. */
  public static void broadcastToWatchers(Packet packet) {
    broadcast(packet, user -> user.isWatchingRooms() && !user.isAuthenticated());
  }

  private static void broadcast(Packet packet, Predicate<User> receiver) {
    int maxSessionId = SessionManager.getMaxSessionId();
    for (int sessionId = 1; sessionId <= maxSessionId; sessionId++) {
      String channel = SessionManager.getChannelBySessionId(sessionId);
      if (channel == null) continue;
      var user = SessionManager.getUserByChannel(channel);
      if (user == null || !receiver.test(user)) continue;

      NetworkUtil.sendPacket(user.getChannel(), packet);
    }
  }
}
