package BsK.server.service;

import BsK.common.packet.req.GetSummaryRequest;
import BsK.common.packet.res.GetSummaryResponse;
import BsK.common.packet.res.GetSummaryResponse.Column;
import BsK.common.packet.res.GetSummaryResponse.DoctorDay;
import BsK.common.packet.res.GetSummaryResponse.DoctorSummary;
import BsK.common.packet.res.GetSummaryResponse.FrequentPatient;
import BsK.common.packet.res.GetSummaryResponse.Item;
import BsK.common.packet.res.GetSummaryResponse.PatientSummary;
import BsK.common.packet.res.GetSummaryResponse.TemplateUse;
import BsK.common.packet.res.GetSummaryResponse.Totals;
import BsK.common.packet.res.GetSummaryResponse.TypeCount;
import BsK.common.util.date.DateUtils;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Counts the visits, patients, services and medicines of a period, in total, per chart column and per doctor.
 * The status of a visit is ignored, because staff often forget to set it.
 */
public final class SummaryReport {

    private static final int KEPT_WITHIN_DAYS = 7;
    private static final int MAX_FREQUENT_PATIENTS = 200;

    private static final String SERVICES = """
            SELECT a.checkup_id, a.checkup_date, a.shift, i.service_id AS id, s.service_name AS name, '' AS unit,
                s.deleted, i.quantity, i.total_cost AS amount
            FROM CheckupService i JOIN Checkup a ON a.checkup_id = i.checkup_id
                LEFT JOIN Service s ON s.service_id = i.service_id
            WHERE a.checkup_date >= ? AND a.checkup_date < ?""";
    private static final String MEDICINES = """
            SELECT a.checkup_id, a.checkup_date, a.shift, i.med_id AS id, m.med_name AS name, m.med_unit AS unit,
                m.deleted, i.quantity_ordered AS quantity, i.total_price AS amount
            FROM OrderItem i JOIN Checkup a ON a.checkup_id = i.checkup_id
                LEFT JOIN Medicine m ON m.med_id = i.med_id
            WHERE a.checkup_date >= ? AND a.checkup_date < ?""";

    private final Connection conn;
    private final GetSummaryRequest request;
    /** The days of all visits ever, in order, per patient. */
    private final Map<Integer, List<LocalDate>> history = new HashMap<>();
    private final Map<String, Column> columns = new TreeMap<>(); // the keys sort by time

    private SummaryReport(Connection conn, GetSummaryRequest request) {
        this.conn = conn;
        this.request = request;
    }

    public static GetSummaryResponse create(Connection conn, GetSummaryRequest request) throws SQLException {
        // One read transaction, so that a check-in between two queries cannot make the numbers disagree.
        conn.setAutoCommit(false);
        try {
            return new SummaryReport(conn, request).create();
        } finally {
            conn.rollback();
            conn.setAutoCommit(true);
        }
    }

    private static final class DoctorCounter {
        final TypeCount exams = new TypeCount();
        final TypeCount ultrasounds = new TypeCount();
        final Map<String, DoctorDay> days = new TreeMap<>();

        DoctorDay day(LocalDate day) {
            return days.computeIfAbsent(day.toString(), k -> new DoctorDay());
        }
    }

    private GetSummaryResponse create() throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT customer_id, checkup_date FROM Checkup ORDER BY checkup_date");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                history.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>()).add(day(rs.getLong(2)));
            }
        }

        TypeCount visits = new TypeCount();
        int[] shifts = new int[3];
        Map<Integer, DoctorCounter> perDoctor = new HashMap<>();
        Map<Integer, FrequentPatient> perPatient = new HashMap<>();
        Map<Integer, Set<LocalDate>> patientDays = new HashMap<>();
        int[] ages = new int[6];

        try (PreparedStatement stmt = period("""
                SELECT a.checkup_date, a.customer_id, a.doctor_id, a.doctor_ultrasound_id, a.template_id, a.checkup_type, a.shift,
                    c.customer_last_name, c.customer_first_name, c.customer_number, c.customer_dob
                FROM Checkup a LEFT JOIN Customer c ON c.customer_id = a.customer_id
                WHERE a.checkup_date >= ? AND a.checkup_date < ? ORDER BY a.checkup_date""");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                long time = rs.getLong("checkup_date");
                LocalDate day = day(time);
                String type = rs.getString("checkup_type");
                int patientId = rs.getInt("customer_id");

                visits.add(type);
                shifts["0".equals(rs.getString("shift")) ? 0 : "1".equals(rs.getString("shift")) ? 1 : 2]++;
                Column column = column(day, rs.getString("shift"));
                column.getTypes().add(type);
                if (day.equals(history.get(patientId).get(0))) {
                    column.setFirstVisits(column.getFirstVisits() + 1);
                }

                DoctorCounter examiner = perDoctor.computeIfAbsent(rs.getInt("doctor_id"), k -> new DoctorCounter());
                examiner.exams.add(type);
                examiner.day(day).getExams().add(type);
                int ultrasoundId = rs.getInt("doctor_ultrasound_id");
                if (!rs.wasNull()) {
                    DoctorCounter sonographer = perDoctor.computeIfAbsent(ultrasoundId, k -> new DoctorCounter());
                    sonographer.ultrasounds.add(type);
                    DoctorDay doctorDay = sonographer.day(day);
                    doctorDay.getUltrasounds().add(type);
                    int templateId = rs.getInt("template_id");
                    if (!rs.wasNull()) {
                        doctorDay.getTemplates().merge(templateId, 1, Integer::sum);
                    }
                }

                FrequentPatient patient = perPatient.get(patientId);
                if (patient == null) {
                    LocalDate birth = day(rs.getLong("customer_dob"));
                    long age = ChronoUnit.YEARS.between(birth, day);
                    boolean known = rs.getObject("customer_dob") != null && age >= 0 && age <= 110;
                    ages[!known ? 5 : age < 20 ? 0 : age >= 50 ? 4 : (int) (age / 10) - 1]++;
                    patient = new FrequentPatient(patientId, (text(rs.getString("customer_last_name")) + " "
                            + text(rs.getString("customer_first_name"))).trim(), text(rs.getString("customer_number")),
                            known ? birth.getYear() : 0, 0, history.get(patientId).size(), 0);
                    perPatient.put(patientId, patient);
                }
                patient.setVisits(patient.getVisits() + 1);
                patient.setLastVisit(time);
                patientDays.computeIfAbsent(patientId, k -> new HashSet<>()).add(day);
            }
        }

        List<FrequentPatient> frequent = perPatient.values().stream().filter(p -> p.getAllVisits() > 1)
                .sorted(Comparator.comparingInt(FrequentPatient::getVisits)
                        .thenComparingInt(FrequentPatient::getAllVisits).reversed()
                        .thenComparingInt(FrequentPatient::getPatientId))
                .limit(MAX_FREQUENT_PATIENTS).toList();
        int[] appointments = appointments();
        PatientSummary patients = new PatientSummary(
                (int) patientDays.values().stream().filter(days -> days.size() > 1).count(),
                appointments[0], appointments[1], ages, frequent);

        List<Item> services = items(SERVICES, true);
        List<Item> medicines = items(MEDICINES, false);
        boolean compare = request.getPreviousToDate() > request.getPreviousFromDate();
        return new GetSummaryResponse(request, totals(request.getFromDate(), request.getToDate()),
                compare ? totals(request.getPreviousFromDate(), request.getPreviousToDate()) : null,
                visits, shifts, columns, doctors(perDoctor), patients, services, medicines, templates());
    }

    private PreparedStatement period(String sql) throws SQLException {
        return period(sql, request.getFromDate(), request.getToDate());
    }

    private PreparedStatement period(String sql, long from, long to) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement(sql);
        stmt.setLong(1, from);
        stmt.setLong(2, to);
        return stmt;
    }

    private static LocalDate day(long time) {
        return Instant.ofEpochMilli(time).atZone(DateUtils.VIETNAM_ZONE).toLocalDate();
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    private Column column(LocalDate day, String shift) {
        String key = switch (request.getGrouping()) {
            case SHIFT -> "0".equals(shift) || "1".equals(shift) ? shift : "?";
            case DAY -> day.toString();
            case MONTH -> day.toString().substring(0, 7);
        };
        return columns.computeIfAbsent(key, k -> new Column());
    }

    private Totals totals(long from, long to) throws SQLException {
        Totals totals = new Totals();
        Set<Integer> patients = new HashSet<>();
        Set<LocalDate> days = new HashSet<>();
        try (PreparedStatement stmt = period(
                "SELECT customer_id, checkup_date FROM Checkup WHERE checkup_date >= ? AND checkup_date < ?", from, to);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                LocalDate day = day(rs.getLong("checkup_date"));
                totals.setVisits(totals.getVisits() + 1);
                days.add(day);
                int patientId = rs.getInt("customer_id");
                if (patients.add(patientId) && !history.get(patientId).get(0).isBefore(day(from))) {
                    totals.setNewPatients(totals.getNewPatients() + 1);
                }
            }
        }
        totals.setPatients(patients.size());
        totals.setWorkingDays(days.size());
        String sums = "SELECT COUNT(DISTINCT checkup_id), COALESCE(SUM(amount), 0) FROM (%s)";
        try (PreparedStatement stmt = period(sums.formatted(SERVICES), from, to); ResultSet rs = stmt.executeQuery()) {
            rs.next();
            totals.setServiceVisits(rs.getInt(1));
            totals.setServiceAmount(rs.getLong(2));
        }
        try (PreparedStatement stmt = period(sums.formatted(MEDICINES), from, to); ResultSet rs = stmt.executeQuery()) {
            rs.next();
            totals.setMedicineVisits(rs.getInt(1));
            totals.setMedicineAmount(rs.getLong(2));
        }
        return totals;
    }

    /** Services or medicines of the period, most used first. Also adds their amounts to the chart columns. */
    private List<Item> items(String sql, boolean services) throws SQLException {
        Map<Integer, Item> items = new HashMap<>();
        Map<Integer, Set<Integer>> visits = new HashMap<>();
        try (PreparedStatement stmt = period(sql); ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                long amount = rs.getLong("amount");
                Item item = items.get(id);
                if (item == null) {
                    item = new Item(text(rs.getString("name")), text(rs.getString("unit")), rs.getBoolean("deleted"), 0, 0, 0);
                    items.put(id, item);
                }
                item.setQuantity(item.getQuantity() + rs.getLong("quantity"));
                item.setAmount(item.getAmount() + amount);
                visits.computeIfAbsent(id, k -> new HashSet<>()).add(rs.getInt("checkup_id"));

                Column column = column(day(rs.getLong("checkup_date")), rs.getString("shift"));
                if (services) {
                    column.setServiceAmount(column.getServiceAmount() + amount);
                } else {
                    column.setMedicineAmount(column.getMedicineAmount() + amount);
                }
            }
        }
        items.forEach((id, item) -> item.setVisits(visits.get(id).size()));
        return items.values().stream().sorted(Comparator.comparingInt(Item::getVisits)
                .thenComparingLong(Item::getAmount).reversed().thenComparing(Item::getName)).toList();
    }

    private List<TemplateUse> templates() throws SQLException {
        List<TemplateUse> templates = new ArrayList<>();
        try (PreparedStatement stmt = period("""
                SELECT a.template_id, t.template_name, a.doctor_ultrasound_id, d.doctor_last_name || ' ' || d.doctor_first_name AS doctor,
                    COUNT(*) AS visits, SUM(a.template_estimated) AS estimated
                FROM Checkup a LEFT JOIN CheckupTemplate t ON t.template_id = a.template_id
                    LEFT JOIN Doctor d ON d.doctor_id = a.doctor_ultrasound_id
                WHERE a.checkup_date >= ? AND a.checkup_date < ? AND a.template_id IS NOT NULL
                GROUP BY a.template_id, a.doctor_ultrasound_id
                ORDER BY visits DESC, a.template_id, a.doctor_ultrasound_id""");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                templates.add(new TemplateUse(rs.getInt("template_id"), text(rs.getString("template_name")).trim(),
                        rs.getInt("doctor_ultrasound_id"), text(rs.getString("doctor")).trim(), rs.getInt("visits"), rs.getInt("estimated")));
            }
        }
        return templates;
    }

    /** Number of re-checks due in the period (future dates are not due yet), and how many patients came back. */
    private int[] appointments() throws SQLException {
        long tomorrow = LocalDate.now(DateUtils.VIETNAM_ZONE).plusDays(1).atStartOfDay(DateUtils.VIETNAM_ZONE)
                .toInstant().toEpochMilli();
        int[] result = new int[2];
        // Visits without a re-check hold an empty text or NULL instead of a number.
        try (PreparedStatement stmt = period("""
                SELECT customer_id, checkup_date, reCheckupDate FROM Checkup
                WHERE typeof(reCheckupDate) = 'integer' AND reCheckupDate >= ? AND reCheckupDate < ?""",
                request.getFromDate(), Math.min(request.getToDate(), tomorrow));
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                LocalDate visit = day(rs.getLong("checkup_date"));
                LocalDate due = day(rs.getLong("reCheckupDate"));
                if (due.isAfter(visit)) {
                    result[0]++;
                    boolean kept = history.get(rs.getInt("customer_id")).stream()
                            .anyMatch(d -> d.isAfter(visit) && !d.isAfter(due.plusDays(KEPT_WITHIN_DAYS)));
                    result[1] += kept ? 1 : 0;
                }
            }
        }
        return result;
    }

    /** Every current doctor, also without visits, and former doctors who have visits in the period. */
    private List<DoctorSummary> doctors(Map<Integer, DoctorCounter> perDoctor) throws SQLException {
        List<DoctorSummary> doctors = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement("""
                SELECT doctor_id, doctor_last_name || ' ' || doctor_first_name AS name, deleted
                FROM Doctor ORDER BY doctor_id""");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("doctor_id");
                boolean deleted = rs.getBoolean("deleted");
                DoctorCounter counter = perDoctor.get(id);
                if (counter == null) {
                    if (deleted) {
                        continue;
                    }
                    counter = new DoctorCounter();
                }
                doctors.add(new DoctorSummary(id, rs.getString("name").trim(), deleted, counter.exams,
                        counter.ultrasounds, counter.days));
            }
        }
        return doctors;
    }
}
