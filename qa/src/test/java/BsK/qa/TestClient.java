package BsK.qa;

import BsK.common.Protocol;
import BsK.common.packet.Packet;
import BsK.common.packet.PacketSerializer;
import BsK.common.packet.req.LoginRequest;
import BsK.common.packet.res.HandshakeCompleteResponse;
import BsK.common.packet.res.LoginSuccessResponse;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.DefaultHttpHeaders;
import io.netty.handler.codec.http.HttpClientCodec;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.websocketx.CloseWebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketClientProtocolHandler;
import io.netty.handler.codec.http.websocketx.WebSocketVersion;
import io.netty.util.concurrent.DefaultThreadFactory;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * One clinic station: a WebSocket connection that speaks the real packet protocol. It uses Netty like the real
 * client, which sends each packet as one frame; Java's own client splits large ones, and the server cannot read those.
 */
final class TestClient implements AutoCloseable {
  private static final int MAX_SIZE = 50 * 1024 * 1024; // as in ConnectionManager
  private static final EventLoopGroup THREADS = new NioEventLoopGroup(2, new DefaultThreadFactory("station", true));

  private final List<Packet> inbox = new ArrayList<>();
  private final Channel socket;

  TestClient(int port) {
    socket = new Bootstrap().group(THREADS).channel(NioSocketChannel.class).handler(new ChannelInitializer<Channel>() {
      @Override
      protected void initChannel(Channel channel) {
        channel.pipeline().addLast(new HttpClientCodec(), new HttpObjectAggregator(MAX_SIZE),
            new WebSocketClientProtocolHandler(URI.create("ws://127.0.0.1:" + port + "/"), WebSocketVersion.V13, null,
                true, new DefaultHttpHeaders(), MAX_SIZE),
            new SimpleChannelInboundHandler<TextWebSocketFrame>() {
              @Override
              protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) {
                Packet packet = PacketSerializer.GSON.fromJson(frame.text(), Packet.class);
                synchronized (inbox) {
                  inbox.add(packet);
                  inbox.notifyAll();
                }
              }
            });
      }
    }).connect("127.0.0.1", port).syncUninterruptibly().channel();
    require(HandshakeCompleteResponse.class);
  }

  static TestClient login(int port, String username) {
    TestClient client = new TestClient(port);
    client.send(new LoginRequest(username, TestServer.PASSWORD, 0, Protocol.VERSION));
    client.require(LoginSuccessResponse.class);
    return client;
  }

  void send(Packet packet) {
    socket.writeAndFlush(new TextWebSocketFrame(PacketSerializer.GSON.toJson(packet))).syncUninterruptibly();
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
    socket.pipeline().firstContext().close(); // starts below the WebSocket handler, which would say goodbye
  }

  @Override
  public void close() {
    if (socket.isActive()) {
      socket.writeAndFlush(new CloseWebSocketFrame(1000, "")).awaitUninterruptibly();
    }
  }
}
