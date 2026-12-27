package BsK.common.packet.res;

import BsK.common.packet.Packet;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class AddPatientResponse implements Packet {
    public boolean success;
    public int patientId;
    public String message;
    /** An existing patient was updated instead of adding a new one. */
    private boolean updated;
    /** Existing patients the receptionist must decide about. Null when the server is older. */
    private List<PatientMatch> matches;

    public AddPatientResponse(boolean success, int patientId, String message) {
        this(success, patientId, message, false, List.of());
    }

}
