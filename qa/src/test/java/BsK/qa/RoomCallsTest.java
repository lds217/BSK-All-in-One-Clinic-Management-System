package BsK.qa;

import static org.junit.jupiter.api.Assertions.*;

import BsK.common.entity.Status;
import BsK.common.packet.req.CallPatientRequest;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.util.RoomCalls;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Paper ticket numbers called into the rooms, as the waiting room TV shows them. */
class RoomCallsTest extends ServerTestBase {
  private LocalDate day = LocalDate.of(2026, 12, 29);
  private final RoomCalls calls = new RoomCalls(() -> day);

  private static CallPatientResponse asSent(CallPatientRequest r) {
    return new CallPatientResponse(r.getPatientId(), r.getRoomId(), r.getQueueNumber(), r.getStatus());
  }

  private static String number(RoomCalls calls, int room) {
    CallPatientResponse call = calls.inRoom(room);
    return call == null ? null : call.getQueueNumber();
  }

  @Test
  @DisplayName("the next number follows the highest one, whichever room called it")
  void nextNumber() {
    assertEquals(1, calls.next());
    calls.add(asSent(RoomCalls.ticket(1, 14)));
    calls.add(asSent(RoomCalls.ticket(2, 15)));
    assertEquals(16, calls.next());
    calls.add(asSent(RoomCalls.ticket(1, 3))); // someone who was away
    assertEquals(16, calls.next());
    assertEquals("03", number(calls, 1));
    assertEquals("15", number(calls, 2));
    calls.add(new CallPatientResponse(77, 1, "16", Status.PROCESSING)); // called from the check-up page
    assertEquals(17, calls.next());
    calls.add(new CallPatientResponse(78, 1, null, Status.PROCESSING)); // must not break anything
    assertEquals(17, calls.next());
  }

  @Test
  @DisplayName("a room can be freed, all can start over, and a new day starts at 1")
  void freeAndStartOver() {
    calls.add(asSent(RoomCalls.ticket(1, 8)));
    calls.add(asSent(RoomCalls.free(1)));
    assertNull(calls.inRoom(1));
    assertEquals(9, calls.next());
    calls.add(asSent(RoomCalls.ticket(2, 9)));
    calls.add(asSent(RoomCalls.startOver()));
    assertNull(calls.inRoom(2));
    assertEquals(1, calls.next());
    calls.add(asSent(RoomCalls.ticket(2, 30)));
    day = day.plusDays(1);
    assertNull(calls.inRoom(2));
    assertEquals(1, calls.next());
    assertTrue(calls.replay().isEmpty());
  }

  @Test
  @DisplayName("rooms that call the next number at the same moment each get another one")
  void sameMoment() throws Exception {
    List<TestClient> rooms = users(2);
    rooms.get(0).send(RoomCalls.startOver());
    rooms.get(0).send(RoomCalls.ticket(1, 14));
    for (TestClient room : rooms) {
      room.require(CallPatientResponse.class);
      room.require(CallPatientResponse.class);
    }
    for (int round = 0; round < 10; round++) {
      sendTogether(rooms, i -> RoomCalls.nextTicket(i + 1));
      List<String> expected = List.of(String.valueOf(15 + 2 * round), String.valueOf(16 + 2 * round));
      for (TestClient room : rooms) {
        assertEquals(expected, List.of(room.require(CallPatientResponse.class).getQueueNumber(),
            room.require(CallPatientResponse.class).getQueueNumber()));
      }
    }
    rooms.get(0).send(RoomCalls.startOver());
  }

  @Test
  @DisplayName("a station that logs in later knows the rooms and the next number")
  void lateStation() throws Exception {
    TestClient desk = user();
    TestClient early = user();
    desk.send(RoomCalls.startOver());
    desk.send(RoomCalls.ticket(1, 14));
    desk.send(RoomCalls.ticket(2, 15));
    desk.send(RoomCalls.ticket(2, 5));
    desk.send(RoomCalls.free(1));
    RoomCalls seen = new RoomCalls();
    for (int i = 0; i < 5; i++) {
      CallPatientResponse call = early.require(CallPatientResponse.class);
      assertFalse(call.isResent());
      seen.add(call);
    }

    TestClient late = user();
    RoomCalls told = new RoomCalls();
    for (int i = 0; i < 3; i++) { // the highest call and both rooms
      CallPatientResponse call = late.require(CallPatientResponse.class);
      assertTrue(call.isResent(), "an old call is not spoken again");
      told.add(call);
    }
    for (RoomCalls station : new RoomCalls[] {seen, told}) {
      assertNull(station.inRoom(1));
      assertEquals("05", number(station, 2));
      assertEquals(16, station.next());
    }

    TestClient guest = guest();
    desk.send(RoomCalls.startOver());
    late.require(CallPatientResponse.class);
    assertTrue(guest.drain(CallPatientResponse.class).isEmpty(), "calls only go to stations that are logged in");
  }
}
