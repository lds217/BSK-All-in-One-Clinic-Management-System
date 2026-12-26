package BsK.common.packet.res;

import BsK.common.packet.Packet;
import lombok.AllArgsConstructor;
import lombok.Data;

@AllArgsConstructor
@Data
public class HandshakeCompleteResponse implements Packet {
  int protocolVersion; // Protocol.VERSION of the server; 0 if the server is too old to send it
}
