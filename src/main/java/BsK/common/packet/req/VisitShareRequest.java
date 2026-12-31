package BsK.common.packet.req;

import BsK.common.packet.Packet;
import java.util.List;
import lombok.ToString;
import lombok.Value;

/**
 * The link of a visit on Google Drive, and the printed result that goes there. The station sends the same request again until it is answered;
 * station and seq tell the server that it is the same one.
 */
@Value
public class VisitShareRequest implements Packet {
  public enum Action {
    /** Asks for the link of the visit, for the QR code. Shows nothing to the patient yet. */
    LINK,
    /** Asks for the link of the visit, to look at its folder. Creates nothing; the link is empty if there is no folder. */
    FIND,
    /** The result was printed with the QR code: it and its images replace those of the last print. Answered when done. */
    SHARE,
    /** Moves everything the program has sent for the visit to the trash of Drive. The folder and its link stay. */
    CLEAR
  }

  String station; // one run of the client
  long seq;       // higher for every new request of the station
  String checkupId;
  Action action;
  List<String> imageNames; // for SHARE
  @ToString.Exclude
  byte[] report;           // for SHARE: the printed result as PDF
}
