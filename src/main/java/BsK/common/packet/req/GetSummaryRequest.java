package BsK.common.packet.req;

import BsK.common.packet.Packet;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Asks for the statistics of a period. Admins only. Every end is the first millisecond after the period. */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class GetSummaryRequest implements Packet {
    private long fromDate;
    private long toDate;
    private long previousFromDate; // the period to compare with; empty (0 to 0) for none
    private long previousToDate;
    private Grouping grouping;

    /** What one column of the charts stands for. */
    public enum Grouping { SHIFT, DAY, MONTH }
}
