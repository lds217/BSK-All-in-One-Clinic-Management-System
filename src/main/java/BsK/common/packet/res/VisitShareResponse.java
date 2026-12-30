package BsK.common.packet.res;

import BsK.common.packet.Packet;
import lombok.Value;

@Value
public class VisitShareResponse implements Packet {
  String station;
  long seq; // of the request
  boolean success;
  String url;     // of the visit, for LINK
  String message; // for the doctor; empty if there is nothing to say
}
