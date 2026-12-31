package BsK.client.ui.component.CheckUpPage;

import BsK.client.network.handler.ClientHandler;
import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.Theme;
import BsK.common.packet.req.VisitShareRequest;
import BsK.common.packet.req.VisitShareRequest.Action;
import BsK.common.packet.res.VisitShareResponse;
import BsK.common.util.network.NetworkUtil;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;

/**
 * Asks the server for the Google Drive link of a visit, and to send its printed result there. A request is sent again after 2, 4, 8, ...
 * seconds with the same number, until the answer with that number arrives.
 */
@Slf4j
public final class VisitShare {

  private static final String STATION = UUID.randomUUID().toString();
  private static final AtomicLong SEQ = new AtomicLong();
  private static final int LINK_RETRIES = 3;  // gives up after 30 seconds
  private static final int SHARE_RETRIES = 6; // gives up after 4 minutes; the server answers once all is uploaded
  private static final long FIRST_PAUSE_MILLIS = 2_000;

  private static final Map<Long, CompletableFuture<VisitShareResponse>> open = new ConcurrentHashMap<>();
  private static final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(task -> {
    Thread thread = new Thread(task, "visit-share");
    thread.setDaemon(true);
    return thread;
  });

  private VisitShare() {}

  public static void onResponse(VisitShareResponse response) {
    if (!STATION.equals(response.getStation())) {
      return;
    }
    CompletableFuture<VisitShareResponse> request = open.remove(response.getSeq());
    if (request != null) { // else an answer to a repeated or replaced request
      request.complete(response);
    }
  }

  /**
   * The link of the visit for its QR code. Blocks the window, not the program, while the server is asked.
   * If there is no link, the answer is not successful and says why.
   */
  static VisitShareResponse askLink(Component parent, String checkupId) {
    var request = send(Action.LINK, checkupId, List.of(), null, LINK_RETRIES);
    try {
      return request.get(300, TimeUnit.MILLISECONDS); // the usual case: the folder exists
    } catch (TimeoutException e) {
      showWaiting(parent, request);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (ExecutionException e) {
      log.warn("No link for checkup {}", checkupId, e.getCause());
    }
    try {
      if (request.isDone()) {
        return request.join();
      }
    } catch (RuntimeException e) {
      log.warn("No link for checkup {}: {}", checkupId, e.toString());
    }
    request.cancel(false);
    return new VisitShareResponse(STATION, -1, false, "", "Máy chủ chưa trả lời.");
  }

  private static void showWaiting(Component parent, CompletableFuture<VisitShareResponse> request) {
    JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), "Mã QR", JDialog.ModalityType.APPLICATION_MODAL);
    JPanel content = new JPanel(new BorderLayout(0, 22));
    content.setBackground(Theme.CARD);
    content.setBorder(BorderFactory.createEmptyBorder(22, 32, 20, 32)); // as a message box
    JLabel text = Theme.label("Đang tạo mã QR...", Font.PLAIN, 16, Theme.INK);
    text.setIcon(Icons.of("clock", 32, Theme.ACCENT));
    text.setIconTextGap(14);
    content.add(text, BorderLayout.CENTER);
    JButton cancel = Theme.plainButton("Bỏ qua");
    cancel.addActionListener(e -> dialog.dispose());
    content.add(cancel, BorderLayout.SOUTH);
    dialog.setContentPane(content);
    dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    dialog.pack();
    dialog.setLocationRelativeTo(parent);
    request.whenComplete((answer, error) -> SwingUtilities.invokeLater(dialog::dispose));
    if (!request.isDone()) {
      dialog.setVisible(true);
    }
  }

  /** The link of the visit's folder if it has one; creates nothing. */
  static CompletableFuture<VisitShareResponse> find(String checkupId) {
    return send(Action.FIND, checkupId, List.of(), null, LINK_RETRIES);
  }

  static CompletableFuture<VisitShareResponse> share(String checkupId, List<String> imageNames, byte[] report) {
    return send(Action.SHARE, checkupId, imageNames, report, SHARE_RETRIES);
  }

  static CompletableFuture<VisitShareResponse> clear(String checkupId) {
    return send(Action.CLEAR, checkupId, List.of(), null, SHARE_RETRIES);
  }

  private static CompletableFuture<VisitShareResponse> send(Action action, String checkupId, List<String> imageNames, byte[] report,
      int retries) {
    var packet = new VisitShareRequest(STATION, SEQ.incrementAndGet(), checkupId, action, List.copyOf(imageNames), report);
    var request = new CompletableFuture<VisitShareResponse>();
    open.put(packet.getSeq(), request);
    request.whenComplete((answer, error) -> open.remove(packet.getSeq()));
    attempt(packet, request, retries, FIRST_PAUSE_MILLIS);
    return request;
  }

  private static void attempt(VisitShareRequest packet, CompletableFuture<VisitShareResponse> request, int retries, long pause) {
    if (request.isDone()) {
      return;
    }
    try {
      NetworkUtil.sendPacket(ClientHandler.ctx.channel(), packet);
    } catch (RuntimeException e) {
      log.warn("Could not send {}: {}", packet, e.toString());
    }
    timer.schedule(() -> {
      if (request.isDone()) {
        return;
      }
      if (retries == 0) {
        request.completeExceptionally(new TimeoutException("no answer to " + packet));
      } else {
        log.info("No answer yet, sending again: {}", packet);
        attempt(packet, request, retries - 1, pause * 2);
      }
    }, pause, TimeUnit.MILLISECONDS);
  }
}
