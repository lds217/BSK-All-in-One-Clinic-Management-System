package BsK.client.ui.component.DataDialog;

import BsK.client.LocalStorage;
import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.client.ui.component.common.DoctorColumn;
import BsK.client.ui.component.common.AddDialog.AddDialog;
import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.Theme;
import BsK.client.ui.component.SummaryPage.DateRange;
import BsK.client.ui.component.SummaryPage.RangeBar;
import BsK.common.entity.DoctorItem;
import BsK.common.entity.Patient;
import BsK.common.packet.req.DeleteCheckupRequest;
import BsK.common.packet.req.GetCheckupDataRequest;
import BsK.common.packet.res.DeleteCheckupResponse;
import BsK.common.packet.res.GetCheckupDataResponse;
import BsK.common.packet.res.GetExportDataResponse;
import BsK.common.util.network.NetworkUtil;
import BsK.client.ui.component.CheckUpPage.CheckUpPage;
import BsK.client.ui.component.CheckUpPage.PrintDialog.PatientLabel;
import BsK.common.util.date.DateUtils; // Added import
 // import BsK.common.entity.CheckupData;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DataDialog extends JDialog {

    private static final String NAME_PLACEHOLDER = "Họ và tên...";
    private static final String PATIENT_ID_PLACEHOLDER = "Mã BN...";
    private static final String PHONE_PLACEHOLDER = "Số điện thoại...";
    private static final String CHECKUP_ID_PLACEHOLDER = "Mã phiếu khám...";

    //<editor-fold desc="Properties for Checkup Data Tab">
    private JTextField nameField;
    private JTextField patientIdField;
    private JTextField phoneField;
    private JTextField checkupIdField;
    private JComboBox<String> doctorComboBox;
    private RangeBar rangeBar;
    private JTable dataTable;
    private DefaultTableModel tableModel;
    private JLabel resultCountLabel;
    private final ResponseListener<GetCheckupDataResponse> dataResponseListener = this::handleGetCheckupDataResponse;
    private final ResponseListener<DeleteCheckupResponse> deleteResponseListener = this::handleDeleteCheckupResponse;
    private final ResponseListener<GetExportDataResponse> exportDataResponseListener = this::handleGetExportDataResponse;
    private int currentPage = 1;
    private int totalPages = 1;
    private int recordsPerPage = 20;
    private int totalRecords = 0;
    private boolean isExporting = false;
    private File fileForExport = null;
    private boolean exportIncludeMedicine = false;
    private boolean exportIncludeService = false;
    private JPanel paginationPanel;
    private CheckUpPage checkUpPageInstance;
    private String[][] currentCheckupData;
    //</editor-fold>

    // --- Panels for the other tabs
    private MedicineManagementPanel medicinePanel;
    private ServiceManagementPanel servicePanel;
    private DoctorManagementPanel doctorPanel;
    private UserManagementPanel userPanel;

    public DataDialog(JFrame parent, CheckUpPage checkUpPage) {
        super(parent, "Quản Lý Dữ Liệu", true);
        this.checkUpPageInstance = checkUpPage;

        initializeDialog();
        setupNetworking();

        // Initial data fetch for checkup data tab
        fetchData(1);
    }

    private void initializeDialog() {
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        Theme.size(this, 1500, 960);
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout());

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.putClientProperty("JTabbedPane.tabAreaInsets", new Insets(6, 16, 0, 16));

        // --- Tab 1: Patient Checkup Data (Existing UI) ---
        JPanel mainPanel = new JPanel(new BorderLayout(12, 12));
        mainPanel.add(createControlPanel(), BorderLayout.NORTH);
        mainPanel.add(createDataGridPanel(), BorderLayout.CENTER);
        addTab(tabbedPane, "Dữ Liệu Khám Bệnh", "health-check", mainPanel);

        // --- Tab 2: Medicine Management (Instantiate new panel) ---
        medicinePanel = new MedicineManagementPanel();
        addTab(tabbedPane, "Quản Lý Thuốc", "medicine", medicinePanel);

        // --- Tab 3: Service Management ---
        servicePanel = new ServiceManagementPanel();
        addTab(tabbedPane, "Quản Lý Dịch Vụ", "service", servicePanel);

        // --- Tab 4: User Management ---
        userPanel = new UserManagementPanel();
        addTab(tabbedPane, "Quản Lý Người Dùng", "user", userPanel);

        // --- Tab 5: Doctor Management ---
        doctorPanel = new DoctorManagementPanel();
        addTab(tabbedPane, "Quản Lý Bác Sĩ", "user-check", doctorPanel);

        add(tabbedPane, BorderLayout.CENTER);

        loadFiltersFromLocalStorage();
    }

    /** Adds a tab whose cards lie on the gray page. */
    private static void addTab(JTabbedPane tabbedPane, String title, String icon, JPanel cards) {
        cards.setOpaque(false);
        JPanel page = Theme.page(new BorderLayout());
        page.add(cards, BorderLayout.CENTER);
        tabbedPane.addTab(title, Icons.of(icon, 22, Theme.INK), page);
    }

    private void setupNetworking() {
        ClientHandler.addResponseListener(GetCheckupDataResponse.class, dataResponseListener);
        ClientHandler.addResponseListener(DeleteCheckupResponse.class, deleteResponseListener);
        ClientHandler.addResponseListener(GetExportDataResponse.class, exportDataResponseListener);

        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                // Clean up all listeners
                ClientHandler.deleteListener(GetCheckupDataResponse.class, dataResponseListener);
                ClientHandler.deleteListener(DeleteCheckupResponse.class, deleteResponseListener);
                ClientHandler.deleteListener(GetExportDataResponse.class, exportDataResponseListener);
                if (medicinePanel != null) {
                    medicinePanel.cleanup();
                }
                if (servicePanel != null) {
                    servicePanel.cleanup();
                }
                if (userPanel != null) {
                    userPanel.cleanup();
                }
                if (doctorPanel != null) {
                    doctorPanel.cleanup();
                }
                super.windowClosing(e);
            }
        });
    }

    //<editor-fold desc="Checkup Data Tab Methods">
    private void loadFiltersFromLocalStorage() {
        setFieldValue(nameField, NAME_PLACEHOLDER, LocalStorage.dataDialogNameSearch);
        setFieldValue(patientIdField, PATIENT_ID_PLACEHOLDER, LocalStorage.dataDialogPatientIdSearch);
        setFieldValue(phoneField, PHONE_PLACEHOLDER, LocalStorage.dataDialogPhoneSearch);
        setFieldValue(checkupIdField, CHECKUP_ID_PLACEHOLDER, LocalStorage.dataDialogIdSearchTerm);

        rangeBar.setRange(LocalStorage.dataDialogRange);

        if (LocalStorage.dataDialogDoctorName != null) {
            doctorComboBox.setSelectedItem(LocalStorage.dataDialogDoctorName);
        } else {
            doctorComboBox.setSelectedIndex(0);
        }
    }

    /**
     * Creates a text field showing gray placeholder text that clears on focus.
     */
    private JTextField createPlaceholderField(String placeholder, int columns) {
        JTextField field = new JTextField(placeholder, columns);
        field.setForeground(Theme.GRAY);
        field.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                if (field.getText().equals(placeholder)) {
                    field.setText("");
                    field.setForeground(Theme.INK);
                }
            }
            public void focusLost(java.awt.event.FocusEvent evt) {
                if (field.getText().isEmpty()) {
                    field.setText(placeholder);
                    field.setForeground(Theme.GRAY);
                }
            }
        });
        return field;
    }

    /**
     * Returns the real value of a placeholder field, or null if it is empty/showing the placeholder.
     */
    private String getFieldValue(JTextField field, String placeholder) {
        String text = field.getText().trim();
        if (text.isEmpty() || text.equals(placeholder)) {
            return null;
        }
        return text;
    }

    /**
     * Sets a placeholder field to the given value, restoring gray placeholder text when empty.
     */
    private void setFieldValue(JTextField field, String placeholder, String value) {
        if (value == null || value.isEmpty()) {
            field.setText(placeholder);
            field.setForeground(Theme.GRAY);
        } else {
            field.setText(value);
            field.setForeground(Theme.INK);
        }
    }

    private JPanel createControlPanel() {
        // --- Row 1: individual search fields (combined together with AND) ---
        nameField = createPlaceholderField(NAME_PLACEHOLDER, 15);
        patientIdField = createPlaceholderField(PATIENT_ID_PLACEHOLDER, 8);
        phoneField = createPlaceholderField(PHONE_PLACEHOLDER, 10);
        checkupIdField = createPlaceholderField(CHECKUP_ID_PLACEHOLDER, 10);
        JButton filterButton = Theme.icon(Theme.button("Lọc", Theme.ACCENT), "filter", 20);
        JButton clearFilterButton = Theme.icon(Theme.plainButton("Xóa bộ lọc"), "x", 20);

        JPanel searchFields = createFilters();
        searchFields.add(nameField);
        addFilter(searchFields, "Mã BN:", patientIdField);
        addFilter(searchFields, "SĐT:", phoneField);
        addFilter(searchFields, "Mã phiếu:", checkupIdField);
        searchFields.add(filterButton);
        searchFields.add(clearFilterButton);

        // --- Row 2: period, the same as on the report page. Choosing one searches at once ---
        rangeBar = new RangeBar(FlowLayout.LEFT, DateRange.ALL, range -> {
            saveFiltersToLocalStorage();
            fetchData(1);
        });

        // --- Row 3: doctor and action buttons ---
        doctorComboBox = new JComboBox<>();
        doctorComboBox.addItem("Tất cả");
        if (LocalStorage.doctorsName != null) {
            for (DoctorItem doctor : LocalStorage.doctorsName) {
                doctorComboBox.addItem(doctor.getName());
            }
        }
        doctorComboBox.setSelectedIndex(0);
        doctorComboBox.setPreferredSize(Theme.fieldSize(217));
        JButton getAllButton = Theme.icon(Theme.plainButton("Lấy tất cả"), "list", 20);
        JButton exportExcelButton = Theme.icon(Theme.button("Xuất Excel", Theme.GREEN), "download", 20);
        JButton addNewButton = Theme.icon(Theme.button("Thêm mới", Theme.ORANGE), "plus", 20);

        JPanel doctorAndButtons = createFilters();
        doctorAndButtons.add(doctorComboBox);
        doctorAndButtons.add(Box.createHorizontalStrut(12));
        doctorAndButtons.add(getAllButton);
        doctorAndButtons.add(exportExcelButton);
        doctorAndButtons.add(addNewButton);

        JPanel controlPanel = Theme.card(new JPanel(new BorderLayout()), "Tìm kiếm và Lọc dữ liệu");
        controlPanel.add(createRow("Họ tên:", searchFields), BorderLayout.NORTH);
        controlPanel.add(createRow("Ngày khám:", rangeBar), BorderLayout.CENTER);
        controlPanel.add(createRow("Bác sĩ:", doctorAndButtons), BorderLayout.SOUTH);

        addNewButton.addActionListener(e -> {
            AddDialog addDialog = new AddDialog((Frame) getParent());
            addDialog.setVisible(true);
        });
        exportExcelButton.addActionListener(e -> handleExportToExcel());

        filterButton.addActionListener(e -> {
            saveFiltersToLocalStorage();
            fetchData(1);
        });
        clearFilterButton.addActionListener(e -> {
            clearFilters();
            fetchData(1);
        });

        getAllButton.addActionListener(e -> {
            rangeBar.setRange(DateRange.ALL); // the table no longer shows only the chosen days
            GetCheckupDataRequest request = new GetCheckupDataRequest();
            request.setPage(1);
            request.setPageSize(recordsPerPage);
            request.setShift(LocalStorage.currentShift);
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);
            resultCountLabel.setText("Đang tải tất cả dữ liệu...");
        });

        return controlPanel;
    }

    /** Spaced like the {@link RangeBar}, which stands between two of these. */
    private static JPanel createFilters() {
        return Theme.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
    }

    private static void addFilter(JPanel filters, String name, JTextField field) {
        JLabel label = Theme.fieldLabel(name);
        label.setBorder(new EmptyBorder(0, 8, 0, 0)); // nearer to its own field than to the one before
        filters.add(label);
        filters.add(field);
    }

    /** Filters with a name in front of them. All names are equally wide, so that the rows are in line. */
    private static JPanel createRow(String name, JPanel filters) {
        JLabel label = Theme.fieldLabel(name);
        label.setPreferredSize(new Dimension(88, label.getPreferredSize().height));
        JPanel row = Theme.transparent(new BorderLayout());
        row.add(label, BorderLayout.WEST);
        row.add(filters, BorderLayout.CENTER);
        return row;
    }

    private JPanel createDataGridPanel() {
        JPanel gridPanel = Theme.card(new JPanel(new BorderLayout(0, 10)), null);
        resultCountLabel = Theme.fieldLabel("Đang tải dữ liệu...");
        gridPanel.add(resultCountLabel, BorderLayout.NORTH);

        String[] columnNames = {"STT", "Mã khám", "Mã BN", "Họ và Tên", "Năm sinh", "Giới tính", "Ngày khám", "Bác sĩ khám", "Chẩn đoán", "Kết luận", "Hành động"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 10; // Only the "Hành động" column is editable
            }
        };
        dataTable = new JTable(tableModel);
        dataTable.setRowHeight(42); // space for the buttons

        TableColumn column;
        int[] columnWidths = {52, 82, 66, 232, 82, 76, 96, 215, 132, 137, 168};
        for (int i = 0; i < columnWidths.length; i++) {
            column = dataTable.getColumnModel().getColumn(i);
            column.setPreferredWidth(columnWidths[i]);
            if (i < 7 || i > 9) { // if there is too little space, only the long texts are cut off
                column.setMinWidth(columnWidths[i]);
            }
        }

        dataTable.getColumn("Hành động").setCellRenderer(new ActionButtonRenderer());
        dataTable.getColumn("Hành động").setCellEditor(new ActionButtonEditor(this));

        JScrollPane scrollPane = new JScrollPane(dataTable);
        gridPanel.add(scrollPane, BorderLayout.CENTER);

        paginationPanel = Theme.transparent(new FlowLayout(FlowLayout.CENTER, 8, 0));
        gridPanel.add(paginationPanel, BorderLayout.SOUTH);
        return gridPanel;
    }

    private void fetchData(int page) {
        String nameSearch = getFieldValue(nameField, NAME_PLACEHOLDER);
        String patientIdSearch = getFieldValue(patientIdField, PATIENT_ID_PLACEHOLDER);
        String phoneSearch = getFieldValue(phoneField, PHONE_PLACEHOLDER);
        String checkupIdSearch = getFieldValue(checkupIdField, CHECKUP_ID_PLACEHOLDER);

        DateRange range = rangeBar.getRange();

        String selectedDoctor = (String) doctorComboBox.getSelectedItem();
        Integer doctorId = null;

        if (selectedDoctor != null && !selectedDoctor.equals("Tất cả")) {
            if (LocalStorage.doctorsName != null) {
                for (DoctorItem doctor : LocalStorage.doctorsName) {
                    if (doctor.getName().equals(selectedDoctor)) {
                        try {
                            doctorId = Integer.parseInt(doctor.getId());
                        } catch (NumberFormatException e) {
                            System.err.println("Invalid doctor ID format: " + doctor.getId());
                        }
                        break;
                    }
                }
            }
        }

        GetCheckupDataRequest request = new GetCheckupDataRequest();
        request.setCheckupIdSearch(checkupIdSearch);
        request.setNameSearch(nameSearch);
        request.setPatientIdSearch(patientIdSearch);
        request.setPhoneSearch(phoneSearch);
        request.setFromDate(range.isAll() ? null : range.firstMillis());
        request.setToDate(range.isAll() ? null : range.lastMillis());
        request.setDoctorId(doctorId);
        request.setPage(page);
        request.setPageSize(recordsPerPage);
        request.setShift(LocalStorage.currentShift);
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);

        resultCountLabel.setText("Đang tải dữ liệu cho trang " + page + "...");
    }

    private void handleGetCheckupDataResponse(GetCheckupDataResponse response) {
        if (isExporting) {
            List<Patient> patientsToExport = new ArrayList<>();
            if (response.getCheckupData() != null) {
                for (String[] rowData : response.getCheckupData()) {
                    patientsToExport.add(new Patient(rowData));
                }
            }

            try {
                ExcelExporter.exportToExcel(patientsToExport, LocalStorage.doctorsName, this.fileForExport);
                JOptionPane.showMessageDialog(this, "Xuất file Excel thành công!\n" + this.fileForExport.getAbsolutePath(), "Thành công", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Lỗi khi ghi file Excel: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            } finally {
                isExporting = false;
                fileForExport = null;
            }
            return;
        }

        SwingUtilities.invokeLater(() -> {
            this.currentPage = response.getCurrentPage();
            this.totalPages = response.getTotalPages();
            this.totalRecords = response.getTotalRecords();
            this.recordsPerPage = response.getPageSize();
            this.currentCheckupData = response.getCheckupData();

            tableModel.setRowCount(0);
            if (this.currentCheckupData != null) {
                int stt = (currentPage - 1) * recordsPerPage + 1;
                for (String[] rowData : this.currentCheckupData) {
                    try {
                        Patient patient = new Patient(rowData);
                        String[] tableRow = {
                                String.valueOf(stt++),
                                patient.getCheckupId(), // Changed from getCustomerId() to getCheckupId()
                                patient.getCustomerId(),
                                patient.getCustomerLastName() + " " + patient.getCustomerFirstName(),
                                String.valueOf(DateUtils.extractYearFromTimestamp(patient.getCustomerDob())),
                                patient.getCustomerGender(),
                                DateUtils.convertToDisplayFormat(patient.getCheckupDate()),
                                patient.getDoctorName(),
                                patient.getDiagnosis(),
                                patient.getConclusion(),
                                "" // Placeholder for action buttons
                        };
                        tableModel.addRow(tableRow);
                    } catch (IllegalArgumentException e) {
                        System.err.println("Skipping row due to invalid data: " + e.getMessage());
                    }
                }
            }

            DoctorColumn.fit(dataTable, 7);
            updateResultCountLabel();
            updatePaginationControls();
        });
    }
    
    /**
     * --- NEW ---
     * Handles the response from the server after a delete request.
     * @param response The response packet from the server.
     */
    private void handleDeleteCheckupResponse(DeleteCheckupResponse response) {
        SwingUtilities.invokeLater(() -> {
            if (response.isSuccess()) {
                JOptionPane.showMessageDialog(this, "Xóa phiếu khám thành công!", "Thành công", JOptionPane.INFORMATION_MESSAGE);
                // Refresh the table to show the change.
                fetchData(currentPage);
            } else {
                JOptionPane.showMessageDialog(this, "Lỗi khi xóa phiếu khám: " + response.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void handleGetExportDataResponse(GetExportDataResponse response) {
        SwingUtilities.invokeLater(() -> {
            if (response.isSuccess()) {
                log.info("Received export data response with {} patient records", 
                    response.getPatientData() != null ? response.getPatientData().length : 0);
                
                if (response.getMedicineData() != null) {
                    log.info("Medicine data included for {} checkups", response.getMedicineData().size());
                }
                if (response.getServiceData() != null) {
                    log.info("Service data included for {} checkups", response.getServiceData().size());
                }
                
                // Export to Excel with real data
                if (fileForExport != null) {
                    try {
                        ExcelExporter.exportWithData(
                            response.getPatientData(),
                            response.getMedicineData(),
                            response.getServiceData(),
                            exportIncludeMedicine,
                            exportIncludeService,
                            fileForExport
                        );
                        JOptionPane.showMessageDialog(this, 
                            "Xuất file thành công!\n" + fileForExport.getAbsolutePath(), 
                            "Thành công", 
                            JOptionPane.INFORMATION_MESSAGE);
                    } catch (IOException ex) {
                        log.error("Error exporting to Excel", ex);
                        JOptionPane.showMessageDialog(this, 
                            "Lỗi khi ghi file Excel: " + ex.getMessage(), 
                            "Lỗi", 
                            JOptionPane.ERROR_MESSAGE);
                    } finally {
                        // Reset export state
                        fileForExport = null;
                        exportIncludeMedicine = false;
                        exportIncludeService = false;
                    }
                }
                
            } else {
                log.error("Export data request failed: {}", response.getMessage());
                JOptionPane.showMessageDialog(this, 
                    "Lỗi khi lấy dữ liệu xuất: " + response.getMessage(), 
                    "Lỗi", 
                    JOptionPane.ERROR_MESSAGE);
                // Reset export state
                fileForExport = null;
                exportIncludeMedicine = false;
                exportIncludeService = false;
            }
        });
    }

    private void updateResultCountLabel() {
        if (totalRecords == 0) {
            resultCountLabel.setText("Không tìm thấy kết quả nào.");
            return;
        }
        int startRecord = (currentPage - 1) * recordsPerPage + 1;
        int endRecord = Math.min(startRecord + recordsPerPage - 1, totalRecords);
        resultCountLabel.setText(String.format("Hiển thị %d đến %d của %d kết quả", startRecord, endRecord, totalRecords));
    }

    private void handleExportToExcel() {
        ExcelExportDialog exportDialog = new ExcelExportDialog(this, 
            (fromTimestamp, toTimestamp, doctorId, includeMedicine, includeService, exportFile) -> {
                // Store export settings for when response comes back
                this.fileForExport = exportFile;
                this.exportIncludeMedicine = includeMedicine;
                this.exportIncludeService = includeService;
                
                // Request is already sent by ExcelExportDialog
                // Response will be handled by handleGetExportDataResponse
            });
        exportDialog.setVisible(true);
    }

    private void updatePaginationControls() {
        paginationPanel.removeAll();

        JButton firstPageButton = Theme.plainButton("Trang đầu");
        firstPageButton.addActionListener(e -> fetchData(1));
        firstPageButton.setEnabled(currentPage > 1);

        JButton prevPageButton = Theme.icon(Theme.plainButton("Trước"), "chevron-left", 20);
        prevPageButton.addActionListener(e -> fetchData(currentPage - 1));
        prevPageButton.setEnabled(currentPage > 1);

        paginationPanel.add(firstPageButton);
        paginationPanel.add(prevPageButton);

        int startPage = Math.max(1, currentPage - 2);
        int endPage = Math.min(totalPages, currentPage + 2);

        if (startPage > 1) {
            paginationPanel.add(new JLabel("..."));
        }

        for (int i = startPage; i <= endPage; i++) {
            String text = String.valueOf(i);
            JButton pageButton = i == currentPage ? Theme.button(text, Theme.ACCENT) : Theme.plainButton(text);
            final int pageNum = i;
            pageButton.addActionListener(e -> fetchData(pageNum));
            paginationPanel.add(pageButton);
        }

        if (endPage < totalPages) {
            paginationPanel.add(new JLabel("..."));
        }

        JButton nextPageButton = Theme.icon(Theme.plainButton("Sau"), "chevron-right", 20);
        nextPageButton.setHorizontalTextPosition(SwingConstants.LEADING);
        nextPageButton.addActionListener(e -> fetchData(currentPage + 1));
        nextPageButton.setEnabled(currentPage < totalPages);

        JButton lastPageButton = Theme.plainButton("Trang cuối");
        lastPageButton.addActionListener(e -> fetchData(totalPages));
        lastPageButton.setEnabled(currentPage < totalPages);

        paginationPanel.add(nextPageButton);
        paginationPanel.add(lastPageButton);

        paginationPanel.revalidate();
        paginationPanel.repaint();
    }

    private void saveFiltersToLocalStorage() {
        String nameSearch = getFieldValue(nameField, NAME_PLACEHOLDER);
        String patientIdSearch = getFieldValue(patientIdField, PATIENT_ID_PLACEHOLDER);
        String phoneSearch = getFieldValue(phoneField, PHONE_PLACEHOLDER);
        String checkupIdSearch = getFieldValue(checkupIdField, CHECKUP_ID_PLACEHOLDER);

        LocalStorage.dataDialogNameSearch = nameSearch == null ? "" : nameSearch;
        LocalStorage.dataDialogPatientIdSearch = patientIdSearch == null ? "" : patientIdSearch;
        LocalStorage.dataDialogPhoneSearch = phoneSearch == null ? "" : phoneSearch;
        LocalStorage.dataDialogIdSearchTerm = checkupIdSearch == null ? "" : checkupIdSearch;

        LocalStorage.dataDialogRange = rangeBar.getRange();
        LocalStorage.dataDialogDoctorName = (String) doctorComboBox.getSelectedItem();
    }

    private void clearFilters() {
        setFieldValue(nameField, NAME_PLACEHOLDER, null);
        setFieldValue(patientIdField, PATIENT_ID_PLACEHOLDER, null);
        setFieldValue(phoneField, PHONE_PLACEHOLDER, null);
        setFieldValue(checkupIdField, CHECKUP_ID_PLACEHOLDER, null);
        doctorComboBox.setSelectedIndex(0);

        rangeBar.setRange(DateRange.ALL);

        LocalStorage.dataDialogNameSearch = "";
        LocalStorage.dataDialogPatientIdSearch = "";
        LocalStorage.dataDialogPhoneSearch = "";
        LocalStorage.dataDialogIdSearchTerm = "";
        LocalStorage.dataDialogRange = DateRange.ALL;
        LocalStorage.dataDialogDoctorName = "Tất cả";
    }

    //</editor-fold>

    //<editor-fold desc="Action Button Inner Classes">

    /** The buttons of a row. They are drawn and clicked in the same place, because the renderer and the editor both use this. */
    private static class ActionButtons extends JPanel {
        final JButton labelButton = createButton("printer", Theme.PURPLE, "In tem");
        final JButton editButton = createButton("edit-3", Theme.ORANGE, "Sửa");
        final JButton deleteButton = createButton("trash-2", Theme.RED, "Xóa");

        ActionButtons() {
            super(new FlowLayout(FlowLayout.CENTER, 8, 3));
            add(labelButton); // on the left, so that the other two stay where they were
            add(editButton);
            add(deleteButton);
        }

        private static JButton createButton(String icon, Color color, String tooltip) {
            JButton button = Theme.icon(Theme.button(null, color), icon, 20);
            button.setBorder(new EmptyBorder(0, 0, 0, 0));
            button.setPreferredSize(new Dimension(44, 34));
            button.setToolTipText(tooltip);
            return button;
        }

        /** Also finds the button where the panel is only drawn. */
        @Override
        public String getToolTipText(MouseEvent e) {
            for (JButton button : List.of(labelButton, editButton, deleteButton)) {
                if (button.getBounds().contains(e.getPoint())) {
                    return button.getToolTipText();
                }
            }
            return null;
        }
    }

    /**
     * Renders the buttons in the "Hành động" column.
     */
    static class ActionButtonRenderer extends ActionButtons implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    /**
     * Cell editor for the "Hành động" column, handling clicks on its buttons.
     */
    class ActionButtonEditor extends DefaultCellEditor {
        private final ActionButtons panel = new ActionButtons();

        public ActionButtonEditor(JDialog parentDialog) {
            super(new JCheckBox());

            panel.labelButton.addActionListener(e -> {
                fireEditingStopped();
                int row = dataTable.getSelectedRow();
                if (row >= 0) {
                    new PatientLabel(new Patient(currentCheckupData[dataTable.convertRowIndexToModel(row)])).showDialog(parentDialog);
                }
            });

            // Action Listener for Edit Button
            panel.editButton.addActionListener(e -> {
                fireEditingStopped();
                int selectedViewRow = dataTable.getSelectedRow();
                if (selectedViewRow < 0) return;
                int modelRow = dataTable.convertRowIndexToModel(selectedViewRow);

                if (currentCheckupData != null && modelRow >= 0 && modelRow < currentCheckupData.length) {
                    String[] rowData = currentCheckupData[modelRow];
                    try {
                        Patient selectedPatient = new Patient(rowData);
                        if (checkUpPageInstance != null) {
                            if (!checkUpPageInstance.confirmDiscardChanges(parentDialog)) {
                                return;
                            }
                            checkUpPageInstance.loadPatientByCheckupId(selectedPatient);
                        }
                        parentDialog.dispose();
                    } catch (IllegalArgumentException ex) {
                        JOptionPane.showMessageDialog(parentDialog, "Không thể tải dữ liệu bệnh nhân. Dữ liệu không hợp lệ.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                    }
                }
            });

            // Action Listener for Delete Button
            panel.deleteButton.addActionListener(e -> {
                fireEditingStopped();
                int selectedViewRow = dataTable.getSelectedRow();
                if (selectedViewRow < 0) return;
                int modelRow = dataTable.convertRowIndexToModel(selectedViewRow);

                String checkupIdStr = (String) tableModel.getValueAt(modelRow, 1);
                String patientName = (String) tableModel.getValueAt(modelRow, 3);

                int confirmation = JOptionPane.showConfirmDialog(
                        parentDialog,
                        "Bạn có chắc chắn muốn xóa phiếu khám của bệnh nhân:\n" + patientName + " (Mã khám: " + checkupIdStr + ")?\n\nHành động này sẽ xóa toàn bộ dữ liệu liên quan và không thể hoàn tác.",
                        "Xác nhận xóa",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

                if (confirmation == JOptionPane.YES_OPTION) {
                    try {
                        long checkupId = Long.parseLong(checkupIdStr);
                        DeleteCheckupRequest deleteRequest = new DeleteCheckupRequest(checkupId, LocalStorage.currentShift);
                        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), deleteRequest);
                    } catch (NumberFormatException ex) {
                        JOptionPane.showMessageDialog(parentDialog, "Mã khám không hợp lệ: " + checkupIdStr, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    }
                }
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            panel.setBackground(table.getSelectionBackground()); // the click also selects the row
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }
    }
    //</editor-fold>
}
