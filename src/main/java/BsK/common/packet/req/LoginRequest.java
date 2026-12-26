package BsK.common.packet.req;

import BsK.common.packet.Packet;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@AllArgsConstructor
@Data

public class LoginRequest implements Packet {
  String username;
  String password;
  int shift;
  int protocolVersion; // Protocol.VERSION of the client; 0 if the client is too old to send it
}