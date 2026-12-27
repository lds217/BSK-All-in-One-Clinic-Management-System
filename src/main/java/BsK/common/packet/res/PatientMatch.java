package BsK.common.packet.res;

import lombok.AllArgsConstructor;
import lombok.Data;

/** An existing patient that looks like the one being added, and why. */
@Data
@AllArgsConstructor
public class PatientMatch {
    private int patientId;
    private String name;
    private long dob;
    private String phone;
    private String address;
    private String gender;
    private String cccd;
    private boolean samePhone;
    private boolean sameCccd;
    private boolean sameNameAndBirthYear;
}
