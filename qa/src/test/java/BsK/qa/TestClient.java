package BsK.qa;

import BsK.common.Protocol;
import BsK.common.packet.Packet;
import BsK.common.packet.PacketSerializer;
import BsK.common.packet.req.LoginRequest;
import BsK.common.packet.res.HandshakeCompleteResponse;
import BsK.common.packet.res.LoginSuccessResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;

/** One clinic station: a WebSocket connection that speaks the real packet protocol. */
final class TestClient implements AutoCloseable {
  private static final HttpClient HTTP = HttpClient.newHttpClient();

  private final List<Packet> inbox = new ArrayList<>();
  private final WebSocket socket;

  TestClient(int port) {
    socket = HTTP.newWebSocketBuilder().buildAsync(URI.create("ws://127.0.0.1:" + port + "/"),
        new WebSocket.Listener() {
          private final StringBuilder text = new StringBuilder();

          @Override
          public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            text.append(data);
            if (last) {
              Packet packet = PacketSerializer.GSON.fromJson(text.toString(), Packet.class);
              text.setLength(0);
              synchronized (inbox) {
                inbox.add(packet);
                inbox.notifyAll();
              }
            }
            ws.request(1);
            return null;
          }
        }).join();
    require(HandshakeCompleteResponse.class);
  }

  static TestClient login(int port, String username) {
    TestClient client = new TestClient(port);
    client.send(new LoginRequest(username, TestServer.PASSWORD, 0, Protocol.VERSION));
    client.require(LoginSuccessResponse.class);
    return client;
  }

  void send(Packet packet) {
    socket.sendText(PacketSerializer.GSON.toJson(packet), true).join();
  }

  /** Removes and returns the next packet of this type, or null if none arrives in time. */
  <T extends Packet> T await(Class<T> type, Duration timeout) {
    long deadline = System.nanoTime() + timeout.toNanos();
    synchronized (inbox) {
      while (true) {
        for (int i = 0; i < inbox.size(); i++) {
          if (type.isInstance(inbox.get(i))) {
            return type.cast(inbox.remove(i));
          }
        }
        long left = (deadline - System.nanoTime()) / 1_000_000;
        if (left <= 0) {
          return null;
        }
        try {
          inbox.wait(left);
        } catch (InterruptedException e) {
          throw new IllegalStateException(e);
        }
      }
    }
  }

  <T extends Packet> T require(Class<T> type) {
    T packet = await(type, Duration.ofSeconds(15));
    if (packet == null) {
      throw new AssertionError("No " + type.getSimpleName() + " within 15 s");
    }
    return packet;
  }

  <T extends Packet> T request(Packet packet, Class<T> responseType) {
    send(packet);
    return require(responseType);
  }

  /** Removes and returns everything of this type received so far, in order of arrival. */
  <T extends Packet> List<T> drain(Class<T> type) {
    synchronized (inbox) {
      List<T> found = inbox.stream().filter(type::isInstance).map(type::cast).toList();
      inbox.removeIf(type::isInstance);
      return found;
    }
  }

  /** Drops the connection without a closing message, like a station that crashes. */
  void abort() {
    socket.abort();
  }

  @Override
  public void close() {
    if (!socket.isOutputClosed()) {
      socket.sendClose(WebSocket.NORMAL_CLOSURE, "").join();
    }
  }
}
