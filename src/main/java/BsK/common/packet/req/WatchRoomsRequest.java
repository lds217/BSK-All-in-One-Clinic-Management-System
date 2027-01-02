package BsK.common.packet.req;

import BsK.common.packet.Packet;
import lombok.Data;

/**
 * From a PC that only shows the waiting room TV and where nobody logs in. The server answers with the clinic's details
 * and the rooms, and sends every later call, but nothing about patients.
 */
@Data
public class WatchRoomsRequest implements Packet {
}
