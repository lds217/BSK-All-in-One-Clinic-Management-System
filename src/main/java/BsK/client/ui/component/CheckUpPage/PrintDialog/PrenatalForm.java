package BsK.client.ui.component.CheckUpPage.PrintDialog;

import BsK.client.LocalStorage;
import BsK.client.ui.component.SummaryPage.Ui;
import BsK.client.ui.component.common.DateLabelFormatter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;
import org.jdatepicker.DateModel;
import org.jdatepicker.impl.JDatePanelImpl;
import org.jdatepicker.impl.JDatePickerImpl;
import org.jdatepicker.impl.UtilDateModel;

/** Asks for what the "Phiếu khám thai" needs besides the visit, and prints it. Nothing typed here is saved or sent. */
@Slf4j
public class PrenatalForm extends JDialog {

    /** What the open visit already knows. Dates are dd/MM/yyyy. */
    public record Visit(String checkupId, String patientId, String patientName, String birthDate, String gender,
            String address, String checkupDate, String diagnosis, String conclusion, String suggestion,
            String reCheckupDate, String doctorName) {
    }

    private static final int PREGNANCY_DAYS = 280;
    private static final String USUAL_SUGGESTION = "Cho thai phụ nghỉ làm để đi khám thai.";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final Visit visit;
    private final JTextField reason = field("Khám thai định kỳ", 20);
    private final JSpinner weeks = spinner(42);
    private final JSpinner days = spinner(6);
    private final JDatePickerImpl dueDate = datePicker(null);
    private final JTextArea diagnosis;
    private final JTextArea conclusion;
    private final JTextArea suggestion;
    private final JSpinner leaveDays = spinner(180);
    private final JDatePickerImpl leaveFrom;
    private final JLabel leaveTo = Ui.label("", Font.PLAIN, 14, Ui.INK);
    private final JDatePickerImpl reCheckupDate;
    private LocalDate calculatedDueDate;

    public PrenatalForm(Frame parent, Visit visit) {
        super(parent, "Phiếu khám thai", true);
        this.visit = visit;
        diagnosis = area(visit.diagnosis());
        conclusion = area(visit.conclusion());
        suggestion = area(visit.suggestion() == null || visit.suggestion().isBlank() ? USUAL_SUGGESTION : visit.suggestion());
        leaveDays.setValue(1); // the day of the visit
        leaveFrom = datePicker(date(visit.checkupDate()));
        reCheckupDate = datePicker(date(visit.reCheckupDate()));

        JPanel form = Ui.transparent(new GridBagLayout());
        addRow(form, "Lý do khám", reason, 0);
        addRow(form, "Tuổi thai", line(weeks, text("tuần"), days, text("ngày"), text("     Ngày dự sanh"), dueDate), 0);
        addRow(form, "Chẩn đoán", scroll(diagnosis), 1);
        addRow(form, "Kết luận", scroll(conclusion), 1);
        addRow(form, "Đề nghị", scroll(suggestion), 1);
        addRow(form, "Số ngày nghỉ", line(leaveDays, text("ngày, từ ngày"), leaveFrom, leaveTo), 0);
        addRow(form, "Tái khám", line(reCheckupDate), 0);

        JButton close = Ui.button("Đóng", Ui.UNSELECTED, Ui.INK);
        close.addActionListener(e -> dispose());
        JButton print = Ui.button("In phiếu", Ui.ACCENT, Color.WHITE);
        print.addActionListener(e -> print());
        JPanel buttons = Ui.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(close);
        buttons.add(print);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        content.add(Ui.label(visit.patientName(), Font.BOLD, 18, Ui.INK), BorderLayout.NORTH);
        content.add(form, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);

        weeks.addChangeListener(e -> calculateDueDate());
        days.addChangeListener(e -> calculateDueDate());
        leaveDays.addChangeListener(e -> showLeaveEnd());
        leaveFrom.getModel().addChangeListener(e -> showLeaveEnd());
        showLeaveEnd();
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                focus(weeks); // the only thing that always has to be typed
            }
        });
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(parent);
    }

    // --- Values ---

    /** A due date chosen by hand is kept. */
    private void calculateDueDate() {
        if (!Objects.equals(date(dueDate), calculatedDueDate)) {
            return;
        }
        LocalDate checkup = date(visit.checkupDate());
        int age = number(weeks) * 7 + number(days);
        calculatedDueDate = age == 0 || checkup == null ? null : checkup.plusDays(PREGNANCY_DAYS - age);
        show(dueDate, calculatedDueDate);
    }

    private void showLeaveEnd() {
        LocalDate end = leaveEnd();
        leaveTo.setText(end == null ? "" : "đến hết ngày " + DAY.format(end));
    }

    private LocalDate leaveEnd() {
        LocalDate from = date(leaveFrom);
        return from == null || number(leaveDays) == 0 ? null : from.plusDays(number(leaveDays) - 1);
    }

    private String gestationalAge() {
        String age = (number(weeks) > 0 ? number(weeks) + " tuần " : "") + (number(days) > 0 ? number(days) + " ngày" : "");
        return age.trim();
    }

    private static int number(JSpinner spinner) {
        return (Integer) spinner.getValue();
    }

    private static LocalDate date(String text) {
        try {
            return LocalDate.parse(text == null ? "" : text.trim(), DAY);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalDate date(JDatePickerImpl picker) {
        DateModel<?> model = picker.getModel();
        return model.isSelected() ? LocalDate.of(model.getYear(), model.getMonth() + 1, model.getDay()) : null;
    }

    private static void show(JDatePickerImpl picker, LocalDate date) {
        if (date == null) {
            picker.getModel().setValue(null);
        } else {
            picker.getModel().setDate(date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
            picker.getModel().setSelected(true);
        }
    }

    // --- Printing ---

    private void print() {
        for (JSpinner spinner : new JSpinner[] {weeks, days, leaveDays}) {
            try {
                spinner.commitEdit(); // a number that was typed without leaving the field
            } catch (ParseException e) {
                refuse(spinner, "Số không hợp lệ.");
                return;
            }
        }
        for (JDatePickerImpl picker : new JDatePickerImpl[] {dueDate, leaveFrom, reCheckupDate}) {
            try {
                picker.getJFormattedTextField().commitEdit();
            } catch (ParseException e) {
                refuse(picker.getJFormattedTextField(), "Ngày không hợp lệ. Hãy nhập theo định dạng dd/mm/yyyy.");
                return;
            }
        }
        if (gestationalAge().isEmpty()) {
            refuse(weeks, "Hãy nhập tuổi thai.");
            return;
        }
        if (number(leaveDays) > 0 && date(leaveFrom) == null) {
            refuse(leaveFrom.getJFormattedTextField(), "Hãy chọn ngày bắt đầu nghỉ.");
            return;
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            if (JasperPrintManager.printReport(createReport(), true)) { // true = show the print dialog
                dispose();
            }
        } catch (Exception e) {
            log.error("Could not print the prenatal form of checkup {}", visit.checkupId(), e);
            JOptionPane.showMessageDialog(this, "Không thể in phiếu khám thai: " + e.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private void refuse(JComponent field, String message) {
        JOptionPane.showMessageDialog(this, message, "Phiếu khám thai", JOptionPane.WARNING_MESSAGE);
        focus(field);
    }

    private static void focus(JComponent field) {
        (field instanceof JSpinner spinner ? ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField() : field).requestFocusInWindow();
    }

    private JasperPrint createReport() throws JRException {
        LocalDate leaveEnd = leaveEnd();
        Map<String, Object> values = new HashMap<>();
        values.put(JRParameter.REPORT_LOCALE, Locale.of("vi", "VN"));
        values.put("clinicPrefix", LocalStorage.ClinicPrefix);
        values.put("clinicName", LocalStorage.ClinicName);
        values.put("clinicAddress", LocalStorage.ClinicAddress);
        values.put("clinicPhone", LocalStorage.ClinicPhone);
        values.put("id", visit.checkupId());
        values.put("patientId", visit.patientId());
        values.put("patientName", visit.patientName());
        values.put("patientDOB", visit.birthDate());
        values.put("patientGender", visit.gender());
        values.put("patientAddress", visit.address());
        values.put("checkupDate", visit.checkupDate());
        values.put("doctorName", visit.doctorName());
        values.put("checkupReason", reason.getText());
        values.put("gestationalAge", gestationalAge());
        values.put("dueDate", written(dueDate));
        values.put("patientDiagnos", diagnosis.getText());
        values.put("checkupConclusion", conclusion.getText());
        values.put("checkupSuggestion", suggestion.getText());
        values.put("leaveDays", number(leaveDays));
        values.put("leaveFrom", leaveEnd == null ? "" : written(leaveFrom));
        values.put("leaveTo", leaveEnd == null ? "" : DAY.format(leaveEnd));
        values.put("reCheckupDate", written(reCheckupDate));
        try {
            values.put("barcodeNumber", BarcodeGenerator.generateCode128WithFixedName(visit.checkupId(), 200, 50, "prenatal_barcode"));
        } catch (Exception e) {
            log.error("Could not create the barcode of checkup {}", visit.checkupId(), e);
        }
        return JasperFillManager.fillReport(UltrasoundResult.loadCompiledReport("prenatalcheckup"), values, new JREmptyDataSource());
    }

    private static String written(JDatePickerImpl picker) {
        return date(picker) == null ? "" : DAY.format(date(picker));
    }

    // --- Components ---

    private static void addRow(JPanel form, String name, Component value, double height) {
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = form.getComponentCount() / 2;
        cell.insets = new Insets(5, 0, 5, 14);
        cell.anchor = height > 0 ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        form.add(Ui.label(name, Font.BOLD, 14, Ui.INK), cell);
        cell.insets = new Insets(5, 0, 5, 0);
        cell.fill = GridBagConstraints.BOTH;
        cell.weightx = 1;
        cell.weighty = height;
        form.add(value, cell);
    }

    private static JPanel line(Component... parts) {
        JPanel line = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        for (Component part : parts) {
            line.add(part);
            line.add(text("  "));
        }
        return line;
    }

    private static JLabel text(String text) {
        return Ui.label(text, Font.PLAIN, 14, Ui.INK);
    }

    private static JTextField field(String text, int columns) {
        JTextField field = new JTextField(text == null ? "" : text, columns);
        field.setFont(Ui.font(Font.PLAIN, 14));
        return field;
    }

    /** The same date picker as on the check-up page. */
    private static JDatePickerImpl datePicker(LocalDate date) {
        Properties words = new Properties();
        words.put("text.month", "Tháng");
        words.put("text.year", "Năm");
        words.put("text.today", "Hôm nay");
        JDatePickerImpl picker = new JDatePickerImpl(new JDatePanelImpl(new UtilDateModel(), words), new DateLabelFormatter());
        picker.setTextEditable(true);
        picker.setPreferredSize(new Dimension(150, 28));
        picker.getJFormattedTextField().setFont(Ui.font(Font.PLAIN, 14));
        picker.getJFormattedTextField().setToolTipText("Nhập ngày theo định dạng dd/mm/yyyy");
        show(picker, date);
        return picker;
    }

    private static JSpinner spinner(int max) {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(0, 0, max, 1));
        spinner.setFont(Ui.font(Font.PLAIN, 14));
        return spinner;
    }

    private static JTextArea area(String text) {
        JTextArea area = new JTextArea(text == null ? "" : text.trim(), 3, 48);
        area.setFont(Ui.font(Font.PLAIN, 14));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setMargin(new Insets(4, 6, 4, 6));
        area.setCaretPosition(0);
        return area;
    }

    private static JScrollPane scroll(JTextArea area) {
        return new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    }
}
