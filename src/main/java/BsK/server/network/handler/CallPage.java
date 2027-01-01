package BsK.server.network.handler;

import BsK.common.packet.req.CallPatientRequest;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.util.RoomCalls;
import BsK.server.ServerDashboard;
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
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;

/**
 * A small web page that calls numbers from a room whose PC cannot run the client, e.g. one with Windows 7. It answers
 * only the addresses that start with /goi and passes everything else on to the normal stations. It knows room and
 * ticket numbers, nothing about patients, and every request for them needs the PIN from the config file.
 */
@Slf4j
@ChannelHandler.Sharable
public final class CallPage extends ChannelInboundHandlerAdapter {
  public static final String PATH = "/goi";
  /** A header of its own: a page of another website cannot send it here. */
  public static final String PIN_HEADER = "X-Pin";
  public static final int MAX_WRONG_PINS = 5;
  public static final Duration LOCK = Duration.ofMinutes(5);

  private static final int MAX_BODY = 200;
  private static final int MAX_NUMBER = 999;
  private static final String HTML = "text/html; charset=utf-8";
  private static final String JSON = "application/json; charset=utf-8";
  private static final Gson GSON = new Gson();

  /** What the page gets to know. 0 is a free room. */
  private record State(List<Integer> rooms, int next) {}

  private record WrongPins(int count, long lastNanos) {}

  private final byte[] pin; // null: the page is switched off
  private final LongSupplier nanoClock;
  private final byte[] page;
  private final Map<InetAddress, WrongPins> wrongPins = new HashMap<>();

  /** @param pin 4 to 12 digits; anything else switches the page off */
  public CallPage(String pin) {
    this(pin, System::nanoTime);
  }

  public CallPage(String pin, LongSupplier nanoClock) {
    this.page = readPage();
    this.pin = page != null && pin.matches("[0-9]{4,12}") ? pin.getBytes(StandardCharsets.US_ASCII) : null;
    this.nanoClock = nanoClock;
  }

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

  public boolean isOn() {
    return pin != null;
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
    if (!isOn()) {
      send(ctx, HttpResponseStatus.NOT_FOUND, HTML,
          "Trang gọi số đang tắt. Hãy đặt webcall.pin trong config/config.properties trên máy chủ.");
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
    } else {
      HttpResponseStatus refusal = checkPin(ctx, request.headers().get(PIN_HEADER));
      if (refusal != null) {
        fail(ctx, refusal);
      } else if (method == HttpMethod.GET) {
        sendState(ctx);
      } else {
        call(ctx, request);
      }
    }
  }

  /** Returns null if the PIN is right. An address with too many wrong ones has to wait, even with the right one. */
  private HttpResponseStatus checkPin(ChannelHandlerContext ctx, String given) {
    InetAddress address = ((InetSocketAddress) ctx.channel().remoteAddress()).getAddress();
    boolean lockedNow;
    synchronized (wrongPins) {
      long now = nanoClock.getAsLong();
      wrongPins.values().removeIf(wrong -> now - wrong.lastNanos() >= LOCK.toNanos());
      int count = wrongPins.containsKey(address) ? wrongPins.get(address).count() : 0;
      if (count >= MAX_WRONG_PINS) {
        return HttpResponseStatus.TOO_MANY_REQUESTS;
      }
      if (given != null && MessageDigest.isEqual(pin, given.getBytes(StandardCharsets.UTF_8))) {
        wrongPins.remove(address);
        return null;
      }
      wrongPins.put(address, new WrongPins(count + 1, now));
      lockedNow = count + 1 == MAX_WRONG_PINS;
    }
    if (lockedNow) {
      log.warn("Call page: {} wrong PINs from {}", MAX_WRONG_PINS, address.getHostAddress());
      ServerDashboard.getInstance().addLog("CẢNH BÁO: Trang gọi số: " + address.getHostAddress() + " nhập sai mã PIN "
          + MAX_WRONG_PINS + " lần, tạm khóa " + LOCK.toMinutes() + " phút.");
    }
    return HttpResponseStatus.FORBIDDEN;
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
