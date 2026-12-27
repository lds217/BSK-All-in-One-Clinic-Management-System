package BsK.client.ui.component.common.AddDialog;

import BsK.common.packet.req.AddPatientRequest;
import BsK.common.packet.res.PatientMatch;
import BsK.common.util.date.DateUtils;
import BsK.common.util.text.CccdUtils;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** Asks what to do when the new patient looks like one that already exists. */
final class DuplicatePatientPrompt {
    static final String OVERWRITE = "Cập nhật bệnh nhân đã chọn";
    static final String CREATE = "Tạo bệnh nhân mới";
    static final String CANCEL = "Hủy";

    private DuplicatePatientPrompt() {
    }

    /** Returns the request to send with the decision in it, or null when cancelled. */
    static AddPatientRequest ask(Component parent, AddPatientRequest entered, List<PatientMatch> matches) {
        JTable table = createTable(entered, matches);
        List<String> buttons = buttons(matches);
        int answer = JOptionPane.showOptionDialog(parent, createPanel(table, matches), "Bệnh nhân có thể đã tồn tại",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, buttons.toArray(), CANCEL);
        String choice = answer < 0 ? CANCEL : buttons.get(answer);
        return decide(entered, matches, choice, table.getSelectedRow());
    }

    /** Someone with the same phone or CCCD cannot be added again; the same name and birth year can. */
    static List<String> buttons(List<PatientMatch> matches) {
        boolean onlyName = matches.stream().noneMatch(m -> m.isSamePhone() || m.isSameCccd());
        return onlyName ? List.of(OVERWRITE, CREATE, CANCEL) : List.of(OVERWRITE, CANCEL);
    }

    static AddPatientRequest decide(AddPatientRequest entered, List<PatientMatch> matches, String choice, int row) {
        // Row 0 is the data just entered, the patients on file follow.
        boolean overwrite = choice.equals(OVERWRITE) && row >= 1;
        if (!overwrite && !choice.equals(CREATE)) {
            return null;
        }
        return new AddPatientRequest(entered.getPatientFirstName(), entered.getPatientLastName(), entered.getPatientDob(),
                entered.getPatientPhone(), entered.getPatientAddress(), entered.getPatientGender(),
                entered.getPatientCccdDdcn(), overwrite ? matches.get(row - 1).getPatientId() : 0, !overwrite);
    }

    static JPanel createPanel(JTable table, List<PatientMatch> matches) {
        JLabel text = new JLabel("<html>Thông tin vừa nhập trùng với bệnh nhân đã có. Chọn bệnh nhân trong bảng rồi bấm <b>"
                + OVERWRITE + "</b>:<br>họ tên, ngày sinh, giới tính, SĐT và địa chỉ cũ sẽ bị <b>thay bằng thông tin mới</b>"
                + " (CCCD chỉ thay khi có nhập). Lịch sử khám được giữ nguyên."
                + (buttons(matches).contains(CREATE)
                        ? "<br>Nếu là người khác trùng họ tên và năm sinh, bấm <b>" + CREATE + "</b>." : "")
                + "</html>");
        text.setFont(new Font("Arial", Font.PLAIN, 15));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(1050, Math.min(260, 32 + table.getRowHeight() * table.getRowCount())));
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.add(text, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    static JTable createTable(AddPatientRequest entered, List<PatientMatch> matches) {
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Mã BN", "Họ tên", "Ngày sinh", "Giới tính", "SĐT", "CCCD/DDCN", "Địa chỉ", "Trùng"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        model.addRow(new Object[]{"Vừa nhập", (entered.getPatientLastName() + " " + entered.getPatientFirstName()).trim(),
                date(entered.getPatientDob()), entered.getPatientGender(), entered.getPatientPhone(),
                CccdUtils.toDisplay(entered.getPatientCccdDdcn()), entered.getPatientAddress(), ""});
        for (PatientMatch m : matches) {
            model.addRow(new Object[]{m.getPatientId(), m.getName(), date(m.getDob()), m.getGender(), m.getPhone(),
                    m.getCccd(), m.getAddress(), reasons(m)});
        }
        JTable table = new JTable(model);
        table.setFont(new Font("Arial", Font.PLAIN, 14));
        table.setRowHeight(30);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // Row 0 is only there to compare with, so it cannot be selected.
        table.setSelectionModel(new javax.swing.DefaultListSelectionModel() {
            {
                setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            }

            @Override
            public void setSelectionInterval(int from, int to) {
                if (to >= 1) {
                    super.setSelectionInterval(to, to);
                }
            }
        });
        int[] widths = {70, 170, 90, 70, 100, 110, 260, 180};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.setRowSelectionInterval(1, 1);
        return table;
    }

    private static String reasons(PatientMatch m) {
        List<String> reasons = new ArrayList<>();
        if (m.isSamePhone()) {
            reasons.add("SĐT");
        }
        if (m.isSameCccd()) {
            reasons.add("CCCD");
        }
        if (m.isSameNameAndBirthYear()) {
            reasons.add("họ tên + năm sinh");
        }
        return String.join(", ", reasons);
    }

    private static String date(long dob) {
        return DateUtils.convertToDisplayFormat(String.valueOf(dob));
    }
}
