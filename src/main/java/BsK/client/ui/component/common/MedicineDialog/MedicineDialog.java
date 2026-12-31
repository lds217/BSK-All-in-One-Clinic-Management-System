package BsK.client.ui.component.common.MedicineDialog;

import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.common.entity.Medicine;
import BsK.common.packet.req.GetMedInfoRequest;
import BsK.common.packet.res.GetMedInfoResponse;
import BsK.common.util.network.NetworkUtil;
import BsK.common.util.text.TextUtils;
import BsK.client.ui.component.common.PrescriptionInput;
import BsK.client.ui.component.common.PrescriptionLayout;
import BsK.client.ui.component.common.Theme;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static BsK.client.ui.component.common.PrescriptionLayout.addField;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class MedicineDialog extends JDialog {
    private JTextField medicineNameField;
    private JTextField medicineCompanyField;
    private JTextArea medicineDescriptionField;
    private JTextField routeField; // --- ADDED ---
    private JCheckBox chkIsSupplement; // The new checkbox
    private JSpinner quantitySpinner;
    private JComboBox<String> UnitComboBox;
    private JTextField priceField;
    private String price = ""; // the plain number, because the field shows it with commas
    private JTextField totalField;
    private JSpinner morningSpinner, noonSpinner, eveningSpinner;
    private JTextArea noteField;
    private DefaultTableModel selectedTableModel;
    private String[] suggestionColumns = {"Tên thuốc", "ĐVT", "Giá", "Bổ sung"};
    private final ResponseListener<GetMedInfoResponse> getMedInfoResponseListener = this::getMedInfoHandler;
    private JTable chosenMedicineTable;
    private JTable suggestionTable;
    private DefaultTableModel suggestionTableModel;
    private JPopupMenu suggestionPopup;
    private boolean isProgrammaticallySettingMedicineNameField = false;
    private boolean isSelectionLocked = false;

    private List<Medicine> medicines = new ArrayList<>();
    private List<Medicine> filteredMedicines = new ArrayList<>();
    private String[][] medicinePrescription;
    private String[][] originalPrescription; // Store original data for comparison
    private static final Logger logger = LoggerFactory.getLogger(MedicineDialog.class);

    public String[][] getMedicinePrescription() {
        return medicinePrescription;
    }

    void getMedInfoHandler(GetMedInfoResponse response) {
        logger.info("Received medicine data");

        // Get Medicine objects from the response
        medicines = response.getMedicines();

        // We don't need to populate a main table anymore, just have the data ready.
    }

    private void sendGetMedInfoRequest() {
        logger.info("Sending GetMedInfoRequest");
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetMedInfoRequest());
    }

    public MedicineDialog(final Frame parent) {
        super(parent, "Đơn thuốc", true);
        this.medicinePrescription = new String[0][0];
        this.originalPrescription = new String[0][0];
        init(parent);
    }

    public MedicineDialog(final Frame parent, String[][] existingPrescription) {
        super(parent, "Đơn thuốc", true);
        this.medicinePrescription = existingPrescription != null ? existingPrescription : new String[0][0];
        this.originalPrescription = deepCopyArray(existingPrescription);
        init(parent);
        if (existingPrescription != null) {
            for (String[] row : existingPrescription) {
                selectedTableModel.addRow(row);
            }
        }
    }

    private void init(final Frame parent) {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Theme.size(this, 1660, 900);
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

        // Add response listener and send request for medicine data
        ClientHandler.addResponseListener(GetMedInfoResponse.class, getMedInfoResponseListener);
        sendGetMedInfoRequest();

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

        JPanel infoCard = PrescriptionLayout.card("Thông tin thuốc");
        medicineNameField = Theme.search(new JTextField(10), "Gõ tên thuốc, không cần dấu");
        addField(infoCard, 0, 0, 1, "Tên thuốc", medicineNameField);
        medicineCompanyField = new JTextField(10);
        medicineCompanyField.setEditable(false);
        addField(infoCard, 1, 0, 1, "Công ty", medicineCompanyField);
        medicineDescriptionField = PrescriptionLayout.textArea(Theme.isLowScreen() ? 2 : 3);
        medicineDescriptionField.setEditable(false);
        addField(infoCard, 2, 0, 1, "Mô tả", new JScrollPane(medicineDescriptionField));
        routeField = new JTextField(10);
        addField(infoCard, 3, 0, 1, "Đường dùng", routeField);
        chkIsSupplement = new JCheckBox("Thực phẩm bổ sung");
        chkIsSupplement.setFont(Theme.font(Font.BOLD, 15));
        chkIsSupplement.setEnabled(false);
        chkIsSupplement.setOpaque(false);
        addField(infoCard, 4, 0, 1, "", chkIsSupplement);

        JPanel priceCard = PrescriptionLayout.card("Số lượng & Giá");
        quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
        addField(priceCard, 0, 0, 1, "Số lượng", quantitySpinner);
        UnitComboBox = new JComboBox<>(new String[]{"Viên", "Vỉ", "Hộp", "Chai", "Tuýp", "Gói"});
        UnitComboBox.setEnabled(false);
        addField(priceCard, 1, 0, 1, "ĐVT", UnitComboBox);
        priceField = PrescriptionLayout.amountField();
        addField(priceCard, 1, 2, 1, "Giá", priceField);
        totalField = PrescriptionLayout.totalField();
        addField(priceCard, 2, 0, 3, "Thành tiền", totalField);

        JPanel dosageCard = Theme.card(new JPanel(new GridBagLayout()), "Liều dùng");
        morningSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 10, 1));
        addField(dosageCard, 0, 0, 1, "Sáng", morningSpinner);
        noonSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 10, 1));
        addField(dosageCard, 0, 2, 1, "Trưa", noonSpinner);
        eveningSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 10, 1));
        addField(dosageCard, 0, 4, 1, "Chiều", eveningSpinner);

        JPanel noteCard = Theme.card(new JPanel(new BorderLayout()), "Ghi chú");
        noteField = PrescriptionLayout.textArea(2);
        noteCard.add(new JScrollPane(noteField));

        JButton addMedicineButton = Theme.shortcut(Theme.icon(Theme.button("Thêm thuốc", Theme.GREEN), "plus", 20), "F1");

        suggestionTableModel = new DefaultTableModel(new String[0][0], suggestionColumns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        suggestionTable = new JTable(suggestionTableModel);
        suggestionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        suggestionTable.setAutoCreateRowSorter(false); // We filter manually
        suggestionPopup = PrescriptionLayout.suggestionPopup(suggestionTable);

        // --- UPDATED: Added "Đường dùng" column ---
        String[] selectedColumnNames = {"ID", "Tên thuốc", "SL", "ĐVT", "Sáng", "Trưa", "Chiều", "Đơn giá", "Thành tiền", "Ghi chú", "Bổ sung", "Đường dùng"};
        selectedTableModel = new DefaultTableModel(new String[][]{}, selectedColumnNames) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // Allow editing Quantity, Dosage, and Note
                return column == 2 || column == 4 || column == 5 || column == 6 || column == 9;
            }
        };
        chosenMedicineTable = PrescriptionLayout.table(selectedTableModel, new int[]{24, 230, 26, 34, 36, 35, 41, 72, 82, 150, 59, 90}, 1, 9);
        PrescriptionLayout.showAmounts(chosenMedicineTable, 7, 8);
        chosenMedicineTable.getColumnModel().getColumn(10).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                super.setValue("1".equals(value) ? "Có" : "Không"); // as in the list of suggestions
            }
        });
        PrescriptionInput.setUpQuantity(chosenMedicineTable, 2, 7, 8);

        JButton removeMedicineButton = Theme.icon(Theme.button("Xóa thuốc đã chọn", Theme.RED), "trash-2", 20);
        JButton okButton = Theme.icon(Theme.button("Lưu", Theme.ACCENT), "save", 20);
        JButton cancelButton = Theme.icon(Theme.plainButton("Hủy"), "x", 20);

        setContentPane(PrescriptionLayout.page(
                PrescriptionLayout.form(addMedicineButton, infoCard, priceCard, dosageCard, noteCard),
                PrescriptionLayout.chosen("Thuốc đã chọn", chosenMedicineTable, removeMedicineButton, okButton, cancelButton)));

        // F1 Key binding for adding medicine
        Action addAction = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addSelectedMedicine();
            }
        };
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F1"), "addMedicineAction");
        getRootPane().getActionMap().put("addMedicineAction", addAction);

        medicineNameField.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                isSelectionLocked = false;
                showOrUpdateSuggestions();
            }
        });

        medicineNameField.getDocument().addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { 
                if (!isProgrammaticallySettingMedicineNameField) {
                    isSelectionLocked = false;
                    SwingUtilities.invokeLater(() -> showOrUpdateSuggestions()); 
                }
            }
            public void removeUpdate(DocumentEvent e) { 
                if (!isProgrammaticallySettingMedicineNameField) {
                    isSelectionLocked = false;
                    SwingUtilities.invokeLater(() -> showOrUpdateSuggestions()); 
                }
            }
            public void insertUpdate(DocumentEvent e) { 
                if (!isProgrammaticallySettingMedicineNameField) {
                    isSelectionLocked = false;
                    SwingUtilities.invokeLater(() -> showOrUpdateSuggestions()); 
                }
            }
        });

        suggestionTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                SwingUtilities.invokeLater(() -> {
                    int selectedRow = suggestionTable.getSelectedRow();
                    if (selectedRow == -1) return;

                    handleMedicineTableRowSelection(selectedRow); // Populate fields on any click
                    suggestionPopup.setVisible(false); // Close popup on single click
                    
                    if (e.getClickCount() == 2) {
                        addSelectedMedicine();
                    }
                });
            }
        });

        medicineNameField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (suggestionPopup.isVisible()) {
                    int selectedRow = suggestionTable.getSelectedRow();
                    int rowCount = suggestionTable.getRowCount();

                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_DOWN:
                            if (rowCount > 0) {
                                selectedRow = (selectedRow + 1) % rowCount;
                                suggestionTable.setRowSelectionInterval(selectedRow, selectedRow);
                                suggestionTable.scrollRectToVisible(suggestionTable.getCellRect(selectedRow, 0, true));
                            }
                            e.consume();
                            break;
                        case KeyEvent.VK_UP:
                            if (rowCount > 0) {
                                selectedRow = (selectedRow - 1 + rowCount) % rowCount;
                                suggestionTable.setRowSelectionInterval(selectedRow, selectedRow);
                                suggestionTable.scrollRectToVisible(suggestionTable.getCellRect(selectedRow, 0, true));
                            }
                            e.consume();
                            break;
                        case KeyEvent.VK_ENTER:
                            if (selectedRow != -1) {
                                handleMedicineTableRowSelection(suggestionTable.getSelectedRow());
                                suggestionPopup.setVisible(false);
                                quantitySpinner.requestFocusInWindow();
                            }
                            e.consume();
                            break;
                        case KeyEvent.VK_ESCAPE:
                            suggestionPopup.setVisible(false);
                            e.consume();
                            break;
                    }
                } else {
                     if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                        handleExactMatch();
                     }
                }
            }
        });

        PrescriptionInput.keepTypedText(quantitySpinner, morningSpinner, noonSpinner, eveningSpinner);
        quantitySpinner.addChangeListener(e -> updateTotalField());
        UnitComboBox.addActionListener(e -> updateTotalField());

        addMedicineButton.addActionListener(e -> addSelectedMedicine());
        removeMedicineButton.addActionListener(e -> removeSelectedMedicine());

        noteField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_TAB && e.getModifiersEx() == 0) {
                    e.consume();
                    addSelectedMedicine();
                } else if (e.getKeyCode() == KeyEvent.VK_TAB && e.isShiftDown()) {
                    e.consume();
                    eveningSpinner.requestFocusInWindow();
                }
            }
        });

        okButton.addActionListener(e -> {
            if (!finishTableEditing()) {
                return;
            }
            collectPrescriptionData();
            
            // Check if there are changes compared to the original prescription
            boolean hasChanges = hasDataChanged();
            
            if (!hasChanges) {
                // No changes made, allow closing without warning
                logger.info("No changes made to prescription.");
                dispose();
                return;
            }
            
            // If there are changes but no items selected, show a confirmation
            if (medicinePrescription == null || medicinePrescription.length == 0) {
                int choice = JOptionPane.showConfirmDialog(this, 
                        "Bạn đã xóa tất cả thuốc khỏi đơn. Bạn có muốn lưu thay đổi này không?", 
                        "Xác nhận", 
                        JOptionPane.YES_NO_OPTION, 
                        JOptionPane.QUESTION_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) {
                    medicinePrescription = originalPrescription; // still the result if the window is closed now
                    return;
                }
            }
            
            logger.info("Prescription saved.");
            if (medicinePrescription != null) {
                for (String[] row : medicinePrescription) {
                    // --- UPDATED: Logged the new 'route' field ---
                    logger.info("Med: ID={}, Name={}, Qty={}, Unit={}, M={}, N={}, E={}, Price={}, Total={}, Note={}, Supp={}, Route={}",
                            row[0], row[1], row[2], row[3], row[4], row[5], row[6], row[7], row[8], row[9], row[10], row[11]);
                }
            }
            dispose();
        });

        cancelButton.addActionListener(e -> {
            dispose();
        });
    }

    private void showOrUpdateSuggestions() {
        if (isSelectionLocked) {
            return;
        }
        String filterText = medicineNameField.getText().trim();
        if (medicines == null || medicines.isEmpty()) {
            return;
        }

        if (filterText.isEmpty() && !medicineNameField.isFocusOwner()) {
            suggestionPopup.setVisible(false);
            return;
        }

        filteredMedicines.clear();
        List<String[]> filteredDisplayData = new ArrayList<>();
        String lowerCaseFilterText = TextUtils.removeAccents(filterText.toLowerCase());

        for (Medicine med : medicines) {
            // Check if the medicine is not deleted and matches the filter text
            if ("0".equals(med.getDeleted()) && 
                (filterText.isEmpty() || TextUtils.removeAccents(med.getName().toLowerCase()).contains(lowerCaseFilterText))) {
                
                filteredMedicines.add(med);
                // Show "Có" if supplement is "1", otherwise "Không"
                String isSupplementText = "1".equals(med.getSupplement()) ? "Có" : "Không";
                filteredDisplayData.add(new String[]{
                        med.getName(),
                        med.getUnit(),
                        med.getSellingPrice(),
                        isSupplementText
                });
            }
        }

        suggestionTableModel.setDataVector(filteredDisplayData.toArray(new String[0][0]), suggestionColumns);
        resizeSuggestionTableColumns();

        if (!filteredDisplayData.isEmpty()) {
            suggestionTable.setRowSelectionInterval(0, 0);
            
            // Set preferred size for the popup's scroll pane
            JScrollPane scrollPane = (JScrollPane) suggestionPopup.getComponent(0);
            int headerHeight = suggestionTable.getTableHeader().getPreferredSize().height;
            int rowsHeight = suggestionTable.getRowCount() * suggestionTable.getRowHeight();
            int height = Math.min(rowsHeight, 7 * suggestionTable.getRowHeight()) + headerHeight;
            int width = Math.max(medicineNameField.getWidth(), 680); // room for long names
            scrollPane.setPreferredSize(new Dimension(width, height));
            
            suggestionPopup.pack();
            suggestionPopup.show(medicineNameField, 0, medicineNameField.getHeight());
            medicineNameField.requestFocusInWindow();
        } else {
            suggestionPopup.setVisible(false);
        }
    }

    private void resizeSuggestionTableColumns() {
        TableColumnModel columnModel = suggestionTable.getColumnModel();
        columnModel.getColumn(0).setPreferredWidth(440); // Tên thuốc
        columnModel.getColumn(1).setPreferredWidth(56);  // ĐVT
        columnModel.getColumn(2).setPreferredWidth(86);  // Giá
        columnModel.getColumn(3).setPreferredWidth(82);  // Bổ sung
        PrescriptionLayout.showAmounts(suggestionTable, 2);
    }
    
    private void handleMedicineTableRowSelection(int viewRow) {
        if (viewRow < 0 || viewRow >= filteredMedicines.size()) {
            clearInputFields();
            return;
        }
        Medicine selectedMedicine = filteredMedicines.get(viewRow);
        populateFieldsFromMedicine(selectedMedicine);
    }

    private void handleExactMatch() {
        String searchName = medicineNameField.getText().trim();
        if (searchName.isEmpty()) {
            return;
        }

        Medicine foundMedicine = null;
        String normalizedSearchName = TextUtils.removeAccents(searchName.toLowerCase());

        for (Medicine med : medicines) {
            // Also check the deleted flag here for consistency
            if ("0".equals(med.getDeleted()) && TextUtils.removeAccents(med.getName().toLowerCase()).equals(normalizedSearchName)) {
                foundMedicine = med;
                break;
            }
        }

        if (foundMedicine != null) {
            populateFieldsFromMedicine(foundMedicine);
            quantitySpinner.requestFocusInWindow();
        }
    }

    private void populateFieldsFromMedicine(Medicine medicine) {
        if (medicine == null) {
            clearInputFields();
            return;
        }

        isProgrammaticallySettingMedicineNameField = true;
        medicineNameField.setText(medicine.getName());
        isProgrammaticallySettingMedicineNameField = false;

        medicineCompanyField.setText(medicine.getCompany());
        medicineDescriptionField.setText(medicine.getDescription());
        routeField.setText(medicine.getRoute()); // --- ADDED ---
        UnitComboBox.setSelectedItem(medicine.getUnit());
        showPrice(medicine.getSellingPrice());

        // Update the new checkbox
        chkIsSupplement.setSelected("1".equals(medicine.getSupplement()));

        PrescriptionInput.set(quantitySpinner, 1);

        String preferredNote = medicine.getPreferredNote();
        if (preferredNote != null && !preferredNote.trim().isEmpty()) {
            String[] parts = preferredNote.split(",", 4);
            try {
                PrescriptionInput.set(morningSpinner, parts.length > 0 ? Integer.parseInt(parts[0].trim()) : 0);
                PrescriptionInput.set(noonSpinner, parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0);
                PrescriptionInput.set(eveningSpinner, parts.length > 2 ? Integer.parseInt(parts[2].trim()) : 0);
                noteField.setText(parts.length > 3 ? parts[3].trim() : "");
            } catch (NumberFormatException e) {
                logger.error("Could not parse preferred note: {}", preferredNote, e);
                // Reset to default values in case of parsing error
                PrescriptionInput.set(morningSpinner, 0);
                PrescriptionInput.set(noonSpinner, 0);
                PrescriptionInput.set(eveningSpinner, 0);
                noteField.setText("");
            }
        } else {
            // No preferred note, set default values
            PrescriptionInput.set(morningSpinner, 0);
            PrescriptionInput.set(noonSpinner, 0);
            PrescriptionInput.set(eveningSpinner, 0);
            noteField.setText("");
        }
        
        updateTotalField();
        isSelectionLocked = true;
    }

    private void clearInputFields() {
        // Don't clear the name field as the user is typing in it
        medicineCompanyField.setText("");
        medicineDescriptionField.setText("");
        routeField.setText(""); // --- ADDED ---
        UnitComboBox.setSelectedIndex(0);
        showPrice("");
        totalField.setText("");
        chkIsSupplement.setSelected(false); // Reset the checkbox
        PrescriptionInput.set(quantitySpinner, 1);
        PrescriptionInput.set(morningSpinner, 0);
        PrescriptionInput.set(noonSpinner, 0);
        PrescriptionInput.set(eveningSpinner, 0);
        noteField.setText("");
    }

    private void showPrice(String newPrice) {
        price = newPrice == null ? "" : newPrice;
        priceField.setText(PrescriptionInput.amount(price));
    }

    private void updateTotalField() {
        try {
            int quantity = (Integer) quantitySpinner.getValue();
            if (quantity < 0) {
                quantitySpinner.setValue(0);
                quantity = 0;
            }
            totalField.setText(PrescriptionInput.amount(PrescriptionInput.total(quantity, price)));

        } catch (NumberFormatException e) {
            totalField.setText("Giá trị không hợp lệ");
            logger.error("Error parsing price for total calculation: " + price, e);
        }
    }

    /** Takes over the number still being typed in the table. False, after a message, if it is not valid. */
    private boolean finishTableEditing() {
        if (PrescriptionInput.finishEditing(chosenMedicineTable)) {
            return true;
        }
        JOptionPane.showMessageDialog(this, "Số lượng trong bảng phải là số nguyên lớn hơn 0.", "Số lượng không hợp lệ", JOptionPane.WARNING_MESSAGE);
        return false;
    }

    private void addSelectedMedicine() {
        if (!finishTableEditing()) {
            return;
        }
        int selectedRowInSuggestionTable = suggestionTable.getSelectedRow();
        
        String medicineId, name, unit, currentPrice, supplement, route; // --- UPDATED ---
        String searchName = medicineNameField.getText().trim();

        if (searchName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một thuốc.", "Chưa chọn thuốc", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Medicine selectedMedicine = null;

        // Prioritize selection from the popup table if it's open and has a selection
        if (suggestionPopup.isVisible() && selectedRowInSuggestionTable != -1) {
            selectedMedicine = filteredMedicines.get(suggestionTable.convertRowIndexToModel(selectedRowInSuggestionTable));
        } else {
            // Otherwise, try to find an exact match from the text field
            String normalizedSearchName = TextUtils.removeAccents(searchName.toLowerCase());
            for (Medicine med : medicines) {
                // Also check the deleted flag here
                if ("0".equals(med.getDeleted()) && TextUtils.removeAccents(med.getName().toLowerCase()).equals(normalizedSearchName)) {
                    selectedMedicine = med;
                    break;
                }
            }
        }
        
        if (selectedMedicine == null) {
            JOptionPane.showMessageDialog(this, "Không tìm thấy thuốc khớp với: '" + searchName + "'. Vui lòng chọn từ danh sách gợi ý.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        medicineId = selectedMedicine.getId();
        name = selectedMedicine.getName();
        unit = selectedMedicine.getUnit();
        currentPrice = selectedMedicine.getSellingPrice();
        supplement = selectedMedicine.getSupplement();
        route = selectedMedicine.getRoute(); // --- ADDED ---

        JSpinner[] spinners = {quantitySpinner, morningSpinner, noonSpinner, eveningSpinner};
        String[] spinnerNames = {"Số lượng", "Liều sáng", "Liều trưa", "Liều chiều"};
        for (int i = 0; i < spinners.length; i++) {
            String problem = PrescriptionInput.commit(spinners[i], spinnerNames[i]);
            if (problem != null) {
                JOptionPane.showMessageDialog(this, problem, "Số không hợp lệ", JOptionPane.WARNING_MESSAGE);
                spinners[i].requestFocusInWindow();
                return;
            }
        }
        int quantity = (Integer) quantitySpinner.getValue();
        int morningVal = (Integer) morningSpinner.getValue();
        int noonVal = (Integer) noonSpinner.getValue();
        int eveningVal = (Integer) eveningSpinner.getValue();
        String note = noteField.getText();
        String totalAmount = PrescriptionInput.total(quantity, currentPrice);

        if (quantity <= 0) {
            JOptionPane.showMessageDialog(this, "Số lượng phải lớn hơn 0.", "Số lượng không hợp lệ", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // --- UPDATED: Add 'route' to the table row data ---
        selectedTableModel.addRow(new Object[]{medicineId, name, quantity, unit, morningVal, noonVal, eveningVal, currentPrice, totalAmount, note, supplement, route});
        
        // Clear fields for next entry
        isProgrammaticallySettingMedicineNameField = true;
        medicineNameField.setText("");
        isProgrammaticallySettingMedicineNameField = false;
        clearInputFields();
        medicineNameField.requestFocusInWindow();
    }

    private void removeSelectedMedicine() {
        int selectedRow = chosenMedicineTable.getSelectedRow();
        if (selectedRow != -1) {
            if (!PrescriptionInput.finishEditing(chosenMedicineTable)) {
                chosenMedicineTable.getCellEditor().cancelCellEditing(); // or the open cell would move to the next row
            }
            selectedTableModel.removeRow(selectedRow);
        } else {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một thuốc từ bảng dưới để xóa.", "Chưa chọn thuốc", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void collectPrescriptionData() {
        int rowCount = selectedTableModel.getRowCount();
        if (rowCount == 0) {
            medicinePrescription = new String[0][0];
            return;
        }
        // --- UPDATED: Array size changed from 11 to 12 ---
        medicinePrescription = new String[rowCount][12];
        for (int i = 0; i < rowCount; i++) {
            medicinePrescription[i][0] = selectedTableModel.getValueAt(i, 0).toString(); // ID
            medicinePrescription[i][1] = selectedTableModel.getValueAt(i, 1).toString(); // Tên
            medicinePrescription[i][2] = selectedTableModel.getValueAt(i, 2).toString(); // SL
            medicinePrescription[i][3] = selectedTableModel.getValueAt(i, 3).toString(); // ĐVT
            medicinePrescription[i][4] = selectedTableModel.getValueAt(i, 4).toString(); // Sáng
            medicinePrescription[i][5] = selectedTableModel.getValueAt(i, 5).toString(); // Trưa
            medicinePrescription[i][6] = selectedTableModel.getValueAt(i, 6).toString(); // Chiều
            medicinePrescription[i][7] = selectedTableModel.getValueAt(i, 7).toString(); // Đơn giá
            medicinePrescription[i][8] = selectedTableModel.getValueAt(i, 8).toString(); // Thành tiền
            medicinePrescription[i][9] = selectedTableModel.getValueAt(i, 9).toString(); // Ghi chú
            
            // Get supplement value (0/1) or default to "0" if null
            Object supplementObj = selectedTableModel.getValueAt(i, 10);
            medicinePrescription[i][10] = (supplementObj != null) ? supplementObj.toString() : "0"; // Supplement
            
            // --- ADDED: Get route value ---
            Object routeObj = selectedTableModel.getValueAt(i, 11);
            medicinePrescription[i][11] = (routeObj != null) ? routeObj.toString() : ""; // Đường dùng
        }
    }

    private String[][] deepCopyArray(String[][] original) {
        if (original == null) {
            return new String[0][0];
        }
        String[][] copy = new String[original.length][];
        for (int i = 0; i < original.length; i++) {
            if (original[i] != null) {
                copy[i] = new String[original[i].length];
                System.arraycopy(original[i], 0, copy[i], 0, original[i].length);
            }
        }
        return copy;
    }

    private boolean hasDataChanged() {
        collectPrescriptionData();
        
        // If lengths are different, there's a change
        if (originalPrescription.length != medicinePrescription.length) {
            return true;
        }
        
        // If both are empty, no changes
        if (originalPrescription.length == 0 && medicinePrescription.length == 0) {
            return false;
        }
        
        // Compare each row
        for (int i = 0; i < originalPrescription.length; i++) {
            if (originalPrescription[i].length != medicinePrescription[i].length) {
                return true;
            }
            for (int j = 0; j < originalPrescription[i].length; j++) {
                String original = originalPrescription[i][j];
                String current = medicinePrescription[i][j];
                if (!java.util.Objects.equals(original, current)) {
                    return true;
                }
            }
        }
        
        return false;
    }

    @Override
    public void dispose() {
        logger.info("Cleaning up MedicineDialog listeners");
        ClientHandler.deleteListener(GetMedInfoResponse.class);
        super.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Test Medicine Dialog");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(400, 300);
            frame.setLocationRelativeTo(null);
        JButton openDialogButton = new JButton("Open Medicine Dialog");
        openDialogButton.addActionListener(e -> {
            MedicineDialog dialog = new MedicineDialog(frame);
            dialog.setVisible(true);
                String[][] prescription = dialog.getMedicinePrescription();
                if (prescription != null && prescription.length > 0) {
                    System.out.println("Prescription obtained:");
                    for (String[] item : prescription) {
                        // --- UPDATED: Test printout format ---
                        System.out.println(String.format("ID:%s, Name:%s, Qty:%s, Unit:%s, M:%s, N:%s, E:%s, Price:%s, Total:%s, Note:%s, Supp:%s, Route:%s",
                                (Object[]) item));
                    }
                } else {
                    System.out.println("No prescription or dialog was cancelled.");
                }
            });
            frame.setLayout(new FlowLayout());
            frame.add(openDialogButton);
            frame.setVisible(true);
        });
    }
}