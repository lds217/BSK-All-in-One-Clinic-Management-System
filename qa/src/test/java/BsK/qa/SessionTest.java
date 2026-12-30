package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.packet.req.LogoutRequest;
import BsK.common.packet.res.GetCheckUpQueueUpdateResponse;
import BsK.common.packet.res.SaveCheckupRes;
import BsK.server.ServerDashboard;
import BsK.server.network.handler.ServerHandler;
import BsK.server.network.manager.SessionManager;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.http.DefaultHttpHeaders;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler.HandshakeComplete;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The server must forget a station when its connection ends, however it ends. */
class SessionTest extends ServerTestBase {
  private Map<String, Integer> before;

  @BeforeEach
  void rememberStart() throws Exception {
    // Stations of the previous test may still be closing.
    Map<String, Integer> last = null;
    for (int same = 0; same < 10; Thread.sleep(50)) {
      before = state();
      same = before.equals(last) ? same + 1 : 0;
      last = before;
    }
  }

  @Test
  @DisplayName("normal close removes the station and counts it out once")
  void normalClose() throws Exception {
    TestClient station = user();
    int session = SessionManager.getMaxSessionId();
    assertPresent(1);
    station.close();
    assertBackToStart();
    assertEquals(1, disconnectLines(session));
  }

  @Test
  @DisplayName("a station that crashes is removed")
  void abruptClose() throws Exception {
    TestClient station = user();
    int session = SessionManager.getMaxSessionId();
    assertPresent(1);
    station.abort();
    assertBackToStart();
    assertEquals(1, disconnectLines(session));
  }

  @Test
  @DisplayName("a connection reset by the network is removed and counted out once")
  void connectionReset() throws Exception {
    try (Socket socket = new Socket("127.0.0.1", TestServer.start())) {
      socket.setSoTimeout(5000);
      socket.getOutputStream().write(("GET / HTTP/1.1\r\nHost: localhost\r\nUpgrade: websocket\r\n"
          + "Connection: Upgrade\r\nSec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\n"
          + "Sec-WebSocket-Version: 13\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
      assertNotEquals(-1, socket.getInputStream().read());
      assertPresent(1);
      socket.setSoLinger(true, 0); // close() now sends a reset
    }
    int session = SessionManager.getMaxSessionId();
    assertBackToStart();
    assertEquals(1, disconnectLines(session));
  }

  @Test
  @DisplayName("stations that never logged in, or logged out, are removed")
  void guestAndLoggedOut() throws Exception {
    TestClient guest = guest();
    TestClient loggedOut = user();
    loggedOut.send(new LogoutRequest());
    assertPresent(2);
    guest.close();
    loggedOut.close();
    assertBackToStart();
  }

  @Test
  @DisplayName("a network error followed by the close logs and counts the station once")
  void errorThenCloseCountsOnce() throws Exception {
    EmbeddedChannel channel = embedded();
    channel.pipeline().fireUserEventTriggered(new HandshakeComplete("/", new DefaultHttpHeaders(), null));
    int session = SessionManager.getMaxSessionId();
    assertPresent(1);
    channel.pipeline().fireExceptionCaught(new IOException("Connection reset"));
    assertEquals(before, state());
    channel.close();
    assertEquals(before, state());
    assertEquals(1, disconnectLines(session));
  }

  @Test
  @DisplayName("a connection that never finished the handshake is not logged or counted")
  void noHandshake() throws Exception {
    TestClient station = user(); // keeps the counter above 0, where a wrong decrement would show
    assertPresent(1);
    before = state();
    String log = dashboardLog();
    embedded().close();
    new Socket("127.0.0.1", TestServer.start()).close();
    Thread.sleep(500);
    assertEquals(before, state());
    assertEquals(log, dashboardLog());
    station.send(new LogoutRequest());
  }

  @Test
  @DisplayName("20 stations close at once while another one saves and receives broadcasts")
  void manyCloseWhileSaving() throws Exception {
    TestClient desk = user();
    TestClient viewer = user();
    assertPresent(2);
    before = state();
    List<TestClient> leaving = new ArrayList<>(users(15));
    for (int i = 0; i < 5; i++) {
      leaving.add(guest());
    }
    assertPresent(20);

    int patient = TestServer.addPatient("P", "0900000001");
    Form form = new Form(TestServer.addCheckup(patient), patient);
    CyclicBarrier together = new CyclicBarrier(leaving.size() + 1);
    ExecutorService threads = Executors.newFixedThreadPool(leaving.size());
    try {
      List<Future<?>> closed = new ArrayList<>();
      for (int i = 0; i < leaving.size(); i++) {
        TestClient station = leaving.get(i);
        boolean crash = i % 2 == 0;
        closed.add(threads.submit(() -> {
          together.await();
          if (crash) {
            station.abort();
          } else {
            station.close();
          }
          return null;
        }));
      }
      for (int i = 0; i < 30; i++) {
        if (i == 5) {
          together.await();
        }
        form.diagnosis = "save" + i;
        SaveCheckupRes reply = desk.request(form.packet(), SaveCheckupRes.class);
        assertTrue(reply.isSuccess(), reply.getMessage());
      }
      for (Future<?> f : closed) {
        f.get();
      }
    } finally {
      threads.shutdownNow();
    }
    assertBackToStart();
    assertEquals("save29", TestServer.query("SELECT diagnosis FROM Checkup WHERE checkup_id=?", form.checkupId));
    for (TestClient station : List.of(desk, viewer)) {
      GetCheckUpQueueUpdateResponse update;
      do {
        update = station.require(GetCheckUpQueueUpdateResponse.class);
      } while (!Arrays.deepToString(update.getQueue()).contains("save29"));
    }
  }

  @Test
  @DisplayName("a station that reconnects gets a new session and can work")
  void reconnect() throws Exception {
    user().close();
    int oldSession = SessionManager.getMaxSessionId();
    assertBackToStart();
    TestClient again = user();
    assertPresent(1);
    assertTrue(SessionManager.getMaxSessionId() > oldSession);
    assertNull(SessionManager.getChannelBySessionId(oldSession));
    int patient = TestServer.addPatient("P", "0900000001");
    Form form = new Form(TestServer.addCheckup(patient), patient);
    assertTrue(again.request(form.packet(), SaveCheckupRes.class).isSuccess());
    again.require(GetCheckUpQueueUpdateResponse.class);
  }

  /** Every map of SessionManager and the dashboard's client counter must have grown by this many. */
  private void assertPresent(int stations) throws Exception {
    Map<String, Integer> expected = new TreeMap<>(before);
    expected.replaceAll((name, size) -> size + stations);
    awaitState(expected);
  }

  private void assertBackToStart() throws Exception {
    awaitState(before);
  }

  private static void awaitState(Map<String, Integer> expected) throws Exception {
    long deadline = System.nanoTime() + REPLY.toNanos();
    while (!expected.equals(state()) && System.nanoTime() < deadline) {
      Thread.sleep(20);
    }
    assertEquals(expected, state());
  }

  private static Map<String, Integer> state() throws Exception {
    Map<String, Integer> result = new TreeMap<>();
    for (Field f : SessionManager.class.getDeclaredFields()) {
      if (Modifier.isStatic(f.getModifiers()) && Map.class.isAssignableFrom(f.getType())) {
        f.setAccessible(true);
        result.put(f.getName(), ((Map<?, ?>) f.get(null)).size());
      }
    }
    Field clients = ServerDashboard.class.getDeclaredField("connectedClients");
    clients.setAccessible(true);
    result.put("connectedClients", ((Number) clients.get(null)).intValue());
    return result;
  }

  private static String dashboardLog() throws Exception {
    Field f = ServerDashboard.class.getDeclaredField("logArea");
    f.setAccessible(true);
    JTextPane area = (JTextPane) f.get(ServerDashboard.getInstance());
    String[] text = new String[1];
    SwingUtilities.invokeAndWait(() -> text[0] = area.getText());
    return text[0];
  }

  private static long disconnectLines(int session) throws Exception {
    return dashboardLog().lines().filter(l -> l.endsWith("Máy con đã ngắt kết nối: phiên " + session)).count();
  }

  private static EmbeddedChannel embedded() {
    return new EmbeddedChannel(new ServerHandler()) {
      @Override
      protected SocketAddress remoteAddress0() {
        return new InetSocketAddress("127.0.0.1", 1);
      }
    };
  }
}
