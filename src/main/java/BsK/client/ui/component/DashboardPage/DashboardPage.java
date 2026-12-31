package BsK.client.ui.component.DashboardPage;

import BsK.client.LocalStorage;
import BsK.client.ui.component.MainFrame;
import BsK.client.ui.component.common.DoctorColumn;
import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.NavBar;
import BsK.client.ui.component.common.RoundedPanel;
import BsK.client.ui.component.common.StatusCell;
import BsK.client.ui.component.common.Theme;
import BsK.client.ui.component.common.AddDialog.AddDialog;
import BsK.client.ui.component.DashboardPage.RecheckUpDialog.RecheckUpDialog;
import BsK.client.ui.component.DashboardPage.DataViewerDialog.DataViewerDialog;
import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.common.entity.Patient;
import BsK.common.packet.req.GetCheckUpQueueUpdateRequest;
import BsK.common.packet.res.GetCheckUpQueueUpdateResponse;
import BsK.common.packet.res.TodayPatientCountResponse;
import BsK.common.packet.res.RecheckCountResponse;
import BsK.common.util.network.NetworkUtil;
import BsK.common.util.date.DateUtils;
import lombok.extern.slf4j.Slf4j;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class DashboardPage extends JPanel {
    private final MainFrame mainFrame;

    private JLabel todayPatientsLabel;
    private JLabel waitingPatientsLabel;
    private JLabel recheckPatientsLabel;
    private JLabel dateTimeLabel;
    private JTable currentQueueTable;
    private JLabel lastUpdateLabel;
    private Timer realTimeClockTimer;

    private final List<Patient> patientQueue = new ArrayList<>();

    // --- LISTENERS ---
    private final ResponseListener<GetCheckUpQueueUpdateResponse> checkUpQueueUpdateListener = this::handleGetCheckUpQueueUpdateResponse;
    private final ResponseListener<TodayPatientCountResponse> todayPatientCountListener = this::handleTodayPatientCountResponse;
    private final ResponseListener<RecheckCountResponse> recheckCountListener = this::handleRecheckCountResponse;

    private void handleGetCheckUpQueueUpdateResponse(GetCheckUpQueueUpdateResponse response) {
        SwingUtilities.invokeLater(() -> {
            if (response.getShift() != LocalStorage.currentShift) {
                log.info("Ignored dashboard queue update for different shift. Current: {}, Received: {}", LocalStorage.currentShift, response.getShift());
                return;
            }

            log.info("Received dashboard queue update from server for shift {}.", response.getShift());
            this.patientQueue.clear();
            if (response.getQueue() != null) {
                for (String[] patientData : response.getQueue()) {
                    try {
                        this.patientQueue.add(new Patient(patientData));
                    } catch (IllegalArgumentException e) {
                        log.error("Received malformed patient data for queue: {}", (Object) patientData, e);
                    }
                }
            }
            updateQueueTable();
            lastUpdateLabel.setText("Cập nhật lần cuối: " + getCurrentTime());
            flashComponent(lastUpdateLabel, Theme.GREEN);
        });
    }

    private void handleTodayPatientCountResponse(TodayPatientCountResponse response) {
        SwingUtilities.invokeLater(() -> {
            log.info("Received today's patient count: {}", response.getTotalPatientsToday());
            if (todayPatientsLabel != null) {
                todayPatientsLabel.setText(String.valueOf(response.getTotalPatientsToday()));
            } else {
                log.warn("todayPatientsLabel is null, cannot update UI.");
            }
        });
    }

    private void handleRecheckCountResponse(RecheckCountResponse response) {
        SwingUtilities.invokeLater(() -> {
            log.info("Received recheck count: {}", response.getRecheckCount());
            if (recheckPatientsLabel != null) {
                recheckPatientsLabel.setText(String.valueOf(response.getRecheckCount()));
            } else {
                log.warn("recheckPatientsLabel is null, cannot update UI.");
            }
        });
    }

    private void flashComponent(JComponent component, Color flashColor) {
        final Color originalColor = component.getForeground();
        component.setForeground(flashColor);
        Timer flashTimer = new Timer(1000, e -> component.setForeground(originalColor));
        flashTimer.setRepeats(false);
        flashTimer.start();
    }

    public DashboardPage(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout());
        setBackground(Theme.PAGE);

        NavBar navBar = new NavBar(mainFrame, "Thống kê");
        add(navBar, BorderLayout.NORTH);

        JPanel mainContent = new JPanel();
        mainContent.setLayout(new BorderLayout(0, 20));
        mainContent.setBorder(BorderFactory.createEmptyBorder(18, 24, 24, 24));
        mainContent.setOpaque(false);

        JPanel topSection = createTopSection();
        JPanel centerSection = createCenterSection();

        mainContent.add(topSection, BorderLayout.NORTH);
        mainContent.add(centerSection, BorderLayout.CENTER);

        add(mainContent, BorderLayout.CENTER);

        loadDashboardData();
        startRealTimeClock();

        ClientHandler.addResponseListener(GetCheckUpQueueUpdateResponse.class, checkUpQueueUpdateListener);
        ClientHandler.addResponseListener(TodayPatientCountResponse.class, todayPatientCountListener);
        ClientHandler.addResponseListener(RecheckCountResponse.class, recheckCountListener);
        log.info("DashboardPage listeners registered. Requesting initial data.");
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetCheckUpQueueUpdateRequest(LocalStorage.currentShift));
    }

    private void startRealTimeClock() {
        realTimeClockTimer = new Timer(1000, e -> updateDateTime());
        realTimeClockTimer.start();
    }

    private JPanel createTopSection() {
        JPanel topSection = Theme.transparent(new BorderLayout(0, 16));
        topSection.add(createHeaderPanel(), BorderLayout.NORTH);
        topSection.add(createMetricsPanel(), BorderLayout.CENTER);
        return topSection;
    }

    private JPanel createHeaderPanel() {
        lastUpdateLabel = Theme.label("Cập nhật lần cuối: " + getCurrentTime(), Font.BOLD, 15, Theme.MUTED);
        lastUpdateLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4)); // the last digit is cut on some screens without it
        JPanel headerPanel = Theme.transparent(new BorderLayout());
        headerPanel.add(Theme.label("Xin chào, " + LocalStorage.username, Font.BOLD, 28, Theme.INK), BorderLayout.WEST);
        headerPanel.add(lastUpdateLabel, BorderLayout.EAST);
        return headerPanel;
    }

    private JPanel createMetricsPanel() {
        todayPatientsLabel = createValueLabel(36);
        waitingPatientsLabel = createValueLabel(36);
        recheckPatientsLabel = createValueLabel(36);
        dateTimeLabel = createValueLabel(21);

        JPanel metricsPanel = Theme.transparent(new GridLayout(1, 4, 20, 0));
        metricsPanel.add(createMetricCard("Bệnh nhân trong ngày", "users", Theme.ACCENT, todayPatientsLabel));
        metricsPanel.add(createMetricCard("Đang đợi khám", "clock", Theme.ORANGE, waitingPatientsLabel));
        metricsPanel.add(createMetricCard("Cần tái khám hôm nay", "refresh-cw", Theme.PURPLE, recheckPatientsLabel));
        metricsPanel.add(createMetricCard("Ngày giờ hiện tại", "calendar", Theme.GREEN, dateTimeLabel));
        return metricsPanel;
    }

    private static JLabel createValueLabel(int size) {
        return Theme.label("--", Font.BOLD, size, Theme.INK);
    }

    /** A number with its name, and beside them an icon on a coloured square. */
    private static JPanel createMetricCard(String title, String icon, Color color, JLabel valueLabel) {
        JPanel badge = new RoundedPanel(16, color);
        badge.setLayout(new GridBagLayout());
        badge.setPreferredSize(new Dimension(68, 68));
        badge.add(new JLabel(Icons.of(icon, 36, Theme.textOn(color))));
        JPanel badgeHolder = Theme.transparent(new GridBagLayout()); // keeps it square
        badgeHolder.add(badge);

        JPanel texts = Theme.transparent(new BorderLayout());
        texts.add(Theme.label(title, Font.BOLD, 16, Theme.MUTED), BorderLayout.NORTH);
        texts.add(valueLabel, BorderLayout.CENTER);

        JPanel card = Theme.card(new JPanel(new BorderLayout(16, 0)), null, 4, 6, 4, 6);
        card.setPreferredSize(new Dimension(0, Theme.isLowScreen() ? 100 : 114));
        card.add(badgeHolder, BorderLayout.WEST);
        card.add(texts, BorderLayout.CENTER);
        return card;
    }

    private JPanel createCenterSection() {
        JPanel centerSection = Theme.transparent(new GridBagLayout());
        GridBagConstraints part = new GridBagConstraints();
        part.fill = GridBagConstraints.BOTH;
        part.weighty = 1;
        double share = Theme.isNarrowScreen() ? 0.67 : 0.6; // seven columns need more space than two buttons
        part.weightx = share;
        centerSection.add(withoutOwnWidth(createCurrentQueuePanel()), part);
        part.weightx = 1 - share;
        part.insets = new Insets(0, 20, 0, 0);
        centerSection.add(withoutOwnWidth(createActionButtonsPanel()), part);
        return centerSection;
    }

    /** Then only the weights decide how wide it is. */
    private static JPanel withoutOwnWidth(JPanel panel) {
        panel.setPreferredSize(new Dimension(0, 0));
        return panel;
    }

    private JPanel createCurrentQueuePanel() {
        String[] columns = {"STT", "Mã Khám", "Họ và Tên", "Năm sinh", "Bác sĩ", "Loại khám", "Trạng thái"};
        DefaultTableModel tableModel = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        currentQueueTable = new JTable(tableModel);
        currentQueueTable.setFont(Theme.font(Font.BOLD, 15));
        currentQueueTable.getColumnModel().getColumn(6).setCellRenderer(new StatusCell());
        setQueueTableColumnWidths();

        JPanel panel = Theme.card(new JPanel(new BorderLayout()), "Hàng đợi hiện tại");
        panel.add(new JScrollPane(currentQueueTable), BorderLayout.CENTER);
        return panel;
    }

    private void setQueueTableColumnWidths() {
        int[] widths = {44, 84, 260, 86, 250, 96, 112}; // the names get most of the space
        int[] smallest = {38, 79, 142, 79, 60, 91, 122};
        for (int i = 0; i < widths.length; i++) {
            currentQueueTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            currentQueueTable.getColumnModel().getColumn(i).setMinWidth(smallest[i]);
        }
        DoctorColumn.fit(currentQueueTable, 4);
    }

    private JPanel createActionButtonsPanel() {
        JPanel actionsGrid = Theme.transparent(new GridLayout(2, 2, 16, 16));
        String[] actionTitles = Theme.isNarrowScreen()
                ? new String[] {"Thêm bệnh nhân", "<html><center>Gọi bệnh nhân<br>tái khám", "Báo cáo ngày", "<html><center>Quản lý dịch vụ<br>(thuốc)"}
                : new String[] {"Thêm bệnh nhân", "Gọi bệnh nhân tái khám", "Báo cáo ngày", "Quản lý dịch vụ (thuốc)"};
        String[] actionIcons = {"user-plus", "phone", "bar-chart-2", "medicine"};
        Color[] actionColors = {Theme.GREEN, Theme.ACCENT, Theme.PURPLE, new Color(17, 94, 89)};
        for (int i = 0; i < actionTitles.length; i++) {
            if (i == 2 && !LocalStorage.isAdmin()) {
                continue; // the report
            }
            JButton actionButton = createActionButton(actionTitles[i], actionIcons[i], actionColors[i]);
            final int index = i;
            actionButton.addActionListener(e -> handleAction(index));
            actionsGrid.add(actionButton);
        }
        JPanel panel = Theme.card(new JPanel(new BorderLayout()), "Thao tác nhanh");
        panel.add(actionsGrid, BorderLayout.CENTER);
        return panel;
    }

    private static JButton createActionButton(String title, String icon, Color color) {
        JButton button = Theme.iconAbove(Theme.button(title, color), icon, 56);
        button.setFont(Theme.font(Font.BOLD, Theme.isNarrowScreen() ? 18 : 20));
        button.setIconTextGap(14);
        button.setBorder(BorderFactory.createEmptyBorder(10, 6, 10, 6));
        return button;
    }

    private void loadDashboardData() {
        updateMetrics(3);
        updateDateTime();
    }
    
    private void updateMetrics(int recheckPatients) {
        if (recheckPatientsLabel != null) recheckPatientsLabel.setText(String.valueOf(recheckPatients));
    }

    private void updateDateTime() {
        if (dateTimeLabel != null) {
            // Use Vietnam timezone (UTC+7) for consistent time display
            LocalDateTime now = LocalDateTime.now(DateUtils.VIETNAM_ZONE);
            String date = now.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            String time = now.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            dateTimeLabel.setText("<html>" + date + "<br>" + time + "</html>");
        }
    }

    private void updateQueueTable() {
        DefaultTableModel model = (DefaultTableModel) currentQueueTable.getModel();
        model.setRowCount(0);

        if (patientQueue != null) {
            for (Patient patient : patientQueue) {
                Object[] rowData = {
                        patient.getQueueNumber(),
                        patient.getCheckupId(),
                        patient.getCustomerLastName() + " " + patient.getCustomerFirstName(),
                        DateUtils.extractYearFromTimestamp(patient.getCustomerDob()),
                        patient.getDoctorName(),
                        patient.getCheckupType(),
                        patient.getStatus()
                };
                model.addRow(rowData);
            }
        }
        
        long waitingCount = patientQueue.stream().filter(p -> "CHỜ KHÁM".equals(p.getStatus())).count() ;
        if (waitingPatientsLabel != null) {
            waitingPatientsLabel.setText(String.valueOf(waitingCount));
        }
        
        setQueueTableColumnWidths();
    }


    private void handleAction(int actionIndex) {
        switch (actionIndex) {
            case 0: // Add Patient
                AddDialog addDialog = new AddDialog(mainFrame);
                addDialog.setVisible(true);
                break;
            case 1: // Call recheck patient
                RecheckUpDialog recheckUpDialog = new RecheckUpDialog(mainFrame);
                recheckUpDialog.setVisible(true);
                break;
            case 2: // Daily report
                mainFrame.showPage("SummaryPage");
                break;
            case 3: // View Medicine and Service Data
                DataViewerDialog dataViewerDialog = new DataViewerDialog(mainFrame);
                dataViewerDialog.setVisible(true);
                break;
        }
    }

    private String getCurrentTime() {
        return LocalDateTime.now(DateUtils.VIETNAM_ZONE).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
    }
}