package BsK.common.packet.req;

import BsK.common.packet.Packet;
import lombok.AllArgsConstructor;
import lombok.Data;

/** An admin changes the clinic's details in the database. All stations get them with a ClinicInfoResponse. */
@AllArgsConstructor
@Data
public class SaveClinicInfoRequest implements Packet {
    private String clinicName;
    private String clinicAddress;
    private String clinicPhone;
    private String clinicPrefix;
}
