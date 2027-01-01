package BsK.common.packet.res;

import BsK.common.packet.Packet;
import lombok.AllArgsConstructor;
import lombok.Data;

@AllArgsConstructor
@Data
public class SaveClinicInfoResponse implements Packet {
    private boolean success;
    private String message; // why it was not saved
}
