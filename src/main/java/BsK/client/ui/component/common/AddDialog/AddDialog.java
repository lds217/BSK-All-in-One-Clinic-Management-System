package BsK.client.ui.component.common.AddDialog;

import BsK.client.ui.component.QueueViewPage.TvQueue;
import BsK.client.LocalStorage;
import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.client.ui.component.common.DateFields;
import BsK.client.ui.component.common.DateLabelFormatter;
import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.Theme;
import BsK.common.entity.DoctorItem;
import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import BsK.common.util.network.NetworkUtil;
import BsK.common.util.text.CccdUtils;
import BsK.common.util.text.TextUtils;
import lombok.extern.slf4j.Slf4j;
import org.jdatepicker.impl.JDatePanelImpl;
import org.jdatepicker.impl.JDatePickerImpl;
import org.jdatepicker.impl.UtilDateModel;


import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.event.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.Properties;
import BsK.common.util.date.DateUtils;


@Slf4j
public class AddDialog extends JDialog {
    private static final Font LETTERS = Theme.font(Font.PLAIN, 16);
    private static final Font STRONG_LETTERS = Theme.font(Font.BOLD, 16);
    // The names of the doctors are longer than anything in the right fields
    private static final double LEFT_SHARE = 0.6;

    // --- Left Panel (Input Form) ---
    private JTextField patientNameField;

    private JTextField patientIdField;
    private JTextField patientPhoneField;
    private JTextField cccdField;
    private JComboBox<String> patientGenderField;
    private JComboBox<String> wardComboBox, provinceComboBox;
    private JTextField customerAddressField;
    private JDatePickerImpl dobPicker;
    private int autoSelectPatientId = -1;
    /** The Mã BN scanned from a label, or typed and confirmed with Enter. The patient is chosen when the answer arrives. */
    private String scannedId = "";
    private boolean waitingForScan;
    /** The last patient sent to the server, in case it asks what to do about a duplicate. */
    private AddPatientRequest lastAddPatientRequest;

    // --- Right Panel (Search & Table) ---
    private JTextField searchNameField; // Dedicated search field
    private JTextField searchPhoneField; // Dedicated search field
    private JTextField searchIdField; // Dedicated search field for Mã BN (patient ID)
    private DefaultTableModel patientTableModel;
    private JTable patientTable;
    private String[] patientColumns = {"Mã BN", "Tên Bệnh Nhân", "Năm sinh", "Số điện thoại" ,"Địa chỉ"};
    private String[][] patientData;
    private JCheckBox specifyQueueNumberCheckBox; 
    private JSpinner queueNumberSpinner;        
    private int lastAddedQueueNumber;
    
    // --- Checkup & Action Buttons ---
    private JComboBox<DoctorItem> doctorComboBox;
    private JComboBox<String> checkupTypeComboBox;
    JButton saveButton;
    private JButton addPatientButton;
    private JButton clearButton;
    
    // --- State & Listeners ---
    private final ResponseListener<GetRecentPatientResponse> getRecentPatientResponseListener = this::getRecentPatientHandler;
    private final ResponseListener<GetWardResponse> wardResponseListener = this::handleGetWardResponse;
    private final ResponseListener<AddPatientResponse> addPatientResponseListener = this::handleAddPatientResponse;
    private final ResponseListener<AddCheckupResponse> addCheckupResponseListener = this::handleAddCheckupResponse;
    private DefaultComboBoxModel<String> wardModel;
    private String targetWard = null;
    
    // --- Pagination ---
    private JSpinner pageSpinner;
    private JLabel paginationLabel;
    private int currentPage = 1;
    private int totalPages = 1;
    private int totalCount = 0;
    private final int pageSize = 20;
    
    // --- Debounce Search ---
    private Timer nameSearchTimer;
    private Timer phoneSearchTimer;
    private Timer idSearchTimer;

    private void handleAddCheckupResponse(AddCheckupResponse response) {
        log.info("Received AddCheckupResponse");
        if (response.isSuccess()) {
            // IMPORTANT: Update local storage immediately with the new queue number from the response.
            // This ensures that when the form is cleared, the spinner gets the latest max value.
            int newQueueNumber = response.getQueueNumber();
            lastAddedQueueNumber = newQueueNumber;
            if (newQueueNumber > LocalStorage.currentMaxQueueNumber) {
                LocalStorage.currentMaxQueueNumber = newQueueNumber;
            }
            
            JPanel panel = Theme.transparent(new BorderLayout(0, 4));
            panel.add(Theme.label("Thêm bệnh nhân vào khám thành công", Font.PLAIN, 18, Theme.INK), BorderLayout.NORTH);
            panel.add(Theme.label("Số thứ tự: " + response.getQueueNumber(), Font.BOLD, 44, Theme.ACCENT), BorderLayout.CENTER);

            JOptionPane.showMessageDialog(this, panel, "Thành công", JOptionPane.INFORMATION_MESSAGE,
                    Icons.of("check-circle", 72, Theme.GREEN));
            
            // Now that the dialog is closed, clear the form. 
            // The spinner will be correctly updated because LocalStorage is fresh.
            clearButton.doClick();
        } else {
            JOptionPane.showMessageDialog(this, response.getError());
        }
    }

    private void sendGetRecentPatientRequest() {
        sendPatientSearchRequest(null, null, null, 1);
    }
    
    private void sendPatientSearchRequest(String searchName, String searchPhone, String searchId, int page) {
        log.debug("Sending GetRecentPatientRequest, page={}", page);
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetRecentPatientRequest(searchName, searchPhone, searchId, page, pageSize));
    }
    
    // Reads the current search fields and issues a search request for the given page.
    private void triggerSearch(int page) {
        String searchName = searchNameField.getText().trim();
        String searchPhone = searchPhoneField.getText().trim();
        String searchId = searchIdField.getText().trim();
        sendPatientSearchRequest(
                searchName.isEmpty() ? null : searchName,
                searchPhone.isEmpty() ? null : searchPhone,
                searchId.isEmpty() ? null : searchId,
                page);
    }

    /** A barcode scanner types the Mã BN and then presses Enter. */
    private void findScannedPatient() {
        scannedId = searchIdField.getText().trim();
        waitingForScan = scannedId.matches("\\d+");
        if (waitingForScan) { // the other boxes may still describe the patient before
            searchNameField.setText("");
            searchPhoneField.setText("");
        }
        stopSearchTimers();
        triggerSearch(1);
        searchIdField.selectAll(); // the next scan replaces this one
    }

    private void selectScannedPatient() {
        for (int i = 0; i < patientData.length; i++) {
            if (scannedId.equals(patientData[i][0])) {
                waitingForScan = false;
                patientTable.setRowSelectionInterval(i, i);
                patientTable.scrollRectToVisible(patientTable.getCellRect(i, 0, true));
                handleRowSelection(i);
                // Choosing a patient also searches for the phone number, which would undo the selection
                searchPhoneField.setText("");
                stopSearchTimers();
                return;
            }
        }
        // Otherwise this is the answer to an earlier search
        if (Arrays.stream(patientData).allMatch(row -> row[0].contains(scannedId))) {
            waitingForScan = false;
            JOptionPane.showMessageDialog(this, "Không có bệnh nhân nào có mã " + scannedId + ".", "Mã BN", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void stopSearchTimers() {
        nameSearchTimer.stop();
        phoneSearchTimer.stop();
        idSearchTimer.stop();
    }

    private void getRecentPatientHandler(GetRecentPatientResponse response) {
        log.info("Received GetRecentPatientResponse");

        // All UI updates MUST be executed on the Event Dispatch Thread (EDT).
        // This wrapper ensures the code runs on the correct thread, preventing corruption.
        SwingUtilities.invokeLater(() -> {
            patientData = response.getPatientData();

            // Update pagination info
            currentPage = response.getCurrentPage();
            totalPages = response.getTotalPages();
            totalCount = response.getTotalCount();

            // Update table data safely on the EDT
            patientTableModel.setDataVector(patientData, patientColumns);

            // The new data has also made new columns
            setColumnWidths();

            // Update pagination controls
            if (pageSpinner != null) {
                SpinnerNumberModel model = (SpinnerNumberModel) pageSpinner.getModel();
                model.setMaximum(Math.max(1, totalPages));
                model.setValue(currentPage);
                paginationLabel.setText("/ " + totalPages + " (" + totalCount + " bệnh nhân)");
            }

            if (autoSelectPatientId != -1) {
                boolean foundAndSelected = false;
                
                // Search for the patient in the current page
                for (int i = 0; i < patientData.length; i++) {
                    if (patientData[i] != null && patientData[i].length > 0) {
                        try {
                            int patientId = Integer.parseInt(patientData[i][0].toString());
                            if (patientId == autoSelectPatientId) {
                                // Found the patient, select the row
                                patientTable.setRowSelectionInterval(i, i);
                                
                                // Scroll to make the selected row visible
                                patientTable.scrollRectToVisible(patientTable.getCellRect(i, 0, true));
                                
                                // Handle the selection (populate form fields)
                                handleRowSelection(i);
                                
                                foundAndSelected = true;
                                break;
                            }
                        } catch (NumberFormatException e) {
                            log.warn("Could not parse patient ID: {}", patientData[i][0]);
                        }
                    }
                }
                
                if (!foundAndSelected) {
                    // Patient not found on current page, might be on page 1
                    // Search on page 1 if we're not already there
                    if (currentPage != 1) {
                        log.info("Patient not found on current page, searching on page 1");
                        sendPatientSearchRequest(null, null, null, 1);
                        return; // Don't reset autoSelectPatientId yet, let the next response handle it
                    } else {
                        log.warn("Could not find newly added patient with ID: {}", autoSelectPatientId);
                    }
                }
                
                // Reset the auto-selection flag
                autoSelectPatientId = -1;
            } else {
                // Normal behavior when not auto-selecting
                // Clear selection and update button states
                patientTable.clearSelection();

                addPatientButton.setEnabled(true);
                if (waitingForScan) {
                    selectScannedPatient();
                }
            }
        });
    }

    /** If there is too little space, only the address is cut off. */
    private void setColumnWidths() {
        int[] widths = Theme.isNarrowScreen() ? new int[]{62, 200, 82, 118, 202} : new int[]{70, 234, 90, 114, 340};
        for (int i = 0; i < widths.length; i++) {
            TableColumn column = patientTable.getColumnModel().getColumn(i);
            column.setPreferredWidth(widths[i]);
            if (i < widths.length - 1) {
                column.setMinWidth(widths[i]);
            }
        }
    }

    private int findProvinceIndex(String province) {
        for (int i = 0; i < LocalStorage.provinces.length; i++) {
            if (TextUtils.removeAccents(LocalStorage.provinces[i]).equals(TextUtils.removeAccents(province))) {
                return i;
            }
        }
        return -1;
    }

    private int findWardIndex(String ward) {
        for (int i = 0; i < LocalStorage.wards.length; i++) {
            if (TextUtils.removeAccents(LocalStorage.wards[i]).equals(TextUtils.removeAccents(ward))) {
                return i;
            }
        }
        return -1;
    }


    @Override
    public void dispose() {
        // Clean up listeners
        log.info("Cleaning up listeners");
        ClientHandler.deleteListener(AddCheckupResponse.class, addCheckupResponseListener);
        ClientHandler.deleteListener(AddPatientResponse.class, addPatientResponseListener);
        ClientHandler.deleteListener(GetRecentPatientResponse.class, getRecentPatientResponseListener);
        ClientHandler.deleteListener(GetWardResponse.class, wardResponseListener);

        // Clean up timers
        if (nameSearchTimer != null && nameSearchTimer.isRunning()) {
            nameSearchTimer.stop();
        }
        if (phoneSearchTimer != null && phoneSearchTimer.isRunning()) {
            phoneSearchTimer.stop();
        }
        if (idSearchTimer != null && idSearchTimer.isRunning()) {
            idSearchTimer.stop();
        }
        
        super.dispose();
    }



    public AddDialog(Frame parent) {
        super(parent, "Thêm Bệnh Nhân", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        Theme.size(this, 1640, 880);
        // Put in the middle of parent window
        setLocationRelativeTo(parent);
        setResizable(true);
        
        // Ensure modal behavior and proper parent relationship
        setModalityType(Dialog.ModalityType.APPLICATION_MODAL);
        setAlwaysOnTop(false); // Don't force always on top, let modal behavior handle this
        
        // Add window listener to handle minimize/restore events with parent
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowIconified(WindowEvent e) {
                if (parent != null) {
                    parent.setState(Frame.ICONIFIED);
                }
            }
            
            @Override
            public void windowDeiconified(WindowEvent e) {
                if (parent != null && parent.getState() == Frame.ICONIFIED) {
                    parent.setState(Frame.NORMAL);
                }
            }
        });
        
        // Send request to get the latest 20 patients in the database
        ClientHandler.addResponseListener(GetWardResponse.class, wardResponseListener);
        ClientHandler.addResponseListener(AddPatientResponse.class, addPatientResponseListener);
        ClientHandler.addResponseListener(AddCheckupResponse.class, addCheckupResponseListener);
        ClientHandler.addResponseListener(GetRecentPatientResponse.class, getRecentPatientResponseListener);

        sendGetRecentPatientRequest();
        // Add patent table on the right side
        // Add a scroll pane to the table
        patientTableModel = new DefaultTableModel(patientData, patientColumns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        patientTable = new JTable(patientTableModel);
        patientTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setColumnWidths();
        JScrollPane scrollPane = new JScrollPane(patientTable);

        patientTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                SwingUtilities.invokeLater(() -> {
                    int selectedRow = patientTable.getSelectedRow();
                    if (selectedRow != -1) {
                        handleRowSelection(selectedRow);
                    }
                });
            }
        });

        // --- Patient Info Panel ---
        JPanel patientInfoPanel = createCard("Thông tin bệnh nhân");

        patientPhoneField = new JTextField();
        addField(patientInfoPanel, 0, 0, 3, "Số điện thoại", patientPhoneField);

        patientNameField = new JTextField();
        addField(patientInfoPanel, 1, 0, 3, "Họ và tên", patientNameField);

        UtilDateModel model = new UtilDateModel();
        Properties p = new Properties();
        p.put("text.month", "Tháng");
        p.put("text.year", "Năm");
        // Remove "text.today" since DOB shouldn't default to today
        JDatePanelImpl datePanel = new JDatePanelImpl(model, p);
        dobPicker = DateFields.style(new JDatePickerImpl(datePanel, new DateLabelFormatter()));
        dobPicker.getJFormattedTextField().setFont(LETTERS);
        dobPicker.getJFormattedTextField().putClientProperty("JTextField.placeholderText", "dd/mm/yyyy");
        dobPicker.getJFormattedTextField().setToolTipText("Nhập ngày theo định dạng dd/mm/yyyy");
        setupDateFieldForDirectInput(dobPicker);
        addField(patientInfoPanel, 2, 0, 1, "Ngày sinh", dobPicker);

        patientGenderField = new JComboBox<>(new String[]{"Nữ", "Nam"});
        addField(patientInfoPanel, 2, 2, 1, "Giới tính", patientGenderField);

        patientIdField = new JTextField();
        patientIdField.setEditable(false);
        addField(patientInfoPanel, 3, 0, 1, "Mã BN", patientIdField);

        patientIdField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateSaveButtonState();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateSaveButtonState();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateSaveButtonState();
            }
        });

        cccdField = new JTextField();
        addField(patientInfoPanel, 3, 2, 1, "CCCD/DDCN", cccdField);

        // --- Patient Action Panel ---
        JPanel patientActionPanel = createCard("Thao tác bệnh nhân");

        addPatientButton = Theme.icon(Theme.button("Thêm bệnh nhân mới", Theme.GREEN), "user-plus", 22);
        addPatientButton.setFont(STRONG_LETTERS);
        addButton(patientActionPanel, 0, 0, 2, addPatientButton, 42);

        clearButton = Theme.icon(Theme.plainButton("Làm mới"), "refresh-cw", 20);
        clearButton.setFont(STRONG_LETTERS);
        addButton(patientActionPanel, 0, 2, 2, clearButton, 42);

        JLabel noteLabel = Theme.label("<html>Lưu ý: Thêm bệnh nhân chưa thêm vào hàng đợi khám.<br>"
                + "Cần thực hiện thêm vào hàng đợi ở bước tiếp theo.</html>", Font.PLAIN, 14, Theme.MUTED);
        patientActionPanel.add(noteLabel, cell(1, 0, 4));

        // --- Checkup Info Panel ---
        JPanel checkupInfoPanel = createCard("Thông tin đăng ký khám");

        doctorComboBox = new JComboBox<>(LocalStorage.doctorsName.toArray(new DoctorItem[0]));
        addField(checkupInfoPanel, 0, 0, 1, "Bác sĩ khám", doctorComboBox);

        checkupTypeComboBox = new JComboBox<>(new String[]{"PHỤ KHOA", "THAI", "KHÁC"});
        addField(checkupInfoPanel, 0, 2, 1, "Loại khám", checkupTypeComboBox);

        SpinnerNumberModel queueSpinnerModel = new SpinnerNumberModel(LocalStorage.currentMaxQueueNumber + 1, 1, 999, 1); // (defaultValue, min, max, step)
        queueNumberSpinner = new JSpinner(queueSpinnerModel);
        queueNumberSpinner.setEnabled(false); // Disabled by default
        addField(checkupInfoPanel, 1, 0, 1, "STT cho BN", queueNumberSpinner);

        // Checkbox to enable/disable STT spinner
        specifyQueueNumberCheckBox = new JCheckBox("Chỉ định STT");
        specifyQueueNumberCheckBox.setFont(STRONG_LETTERS);
        specifyQueueNumberCheckBox.setOpaque(false);
        checkupInfoPanel.add(specifyQueueNumberCheckBox, cell(1, 2, 2));

        // Add listener to enable/disable spinner when checkbox is toggled
        specifyQueueNumberCheckBox.addActionListener(e -> {
            queueNumberSpinner.setEnabled(specifyQueueNumberCheckBox.isSelected());
            int ticket = ticketToEnter();
            queueNumberSpinner.setValue(ticket > 0 ? ticket : LocalStorage.currentMaxQueueNumber + 1);
        });
        suggestQueueNumber();

        saveButton = Theme.icon(Theme.button("Thêm vào hàng đợi khám", Theme.ACCENT), "health-check", 26);
        saveButton.setFont(Theme.font(Font.BOLD, 18));
        saveButton.setEnabled(false);
        saveButton.addActionListener(e -> {
            int patientId = Integer.parseInt(patientIdField.getText());
            DoctorItem selectedDoctor = (DoctorItem) doctorComboBox.getSelectedItem();
            if (selectedDoctor == null || selectedDoctor.getId() == null) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn một bác sĩ hợp lệ.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            int doctorId = Integer.parseInt(selectedDoctor.getId());
            String selectedCheckupType = (String) checkupTypeComboBox.getSelectedItem();
            int queueNumber;
            if (specifyQueueNumberCheckBox.isSelected()) {
                queueNumber = (Integer) queueNumberSpinner.getValue();
            } else {
                // Send -1 to let the server know to auto-increment the queue number
                queueNumber = -1;
            }
            log.info("Sending AddCheckupRequest with queue number: {} for shift {}", queueNumber, LocalStorage.currentShift);
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new AddCheckupRequest(patientId, doctorId, LocalStorage.userId, selectedCheckupType, "CHỜ KHÁM", queueNumber, LocalStorage.currentShift));
        });
        addButton(checkupInfoPanel, 2, 0, 4, saveButton, 48);

        // Initially disable checkup controls until a patient is selected
        setCheckupControlsEnabled(false);

        // --- Address Info Panel ---
        JPanel addressInfoPanel = createCard("Địa chỉ");

        customerAddressField = new JTextField();
        addField(addressInfoPanel, 0, 0, 3, "Địa chỉ cụ thể", customerAddressField);

        provinceComboBox = new JComboBox<>(LocalStorage.provinces != null ? LocalStorage.provinces : new String[]{"Tỉnh/TP"});
        addField(addressInfoPanel, 1, 0, 1, "Tỉnh/Thành phố", provinceComboBox);

        wardModel = new DefaultComboBoxModel<>(new String[]{"Xã/Phường"});
        wardComboBox = new JComboBox<>(wardModel);
        wardComboBox.setEnabled(false);
        addField(addressInfoPanel, 1, 2, 1, "Xã/Phường", wardComboBox);

        // Province ComboBox Listener
        provinceComboBox.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int selectedIndex = provinceComboBox.getSelectedIndex();
                wardComboBox.setModel(new DefaultComboBoxModel<>(new String[]{"Xã/Phường"})); // Set ward combo box model
                if (selectedIndex != 0) { // If the selected index is not 0 (which corresponds to "Tỉnh/Thành phố")
                    NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetWardRequest(LocalStorage.provinceToId
                            .get(provinceComboBox.getSelectedItem().toString())));
                } else {
                    wardComboBox.setEnabled(false); // Disable ward combo box if "Tỉnh/Thành phố" is selected
                }
            }
        });

        // The weight of a card is the number of its rows, so all rows get the same share of the height that is left over
        JPanel inputPanel = Theme.transparent(new GridBagLayout());
        GridBagConstraints card = new GridBagConstraints();
        card.fill = GridBagConstraints.BOTH;
        card.gridx = 0;
        card.weightx = 1;
        card.weighty = 4;
        inputPanel.add(patientInfoPanel, card);
        card.insets = new Insets(Theme.isLowScreen() ? 10 : 14, 0, 0, 0);
        card.weighty = 2;
        inputPanel.add(addressInfoPanel, card);
        inputPanel.add(patientActionPanel, card);
        card.weighty = 3;
        inputPanel.add(checkupInfoPanel, card);

        JScrollPane inputScrollPane = Theme.scroll(inputPanel);
        // Enforce a usable width for the form so the split pane can't squeeze it when the
        // right side (search bar) needs more room, and so the bold labels aren't clipped.
        inputScrollPane.setMinimumSize(new Dimension(560, 0));

        // Create right panel for table and pagination
        JPanel rightPanel = Theme.card(new JPanel(new BorderLayout(0, 10)), "Tìm kiếm bệnh nhân");
        rightPanel.add(createSearchPanel(), BorderLayout.NORTH);
        rightPanel.add(scrollPane, BorderLayout.CENTER);
        
        // Create pagination panel
        JPanel paginationPanel = Theme.transparent(new FlowLayout(FlowLayout.CENTER, 8, 0));
        paginationPanel.add(Theme.label("Trang", Font.BOLD, 16, Theme.INK));
        
        // Page spinner
        SpinnerNumberModel spinnerModel = new SpinnerNumberModel(1, 1, 1, 1);
        pageSpinner = new JSpinner(spinnerModel);
        pageSpinner.setFont(LETTERS);
        pageSpinner.setPreferredSize(Theme.fieldSize(90));
        JSpinner.DefaultEditor editor = (JSpinner.DefaultEditor) pageSpinner.getEditor();
        editor.getTextField().setHorizontalAlignment(JTextField.CENTER);
        paginationPanel.add(pageSpinner);
        
        // Pagination info label
        paginationLabel = Theme.label("/ 1 (0 bệnh nhân)", Font.PLAIN, 16, Theme.INK);
        paginationPanel.add(paginationLabel);
        
        rightPanel.add(paginationPanel, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inputScrollPane, rightPanel);
        splitPane.setOpaque(false);
        splitPane.setBorder(null);
        // Keep the form at a fixed, readable width (wide enough for the bold labels)
        // and give all extra space to the table/search side.
        splitPane.setDividerLocation(Theme.isNarrowScreen() ? 616 : 680);
        splitPane.setResizeWeight(0.0);
        JPanel page = Theme.page(new BorderLayout());
        page.add(splitPane, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        // Add Escape key listener to close dialog
        JRootPane rootPane = this.getRootPane();
        InputMap inputMap = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "ESCAPE");
        ActionMap actionMap = rootPane.getActionMap();
        actionMap.put("ESCAPE", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        // Add event listeners for the new buttons
        addPatientButton.addActionListener(e -> {
            if (!patientIdField.getText().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Bạn đã chọn bệnh nhân rồi");
                return;
            }
            String patientName = patientNameField.getText().trim();
            String patientPhone = patientPhoneField.getText().trim();
            String patientGender = (String) patientGenderField.getSelectedItem();
            String customerAddress = customerAddressField.getText().trim();
            String province = (String) provinceComboBox.getSelectedItem();
            String ward = (String) wardComboBox.getSelectedItem();
            // CCCD/DDCN is optional: blank or "0..." placeholders are sent as null
            String cccd = CccdUtils.normalize(cccdField.getText());

            // Validate required fields
            if (patientName.isEmpty() || patientPhone.isEmpty() || customerAddress.isEmpty() ||
                dobPicker.getJFormattedTextField().getText().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng điền đầy đủ thông tin");
                return;
            }

            if (cccd != null && !CccdUtils.isValid(cccd)) {
                JOptionPane.showMessageDialog(this,
                        "CCCD/DDCN không hợp lệ (phải gồm 12 chữ số, hoặc 9 chữ số với CMND cũ).\n"
                                + "Nếu bệnh nhân không có CCCD, hãy để trống ô này.");
                return;
            }
            
            // Check if province is selected
            if (provinceComboBox.getSelectedIndex() <= 0) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn tỉnh/thành phố");
                return;
            }
            
            // Check if ward is selected and enabled
            if (wardComboBox.isEnabled() && wardComboBox.getSelectedIndex() <= 0) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn xã/phường");
                return;
            }

            // Build the full address with proper format
            String address;
            if (wardComboBox.isEnabled() && wardComboBox.getSelectedIndex() > 0) {
                address = String.join(", ", customerAddress, ward, province);
            } else {
                address = String.join(", ", customerAddress, province);
            }

            //split name into first name and last name
            String[] nameParts = patientName.split(" ");
            String firstName = nameParts[nameParts.length - 1];
            StringBuilder lastName = new StringBuilder();
            for (int i = 0; i < nameParts.length - 1; i++) {
                lastName.append(nameParts[i]);
                if (i < nameParts.length - 2) {
                    lastName.append(" ");
                }
            }

            String lastNameStr = lastName.toString();
            String dateText = dobPicker.getJFormattedTextField().getText();

            // Use Vietnam timezone (UTC+7) for consistent date handling
            SimpleDateFormat dateFormat = DateUtils.createVietnamDateFormat("dd/MM/yyyy");
            try {
                Date date = dateFormat.parse(dateText);
                long timestamp = date.getTime(); // This converts the Date to milliseconds since epoch (long)
                sendAddPatientRequest(new AddPatientRequest(firstName, lastNameStr, timestamp,
                        patientPhone, address, patientGender, cccd));
            } catch (ParseException pe) {
                pe.printStackTrace();
                JOptionPane.showMessageDialog(null, "Định dạng ngày không hợp lệ: " + dateText);
            }
        });
        
        setupDebounceSearch();
        
        clearButton.addActionListener(e -> {
            // Clear all fields on the left
            patientNameField.setText("");
            patientPhoneField.setText("");
            patientIdField.setText("");
            cccdField.setText("");
            customerAddressField.setText("");
            
            // Reset combo boxes on the left
            patientGenderField.setSelectedIndex(0);
            provinceComboBox.setSelectedIndex(0);
            wardComboBox.setSelectedIndex(0);
            wardComboBox.setEnabled(false);
            if (doctorComboBox.getItemCount() > 0) {
                doctorComboBox.setSelectedIndex(0);
            }
            checkupTypeComboBox.setSelectedIndex(0);
            
            // Clear date picker
            dobPicker.getModel().setValue(null);
            dobPicker.getJFormattedTextField().setText("");
            
            // Clear right-side search fields
            searchIdField.setText("");
            searchNameField.setText("");
            searchPhoneField.setText("");
            
            // Clear table selection
            patientTable.clearSelection();
            suggestQueueNumber();
            // Update button states
            saveButton.setEnabled(false);
            addPatientButton.setEnabled(true);
            setCheckupControlsEnabled(false);
            setDefaultLocation();
            // Reset table to show all patients
            sendGetRecentPatientRequest();
    });
    
    // Add pagination spinner listener
    pageSpinner.addChangeListener(e -> {
        int selectedPage = (Integer) pageSpinner.getValue();
        if (selectedPage != currentPage && selectedPage >= 1 && selectedPage <= totalPages) {
            // Determine current search parameters from the dedicated search fields
            triggerSearch(selectedPage);
        }
    });
    setDefaultLocation();
}
    
private void setupDebounceSearch() {
    // Initialize timers for debounce search (1 second delay)
    nameSearchTimer = new Timer(1000, e -> triggerSearch(1));
    nameSearchTimer.setRepeats(false);

    phoneSearchTimer = new Timer(1000, e -> triggerSearch(1));
    phoneSearchTimer.setRepeats(false);

    idSearchTimer = new Timer(1000, e -> triggerSearch(1));
    idSearchTimer.setRepeats(false);

    // Add DocumentListener to searchNameField for debounced search
    searchNameField.getDocument().addDocumentListener(new DocumentListener() {
        @Override
        public void insertUpdate(DocumentEvent e) {
            resetAndStartTimer(nameSearchTimer);
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            resetAndStartTimer(nameSearchTimer);
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            resetAndStartTimer(nameSearchTimer);
        }
    });

    // Add DocumentListener to searchPhoneField for debounced search
    searchPhoneField.getDocument().addDocumentListener(new DocumentListener() {
        @Override
        public void insertUpdate(DocumentEvent e) {
            resetAndStartTimer(phoneSearchTimer);
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            resetAndStartTimer(phoneSearchTimer);
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            resetAndStartTimer(phoneSearchTimer);
        }
    });

    // Add DocumentListener to searchIdField for debounced search
    searchIdField.getDocument().addDocumentListener(new DocumentListener() {
        @Override
        public void insertUpdate(DocumentEvent e) {
            resetAndStartTimer(idSearchTimer);
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            resetAndStartTimer(idSearchTimer);
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            resetAndStartTimer(idSearchTimer);
        }
    });


    patientPhoneField.getDocument().addDocumentListener(new DocumentListener() {
        private void syncPhoneFields() {
            searchPhoneField.setText(patientPhoneField.getText());
        }
        
        @Override
        public void insertUpdate(DocumentEvent e) {
            syncPhoneFields();
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            syncPhoneFields();
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            syncPhoneFields();
        }
    });
}

    private void resetAndStartTimer(Timer timer) {
        if (timer.isRunning()) {
            timer.stop();
        }
        timer.start();
    }

    private JPanel createSearchPanel() {
        JPanel searchPanel = Theme.transparent(new GridBagLayout());

        searchIdField = Theme.search(new JTextField(), "Quét");
        searchIdField.setToolTipText("Quét mã vạch trên tem, hoặc gõ mã bệnh nhân rồi bấm Enter");
        searchIdField.addActionListener(e -> findScannedPatient());
        searchIdField.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (searchIdField.getText().equals(scannedId)) { // so that the next scan replaces it
                    searchIdField.selectAll();
                }
            }
        });
        addSearchField(searchPanel, 0, 0.14, "Mã BN", searchIdField);

        searchNameField = Theme.search(new JTextField(), "Không cần gõ dấu");
        searchNameField.setToolTipText("Tìm kiếm theo họ tên (không cần dấu)");
        addSearchField(searchPanel, 1, 0.46, "Họ tên", searchNameField);

        searchPhoneField = Theme.search(new JTextField(), null);
        addSearchField(searchPanel, 2, 0.4, "SĐT", searchPhoneField);

        JButton clearSearchButton = Theme.icon(Theme.plainButton("Xóa tìm kiếm"), "x", 18);
        clearSearchButton.setBorder(BorderFactory.createEmptyBorder(4, 14, 4, 16));
        clearSearchButton.addActionListener(e -> {
            searchIdField.setText("");
            searchNameField.setText("");
            searchPhoneField.setText("");
            sendGetRecentPatientRequest(); // Fetch initial list
        });
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = 1;
        cell.fill = GridBagConstraints.VERTICAL;
        searchPanel.add(clearSearchButton, cell);

        return searchPanel;
    }

    /** The name stands above the field, so that three fields and the button fit in one row. */
    private static void addSearchField(JPanel panel, int column, double weight, String name, JTextField field) {
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = column;
        cell.gridy = 0;
        cell.anchor = GridBagConstraints.WEST;
        cell.insets = new Insets(0, 0, 3, 0);
        panel.add(Theme.label(name, Font.BOLD, 16, Theme.INK), cell);

        field.setFont(LETTERS);
        field.setPreferredSize(Theme.fieldSize(0));
        cell.gridy = 1;
        cell.weightx = weight;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.insets = new Insets(0, 0, 0, 12);
        panel.add(field, cell);
    }

    // ----- The cards of the form -----

    /** A card with four columns: name, field, name, field. They are equally wide in every card, so all fields stand in line. */
    private static JPanel createCard(String title) {
        GridBagLayout columns = new GridBagLayout();
        columns.columnWidths = new int[] {132, 100, 120, 100};
        return Theme.card(new JPanel(columns), title);
    }

    /** Puts the name into this column and the field into the next one or more. */
    private static void addField(JPanel card, int row, int column, int width, String name, JComponent field) {
        card.add(Theme.label(name, Font.BOLD, 16, Theme.INK), cell(row, column, 1));
        field.setFont(LETTERS);
        field.setPreferredSize(Theme.fieldSize(100));
        GridBagConstraints cell = cell(row, column + 1, width);
        cell.weightx = column == 0 ? LEFT_SHARE : 1 - LEFT_SHARE;
        cell.fill = GridBagConstraints.HORIZONTAL;
        card.add(field, cell);
    }

    /** The button fills its columns, and gets higher if there is space. */
    private static void addButton(JPanel card, int row, int column, int width, JButton button, int height) {
        button.setPreferredSize(new Dimension(100, height));
        GridBagConstraints cell = cell(row, column, width);
        cell.weightx = column == 0 ? LEFT_SHARE : 1 - LEFT_SHARE;
        cell.fill = GridBagConstraints.BOTH;
        cell.insets.top = 8;
        card.add(button, cell);
    }

    private static GridBagConstraints cell(int row, int column, int width) {
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = column;
        cell.gridy = row;
        cell.gridwidth = width;
        cell.weighty = 1;
        cell.anchor = GridBagConstraints.WEST;
        cell.insets = new Insets(2, column == 2 ? 14 : 0, 2, 0);
        return cell;
    }

    private void handleRowSelection(int selectedRow) {
        if (selectedRow < 0) {
            return;
        }

        String patientId = patientTable.getValueAt(selectedRow, 0).toString();
        String patientName = patientTable.getValueAt(selectedRow, 1).toString();
        // String patientYear = patientTable.getValueAt(selectedRow, 2).toString();
        String patientPhone = patientTable.getValueAt(selectedRow, 3).toString();
        String patientAddress = patientTable.getValueAt(selectedRow, 4).toString();
        String patientGender = patientData[selectedRow][5];
        String patientDob = patientData[selectedRow][6];
        String patientCccd = patientData[selectedRow][7];
        patientIdField.setText(patientId);
        patientNameField.setText(patientName);
        patientPhoneField.setText(patientPhone);
        patientGenderField.setSelectedItem(patientGender);
        String normalizedCccd = CccdUtils.normalize(patientCccd);
        cccdField.setText(normalizedCccd != null ? normalizedCccd : "");

        // Reset targetWard
        targetWard = null;

        // Extract province, ward, and detailed address from the full address
        if (patientAddress != null && !patientAddress.isEmpty()) {
            String[] addressParts = patientAddress.split(", ");
            
            if (addressParts.length >= 2) {
                // Last part is province, second last is ward, everything else is address
                String province = addressParts[addressParts.length - 1];
                targetWard = addressParts[addressParts.length - 2];
                
                // Combine remaining parts as the detailed address
                StringBuilder detailedAddress = new StringBuilder();
                for (int i = 0; i < addressParts.length - 2; i++) {
                    detailedAddress.append(addressParts[i]);
                    if (i < addressParts.length - 3) {
                        detailedAddress.append(", ");
                    }
                }
                
                customerAddressField.setText(detailedAddress.toString());
                provinceComboBox.setSelectedIndex(findProvinceIndex(province));
                // Ward will be set in the response handler using targetWard
            } else {
                // If address doesn't have enough parts, just use the whole address as detailed address
                customerAddressField.setText(patientAddress);
                provinceComboBox.setSelectedIndex(0); // Select default province
            }
        } else {
            // Clear address fields if no address is available
            customerAddressField.setText("");
            provinceComboBox.setSelectedIndex(0);
        }
        
        try {
            Date parsedDate;
            if (patientDob.matches("-?\\d+")) {  // Check if the string is a timestamp
                long timestamp = Long.parseLong(patientDob); // Convert the string to a long
                parsedDate = new Date(timestamp); // Convert the timestamp to a Date
            } else {
                // Use Vietnam timezone (UTC+7) for consistent date handling
                SimpleDateFormat dobFormat = DateUtils.createVietnamDateFormat("dd/MM/yyyy");
                parsedDate = dobFormat.parse(patientDob); // Parse formatted date string
            }

            // Use Vietnam timezone calendar for consistent date display
            Calendar calendar = Calendar.getInstance(DateUtils.VIETNAM_TIMEZONE);
            calendar.setTime(parsedDate);

            dobPicker.getModel().setDate(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            dobPicker.getModel().setSelected(true);
        } catch (ParseException | NumberFormatException exception) {
            exception.printStackTrace();
            JOptionPane.showMessageDialog(null, "Định dạng ngày không hợp lệ: " + patientDob);
        }
        saveButton.setEnabled(true); // Enable button after successfully populating fields
        addPatientButton.setEnabled(false); // Disable add patient button when a patient is selected
    }

    private void sendAddPatientRequest(AddPatientRequest request) {
        lastAddPatientRequest = request;
        addPatientButton.setEnabled(false); // A second click would ask about the patient just added
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);
    }

    private void handleAddPatientResponse(AddPatientResponse response) {
        log.info("Received AddPatientResponse");
        
        // This entire block of logic will now be executed on the Swing EDT
        SwingUtilities.invokeLater(() -> {
            if (response.isSuccess()) {
                JOptionPane.showMessageDialog(this, response.isUpdated()
                        ? "Đã cập nhật thông tin bệnh nhân" : "Thêm bệnh nhân thành công");
    
                // Now that the JOptionPane is closed, the connection is still alive.
                // This packet will be sent successfully.
                NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetCheckUpQueueUpdateRequest(LocalStorage.currentShift));
                
                patientIdField.setText(String.valueOf(response.getPatientId()));
                addPatientButton.setEnabled(false); // Disable add patient button
                saveButton.setEnabled(true);      // Enable save button
                final int newPatientId = response.getPatientId();
                autoSelectPatientId = newPatientId;
                // Refresh the patient list in the dialog
                if (response.isUpdated()) {
                    // An older patient is usually not among the latest ones, so look for exactly this one
                    sendPatientSearchRequest(null, lastAddPatientRequest.getPatientPhone(), String.valueOf(newPatientId), 1);
                } else {
                    sendGetRecentPatientRequest();
                }
    
            } else if (response.getMatches() != null && !response.getMatches().isEmpty()) {
                AddPatientRequest decided = DuplicatePatientPrompt.ask(this, lastAddPatientRequest, response.getMatches());
                if (decided != null) {
                    sendAddPatientRequest(decided);
                } else {
                    addPatientButton.setEnabled(true);
                }
            } else {
                addPatientButton.setEnabled(true);
                JOptionPane.showMessageDialog(this, response.getMessage(), "Không thể thêm bệnh nhân", JOptionPane.WARNING_MESSAGE);
            }
        });
    }


    private void handleGetWardResponse(GetWardResponse response) {
        log.info("Received dialog ward data");

        LocalStorage.wards = response.getWards();
        wardComboBox.setModel(new DefaultComboBoxModel<>(LocalStorage.wards));
        wardComboBox.setEnabled(true); // Enable ward combo box

        // Set the ward after the ward data is loaded
        if (targetWard != null) {
            int wardIndex = findWardIndex(targetWard);
            if (wardIndex >= 0) {
                wardComboBox.setSelectedIndex(wardIndex);
            }
            // We've handled this targetWard, so clear it
            targetWard = null;
        }
    }


    private void setupDateFieldForDirectInput(JDatePickerImpl datePicker) {
        JFormattedTextField textField = datePicker.getJFormattedTextField();
        
        // Make sure the field is editable
        textField.setEditable(true);
        
        // Improve focus behavior for better tab navigation
        textField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                SwingUtilities.invokeLater(textField::selectAll);
            }
        });

        // Add key listener for better input handling
        textField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                // Allow tab navigation
                if (e.getKeyCode() == KeyEvent.VK_TAB) {
                    textField.transferFocus();
                }
            }
        });
    }

    private void setDefaultLocation() {
        // Define the desired default location. Note: Using "Thị trấn Đức Hòa" as it's a likely ward name.
        final String DEFAULT_PROVINCE = "Tây Ninh";
        final String DEFAULT_WARD = "Đức Hòa";

        // Set the target ward that should be selected once the province's wards are loaded from the server.
        this.targetWard = DEFAULT_WARD;

        // Find and select the default province from the list.
        int provinceIndex = findProvinceIndex(DEFAULT_PROVINCE);
        if (provinceIndex != -1) {
            // Setting the index here will trigger the ActionListener for the provinceComboBox.
            // That listener sends a request to the server to get the wards for Tây Ninh.
            // The handleGetWardResponse method will then see 'targetWard' and select the correct ward.
            provinceComboBox.setSelectedIndex(provinceIndex);
        } else {
            // Log a warning if the default province isn't found in the local storage list.
            log.warn("Default province '{}' not found in LocalStorage.provinces.", DEFAULT_PROVINCE);
            // If the province isn't found, we can't get the wards, so clear the target.
            this.targetWard = null;
        }
    }

    /** The number of the paper ticket that was just called into this room, otherwise the server gives the next one. */
    private void suggestQueueNumber() {
        int ticket = ticketToEnter();
        specifyQueueNumberCheckBox.setSelected(ticket > 0);
        queueNumberSpinner.setValue(ticket > 0 ? ticket : LocalStorage.currentMaxQueueNumber + 1);
        queueNumberSpinner.setEnabled(false); // until a patient is selected
    }

    private int ticketToEnter() {
        int ticket = TvQueue.ticketToEnter();
        return ticket == lastAddedQueueNumber ? 0 : ticket; // the queue may not have arrived yet
    }

    private void updateSaveButtonState() {
        // Enable the save button only if the patient ID field is not empty.
        boolean isPatientSelected = !patientIdField.getText().trim().isEmpty();
        saveButton.setEnabled(isPatientSelected);
        setCheckupControlsEnabled(isPatientSelected);
    }

    private void setCheckupControlsEnabled(boolean enabled) {
        // Guard against initialization order
        if (doctorComboBox != null) {
            doctorComboBox.setEnabled(enabled);
        }
        if (checkupTypeComboBox != null) {
            checkupTypeComboBox.setEnabled(enabled);
        }
        if (specifyQueueNumberCheckBox != null) {
            specifyQueueNumberCheckBox.setEnabled(enabled);
        }
        if (queueNumberSpinner != null) {
            // Spinner enabled only when both the section is enabled and the checkbox is selected
            boolean spinnerEnabled = enabled && specifyQueueNumberCheckBox != null && specifyQueueNumberCheckBox.isSelected();
            queueNumberSpinner.setEnabled(spinnerEnabled);
        }
        if (saveButton != null) {
            // Keep saveButton consistent with the enabled state as well
            saveButton.setEnabled(enabled);
        }
    }
}
