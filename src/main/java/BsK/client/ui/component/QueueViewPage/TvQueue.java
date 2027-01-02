package BsK.client.ui.component.QueueViewPage;

import BsK.client.network.handler.ClientHandler;
import BsK.common.entity.Patient;
import BsK.common.packet.Packet;
import BsK.common.packet.req.CallPatientRequest;
import BsK.common.packet.req.WatchRoomsRequest;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.util.RoomCalls;
import BsK.common.util.network.NetworkUtil;

import javax.swing.SwingUtilities;
import java.awt.Window;
import java.util.prefs.Preferences;

/**
 * The waiting room TV of this station. It belongs to the program and not to a page, so the TV stays correct while the
 * staff work on any page. {@link ClientHandler} passes every call and queue on to it.
 */
public final class TvQueue {
    public static final int ROOMS = RoomCalls.ROOMS;

    private static final RoomCalls CALLS = new RoomCalls();
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(TvQueue.class);
    private static final String OWN_ROOM = "room";
    private static final String SOUND = "sound";

    // Used by the Swing thread only
    private static String[][] queue = {}; // to know which numbers are entered; the TV never shows patients
    private static TvWindow tv;
    private static TvControls controls;
    private static int lastCalledRoom; // by this station, 0 if none

    private TvQueue() {}

    /** Opens the small window that switches the TV on and calls numbers. */
    public static void showControls(Window app) {
        if (controls == null) {
            controls = new TvControls(app);
        }
        controls.refresh();
        controls.setVisible(true);
        controls.toFront();
    }

    public static void onCall(CallPatientResponse call) {
        CALLS.add(call);
        SwingUtilities.invokeLater(() -> {
            if (tv != null && !call.isResent() && inRoom(call.getRoomId()) != null) {
                tv.announce(call.getRoomId());
                if (isSoundOn()) {
                    CallVoice.call(RoomCalls.number(call), call.getRoomId());
                }
            }
            refresh();
        });
    }

    public static void onQueue(String[][] rows) {
        SwingUtilities.invokeLater(() -> queue = rows == null ? new String[0][] : rows);
    }

    /** All rooms in one line, e.g. "P1: 15  P2: -  P3: 14". */
    public static String summary() {
        StringBuilder text = new StringBuilder();
        for (int room = 1; room <= ROOMS; room++) {
            CallPatientResponse call = inRoom(room);
            text.append(room == 1 ? "" : "  ").append('P').append(room).append(": ")
                    .append(call == null ? "-" : call.getQueueNumber());
        }
        return text.toString();
    }

    /** The call this room is busy with, or null if the room is free. */
    public static CallPatientResponse inRoom(int room) {
        return CALLS.inRoom(room);
    }

    /** The room this station stands in, as last chosen on the check-up page. */
    public static int ownRoom() {
        return Math.max(1, Math.min(ROOMS, PREFERENCES.getInt(OWN_ROOM, 1)));
    }

    public static void setOwnRoom(int room) {
        PREFERENCES.putInt(OWN_ROOM, room);
    }

    static void callNext(int room) {
        call(RoomCalls.nextTicket(room));
    }

    static void call(CallPatientRequest request) {
        lastCalledRoom = request.getRoomId();
        send(request);
    }

    /** The paper ticket this station called last and that is not in the queue yet, or 0. */
    public static int ticketToEnter() {
        CallPatientResponse call = inRoom(lastCalledRoom);
        if (!RoomCalls.isTicket(call)) {
            return 0;
        }
        int number = RoomCalls.number(call);
        for (String[] row : queue) {
            if (RoomCalls.number(new Patient(row).getQueueNumber()) == number) {
                return 0;
            }
        }
        return number;
    }

    /** On logout: the TV gets no more updates. */
    public static void close() {
        if (tv != null) {
            tv.dispose();
        }
        if (controls != null) {
            controls.dispose();
            controls = null;
        }
        CALLS.clear();
        lastCalledRoom = 0;
        queue = new String[0][];
    }

    static int nextNumber() {
        return CALLS.next();
    }

    /** Whether this station also speaks the calls while its TV is open. */
    static boolean isSoundOn() {
        return PREFERENCES.getBoolean(SOUND, true);
    }

    static void setSoundOn(boolean on) {
        PREFERENCES.putBoolean(SOUND, on);
        if (!on) {
            CallVoice.stop();
        }
        refresh();
    }

    static boolean isTvOpen() {
        return tv != null;
    }

    static void toggleTv(Window app) {
        if (tv != null) {
            tv.dispose();
        } else {
            openTv(app);
        }
    }

    /** For a PC that only shows the TV: nobody has to log in. The server then sends the calls, but no patients. */
    public static void openWithoutLogin(Window app) {
        send(new WatchRoomsRequest());
        if (tv == null) {
            openTv(app);
        } else {
            tv.toFront();
        }
    }

    private static void openTv(Window app) {
        tv = new TvWindow(app, () -> {
            tv = null;
            CallVoice.stop();
            refresh();
        });
        tv.open();
        refresh();
    }

    static boolean isFullScreen() {
        return tv != null && tv.isFullScreen();
    }

    static void toggleFullScreen() {
        if (tv != null) {
            tv.setFullScreen(!tv.isFullScreen());
            refresh();
        }
    }

    static void send(Packet packet) {
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), packet);
    }

    private static void refresh() {
        if (tv != null) {
            tv.refresh();
        }
        if (controls != null) {
            controls.refresh();
        }
    }
}
