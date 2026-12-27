package BsK.common.packet.req;

import BsK.common.packet.Packet;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@AllArgsConstructor
@Data
public class AddPatientRequest implements Packet {
    private String patientFirstName;
    private String patientLastName;
    private long patientDob;
    private String patientPhone;
    private String patientAddress;
    private String patientGender;
    private String patientCccdDdcn;
    /** The existing patient whose data must be replaced, or 0 to add a new one. */
    private int overwritePatientId;
    /** Add the patient although another one has the same name and birth year. */
    private boolean createAnyway;

    public AddPatientRequest(String patientFirstName, String patientLastName, long patientDob, String patientPhone,
                             String patientAddress, String patientGender, String patientCccdDdcn) {
        this(patientFirstName, patientLastName, patientDob, patientPhone, patientAddress, patientGender,
                patientCccdDdcn, 0, false);
    }
}
