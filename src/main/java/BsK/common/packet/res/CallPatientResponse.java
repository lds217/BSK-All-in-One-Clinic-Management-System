package BsK.common.packet.res;

import BsK.common.entity.Status;
import BsK.common.packet.Packet;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CallPatientResponse implements Packet {
    int patientId;
    int roomId;
    String queueNumber;
    Status status;
    /** An earlier call, sent to a station that has just logged in: it is shown, but not announced again. */
    boolean resent;

    public CallPatientResponse(int patientId, int roomId, String queueNumber, Status status) {
        this(patientId, roomId, queueNumber, status, false);
    }
}
