package BsK.common.util;

import BsK.common.entity.Status;
import BsK.common.packet.req.CallPatientRequest;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.util.date.DateUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * The numbers called into each room today, kept in memory only. Every station has one, and so does the server, which
 * passes its own on to a station that logs in later. A call without a patient is a paper ticket (patient id -1).
 */
public final class RoomCalls {
    public static final int ROOMS = 3;

    /** Room id of the message that frees all rooms and starts again at number 1, e.g. for the afternoon. */
    private static final int ALL_ROOMS = 0;
    private static final int NO_PATIENT = -1;

    private final Supplier<LocalDate> today;
    private final Map<Integer, CallPatientResponse> rooms = new TreeMap<>();
    private CallPatientResponse highest;
    private LocalDate day;

    public RoomCalls() {
        this(() -> LocalDate.now(DateUtils.VIETNAM_ZONE));
    }

    public RoomCalls(Supplier<LocalDate> today) {
        this.today = today;
    }

    public static CallPatientRequest ticket(int room, int number) {
        return new CallPatientRequest(room, NO_PATIENT, String.format("%02d", number), Status.PROCESSING);
    }

    /** The server fills in the number, so two rooms that call at the same moment do not get the same one. */
    public static CallPatientRequest nextTicket(int room) {
        return new CallPatientRequest(room, NO_PATIENT, "", Status.PROCESSING);
    }

    public static CallPatientRequest free(int room) {
        return new CallPatientRequest(room, NO_PATIENT, "", Status.EMPTY);
    }

    public static CallPatientRequest startOver() {
        return free(ALL_ROOMS);
    }

    /** On the server: carries out the request and returns what all stations have to know. */
    public synchronized CallPatientResponse accept(CallPatientRequest request) {
        boolean wantsNext = nextTicket(request.getRoomId()).equals(request);
        CallPatientRequest r = wantsNext ? ticket(request.getRoomId(), next()) : request;
        CallPatientResponse call = new CallPatientResponse(r.getPatientId(), r.getRoomId(), r.getQueueNumber(), r.getStatus());
        add(call);
        return call;
    }

    public synchronized void add(CallPatientResponse call) {
        forgetYesterday();
        if (call.getRoomId() == ALL_ROOMS) {
            clear();
            return;
        }
        rooms.put(call.getRoomId(), call);
        if (call.getStatus() == Status.PROCESSING && number(call) > number(highest)) {
            highest = call;
        }
    }

    /** The call this room is busy with, or null if the room is free. */
    public synchronized CallPatientResponse inRoom(int room) {
        forgetYesterday();
        CallPatientResponse call = rooms.get(room);
        return call != null && call.getStatus() == Status.PROCESSING ? call : null;
    }

    /** One more than the highest number called so far. Calling an earlier number again does not change it. */
    public synchronized int next() {
        forgetYesterday();
        return number(highest) + 1;
    }

    /** What another station has to add, in this order, to know the same. */
    public synchronized List<CallPatientResponse> replay() {
        forgetYesterday();
        List<CallPatientResponse> calls = new ArrayList<>();
        if (highest != null) {
            calls.add(resent(highest));
        }
        rooms.values().forEach(call -> calls.add(resent(call)));
        return calls;
    }

    private static CallPatientResponse resent(CallPatientResponse call) {
        return new CallPatientResponse(call.getPatientId(), call.getRoomId(), call.getQueueNumber(), call.getStatus(), true);
    }

    /** The same call for a screen that may not know which patient it is. */
    public static CallPatientResponse withoutPatient(CallPatientResponse call) {
        return new CallPatientResponse(NO_PATIENT, call.getRoomId(), call.getQueueNumber(), call.getStatus(), call.isResent());
    }

    public synchronized void clear() {
        rooms.clear();
        highest = null;
    }

    private void forgetYesterday() {
        LocalDate now = today.get();
        if (!now.equals(day)) {
            clear();
            day = now;
        }
    }

    /** Whether a paper ticket was called, not a patient of the queue. */
    public static boolean isTicket(CallPatientResponse call) {
        return call != null && call.getPatientId() == NO_PATIENT;
    }

    /** The number as a number, 0 if there is none. */
    public static int number(CallPatientResponse call) {
        return call == null ? 0 : number(call.getQueueNumber());
    }

    public static int number(String queueNumber) {
        if (queueNumber == null) {
            return 0;
        }
        try {
            return Integer.parseInt(queueNumber.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
