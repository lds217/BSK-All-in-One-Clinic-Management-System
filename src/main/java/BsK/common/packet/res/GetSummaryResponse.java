package BsK.common.packet.res;

import BsK.common.packet.Packet;
import BsK.common.packet.req.GetSummaryRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GetSummaryResponse implements Packet {
    private GetSummaryRequest request; // the question this answers, so that a late answer can be ignored
    private Totals totals;
    private Totals previous;           // null if no period to compare with was given
    private TypeCount visits;
    private int[] shifts;              // visits in the morning, in the afternoon, and with no shift recorded
    /**
     * One entry per chart column, in order. Keys: "0" morning, "1" afternoon, "?" unknown for SHIFT;
     * yyyy-MM-dd for DAY; yyyy-MM for MONTH. Columns without visits are left out.
     */
    private Map<String, Column> columns;
    private List<DoctorSummary> doctors;
    private PatientSummary patients;
    private List<Item> services;
    private List<Item> medicines;
    private List<TemplateUse> templates; // visits with a known template, most used first

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Totals {
        private int visits;
        private int patients;       // different people; one person may have several visits
        private int newPatients;    // of these, people who had never visited before
        private int workingDays;    // days with at least one visit
        private int serviceVisits;  // visits with at least one service
        private long serviceAmount;
        private int medicineVisits; // visits with at least one medicine
        private long medicineAmount;
    }

    /** Number of visits per checkup type. */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TypeCount {
        private int pregnancy;   // THAI
        private int gynecology;  // PHỤ KHOA
        private int other;       // everything else, including types that are no longer offered

        public void add(String checkupType) {
            switch (checkupType == null ? "" : checkupType.trim()) {
                case "THAI" -> pregnancy++;
                case "PHỤ KHOA" -> gynecology++;
                default -> other++;
            }
        }

        public int total() {
            return pregnancy + gynecology + other;
        }
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Column {
        private TypeCount types = new TypeCount();
        private int firstVisits; // visits of people who had never come before
        private long serviceAmount;
        private long medicineAmount;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DoctorSummary {
        private int doctorId;
        private String name;
        private boolean deleted;
        private TypeCount exams;       // visits where this is the examining doctor
        private TypeCount ultrasounds; // visits where this is the ultrasound doctor
        private Map<String, DoctorDay> days; // days with an exam or an ultrasound, in order; keys yyyy-MM-dd
    }

    /** What one doctor did on one day. */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DoctorDay {
        private TypeCount exams = new TypeCount();
        private TypeCount ultrasounds = new TypeCount();
        private Map<Integer, Integer> templates = new HashMap<>(); // ultrasounds per template, if it is known
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PatientSummary {
        private int repeatPatients;   // people who came on two or more days of the period
        private int appointments;     // re-checks that were due in the period, up to today
        private int keptAppointments; // of these, patients who came back at most 7 days after the date
        private int[] ages;           // people under 20, 20-29, 30-39, 40-49, 50 and over, unknown
        private List<FrequentPatient> frequent; // people with several visits, most visits in the period first
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class FrequentPatient {
        private int patientId;
        private String name;
        private String phone;
        private int birthYear; // 0 if unknown
        private int visits;    // in the period
        private int allVisits; // ever
        private long lastVisit;
    }

    /** How often one ultrasound doctor used one template. */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TemplateUse {
        private int templateId;
        private String template;  // empty if it has been deleted
        private int doctorId;     // 0 if no ultrasound doctor was recorded
        private String doctor;    // empty if there is none
        private int visits;
        private int estimated;    // of these, visits whose template was guessed from the text
    }

    /** A service or a medicine. */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Item {
        private String name;
        private String unit;  // empty for services
        private boolean deleted;
        private int visits;   // visits in which it was used
        private long quantity;
        private long amount;
    }
}
