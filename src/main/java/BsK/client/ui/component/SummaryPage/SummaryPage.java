package BsK.client.ui.component.SummaryPage;

import static BsK.client.ui.component.SummaryPage.Ui.label;
import static BsK.client.ui.component.SummaryPage.Ui.number;
import static BsK.client.ui.component.SummaryPage.Ui.percent;
import static BsK.client.ui.component.SummaryPage.Ui.transparent;
import static BsK.client.ui.component.SummaryPage.Ui.whitePanel;

import BsK.client.network.handler.ClientHandler;
import BsK.client.ui.component.MainFrame;
import BsK.client.ui.component.SummaryPage.BarList.Row;
import BsK.client.ui.component.SummaryPage.ColumnChart.Series;
import BsK.client.ui.component.SummaryPage.DateRange.Preset;
import BsK.client.ui.component.SummaryPage.ReportTable.PlainNumber;
import BsK.client.ui.component.SummaryPage.Ui.Card;
import BsK.client.ui.component.common.NavBar;
import BsK.common.packet.req.GetSummaryRequest;
import BsK.common.packet.res.ErrorResponse;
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
import BsK.common.util.network.NetworkUtil;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import java.util.stream.Stream;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicSplitPaneUI;

/** Report of any period: visits, doctors, new and returning patients, services and medicines. */
public class SummaryPage extends JPanel {

    // Chosen to stay distinguishable for colour-blind users.
    private static final Color PREGNANCY = new Color(37, 99, 235);
    private static final Color GYNECOLOGY = new Color(217, 119, 6);
    private static final Color OTHER_TYPE = new Color(13, 148, 136);
    private static final Color FIRST_VISIT = new Color(124, 58, 237);
    private static final Color RETURN_VISIT = new Color(219, 39, 119);

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final Preset[] QUICK = {Preset.TODAY, Preset.THIS_WEEK, Preset.THIS_MONTH, Preset.ALL_TIME};
    private static final String[] AGES = {"Dưới 20", "20 – 29", "30 – 39", "40 – 49", "Từ 50", "Không rõ"};
    private static final String NO_DATA = "Không có dữ liệu.";
    private static final String UNKNOWN_TYPE = "Không rõ loại";

    private DateRange range = Preset.TODAY.on(today());
    private GetSummaryRequest lastRequest;
    private boolean waiting; // for the answer to lastRequest

    private final Map<Preset, JButton> quickButtons = new EnumMap<>(Preset.class);
    private final JButton rangeButton = Ui.button("", Ui.UNSELECTED, Ui.INK);
    private final JButton previousButton = Ui.button("‹", Ui.UNSELECTED, Ui.INK);
    private final JButton nextButton = Ui.button("›", Ui.UNSELECTED, Ui.INK);
    private final JLabel periodLabel = label("", Font.BOLD, 14, Ui.MUTED);

    private final CardLayout tabLayout = new CardLayout();
    private final JPanel tabs = transparent(tabLayout);
    private final Map<String, JButton> tabButtons = new LinkedHashMap<>();

    // Everything that is emptied while the page loads.
    private final List<Card> cards = new ArrayList<>();
    private final List<ColumnChart> charts = new ArrayList<>();
    private final List<BarList> lists = new ArrayList<>();
    private final List<ReportTable> tables = new ArrayList<>();

    // Overview
    private final Card visits = card("Tổng lượt khám", Ui.ACCENT);
    private final Card patients = card("Số bệnh nhân", Ui.PURPLE);
    private final Card average = card("Trung bình mỗi ngày", Ui.GREEN);
    private final Card newPatients = card("Bệnh nhân mới", Ui.ORANGE);
    private final ColumnChart visitChart = chart(new ColumnChart(Ui::number, v -> number(v) + " lượt",
            new Series("Thai", PREGNANCY), new Series("Phụ khoa", GYNECOLOGY), new Series("Khác", OTHER_TYPE)));
    private final BarList typeList = list(true);
    private final BarList topDoctors = list(false);
    private final BarList topServices = list(false);
    private final BarList topMedicines = list(false);

    // Doctors
    private final BarList exams = list(false);
    private final BarList ultrasounds = list(false);
    private final JPanel doctorTable = transparent(new BorderLayout());

    // The list on the left of the doctors tab, and what it shows: everybody or one doctor
    private static final int ALL_DOCTORS = -1;
    private int doctorId = ALL_DOCTORS;
    private List<DoctorSummary> doctors = List.of();
    private List<TemplateUse> templateUses = List.of();
    private final JPanel doctorButtons = transparent(new GridLayout(0, 1, 0, 6));
    private final CardLayout doctorLayout = new CardLayout();
    private final JPanel doctorView = transparent(doctorLayout);
    private JSplitPane doctorSplit;
    private boolean doctorSplitDragged; // by the user, so the list keeps that width

    // Ultrasound types (templates) of everybody and of one doctor
    private final BarList allTypes = list(false);
    private final Card doctorExams = card("Lượt khám", Ui.ACCENT);
    private final Card doctorUltrasounds = card("Lượt siêu âm", Ui.PURPLE);
    private final Card doctorDays = card("Ngày làm việc", Ui.ORANGE);
    private final JLabel doctorTypesTitle = label("Loại siêu âm", Font.BOLD, 18, Ui.INK);
    private final BarList doctorTypes = list(false);

    // The same doctor day by day
    private final CardLayout doctorDetailLayout = new CardLayout();
    private final JPanel doctorDetails = transparent(doctorDetailLayout);
    private final JLabel doctorDaysTitle = label("Theo ngày", Font.BOLD, 18, Ui.INK);
    private final JPanel doctorDayTable = transparent(new BorderLayout());

    // Patients
    private final Card firstTimers = card("Bệnh nhân mới", Ui.ACCENT);
    private final Card returning = card("Bệnh nhân quay lại", Ui.PURPLE);
    private final Card repeat = card("Khám từ 2 ngày trong kỳ", Ui.GREEN);
    private final Card appointments = card("Đã tái khám theo hẹn", Ui.ORANGE);
    private final ColumnChart patientChart = chart(new ColumnChart(Ui::number, v -> number(v) + " lượt",
            new Series("Lần đầu", FIRST_VISIT), new Series("Quay lại", RETURN_VISIT)));
    private final BarList ageList = list(true);
    private final ReportTable patientTable = table(4, new ReportTable.Column("Mã BN", PlainNumber.class, 70),
            text("Họ và tên", 260), new ReportTable.Column("Năm sinh", PlainNumber.class, 80), text("Số điện thoại", 120),
            count("Lượt trong kỳ"), count("Tổng số lượt"), new ReportTable.Column("Lần khám cuối trong kỳ", LocalDate.class, 150));

    private final ItemTab services = new ItemTab("dịch vụ", "Dịch vụ", "Số lần", false,
            Totals::getServiceVisits, Totals::getServiceAmount);
    private final ItemTab medicines = new ItemTab("thuốc", "Thuốc", "Số lượng", true,
            Totals::getMedicineVisits, Totals::getMedicineAmount);

    public SummaryPage(MainFrame mainFrame) {
        setLayout(new BorderLayout());
        setBackground(new Color(245, 247, 250));
        add(new NavBar(mainFrame, "Báo cáo"), BorderLayout.NORTH);

        JPanel tabBar = transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        addTab(tabBar, "Tổng quan", createOverview());
        addTab(tabBar, "Bác sĩ", createDoctorTab());
        addTab(tabBar, "Bệnh nhân", createPatientTab());
        addTab(tabBar, "Dịch vụ", services.panel);
        addTab(tabBar, "Thuốc", medicines.panel);
        selectTab("Tổng quan");

        JPanel top = transparent(new BorderLayout(0, 8));
        top.add(createHeader(), BorderLayout.NORTH);
        top.add(tabBar, BorderLayout.CENTER);
        JPanel content = transparent(new BorderLayout(0, 14));
        content.setBorder(BorderFactory.createEmptyBorder(14, 25, 20, 25));
        content.add(top, BorderLayout.NORTH);
        content.add(tabs, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        ClientHandler.addResponseListener(GetSummaryResponse.class,
                response -> SwingUtilities.invokeLater(() -> showSummary(response)));
        ClientHandler.addResponseListener(ErrorResponse.class,
                response -> SwingUtilities.invokeLater(() -> showError(response)));
        load();
    }

    // ---- period ----

    private static LocalDate today() {
        return LocalDate.now(DateUtils.VIETNAM_ZONE);
    }

    private static long millis(LocalDate day) {
        return day.atStartOfDay(DateUtils.VIETNAM_ZONE).toInstant().toEpochMilli();
    }

    private static String describe(DateRange range) {
        return range.isAll() ? "Toàn bộ thời gian"
                : range.days() == 1 ? DAY.format(range.first())
                : DAY.format(range.first()) + " – " + DAY.format(range.last());
    }

    private void select(DateRange range) {
        this.range = range;
        load();
    }

    /** Asks the server for the selected period. */
    private void load() {
        Preset preset = range.preset(today());
        quickButtons.forEach((p, button) -> Ui.setSelected(button, p.on(today()).equals(range)));
        boolean quick = Arrays.asList(QUICK).contains(preset); // preset may be null
        Ui.setSelected(rangeButton, !quick);
        rangeButton.setText(quick ? "Chọn ngày khác..." : (preset == null ? "" : preset.title + ": ") + describe(range));
        previousButton.setVisible(!range.isAll());
        nextButton.setVisible(!range.isAll());
        periodLabel.setText(describe(range));

        clear("Đang tải...");
        if (range.isAll()) {
            lastRequest = new GetSummaryRequest(0, Long.MAX_VALUE, 0, 0, range.grouping());
        } else {
            DateRange previous = range.previous(today());
            lastRequest = new GetSummaryRequest(millis(range.first()), millis(range.last().plusDays(1)),
                    millis(previous.first()), millis(previous.last().plusDays(1)), range.grouping());
        }
        waiting = true;
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), lastRequest);
    }

    // ---- data ----

    private void clear(String message) {
        cards.forEach(card -> card.set("--", ""));
        charts.forEach(chart -> chart.show(List.of(), message));
        lists.forEach(list -> list.show(List.of(), 0, message));
        tables.forEach(table -> table.show(List.of()));
        doctorButtons.removeAll(); // their numbers are gone too; the choice is remembered
        doctorButtons.repaint();
        for (JPanel table : new JPanel[] {doctorTable, doctorDayTable}) {
            table.removeAll();
            table.repaint();
        }
    }

    private void showError(ErrorResponse response) {
        if (waiting) {
            waiting = false;
            clear(response.getError());
        }
    }

    private void showSummary(GetSummaryResponse s) {
        if (!s.getRequest().equals(lastRequest)) {
            return; // another period was chosen in the meantime
        }
        waiting = false;
        periodLabel.setText(describe(range) + "  ·  Cập nhật lúc " + DateTimeFormatter.ofPattern("HH:mm")
                .format(LocalTime.now(DateUtils.VIETNAM_ZONE)));
        Totals now = s.getTotals();
        Totals before = s.getPrevious();
        TypeCount types = s.getVisits();

        visits.set(number(now.getVisits()), change(now, before, Totals::getVisits));
        patients.set(number(now.getPatients()), change(now, before, Totals::getPatients));
        average.set(now.getWorkingDays() == 0 ? "0" : number(Math.round(now.getVisits() / (double) now.getWorkingDays())),
                "lượt, trong " + number(now.getWorkingDays()) + " ngày có khám");
        newPatients.set(number(now.getNewPatients()), change(now, before, Totals::getNewPatients));
        visitChart.show(columns(s, c -> new long[] {c.getTypes().getPregnancy(), c.getTypes().getGynecology(),
                c.getTypes().getOther()}), "Không có lượt khám nào trong thời gian này.");
        List<Row> split = new ArrayList<>(List.of(new Row("Thai", types.getPregnancy(), PREGNANCY),
                new Row("Phụ khoa", types.getGynecology(), GYNECOLOGY), new Row("Khác", types.getOther(), OTHER_TYPE),
                new Row("Ca sáng", s.getShifts()[0], Ui.PURPLE), new Row("Ca chiều", s.getShifts()[1], Ui.PURPLE)));
        if (s.getShifts()[2] > 0) {
            split.add(new Row("Không rõ ca", s.getShifts()[2], Ui.MUTED));
        }
        typeList.show(split, types.total(), NO_DATA);

        templateUses = s.getTemplates();
        showDoctors(s.getDoctors());
        showPatients(s.getPatients(), now, before, s);
        services.show(s, s.getServices(), Column::getServiceAmount, topServices);
        medicines.show(s, s.getMedicines(), Column::getMedicineAmount, topMedicines);
    }

    private void showDoctors(List<DoctorSummary> doctors) {
        this.doctors = doctors;
        List<Row> examRows = rows(doctors, d -> d.getExams().total());
        topDoctors.show(examRows, 0, NO_DATA);
        exams.show(examRows, 0, NO_DATA);
        ultrasounds.show(rows(doctors, d -> d.getUltrasounds().total()), 0, NO_DATA);
        allTypes.show(typeRows(perTemplate(templateUses)), 0, NO_DATA);
        fill(doctorTable, typeTable(3, List.of(text("Bác sĩ", 210), narrow("Ngày làm")), doctors.stream()
                .map(d -> new Work(List.of(doctorName(d), d.getDays().size()), d.getExams(), d.getUltrasounds(),
                        perTemplate(usesOf(d.getDoctorId())))).toList()));
        showDoctorList();
    }

    private List<TemplateUse> usesOf(int doctorId) {
        return templateUses.stream().filter(u -> u.getDoctorId() == doctorId).toList();
    }

    /** The list on the left. The chosen doctor stays chosen when the period changes. */
    private void showDoctorList() {
        if (doctors.stream().noneMatch(d -> d.getDoctorId() == doctorId)) {
            doctorId = ALL_DOCTORS; // this doctor did nothing in the new period
        }
        doctorButtons.removeAll();
        addDoctorButton(ALL_DOCTORS, "Tất cả bác sĩ");
        doctors.stream().sorted(Comparator.comparingInt((DoctorSummary d) -> d.getUltrasounds().total()).reversed())
                .forEach(d -> addDoctorButton(d.getDoctorId(), doctorName(d)));
        doctorButtons.revalidate();
        doctorButtons.repaint();
        if (!doctorSplitDragged) {
            // Wide enough for the longest name: 40 for the panel's border, 26 for a scroll bar.
            doctorSplit.setDividerLocation(Math.clamp(doctorButtons.getPreferredSize().width + 66, 200, 380));
        }
        showDoctor();
    }

    private void addDoctorButton(int id, String name) {
        JButton button = Ui.button(name, Ui.UNSELECTED, Ui.INK);
        button.setToolTipText(name);
        Ui.setSelected(button, id == doctorId);
        button.addActionListener(e -> {
            doctorId = id;
            for (Component other : doctorButtons.getComponents()) {
                Ui.setSelected((JButton) other, other == button);
            }
            showDoctor();
        });
        doctorButtons.add(button);
    }

    /** Shows the doctor chosen on the left, or everybody. */
    private void showDoctor() {
        DoctorSummary doctor = doctors.stream().filter(d -> d.getDoctorId() == doctorId).findFirst().orElse(null);
        doctorLayout.show(doctorView, doctor == null ? "all" : "one");
        if (doctor == null) {
            return;
        }
        Map<Integer, Integer> types = perTemplate(usesOf(doctorId));
        doctorExams.set(number(doctor.getExams().total()), describe(doctor.getExams()));
        doctorUltrasounds.set(number(doctor.getUltrasounds().total()), describe(doctor.getUltrasounds()));
        doctorDays.set(number(doctor.getDays().size()), "");
        doctorTypesTitle.setText("Loại siêu âm: " + doctorName(doctor));
        doctorTypesTitle.setToolTipText(doctorName(doctor));
        List<Row> typeRows = new ArrayList<>(typeRows(types));
        int unknown = doctor.getUltrasounds().total() - sum(types);
        if (unknown > 0) {
            typeRows.add(new Row(UNKNOWN_TYPE, unknown, Ui.MUTED));
        }
        doctorTypes.show(typeRows, 0, NO_DATA);

        doctorDaysTitle.setText("Theo ngày: " + doctorName(doctor));
        doctorDaysTitle.setToolTipText(doctorName(doctor));
        fill(doctorDayTable, typeTable(0, List.of(new ReportTable.Column("Ngày", LocalDate.class, 95)),
                doctor.getDays().entrySet().stream().map(e -> new Work(List.of(LocalDate.parse(e.getKey())),
                        e.getValue().getExams(), e.getValue().getUltrasounds(), e.getValue().getTemplates())).toList()));
    }

    /** What was done by one doctor, or on one day. */
    private record Work(List<Object> first, TypeCount exams, TypeCount ultrasounds, Map<Integer, Integer> types) {
        int unknownTypes() {
            return ultrasounds.total() - sum(types);
        }
    }

    /** One column per ultrasound type that occurs, the most frequent type first. */
    private ReportTable typeTable(int sortedColumn, List<ReportTable.Column> first, List<Work> rows) {
        Map<Integer, Integer> perType = new HashMap<>();
        rows.forEach(row -> row.types().forEach((id, count) -> perType.merge(id, count, Integer::sum)));
        List<Integer> types = byFrequency(perType).map(Map.Entry::getKey).toList();
        Map<Integer, String> names = templateNames();
        boolean unknown = rows.stream().anyMatch(row -> row.unknownTypes() > 0);
        boolean exams = rows.stream().anyMatch(row -> row.exams().total() > 0);

        List<ReportTable.Column> columns = new ArrayList<>(first);
        columns.addAll(List.of(narrow("Lượt khám"), narrow("Siêu âm")));
        types.forEach(id -> columns.add(narrow(names.get(id).replaceFirst("(?iu)^siêu âm (?=.)", ""))));
        if (unknown) {
            columns.add(narrow(UNKNOWN_TYPE));
        }
        if (exams) {
            columns.addAll(List.of(narrow("Khám thai"), narrow("Khám PK"), narrow("Khám khác")));
        }
        ReportTable table = new ReportTable(sortedColumn, true, columns.toArray(ReportTable.Column[]::new));
        table.show(rows.stream().map(row -> {
            List<Object> cells = new ArrayList<>(row.first());
            cells.add(orBlank(row.exams().total()));
            cells.add(orBlank(row.ultrasounds().total()));
            types.forEach(id -> cells.add(orBlank(row.types().getOrDefault(id, 0))));
            if (unknown) {
                cells.add(orBlank(row.unknownTypes()));
            }
            if (exams) {
                cells.add(orBlank(row.exams().getPregnancy()));
                cells.add(orBlank(row.exams().getGynecology()));
                cells.add(orBlank(row.exams().getOther()));
            }
            return cells.toArray();
        }).toList());
        return table;
    }

    private static void fill(JPanel panel, ReportTable table) {
        panel.removeAll();
        panel.add(table);
        panel.revalidate();
        panel.repaint();
    }

    /** A column whose title may take several lines. */
    private static ReportTable.Column narrow(String title) {
        String text = (title.substring(0, 1).toUpperCase() + title.substring(1)).replace("&", "&amp;").replace("<", "&lt;");
        return new ReportTable.Column("<html><div style='width:45px;text-align:center'>" + text + "</div></html>", Integer.class, 72);
    }

    /** Leaves a zero out, so that what was done stands out. */
    private static Integer orBlank(int count) {
        return count == 0 ? null : count;
    }

    private static int sum(Map<Integer, Integer> counts) {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static Stream<Map.Entry<Integer, Integer>> byFrequency(Map<Integer, Integer> counts) {
        return counts.entrySet().stream().sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed());
    }

    private static String describe(TypeCount types) {
        return "Thai " + number(types.getPregnancy()) + " · PK " + number(types.getGynecology())
                + " · Khác " + number(types.getOther());
    }

    private List<Row> typeRows(Map<Integer, Integer> perTemplate) {
        Map<Integer, String> names = templateNames();
        return byFrequency(perTemplate).map(e -> new Row(names.get(e.getKey()), e.getValue(), Ui.ACCENT)).toList();
    }

    private Map<Integer, String> templateNames() {
        Map<Integer, String> names = new HashMap<>();
        templateUses.forEach(u -> names.put(u.getTemplateId(), templateName(u)));
        return names;
    }

    private static Map<Integer, Integer> perTemplate(List<TemplateUse> uses) {
        Map<Integer, Integer> result = new HashMap<>();
        uses.forEach(u -> result.merge(u.getTemplateId(), u.getVisits(), Integer::sum));
        return result;
    }

    private static String templateName(TemplateUse use) {
        return use.getTemplate().isEmpty() ? "Mẫu đã xóa (số " + use.getTemplateId() + ")" : use.getTemplate();
    }

    private static String doctorName(DoctorSummary doctor) {
        return doctor.getName() + (doctor.isDeleted() ? " (đã xóa)" : "");
    }

    private static List<Row> rows(List<DoctorSummary> doctors, ToIntFunction<DoctorSummary> value) {
        return doctors.stream().filter(d -> value.applyAsInt(d) > 0)
                .sorted(Comparator.comparingInt(value).reversed())
                .map(d -> new Row(doctorName(d), value.applyAsInt(d), Ui.ACCENT)).toList();
    }

    private void showPatients(PatientSummary p, Totals now, Totals before, GetSummaryResponse s) {
        int total = now.getPatients();
        firstTimers.set(number(now.getNewPatients()), percent(now.getNewPatients(), total) + " số bệnh nhân");
        returning.set(number(total - now.getNewPatients()),
                change(now, before, t -> t.getPatients() - t.getNewPatients()));
        repeat.set(number(p.getRepeatPatients()), percent(p.getRepeatPatients(), total) + " số bệnh nhân");
        appointments.set(p.getAppointments() == 0 ? "--" : percent(p.getKeptAppointments(), p.getAppointments()),
                p.getAppointments() == 0 ? "Không có lịch hẹn đến hạn"
                        : number(p.getKeptAppointments()) + " / " + number(p.getAppointments()) + " lịch hẹn đến hạn");
        patientChart.show(columns(s, c -> new long[] {c.getFirstVisits(), c.getTypes().total() - c.getFirstVisits()}),
                "Không có lượt khám nào trong thời gian này.");
        List<Row> ages = new ArrayList<>();
        for (int i = 0; i < AGES.length; i++) {
            if (total > 0 && (i < 5 || p.getAges()[i] > 0)) {
                ages.add(new Row(AGES[i], p.getAges()[i], i < 5 ? Ui.ACCENT : Ui.MUTED));
            }
        }
        ageList.show(ages, total, NO_DATA);
        patientTable.show(p.getFrequent().stream().map((FrequentPatient f) -> new Object[] {
                new PlainNumber(f.getPatientId()), f.getName(), f.getBirthYear() == 0 ? null : new PlainNumber(f.getBirthYear()),
                f.getPhone(), f.getVisits(), f.getAllVisits(),
                Instant.ofEpochMilli(f.getLastVisit()).atZone(DateUtils.VIETNAM_ZONE).toLocalDate()}).toList());
    }

    /** "+12% so với 01/11 – 27/11", or empty if there is nothing to compare with. */
    private String change(Totals now, Totals before, ToLongFunction<Totals> value) {
        if (before == null) {
            return "";
        }
        long old = value.applyAsLong(before);
        DateRange previous = range.previous(today());
        DateTimeFormatter format = previous.first().getYear() == range.last().getYear() ? SHORT_DAY : DAY;
        String days = format.format(previous.first())
                + (previous.days() == 1 ? "" : " – " + format.format(previous.last()));
        if (old == 0) {
            return "Không có dữ liệu " + days + " để so sánh";
        }
        long change = Math.round(100.0 * (value.applyAsLong(now) - old) / old);
        return (change > 0 ? "+" : "") + change + "% so với " + days;
    }

    /** The server leaves out empty columns; a day without visits must still have its place in the chart. */
    private List<ColumnChart.Column> columns(GetSummaryResponse s, Function<Column, long[]> values) {
        List<ColumnChart.Column> result = new ArrayList<>();
        Map<String, Column> data = s.getColumns();
        Function<String, long[]> at = key -> values.apply(data.getOrDefault(key, new Column()));
        switch (range.grouping()) {
            case SHIFT -> {
                result.add(new ColumnChart.Column("Ca sáng", "Ca sáng", at.apply("0")));
                result.add(new ColumnChart.Column("Ca chiều", "Ca chiều", at.apply("1")));
                if (data.containsKey("?")) {
                    result.add(new ColumnChart.Column("Không rõ ca", "Không rõ ca", at.apply("?")));
                }
            }
            case DAY -> {
                for (LocalDate day = range.first(); !day.isAfter(range.last()); day = day.plusDays(1)) {
                    String weekday = day.getDayOfWeek() == DayOfWeek.SUNDAY ? "CN" : "T" + (day.getDayOfWeek().getValue() + 1);
                    boolean sameMonth = YearMonth.from(range.first()).equals(YearMonth.from(range.last()));
                    result.add(new ColumnChart.Column(range.days() <= 7 ? weekday + " " + SHORT_DAY.format(day)
                            : sameMonth ? String.valueOf(day.getDayOfMonth()) : SHORT_DAY.format(day),
                            weekday + " " + DAY.format(day), at.apply(day.toString())));
                }
            }
            case MONTH -> {
                List<String> keys = new ArrayList<>(data.keySet());
                if (!range.isAll()) {
                    keys.clear();
                    for (YearMonth m = YearMonth.from(range.first()); !m.isAfter(YearMonth.from(range.last())); m = m.plusMonths(1)) {
                        keys.add(m.toString());
                    }
                }
                for (String key : keys) {
                    String month = MONTH.format(YearMonth.parse(key));
                    result.add(new ColumnChart.Column(month, "Tháng " + month, at.apply(key)));
                }
            }
        }
        return result;
    }

    /** The services tab and the medicines tab look the same. */
    private final class ItemTab {
        private final String noun;
        private final boolean hasUnit;
        private final ToIntFunction<Totals> usedIn;
        private final ToLongFunction<Totals> amount;
        private final Card amountCard;
        private final Card visitsCard;
        private final Card averageCard;
        private final Card kindsCard;
        private final ColumnChart chart = chart(new ColumnChart(Ui::shortMoney, Ui::money, new Series("Thành tiền", Ui.ACCENT)));
        private final BarList top = list(false);
        private final ReportTable table;
        private final JPanel panel;

        ItemTab(String noun, String title, String quantity, boolean hasUnit, ToIntFunction<Totals> usedIn,
                ToLongFunction<Totals> amount) {
            this.noun = noun;
            this.hasUnit = hasUnit;
            this.usedIn = usedIn;
            this.amount = amount;
            amountCard = card("Tổng tiền " + noun, Ui.ACCENT);
            visitsCard = card("Lượt khám có ghi " + noun, Ui.PURPLE);
            averageCard = card("Trung bình mỗi lượt có " + noun, Ui.GREEN);
            kindsCard = card("Số loại " + noun + " đã dùng", Ui.ORANGE);
            List<ReportTable.Column> columns = new ArrayList<>(List.of(text(title, 330), count("Số lượt khám"), count(quantity)));
            if (hasUnit) {
                columns.add(text("Đơn vị", 90));
            }
            columns.add(new ReportTable.Column("Thành tiền", Long.class, 130));
            table = table(1, columns.toArray(new ReportTable.Column[0]));
            panel = tab(new Card[] {amountCard, visitsCard, averageCard, kindsCard},
                    whitePanel("Tiền " + noun + " theo thời gian", chart), whitePanel(title + " dùng nhiều nhất (lượt khám)", top),
                    whitePanel("Chi tiết " + noun, table));
        }

        void show(GetSummaryResponse s, List<Item> items, ToLongFunction<Column> columnAmount, BarList overview) {
            Totals now = s.getTotals();
            int used = usedIn.applyAsInt(now);
            amountCard.set(Ui.money(amount.applyAsLong(now)), change(now, s.getPrevious(), amount));
            visitsCard.set(number(used), percent(used, now.getVisits()) + " tổng số lượt khám");
            averageCard.set(Ui.money(used == 0 ? 0 : Math.round(amount.applyAsLong(now) / (double) used)), "");
            kindsCard.set(number(items.size()), "");
            chart.show(columns(s, c -> new long[] {columnAmount.applyAsLong(c)}),
                    "Không có " + noun + " nào được ghi trong thời gian này.");
            List<Row> rows = items.stream().map(i -> new Row(i.getName(), i.getVisits(), Ui.ACCENT)).toList();
            top.show(rows, 0, NO_DATA);
            overview.show(rows, 0, NO_DATA);
            table.show(items.stream().map(i -> {
                List<Object> row = new ArrayList<>(List.of(i.getName() + (i.isDeleted() ? " (đã xóa)" : ""),
                        i.getVisits(), (int) i.getQuantity()));
                if (hasUnit) {
                    row.add(i.getUnit());
                }
                row.add(i.getAmount());
                return row.toArray();
            }).toList());
        }
    }

    // ---- layout ----

    private Card card(String title, Color color) {
        Card card = new Card(title, color);
        cards.add(card);
        return card;
    }

    private ColumnChart chart(ColumnChart chart) {
        charts.add(chart);
        return chart;
    }

    private BarList list(boolean showShare) {
        BarList list = new BarList(showShare);
        lists.add(list);
        return list;
    }

    private ReportTable table(int sortedColumn, ReportTable.Column... columns) {
        ReportTable table = new ReportTable(sortedColumn, columns);
        tables.add(table);
        return table;
    }

    private static ReportTable.Column text(String title, int width) {
        return new ReportTable.Column(title, String.class, width);
    }

    private static ReportTable.Column count(String title) {
        return new ReportTable.Column(title, Integer.class, 95);
    }

    private void addTab(JPanel bar, String title, JPanel content) {
        JButton button = Ui.button(title, Ui.UNSELECTED, Ui.INK);
        button.addActionListener(e -> selectTab(title));
        tabButtons.put(title, button);
        bar.add(button);
        bar.add(Box.createHorizontalStrut(8));
        tabs.add(content, title);
    }

    private void selectTab(String title) {
        tabButtons.forEach((name, button) -> Ui.setSelected(button, name.equals(title)));
        tabLayout.show(tabs, title);
    }

    private JPanel createHeader() {
        JPanel titles = transparent(new BorderLayout());
        titles.add(label("Báo cáo khám bệnh", Font.BOLD, 28, new Color(44, 82, 130)), BorderLayout.NORTH);
        titles.add(periodLabel, BorderLayout.SOUTH);

        JPanel controls = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        for (Preset preset : QUICK) {
            JButton button = Ui.button(preset.title, Ui.UNSELECTED, Ui.INK);
            button.addActionListener(e -> select(preset.on(today())));
            quickButtons.put(preset, button);
            controls.add(button);
        }
        controls.add(Box.createHorizontalStrut(6));
        controls.add(previousButton);
        controls.add(rangeButton);
        controls.add(nextButton);
        controls.add(Box.createHorizontalStrut(6));
        JButton refresh = Ui.button("Làm mới", Ui.GREEN, Color.WHITE);
        refresh.addActionListener(e -> load());
        controls.add(refresh);

        previousButton.setToolTipText("Kỳ trước");
        nextButton.setToolTipText("Kỳ sau");
        rangeButton.setToolTipText("Chọn khoảng thời gian khác");
        previousButton.addActionListener(e -> select(range.step(-1)));
        nextButton.addActionListener(e -> select(range.step(1)));
        rangeButton.addActionListener(e -> {
            RangePopup popup = new RangePopup(range, today(), this::select);
            popup.show(rangeButton, rangeButton.getWidth() - popup.getPreferredSize().width, rangeButton.getHeight() + 4);
        });

        JPanel header = transparent(new BorderLayout());
        header.add(titles, BorderLayout.WEST);
        header.add(controls, BorderLayout.EAST);
        return header;
    }

    private JPanel createOverview() {
        JPanel bottom = transparent(new GridLayout(1, 3, 20, 0));
        bottom.add(whitePanel("Bác sĩ khám nhiều nhất", topDoctors));
        bottom.add(whitePanel("Dịch vụ dùng nhiều nhất", topServices));
        bottom.add(whitePanel("Thuốc kê nhiều nhất", topMedicines));
        return tab(new Card[] {visits, patients, average, newPatients}, chartPanel("Lượt khám", visitChart),
                whitePanel("Loại khám và ca khám", typeList), bottom);
    }

    private JPanel createDoctorTab() {
        // Everybody
        JSplitPane right = Ui.split(JSplitPane.HORIZONTAL_SPLIT, whitePanel("Lượt siêu âm", Ui.scroll(ultrasounds)),
                whitePanel("Loại siêu âm", Ui.scroll(allTypes)), 0.45);
        JSplitPane bars = Ui.split(JSplitPane.HORIZONTAL_SPLIT, whitePanel("Lượt khám", Ui.scroll(exams)), right, 0.3);
        doctorView.add(Ui.split(JSplitPane.VERTICAL_SPLIT, bars, whitePanel("Đóng góp của từng bác sĩ", doctorTable), 0.45), "all");

        // One doctor
        JPanel cardRow = transparent(new GridLayout(1, 3, 16, 0));
        for (Card card : new Card[] {doctorExams, doctorUltrasounds, doctorDays}) {
            cardRow.add(card);
        }
        JPanel one = transparent(new BorderLayout(0, 14));
        one.add(cardRow, BorderLayout.NORTH);
        doctorDetails.add(whitePanel(doctorTypesTitle, Ui.scroll(doctorTypes)), "types");
        doctorDetails.add(whitePanel(doctorDaysTitle, doctorDayTable), "days");

        JButton byType = Ui.button("Theo loại", Ui.UNSELECTED, Ui.INK);
        JButton byDay = Ui.button("Theo ngày", Ui.UNSELECTED, Ui.INK);
        Ui.setSelected(byType, true);
        for (JButton button : new JButton[] {byType, byDay}) {
            button.addActionListener(e -> {
                Ui.setSelected(byType, button == byType);
                Ui.setSelected(byDay, button == byDay);
                doctorDetailLayout.show(doctorDetails, button == byType ? "types" : "days");
            });
        }
        JPanel choice = transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        choice.add(byType);
        choice.add(Box.createHorizontalStrut(8));
        choice.add(byDay);
        JPanel details = transparent(new BorderLayout(0, 8));
        details.add(choice, BorderLayout.NORTH);
        details.add(doctorDetails, BorderLayout.CENTER);
        one.add(details, BorderLayout.CENTER);
        doctorView.add(one, "one");

        JPanel buttonList = new JPanel(new BorderLayout()) { // keeps the buttons at the top
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(0, super.getPreferredSize().height); // the buttons shrink with the list
            }
        };
        buttonList.setOpaque(false);
        buttonList.add(doctorButtons, BorderLayout.NORTH);
        JScrollPane buttonScroll = Ui.scroll(buttonList);
        doctorView.setMinimumSize(new Dimension(0, 0)); // or the divider could hardly be moved
        doctorSplit = Ui.split(JSplitPane.HORIZONTAL_SPLIT, whitePanel("Bác sĩ", buttonScroll), doctorView, 0);
        ((BasicSplitPaneUI) doctorSplit.getUI()).getDivider().addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                doctorSplitDragged = true;
            }
        });
        JPanel tab = transparent(new BorderLayout());
        tab.add(doctorSplit, BorderLayout.CENTER);
        return tab;
    }

    private JPanel createPatientTab() {
        return tab(new Card[] {firstTimers, returning, repeat, appointments},
                chartPanel("Lượt khám lần đầu và quay lại", patientChart), whitePanel("Độ tuổi", ageList),
                whitePanel("Bệnh nhân khám nhiều lần", patientTable));
    }

    private static JPanel chartPanel(String title, ColumnChart chart) {
        JPanel header = transparent(new BorderLayout());
        header.add(label(title, Font.BOLD, 18, Ui.INK), BorderLayout.WEST);
        header.add(chart.legend(), BorderLayout.EAST);
        return whitePanel(header, chart);
    }

    /** Cards on top, then a chart with a panel beside it, then the details. */
    private static JPanel tab(Card[] cards, JComponent chart, JComponent side, JComponent details) {
        JPanel cardRow = transparent(new GridLayout(1, cards.length, 20, 0));
        for (Card card : cards) {
            cardRow.add(card);
        }
        JPanel middle = transparent(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;
        gbc.weightx = 0.7;
        middle.add(sized(chart), gbc);
        gbc.weightx = 0.3;
        gbc.insets = new Insets(0, 20, 0, 0);
        middle.add(sized(side), gbc);

        JPanel body = transparent(new GridBagLayout());
        body.add(sized(middle), row(0, 0.52));
        body.add(sized(details), row(1, 0.48));
        JPanel tab = transparent(new BorderLayout(0, 14));
        tab.add(cardRow, BorderLayout.NORTH);
        tab.add(body, BorderLayout.CENTER);
        return tab;
    }

    private static GridBagConstraints row(int index, double weight) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = index;
        gbc.weightx = 1;
        gbc.weighty = weight;
        gbc.insets = new Insets(index == 0 ? 0 : 14, 0, 0, 0);
        return gbc;
    }

    /** Lets the layout weights alone decide the size, whatever the contents would like to have. */
    private static JComponent sized(JComponent component) {
        component.setPreferredSize(new Dimension(0, 0));
        component.setMinimumSize(new Dimension(0, 0));
        return component;
    }
}
