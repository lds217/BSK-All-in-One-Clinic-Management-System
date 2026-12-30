package BsK.client.ui.component.common.AddDialog;

import BsK.client.ui.component.QueueViewPage.TvQueue;
import BsK.client.LocalStorage;
import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.client.ui.component.common.DateLabelFormatter;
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
import java.awt.*;
import java.awt.event.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Properties;
import BsK.common.util.date.DateUtils;


@Slf4j
public class AddDialog extends JDialog {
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
            
            JPanel panel = new JPanel();
            panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

            JLabel messageLabel = new JLabel("Thêm bệnh nhân vào khám thành công");
            messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            messageLabel.setFont(new Font("Arial", Font.PLAIN, 16));

            JLabel queueLabel = new JLabel("Số thứ tự: " + response.getQueueNumber());
            queueLabel.setFont(new Font("Arial", Font.BOLD, 28));
            queueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

            panel.add(messageLabel);
            panel.add(Box.createVerticalStrut(10));
            panel.add(queueLabel);

            JOptionPane.showMessageDialog(this, panel, "Thành công", JOptionPane.INFORMATION_MESSAGE);
            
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

            // Set column widths after the model has been safely updated.
            // This loop is also made safer by checking the actual number of columns.
            int[] columnWidths = {60, 180, 70, 120, 300};
            int columnCountInTable = patientTable.getColumnModel().getColumnCount();
            int columnsToConfigure = Math.min(columnCountInTable, columnWidths.length);

            for (int i = 0; i < columnsToConfigure; i++) {
                patientTable.getColumnModel().getColumn(i).setPreferredWidth(columnWidths[i]);
            }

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
            }
        });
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

        // Set size of the dialog
        setSize(1450, 820);
        // Put in the middle of parent window
        setLocationRelativeTo(parent);
        setResizable(true);
        
        // UI Fonts and Dimensions (labels bigger, fields smaller)
        Font labelFont = new Font("Arial", Font.BOLD, 18);
        Font textFont = new Font("Arial", Font.PLAIN, 14);
        Font titleFont = new Font("Arial", Font.BOLD, 18);
        Dimension textFieldSize = new Dimension(100, 26);
        Dimension comboBoxSize = new Dimension(100, 26);
        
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
        patientTable.setFont(textFont);
        patientTable.setRowHeight(35);
        patientTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // Set column widths: id, name, birthyear, sdt, address
        int[] columnWidths = {60, 180, 70, 120, 300};
        for (int i = 0; i < columnWidths.length; i++) {
            patientTable.getColumnModel().getColumn(i).setPreferredWidth(columnWidths[i]);
        }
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

        // Set layout of the dialog
        // left side is the text fields, right side is the patient list

        setLayout(new BorderLayout());

        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new GridBagLayout());
        GridBagConstraints mainGbc = new GridBagConstraints();
        mainGbc.fill = GridBagConstraints.HORIZONTAL;
        mainGbc.anchor = GridBagConstraints.NORTHWEST;
        mainGbc.insets = new Insets(5, 5, 5, 5);
        mainGbc.weightx = 1.0;

        // --- Patient Info Panel ---
        JPanel patientInfoPanel = new JPanel(new GridBagLayout());
        patientInfoPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Thông tin bệnh nhân",
                javax.swing.border.TitledBorder.LEADING, javax.swing.border.TitledBorder.TOP,
                titleFont, new Color(50, 50, 50)
        ));
        mainGbc.gridx = 0;
        mainGbc.gridy = 0;
        mainGbc.gridwidth = 1;
        inputPanel.add(patientInfoPanel, mainGbc);

        // --- Address Info Panel ---
        JPanel addressInfoPanel = new JPanel(new GridBagLayout());
        addressInfoPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Địa chỉ",
                javax.swing.border.TitledBorder.LEADING, javax.swing.border.TitledBorder.TOP,
                titleFont, new Color(50, 50, 50)
        ));
        mainGbc.gridy = 1;
        inputPanel.add(addressInfoPanel, mainGbc);

        // --- Patient Action Panel (NEW) ---
        JPanel patientActionPanel = new JPanel(new GridBagLayout());
        patientActionPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Thao tác bệnh nhân",
                javax.swing.border.TitledBorder.LEADING, javax.swing.border.TitledBorder.TOP,
                titleFont, new Color(50, 50, 50)
        ));
        mainGbc.gridy = 2; // This goes after address panel
        inputPanel.add(patientActionPanel, mainGbc);

        // --- Checkup Info Panel (MOVED DOWN) ---
        JPanel checkupInfoPanel = new JPanel(new GridBagLayout());
        checkupInfoPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Thông tin đăng ký khám",
                javax.swing.border.TitledBorder.LEADING, javax.swing.border.TitledBorder.TOP,
                titleFont, new Color(50, 50, 50)
        ));
        mainGbc.gridy = 3; // This goes after patient action panel
        inputPanel.add(checkupInfoPanel, mainGbc);
        
        // Placeholder for other components if any, or adjust weighting
        mainGbc.gridy = 4;
        mainGbc.weighty = 1.0; // Allow inputPanel to take remaining vertical space if needed
        inputPanel.add(new JPanel(), mainGbc); // Empty panel to push others up


        GridBagConstraints gbc = new GridBagConstraints(); // Re-use gbc for internal panel layouts
        gbc.fill = GridBagConstraints.HORIZONTAL; // Changed from BOTH to HORIZONTAL for most fields
        gbc.anchor = GridBagConstraints.WEST; // Align components to the left
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.weighty = 0.0;

        // Phone (Row 2, Col 0-2) & Patient ID (Row 3, Col 0-1)
        gbc.gridy = 0;
        gbc.gridx = 0;
        JLabel phoneLabel = new JLabel("Số điện thoại:");
        phoneLabel.setFont(labelFont);
        patientInfoPanel.add(phoneLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3; // Span more columns since we removed the search button
        patientPhoneField = new JTextField(10);
        patientPhoneField.setFont(textFont);
        patientPhoneField.setPreferredSize(textFieldSize);
        patientInfoPanel.add(patientPhoneField, gbc);
        gbc.gridwidth = 1; // Reset
        // Populate Patient Info Panel
        // Patient Name (Row 0, Col 0-1) - now spans more columns since we removed the plus button
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        JLabel nameLabel = new JLabel("Họ và tên:");
        nameLabel.setFont(labelFont);
        patientInfoPanel.add(nameLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3; // Span more columns since we removed the search button
        gbc.weightx = 1.0; // Allow patient name field to expand
        patientNameField = new JTextField(15);
        patientNameField.setFont(textFont);
        patientNameField.setPreferredSize(textFieldSize);
        patientInfoPanel.add(patientNameField, gbc);
        gbc.weightx = 0.0; // Reset
        gbc.gridwidth = 1; // Reset

        // DOB (Row 1, Col 0-1) & Gender (Row 1, Col 2-3)
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        JLabel dobLabel = new JLabel("Ngày sinh:");
        dobLabel.setFont(labelFont);
        patientInfoPanel.add(dobLabel, gbc);

        gbc.gridx = 1;
        UtilDateModel model = new UtilDateModel();
        Properties p = new Properties();
        p.put("text.month", "Tháng");
        p.put("text.year", "Năm");
        // Remove "text.today" since DOB shouldn't default to today
        JDatePanelImpl datePanel = new JDatePanelImpl(model, p);
        dobPicker = new JDatePickerImpl(datePanel, new DateLabelFormatter());
        dobPicker.getJFormattedTextField().setFont(textFont);
        dobPicker.getJFormattedTextField().setToolTipText("Nhập ngày theo định dạng dd/mm/yyyy");
        setupDateFieldForDirectInput(dobPicker);
        dobPicker.setPreferredSize(new Dimension(140, 26));
        patientInfoPanel.add(dobPicker, gbc);

        gbc.gridx = 2;
        JLabel genderLabel = new JLabel("Giới tính:");
        genderLabel.setFont(labelFont);
        patientInfoPanel.add(genderLabel, gbc);

        gbc.gridx = 3;
        patientGenderField = new JComboBox<>(new String[]{"Nữ", "Nam"});
        patientGenderField.setFont(textFont);
        patientGenderField.setPreferredSize(comboBoxSize);
        patientInfoPanel.add(patientGenderField, gbc);

        

        // Patient ID (Row 3, Col 0-1)
        gbc.gridy++;
        gbc.gridx = 0;
        JLabel patientIdLabel = new JLabel("Mã BN:");
        patientIdLabel.setFont(labelFont);
        patientInfoPanel.add(patientIdLabel, gbc);

       

        gbc.gridx = 1;
        patientIdField = new JTextField(5);
        patientIdField.setFont(textFont);
        patientIdField.setPreferredSize(textFieldSize);
        patientIdField.setEditable(false);
        patientInfoPanel.add(patientIdField, gbc);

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

        // CCCD (Row 4, Col 0-3)
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        JLabel cccdLabel = new JLabel("CCCD/DDCN:");
        cccdLabel.setFont(labelFont);
        patientInfoPanel.add(cccdLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3; // Span across remaining columns
        cccdField = new JTextField(15);
        cccdField.setFont(textFont);
        cccdField.setPreferredSize(textFieldSize);
        patientInfoPanel.add(cccdField, gbc);
        gbc.gridwidth = 1; // Reset

        // Populate Patient Action Panel
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        addPatientButton = new JButton("Thêm bệnh nhân mới");
        addPatientButton.setFont(textFont);
        addPatientButton.setEnabled(true);
        patientActionPanel.add(addPatientButton, gbc);

        // Add note label
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        JLabel noteLabel = new JLabel("<html><i>Lưu ý: Thêm bệnh nhân chưa thêm vào hàng đợi khám. Cần thực hiện thêm vào hàng đợi ở bước tiếp theo.</i></html>");
        noteLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        noteLabel.setForeground(new Color(100, 100, 100));
        patientActionPanel.add(noteLabel, gbc);

        // Add clear button
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        clearButton = new JButton("Làm mới");
        clearButton.setFont(textFont);
        patientActionPanel.add(clearButton, gbc);

        // Reset for checkup panel
        gbc.weightx = 0.0;
        gbc.gridwidth = 1;

        // Populate Checkup Info Panel (UPDATED)
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0.0;
        JLabel doctorLabel = new JLabel("Bác sĩ khám:");
        doctorLabel.setFont(labelFont);
        checkupInfoPanel.add(doctorLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 0.5;
        doctorComboBox = new JComboBox<>(LocalStorage.doctorsName.toArray(new DoctorItem[0]));
        doctorComboBox.setFont(textFont);
        doctorComboBox.setPreferredSize(comboBoxSize);
        checkupInfoPanel.add(doctorComboBox, gbc);

        // Checkup Type on the same row
        gbc.gridx = 2;
        gbc.gridwidth = 1;
        gbc.weightx = 0.0;
        JLabel checkupTypeLabel = new JLabel("Loại khám:");
        checkupTypeLabel.setFont(labelFont);
        checkupInfoPanel.add(checkupTypeLabel, gbc);

        gbc.gridx = 3;
        gbc.gridwidth = 1;
        gbc.weightx = 0.5;
        String[] checkupTypeOptions = {"PHỤ KHOA", "THAI", "KHÁC"};
        checkupTypeComboBox = new JComboBox<>(checkupTypeOptions);
        checkupTypeComboBox.setFont(textFont);
        checkupTypeComboBox.setPreferredSize(comboBoxSize);
        checkupInfoPanel.add(checkupTypeComboBox, gbc);
        gbc.weightx = 0.0;

        gbc.gridy++; // Move to a new row for STT controls

        // Label for STT
        JLabel sttLabel = new JLabel("STT cho BN:");
        sttLabel.setFont(labelFont);
        gbc.gridx = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridwidth = 1;
        checkupInfoPanel.add(sttLabel, gbc);

        // Spinner for STT
        gbc.gridx = 1;
        SpinnerNumberModel queueSpinnerModel = new SpinnerNumberModel(LocalStorage.currentMaxQueueNumber + 1, 1, 999, 1); // (defaultValue, min, max, step)
        queueNumberSpinner = new JSpinner(queueSpinnerModel);
        queueNumberSpinner.setFont(textFont);
        queueNumberSpinner.setEnabled(false); // Disabled by default
        checkupInfoPanel.add(queueNumberSpinner, gbc);

        // Checkbox to enable/disable STT spinner
        gbc.gridx = 2;
        gbc.gridwidth = 2; // Span 2 columns
        gbc.anchor = GridBagConstraints.EAST;
        specifyQueueNumberCheckBox = new JCheckBox("Chỉ định STT");
        specifyQueueNumberCheckBox.setFont(labelFont);
        checkupInfoPanel.add(specifyQueueNumberCheckBox, gbc);

        // Add listener to enable/disable spinner when checkbox is toggled
        specifyQueueNumberCheckBox.addActionListener(e -> {
            queueNumberSpinner.setEnabled(specifyQueueNumberCheckBox.isSelected());
            int ticket = ticketToEnter();
            queueNumberSpinner.setValue(ticket > 0 ? ticket : LocalStorage.currentMaxQueueNumber + 1);
        });
        suggestQueueNumber();


        // Add the main action button - spans full width and is more prominent
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(15, 5, 5, 5); // Extra top margin for separation

        // Option 1: Single combined button
        saveButton = new JButton("Thêm vào hàng đợi khám");
        // Option 2: More explicit button
        // saveButton = new JButton("Thêm bệnh nhân vào hàng đợi khám");

        saveButton.setFont(new Font("Arial", Font.BOLD, 16)); // Make it more prominent
        saveButton.setPreferredSize(new Dimension(0, 35)); // Taller button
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
        checkupInfoPanel.add(saveButton, gbc);

        // Initially disable checkup controls until a patient is selected
        setCheckupControlsEnabled(false);

        // Reset insets and weights
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.weightx = 0.0;
        gbc.gridwidth = 1;


        // Populate Address Info Panel
        // Address (Street) (Row 0)
        gbc.gridy = 0; 
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0.0;
        JLabel addressLabel = new JLabel("Địa chỉ cụ thể:");
        addressLabel.setFont(labelFont);
        addressInfoPanel.add(addressLabel, gbc); // Changed label slightly for clarity

        gbc.gridx = 1;
        gbc.gridwidth = 3; 
        gbc.weightx = 1.0; 
        customerAddressField = new JTextField(20);
        customerAddressField.setFont(textFont);
        customerAddressField.setPreferredSize(textFieldSize);
        addressInfoPanel.add(customerAddressField, gbc);
        gbc.weightx = 0.0; 

        // Province, Ward, Ward ComboBoxes on a single line (Row 1)
        gbc.gridy++;
        gbc.gridx = 0; // Start from the first column for the combo boxes
        gbc.gridwidth = 1; // Each combo box takes 1 logical column in this setup
        gbc.weightx = 0.33; // Distribute space among the three combo boxes
        // Add Tỉnh/Thành phố label before provinceComboBox
        gbc.gridx = 0;
        JLabel provinceLabel = new JLabel("Tỉnh/Thành phố", SwingConstants.RIGHT);
        provinceLabel.setFont(labelFont);
        addressInfoPanel.add(provinceLabel, gbc);

        gbc.gridx = 1;
        provinceComboBox = new JComboBox<>(LocalStorage.provinces != null ? LocalStorage.provinces : new String[]{"Tỉnh/TP"});
        provinceComboBox.setFont(textFont);
        provinceComboBox.setPreferredSize(comboBoxSize);
        addressInfoPanel.add(provinceComboBox, gbc);

        gbc.gridx = 2;
        gbc.gridwidth = 1;
        gbc.weightx = 0.33;
        JLabel wardLabel = new JLabel("Xã/Phường", SwingConstants.RIGHT);
        wardLabel.setFont(labelFont);
        addressInfoPanel.add(wardLabel, gbc);

        gbc.gridx = 3;
        gbc.gridwidth = 1;
        gbc.weightx = 0.33;
        wardModel = new DefaultComboBoxModel<>(new String[]{"Xã/Phường"});
        wardComboBox = new JComboBox<>(wardModel);
        wardComboBox.setFont(textFont);
        wardComboBox.setPreferredSize(comboBoxSize);
        wardComboBox.setEnabled(false);
        addressInfoPanel.add(wardComboBox, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0; // Reset weightx for any subsequent components in this panel
        gbc.gridwidth = 1; // Reset gridwidth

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

        // Make the left panel narrower
        inputPanel.setMinimumSize(new Dimension(300, 0));
        
        // Wrap inputPanel in a JScrollPane
        JScrollPane inputScrollPane = new JScrollPane(inputPanel);
        inputScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        inputScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER); // Usually not needed for forms
        inputScrollPane.setBorder(BorderFactory.createEmptyBorder()); // Remove scroll pane's own border
        // Enforce a usable width for the form so the split pane can't squeeze it when the
        // right side (search bar) needs more room, and so the bold labels aren't clipped.
        inputScrollPane.setMinimumSize(new Dimension(560, 0));

        // Create right panel for table and pagination
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.add(createSearchPanel(), BorderLayout.NORTH); // Add new search panel
        rightPanel.add(scrollPane, BorderLayout.CENTER);
        
        // Create pagination panel
        JPanel paginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JLabel prevLabel = new JLabel("Trang:");
        prevLabel.setFont(labelFont);
        paginationPanel.add(prevLabel);
        
        // Page spinner
        SpinnerNumberModel spinnerModel = new SpinnerNumberModel(1, 1, 1, 1);
        pageSpinner = new JSpinner(spinnerModel);
        pageSpinner.setPreferredSize(new Dimension(60, 25));
        JSpinner.DefaultEditor editor = (JSpinner.DefaultEditor) pageSpinner.getEditor();
        editor.getTextField().setHorizontalAlignment(JTextField.CENTER);
        paginationPanel.add(pageSpinner);
        
        // Pagination info label
        paginationLabel = new JLabel("/ 1 (0 bệnh nhân)");
        paginationLabel.setFont(textFont);
        paginationPanel.add(paginationLabel);
        
        rightPanel.add(paginationPanel, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inputScrollPane, rightPanel);
        // Keep the form at a fixed, readable width (wide enough for the bold labels)
        // and give all extra space to the table/search side.
        splitPane.setDividerLocation(680);
        splitPane.setResizeWeight(0.0);
        add(splitPane, BorderLayout.CENTER);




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
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        searchPanel.setBorder(BorderFactory.createTitledBorder("Tìm kiếm bệnh nhân"));

        searchPanel.add(new JLabel("Mã BN:"));
        searchIdField = new JTextField(5);
        searchIdField.setToolTipText("Tìm kiếm theo mã bệnh nhân");
        searchPanel.add(searchIdField);

        searchPanel.add(new JLabel("Họ tên:"));
        searchNameField = new JTextField(12);
        searchNameField.setToolTipText("Tìm kiếm theo họ tên (không cần dấu)");
        searchPanel.add(searchNameField);

        searchPanel.add(new JLabel("SĐT:"));
        searchPhoneField = new JTextField(9);
        searchPanel.add(searchPhoneField);

        JButton clearSearchButton = new JButton("Xóa tìm kiếm");
        clearSearchButton.addActionListener(e -> {
            searchIdField.setText("");
            searchNameField.setText("");
            searchPhoneField.setText("");
            sendGetRecentPatientRequest(); // Fetch initial list
        });
        searchPanel.add(clearSearchButton);

        return searchPanel;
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
                SwingUtilities.invokeLater(() -> {
                    if (textField.getText().isEmpty()) {
                        textField.setForeground(Color.BLACK);
                    }
                    textField.selectAll();
                });
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (textField.getText().isEmpty()) {
                    textField.setForeground(Color.GRAY);
                }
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
