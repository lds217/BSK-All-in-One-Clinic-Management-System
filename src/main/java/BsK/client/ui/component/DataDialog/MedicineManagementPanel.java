package BsK.client.ui.component.DataDialog;

import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.client.ui.component.common.Theme;
import BsK.common.entity.Medicine;
import BsK.common.packet.req.AddMedicineRequest;
import BsK.common.packet.req.EditMedicineRequest;
import BsK.common.packet.req.GetMedInfoRequest;
import BsK.common.packet.res.GetMedInfoResponse;
import BsK.common.util.network.NetworkUtil;
import BsK.common.util.text.TextUtils;
import lombok.extern.slf4j.Slf4j;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A JPanel dedicated to managing medicine inventory (CRUD operations).
 * It handles its own UI, data fetching, and event handling.
 */
@Slf4j
public class MedicineManagementPanel extends JPanel {

    // --- UI Components ---
    private JTable medicineTable;
    private DefaultTableModel medicineTableModel;
    private JTextField medicineSearchField;

    // --- Input Fields ---
    private JTextField medicineNameField;
    private JTextField medicineCompanyField;
    private JTextArea medicineDescriptionField;
    private JTextField routeField; // --- ADDED --- Field for Route of Administration
    private JTextField medicineUnitField;
    private JTextField medicinePriceField;
    private JSpinner morningSpinner, noonSpinner, eveningSpinner;
    private JTextArea noteField;
    private JCheckBox chkIsDeleted;      // Checkbox for soft delete
    private JCheckBox chkIsSupplement;   // Checkbox for supplement status

    // --- Action Buttons ---
    private JButton btnAdd, btnEdit, btnClear;

    // --- Data & State ---
    private List<Medicine> allMedicines = new ArrayList<>();
    private String selectedMedicineId = null;

    // --- Networking ---
    private final ResponseListener<GetMedInfoResponse> getMedInfoResponseListener = this::handleGetMedInfoResponse;

    public MedicineManagementPanel() {
        super(new BorderLayout(12, 12));
        initComponents();
        setupNetworking();
    }

    private void initComponents() {
        this.add(createMedicineInputPanel(), BorderLayout.WEST); // Input form
        this.add(createMedicineListPanel(), BorderLayout.CENTER); // Searchable table
    }

    private void setupNetworking() {
        ClientHandler.addResponseListener(GetMedInfoResponse.class, getMedInfoResponseListener);
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetMedInfoRequest());
    }

    /**
     * Creates the left panel with input fields and action buttons.
     */
    private JPanel createMedicineInputPanel() {
        medicineNameField = new JTextField(20);
        medicineCompanyField = new JTextField(20);
        medicineDescriptionField = createTextArea();
        routeField = new JTextField(20);
        medicineUnitField = new JTextField(6);
        medicinePriceField = new JTextField(6);
        morningSpinner = createDoseSpinner();
        noonSpinner = createDoseSpinner();
        eveningSpinner = createDoseSpinner();
        noteField = createTextArea();

        JPanel unitAndPrice = Theme.transparent(new GridBagLayout());
        addPart(unitAndPrice, null, medicineUnitField);
        addPart(unitAndPrice, "Giá (VNĐ):", medicinePriceField);
        JPanel dosage = Theme.transparent(new GridBagLayout());
        addPart(dosage, "Sáng:", morningSpinner);
        addPart(dosage, "Trưa:", noonSpinner);
        addPart(dosage, "Chiều:", eveningSpinner);

        JPanel inputPanel = FormAndList.form("Thông tin thuốc");
        FormAndList.addField(inputPanel, "Tên thuốc:", medicineNameField);
        FormAndList.addField(inputPanel, "Công ty:", medicineCompanyField);
        FormAndList.addField(inputPanel, "Mô tả:", new JScrollPane(medicineDescriptionField));
        FormAndList.addField(inputPanel, "Đường dùng:", routeField);
        FormAndList.addField(inputPanel, "ĐVT:", unitAndPrice);
        FormAndList.addField(inputPanel, "Liều dùng:", dosage);
        FormAndList.addField(inputPanel, "Ghi chú:", new JScrollPane(noteField));
        addMedicineButtons(inputPanel);
        return inputPanel;
    }

    private static JTextArea createTextArea() {
        JTextArea area = new JTextArea(3, 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    private static JSpinner createDoseSpinner() {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(0, 0, 10, 1));
        spinner.setPreferredSize(Theme.fieldSize(60));
        return spinner;
    }

    /** Adds a field to a row of several, which share the width equally. */
    private static void addPart(JPanel row, String name, JComponent field) {
        GridBagConstraints cell = new GridBagConstraints();
        if (name != null) {
            cell.insets = new Insets(0, row.getComponentCount() == 0 ? 0 : 14, 0, 8);
            row.add(Theme.fieldLabel(name), cell);
        }
        cell.insets = new Insets(0, 0, 0, 0);
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.weightx = 1;
        row.add(field, cell);
    }

    private void addMedicineButtons(JPanel inputPanel) {
        btnAdd = FormAndList.addButton();
        btnEdit = FormAndList.editButton();
        btnClear = FormAndList.clearButton();
        chkIsSupplement = new JCheckBox("Thực phẩm bổ sung");
        chkIsDeleted = new JCheckBox("Ẩn (Xoá)");
        FormAndList.addButtons(inputPanel, btnAdd, btnEdit, btnClear, chkIsSupplement, chkIsDeleted);

        // --- Button Actions ---
        btnClear.addActionListener(e -> clearMedicineFields());

        // --- ADD MEDICINE ACTION ---
        btnAdd.addActionListener(e -> {
            // 1. Validate required fields
            String name = medicineNameField.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Tên thuốc không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                medicineNameField.requestFocusInWindow();
                return;
            }

            String priceText = medicinePriceField.getText().trim();
            if (priceText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Giá thuốc không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                medicinePriceField.requestFocusInWindow();
                return;
            }

            // 2. Gather data from all other fields
            String company = medicineCompanyField.getText().trim();
            String description = medicineDescriptionField.getText().trim();
            String route = routeField.getText().trim(); // --- ADDED ---
            String unit = medicineUnitField.getText().trim();
            Boolean isSupplement = chkIsSupplement.isSelected();
            Boolean isDeleted = false; // New medicines are active by default

            // 3. Parse price and handle potential errors
            double price;
            try {
                price = Double.parseDouble(priceText);
                if (price < 0) {
                    JOptionPane.showMessageDialog(this, "Giá thuốc không được là số âm.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                    medicinePriceField.requestFocusInWindow();
                    return;
                }
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(this, "Giá thuốc phải là một con số hợp lệ.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                medicinePriceField.requestFocusInWindow();
                return;
            }

            // 4. Construct the special 'preferredNote' string
            String preferredNote = morningSpinner.getValue().toString() + ","
                                 + noonSpinner.getValue().toString() + ","
                                 + eveningSpinner.getValue().toString() + ","
                                 + noteField.getText().trim();

            // 5. Create the request packet and send it to the server
            // --- UPDATED ---: Added 'route' to the request constructor
            AddMedicineRequest request = new AddMedicineRequest(name, company, description, unit, price, preferredNote, isSupplement, isDeleted, route);
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);

            // 6. Provide feedback and reset the form
            JOptionPane.showMessageDialog(this, "Yêu cầu thêm thuốc '" + name + "' đã được gửi.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
            clearMedicineFields();
        });

        // --- EDIT MEDICINE ACTION ---
        btnEdit.addActionListener(e -> {
            // 1. Check if a medicine has been selected
            if (selectedMedicineId == null) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn một loại thuốc để chỉnh sửa.", "Chưa chọn thuốc", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 2. Validate required fields
            String name = medicineNameField.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Tên thuốc không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                medicineNameField.requestFocusInWindow();
                return;
            }

            String priceText = medicinePriceField.getText().trim();
            if (priceText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Giá thuốc không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                medicinePriceField.requestFocusInWindow();
                return;
            }

            // 3. Gather data from all fields
            String id = selectedMedicineId;
            String company = medicineCompanyField.getText().trim();
            String description = medicineDescriptionField.getText().trim();
            String route = routeField.getText().trim(); // --- ADDED ---
            String unit = medicineUnitField.getText().trim();
            Boolean isSupplement = chkIsSupplement.isSelected();
            Boolean isDeleted = chkIsDeleted.isSelected();

            // 4. Parse price and handle errors
            Double price;
            try {
                price = Double.parseDouble(priceText);
                if (price < 0) {
                    JOptionPane.showMessageDialog(this, "Giá thuốc không được là số âm.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                    medicinePriceField.requestFocusInWindow();
                    return;
                }
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(this, "Giá thuốc phải là một con số hợp lệ.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                medicinePriceField.requestFocusInWindow();
                return;
            }

            // 5. Construct the 'preferredNote' string
            String preferredNote = morningSpinner.getValue().toString() + ","
                                 + noonSpinner.getValue().toString() + ","
                                 + eveningSpinner.getValue().toString() + ","
                                 + noteField.getText().trim();

            // 6. Create the request packet and send it
            // --- UPDATED ---: Added 'route' to the request constructor
            EditMedicineRequest request = new EditMedicineRequest(id, name, company, description, unit, price, preferredNote, isSupplement, isDeleted, route);
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);

            // 7. Provide user feedback and clear the form
            JOptionPane.showMessageDialog(this, "Yêu cầu chỉnh sửa thuốc '" + name + "' đã được gửi.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
            clearMedicineFields();
        });

        // Initial button states
        btnEdit.setEnabled(false);
        chkIsSupplement.setEnabled(true); // Can set for new items
        chkIsDeleted.setEnabled(false);   // Can only set for existing items
    }

    private JPanel createMedicineListPanel() {
        // --- Table Setup ---
        // --- BUG FIX: Corrected column names to match the data being added ---
        String[] medicineColumns = {"ID", "Tên thuốc", "Bổ sung", "Trạng thái"};
        medicineTableModel = new DefaultTableModel(medicineColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        medicineTable = new JTable(medicineTableModel);
        medicineTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        FormAndList.setColumns(medicineTable, 60, 430, 100, 120);

        medicineTable.setRowSorter(null);

        medicineTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && medicineTable.getSelectedRow() != -1) {
                int viewRow = medicineTable.getSelectedRow();
                String medicineId = (String) medicineTableModel.getValueAt(viewRow, 0);

                allMedicines.stream()
                        .filter(med -> med.getId().equals(medicineId))
                        .findFirst()
                        .ifPresent(this::populateMedicineFields);
            }
        });

        // --- Search Panel ---
        medicineSearchField = new JTextField(25);

        medicineSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterMedicineTable(); }
            @Override public void removeUpdate(DocumentEvent e) { filterMedicineTable(); }
            @Override public void changedUpdate(DocumentEvent e) { filterMedicineTable(); }
        });

        NameSearchSync.install(medicineNameField, medicineSearchField, () -> selectedMedicineId == null);

        return FormAndList.list("Danh Sách Thuốc", "Tìm kiếm thuốc:", medicineSearchField, "Nhập tên thuốc", medicineTable);
    }

    private void handleGetMedInfoResponse(GetMedInfoResponse response) {
        SwingUtilities.invokeLater(() -> {
            if (response != null && response.getMedicines() != null) {
                allMedicines = response.getMedicines();
                populateMedicineTable();
            }
        });
    }

    private void populateMedicineTable() {
        // Just call the filter method, which will show all items if search is empty
        filterMedicineTable();
    }

    private void populateMedicineFields(Medicine med) {
        if (med == null) return;
        selectedMedicineId = med.getId();
        medicineNameField.setText(med.getName());
        medicineCompanyField.setText(med.getCompany());
        medicineDescriptionField.setText(med.getDescription());
        routeField.setText(med.getRoute()); // --- ADDED ---
        medicineUnitField.setText(med.getUnit());
        medicinePriceField.setText(med.getSellingPrice());

        // Set checkboxes based on the medicine's status
        chkIsSupplement.setSelected("1".equals(med.getSupplement()));
        chkIsDeleted.setSelected("1".equals(med.getDeleted()));

        // --- PARSE PREFERRED NOTE ---
        String preferredNote = med.getPreferredNote();
        if (preferredNote != null && !preferredNote.trim().isEmpty()) {
            String[] parts = preferredNote.split(",", 4);
            try {
                morningSpinner.setValue(parts.length > 0 ? Integer.parseInt(parts[0].trim()) : 0);
                noonSpinner.setValue(parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0);
                eveningSpinner.setValue(parts.length > 2 ? Integer.parseInt(parts[2].trim()) : 0);
                noteField.setText(parts.length > 3 ? parts[3].trim() : "");
            } catch (NumberFormatException e) {
                log.error("Could not parse preferred note: {}", preferredNote, e);
                // Reset to default values in case of parsing error
                morningSpinner.setValue(0);
                noonSpinner.setValue(0);
                eveningSpinner.setValue(0);
                noteField.setText("");
            }
        } else {
            // No preferred note, set default values
            morningSpinner.setValue(0);
            noonSpinner.setValue(0);
            eveningSpinner.setValue(0);
            noteField.setText("");
        }
        // --- END PARSING ---

        // Update button states
        btnAdd.setEnabled(false);
        btnEdit.setEnabled(true);
        chkIsSupplement.setEnabled(true);
        chkIsDeleted.setEnabled(true);
    }

    private void clearMedicineFields() {
        selectedMedicineId = null;
        medicineNameField.setText("");
        medicineCompanyField.setText("");
        medicineDescriptionField.setText("");
        routeField.setText(""); // --- ADDED ---
        medicineUnitField.setText("");
        medicinePriceField.setText("");
        
        // --- ADDED RESET LOGIC ---
        morningSpinner.setValue(0);
        noonSpinner.setValue(0);
        eveningSpinner.setValue(0);
        noteField.setText("");
        // --- END ADD ---

        chkIsSupplement.setSelected(false);
        chkIsDeleted.setSelected(false);
        medicineTable.clearSelection();
        medicineNameField.requestFocusInWindow();

        // Reset button states
        btnAdd.setEnabled(true);
        btnEdit.setEnabled(false);
        chkIsSupplement.setEnabled(true);
        chkIsDeleted.setEnabled(false);
    }

    private void filterMedicineTable() {
        String filterText = medicineSearchField.getText().trim();
        String lowerCaseFilterText = TextUtils.removeAccents(filterText.toLowerCase());

        medicineTableModel.setRowCount(0); // Clear the table before adding filtered results

        for (Medicine med : allMedicines) {
            // Check if name matches filter text
            boolean nameMatches = filterText.isEmpty() || TextUtils.removeAccents(med.getName().toLowerCase()).contains(lowerCaseFilterText);

            if (nameMatches) {
                // Determine the status text based on the flags
                String supplementStatus = "1".equals(med.getSupplement()) ? "Có" : "Không";
                String deletedStatus = "0".equals(med.getDeleted()) ? "Đang bán" : "Đã ẩn";

                medicineTableModel.addRow(new Object[]{
                        med.getId(),
                        med.getName(),
                        supplementStatus,
                        deletedStatus
                });
            }
        }
    }

    public void cleanup() {
        ClientHandler.deleteListener(GetMedInfoResponse.class, getMedInfoResponseListener);
    }
}