package BsK.server.network.handler;

import BsK.common.packet.req.CallPatientRequest;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.util.RoomCalls;
import com.google.gson.Gson;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.handler.codec.http.QueryStringDecoder;
import java.io.IOException;
import java.io.InputStream;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;

/**
 * A small web page that calls numbers from a room whose PC cannot run the client, e.g. one with Windows 7. It answers
 * only the addresses that start with /goi and passes everything else on to the normal stations. It knows room and
 * ticket numbers, nothing about patients, and it has no password: every PC of the clinic's network can call.
 */
@Slf4j
@ChannelHandler.Sharable
public final class CallPage extends ChannelInboundHandlerAdapter {
  public static final String PATH = "/goi";
  /** Needed for a call. Another website that is open on a PC of the clinic cannot send it here. */
  public static final String CALL_HEADER = "X-Goi";

  private static final int MAX_BODY = 200;
  private static final int MAX_NUMBER = 999;
  private static final String HTML = "text/html; charset=utf-8";
  private static final String JSON = "application/json; charset=utf-8";
  private static final Gson GSON = new Gson();

  /** What the page gets to know. 0 is a free room. */
  private record State(List<Integer> rooms, int next) {}

  private final byte[] page = readPage();

  /** Null if it is missing: the stations need the server, whatever happens to this page. */
  private static byte[] readPage() {
    try (InputStream in = CallPage.class.getResourceAsStream("/web/goi.html")) {
      if (in != null) {
        return in.readAllBytes();
      }
      log.error("Call page: web/goi.html is missing");
    } catch (IOException e) {
      log.error("Call page: web/goi.html cannot be read", e);
    }
    return null;
  }

  /** Whether the address belongs to this PC or the local network, in case the port can be reached from the internet. */
  public static boolean isLocal(InetAddress address) {
    boolean uniqueLocalIpv6 = address instanceof Inet6Address && (address.getAddress()[0] & 0xFE) == 0xFC;
    return address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress() || uniqueLocalIpv6;
  }

  /**
   * Where other PCs of the local network find the page, the most likely address first. A PC can have several, e.g. one
   * for virtual machines. Empty without a network.
   */
  public static List<String> links(int port) {
    InetAddress main = mainAddress();
    try {
      return NetworkInterface.networkInterfaces()
          .filter(CallPage::isUp)
          .flatMap(NetworkInterface::inetAddresses)
          .filter(address -> address instanceof Inet4Address && address.isSiteLocalAddress())
          .sorted(Comparator.comparing(address -> !address.equals(main)))
          .map(address -> "http://" + address.getHostAddress() + ":" + port + PATH)
          .toList();
    } catch (IOException e) {
      log.warn("Call page: the network addresses cannot be read", e);
      return List.of();
    }
  }

  private static boolean isUp(NetworkInterface network) {
    try {
      return network.isUp();
    } catch (IOException e) {
      return false;
    }
  }

  /** The address this PC uses for connections to the outside, or null. Nothing is sent to find out. */
  private static InetAddress mainAddress() {
    try (DatagramSocket socket = new DatagramSocket()) {
      socket.connect(new InetSocketAddress("192.0.2.1", 9)); // reserved for examples, belongs to nobody
      return socket.getLocalAddress();
    } catch (IOException | java.io.UncheckedIOException e) {
      return null;
    }
  }

  @Override
  public void channelRead(ChannelHandlerContext ctx, Object message) {
    if (!(message instanceof FullHttpRequest request)) {
      ctx.fireChannelRead(message);
      return;
    }
    String path = request.uri().split("\\?", 2)[0];
    if (!path.equals(PATH) && !path.startsWith(PATH + "/")) {
      ctx.fireChannelRead(message);
      return;
    }
    try {
      answer(ctx, request, path);
    } finally {
      request.release();
    }
  }

  private void answer(ChannelHandlerContext ctx, FullHttpRequest request, String path) {
    if (!isLocal(((InetSocketAddress) ctx.channel().remoteAddress()).getAddress())) {
      fail(ctx, HttpResponseStatus.FORBIDDEN);
      return;
    }
    if (page == null) {
      fail(ctx, HttpResponseStatus.NOT_FOUND);
      return;
    }
    HttpMethod method = switch (path) {
      case PATH, PATH + "/state" -> HttpMethod.GET;
      case PATH + "/call" -> HttpMethod.POST;
      default -> null;
    };
    if (method == null) {
      fail(ctx, HttpResponseStatus.NOT_FOUND);
    } else if (!method.equals(request.method())) {
      fail(ctx, HttpResponseStatus.METHOD_NOT_ALLOWED);
    } else if (path.equals(PATH)) {
      send(ctx, HttpResponseStatus.OK, HTML, page);
    } else if (method == HttpMethod.GET) {
      sendState(ctx);
    } else if (!request.headers().contains(CALL_HEADER)) {
      fail(ctx, HttpResponseStatus.FORBIDDEN);
    } else {
      call(ctx, request);
    }
  }

  /** The body is a form: room=3 and action=next, again, free, or number with number=7. */
  private void call(ChannelHandlerContext ctx, FullHttpRequest request) {
    Function<RoomCalls, CallPatientRequest> wanted = null;
    if (request.content().readableBytes() <= MAX_BODY) {
      try {
        wanted = parse(new QueryStringDecoder(request.content().toString(StandardCharsets.UTF_8), false).parameters());
      } catch (IllegalArgumentException e) {
        log.debug("Call page: unreadable request", e);
      }
    }
    if (wanted == null) {
      fail(ctx, HttpResponseStatus.BAD_REQUEST);
      return;
    }
    ServerHandler.callInOrder(wanted).whenComplete((done, error) -> {
      if (error == null) {
        sendState(ctx);
      } else {
        log.error("Call page: the call failed", error);
        fail(ctx, HttpResponseStatus.INTERNAL_SERVER_ERROR);
      }
    });
  }

  private static Function<RoomCalls, CallPatientRequest> parse(Map<String, List<String>> form) {
    int room = number(form, "room", RoomCalls.ROOMS);
    if (room == 0 || !form.containsKey("action")) {
      return null;
    }
    return switch (form.get("action").get(0)) {
      case "next" -> calls -> RoomCalls.nextTicket(room);
      case "free" -> calls -> RoomCalls.free(room);
      case "again" -> calls -> {
        CallPatientResponse call = calls.inRoom(room);
        return call == null ? null
            : new CallPatientRequest(room, call.getPatientId(), call.getQueueNumber(), call.getStatus());
      };
      case "number" -> {
        int number = number(form, "number", MAX_NUMBER);
        yield number == 0 ? null : calls -> RoomCalls.ticket(room, number);
      }
      default -> null;
    };
  }

  /** A number from 1 to max, or 0 if there is none. */
  private static int number(Map<String, List<String>> form, String name, int max) {
    String text = form.getOrDefault(name, List.of("")).get(0);
    int number = text.matches("[0-9]{1,3}") ? Integer.parseInt(text) : 0;
    return number <= max ? number : 0;
  }

  private static void sendState(ChannelHandlerContext ctx) {
    RoomCalls calls = ServerHandler.ROOM_CALLS;
    List<Integer> rooms = IntStream.rangeClosed(1, RoomCalls.ROOMS)
        .mapToObj(room -> RoomCalls.number(calls.inRoom(room))).toList();
    send(ctx, HttpResponseStatus.OK, JSON, GSON.toJson(new State(rooms, calls.next())));
  }

  private static void fail(ChannelHandlerContext ctx, HttpResponseStatus status) {
    send(ctx, status, JSON, "{}");
  }

  private static void send(ChannelHandlerContext ctx, HttpResponseStatus status, String type, String text) {
    send(ctx, status, type, text.getBytes(StandardCharsets.UTF_8));
  }

  /** Closes the connection afterwards: on one that is kept, a browser may send a call again by itself. */
  private static void send(ChannelHandlerContext ctx, HttpResponseStatus status, String type, byte[] body) {
    var response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, status, Unpooled.wrappedBuffer(body));
    response.headers()
        .set(HttpHeaderNames.CONTENT_TYPE, type)
        .set(HttpHeaderNames.CONTENT_LENGTH, body.length)
        .set(HttpHeaderNames.CONNECTION, HttpHeaderValues.CLOSE)
        .set(HttpHeaderNames.CACHE_CONTROL, HttpHeaderValues.NO_STORE)
        .set("X-Content-Type-Options", "nosniff")
        .set(HttpHeaderNames.X_FRAME_OPTIONS, "DENY")
        .set(HttpHeaderNames.CONTENT_SECURITY_POLICY, "default-src 'none'; style-src 'unsafe-inline'; "
            + "script-src 'unsafe-inline'; connect-src 'self'; img-src data:; form-action 'none'; "
            + "base-uri 'none'; frame-ancestors 'none'");
    ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
  }
}
