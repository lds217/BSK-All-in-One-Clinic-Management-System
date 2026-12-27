package BsK.server.service;

import BsK.common.packet.req.AddPatientRequest;
import BsK.common.packet.res.AddPatientResponse;
import BsK.common.packet.res.PatientMatch;
import BsK.common.util.date.DateUtils;
import BsK.common.util.text.CccdUtils;
import BsK.common.util.text.PhoneUtils;
import BsK.common.util.text.TextUtils;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Adds a patient unless one with the same phone, the same CCCD, or the same name and birth year
 * exists. In that case nothing is written and the matches are returned, so that the receptionist can
 * choose: update an existing patient, or (only when just the name and birth year match) add a new one.
 */
public final class PatientRegistration {

    private PatientRegistration() {
    }

    /** Must run inside a write transaction, so that two desks cannot add the same patient at once. */
    public static AddPatientResponse register(Connection conn, AddPatientRequest request) throws SQLException {
        List<PatientMatch> matches = findMatches(conn, request);

        if (request.getOverwritePatientId() > 0) {
            return overwrite(conn, request, matches);
        }

        boolean samePerson = matches.stream().anyMatch(m -> m.isSamePhone() || m.isSameCccd());
        if (samePerson || (!matches.isEmpty() && !request.isCreateAnyway())) {
            return new AddPatientResponse(false, -1, describe(matches), false, matches);
        }
        return new AddPatientResponse(true, insert(conn, request), "Thêm bệnh nhân thành công");
    }

    private static AddPatientResponse overwrite(Connection conn, AddPatientRequest request,
                                                List<PatientMatch> matches) throws SQLException {
        // Only a patient that really matches may be replaced. It may have changed since the question was shown.
        PatientMatch target = matches.stream()
                .filter(m -> m.getPatientId() == request.getOverwritePatientId()).findFirst().orElse(null);
        if (target == null) {
            return new AddPatientResponse(false, -1,
                    "Bệnh nhân này vừa được thay đổi ở máy khác. Vui lòng bấm thêm bệnh nhân lại.");
        }
        // The update must not give this patient the phone or CCCD of yet another patient.
        for (PatientMatch other : matches) {
            if (other != target && ((other.isSamePhone() && !target.isSamePhone())
                    || (other.isSameCccd() && !target.isSameCccd()))) {
                return new AddPatientResponse(false, -1, "Không thể cập nhật bệnh nhân mã " + target.getPatientId()
                        + ": " + (other.isSameCccd() && !target.isSameCccd() ? "CCCD/DDCN" : "số điện thoại")
                        + " vừa nhập thuộc về bệnh nhân khác: " + other.getName() + " (mã " + other.getPatientId() + ").");
            }
        }
        // A blank CCCD means "unknown", so it does not erase the one on file.
        try (PreparedStatement stmt = conn.prepareStatement("""
                UPDATE Customer SET customer_last_name = ?, customer_first_name = ?, customer_dob = ?,
                    customer_number = ?, customer_address = ?, customer_gender = ?, cccd_ddcn = COALESCE(?, cccd_ddcn)
                WHERE customer_id = ?""")) {
            bind(stmt, request);
            stmt.setInt(8, target.getPatientId());
            stmt.executeUpdate();
        }
        return new AddPatientResponse(true, target.getPatientId(), "Đã cập nhật thông tin bệnh nhân", true, List.of());
    }

    private static int insert(Connection conn, AddPatientRequest request) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("""
                INSERT INTO Customer (customer_last_name, customer_first_name, customer_dob, customer_number,
                    customer_address, customer_gender, cccd_ddcn) VALUES (?, ?, ?, ?, ?, ?, ?)""",
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            bind(stmt, request);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating patient failed, no ID obtained.");
                }
                return keys.getInt(1);
            }
        }
    }

    private static void bind(PreparedStatement stmt, AddPatientRequest request) throws SQLException {
        stmt.setString(1, request.getPatientLastName());
        stmt.setString(2, request.getPatientFirstName());
        stmt.setLong(3, request.getPatientDob());
        stmt.setString(4, request.getPatientPhone());
        stmt.setString(5, request.getPatientAddress());
        stmt.setString(6, request.getPatientGender());
        stmt.setString(7, CccdUtils.normalize(request.getPatientCccdDdcn()));
    }

    private static List<PatientMatch> findMatches(Connection conn, AddPatientRequest request) throws SQLException {
        String phone = PhoneUtils.normalize(request.getPatientPhone());
        String cccd = CccdUtils.normalize(request.getPatientCccdDdcn());
        String name = TextUtils.nameKey(request.getPatientLastName() + " " + request.getPatientFirstName());
        int year = Instant.ofEpochMilli(request.getPatientDob()).atZone(DateUtils.VIETNAM_ZONE).getYear();

        // SQLite cannot compare Vietnamese names, so it only narrows the list down; Java compares.
        List<PatientMatch> matches = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement("""
                SELECT customer_id, customer_last_name, customer_first_name, customer_dob, customer_number,
                    customer_address, customer_gender, cccd_ddcn
                FROM Customer
                WHERE (customer_dob >= ? AND customer_dob < ?)
                    OR REPLACE(REPLACE(REPLACE(customer_number, ' ', ''), '.', ''), '-', '') IN (?, ?, ?)
                    OR TRIM(cccd_ddcn) = ?
                ORDER BY customer_id""")) {
            stmt.setLong(1, startOfYear(year));
            stmt.setLong(2, startOfYear(year + 1));
            String withoutZero = phone != null && phone.startsWith("0") ? phone.substring(1) : null;
            stmt.setString(3, phone);
            stmt.setString(4, withoutZero == null ? null : "84" + withoutZero);
            stmt.setString(5, withoutZero == null ? null : "+84" + withoutZero);
            stmt.setString(6, cccd);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    long dob = rs.getLong("customer_dob");
                    String fullName = (rs.getString("customer_last_name") + " " + rs.getString("customer_first_name")).trim();
                    boolean samePhone = phone != null && phone.equals(PhoneUtils.normalize(rs.getString("customer_number")));
                    boolean sameCccd = cccd != null && cccd.equals(CccdUtils.normalize(rs.getString("cccd_ddcn")));
                    boolean sameName = !name.isEmpty() && dob >= startOfYear(year) && dob < startOfYear(year + 1)
                            && name.equals(TextUtils.nameKey(fullName));
                    if (samePhone || sameCccd || sameName) {
                        matches.add(new PatientMatch(rs.getInt("customer_id"), fullName, dob,
                                rs.getString("customer_number"), rs.getString("customer_address"),
                                rs.getString("customer_gender"), CccdUtils.toDisplay(rs.getString("cccd_ddcn")),
                                samePhone, sameCccd, sameName));
                    }
                }
            }
        }
        return matches;
    }

    private static long startOfYear(int year) {
        return LocalDate.of(year, 1, 1).atStartOfDay(DateUtils.VIETNAM_ZONE).toInstant().toEpochMilli();
    }

    /** Also what a client without the question dialog shows. */
    private static String describe(List<PatientMatch> matches) {
        PatientMatch first = matches.get(0);
        return "Bệnh nhân có thể đã tồn tại: " + first.getName() + " (mã " + first.getPatientId() + ")"
                + (matches.size() > 1 ? " và " + (matches.size() - 1) + " bệnh nhân khác" : "") + ".";
    }
}
