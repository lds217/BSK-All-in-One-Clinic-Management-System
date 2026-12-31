package BsK.client.ui.component.common.ServiceDialog;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.common.entity.Service;
import BsK.common.packet.req.GetSerInfoRequest;
import BsK.common.packet.res.GetSerInfoResponse;
import BsK.common.util.network.NetworkUtil;
import BsK.common.util.text.TextUtils;
import BsK.client.ui.component.common.PrescriptionInput;
import BsK.client.ui.component.common.PrescriptionLayout;
import BsK.client.ui.component.common.Theme;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static BsK.client.ui.component.common.PrescriptionLayout.addField;

import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class ServiceDialog extends JDialog {
    private JTextField serviceNameField;
    private JSpinner quantitySpinner;
    private JTextField priceField;
    private String price = ""; // the plain number, because the field shows it with commas
    private JTextField totalField;
    private JTextArea noteField;
    private DefaultTableModel selectedTableModel;
    private String[] serviceColumns = {"ID", "Tên dịch vụ", "Giá (VNĐ)"};
    private final ResponseListener<GetSerInfoResponse> getSerInfoResponseListener = this::getSerInfoHandler;
    private JTable chosenServiceTable;
    private JTable suggestionTable;
    private DefaultTableModel suggestionTableModel;
    private JPopupMenu suggestionPopup;
    private boolean isProgrammaticallySettingNameField = false;
    private boolean isSelectionLocked = false;

    private List<Service> services = new ArrayList<>();
    private List<Service> filteredServices = new ArrayList<>();
    private String[][] servicePrescription;
    private String[][] originalPrescription; // Store original data for comparison
    private static final Logger logger = LoggerFactory.getLogger(ServiceDialog.class);

    public String[][] getServicePrescription() {
        return servicePrescription;
    }

    void getSerInfoHandler(GetSerInfoResponse response) {
        logger.info("Received service data");

        // Get Service objects from the response
        services = response.getServices();
        
        // We don't need to populate a main table anymore, just have the data ready.
    }

    void sendGetSerInfoRequest() {
        logger.info("Sending GetSerInfoRequest");
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetSerInfoRequest());
    }

    public ServiceDialog(Frame parent) {
        super(parent, "Thêm dịch vụ", true);
        this.servicePrescription = new String[0][0];
        this.originalPrescription = new String[0][0];
        initUI(parent);
    }
    
    public ServiceDialog(Frame parent, String[][] existingPrescription) {
        super(parent, "Thêm dịch vụ", true);
        this.servicePrescription = existingPrescription != null ? existingPrescription : new String[0][0];
        this.originalPrescription = deepCopyArray(existingPrescription);
        initUI(parent);
        if (existingPrescription != null) {
            for (String[] row : existingPrescription) {
                selectedTableModel.addRow(row);
            }
        }
    }

    private void initUI(Frame parent) {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Theme.size(this, 1360, 720);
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

        // Add response listener and send request for service data
        ClientHandler.addResponseListener(GetSerInfoResponse.class, getSerInfoResponseListener);
        sendGetSerInfoRequest();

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

        JPanel infoCard = PrescriptionLayout.card("Thông tin dịch vụ");
        serviceNameField = Theme.search(new JTextField(10), "Gõ tên dịch vụ, không cần dấu");
        addField(infoCard, 0, 0, 3, "Tên dịch vụ", serviceNameField);
        quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
        addField(infoCard, 1, 0, 1, "Số lượng", quantitySpinner);
        priceField = PrescriptionLayout.amountField();
        addField(infoCard, 1, 2, 1, "Đơn giá", priceField);
        totalField = PrescriptionLayout.totalField();
        addField(infoCard, 2, 0, 3, "Thành tiền", totalField);

        JPanel noteCard = Theme.card(new JPanel(new BorderLayout()), "Ghi chú");
        noteField = PrescriptionLayout.textArea(2);
        noteCard.add(new JScrollPane(noteField));

        JButton addServiceButton = Theme.shortcut(Theme.icon(Theme.button("Thêm dịch vụ", Theme.GREEN), "plus", 20), "F1");

        suggestionTableModel = new DefaultTableModel(new String[0][0], serviceColumns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        suggestionTable = new JTable(suggestionTableModel);
        suggestionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        suggestionTable.setAutoCreateRowSorter(false); // We filter manually
        suggestionPopup = PrescriptionLayout.suggestionPopup(suggestionTable);

        String[] selectedColumnNames = {"ID", "Tên dịch vụ", "Số lượng", "Đơn giá", "Thành tiền", "Ghi chú"};
        selectedTableModel = new DefaultTableModel(new String[][]{}, selectedColumnNames) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 2 || column == 5;
            }
        };
        chosenServiceTable = PrescriptionLayout.table(selectedTableModel, new int[]{24, 230, 64, 72, 82, 150}, 1, 5);
        PrescriptionLayout.showAmounts(chosenServiceTable, 3, 4);
        PrescriptionInput.setUpQuantity(chosenServiceTable, 2, 3, 4);

        JButton removeServiceButton = Theme.icon(Theme.button("Xóa dịch vụ đã chọn", Theme.RED), "trash-2", 20);
        JButton okButton = Theme.icon(Theme.button("Lưu", Theme.ACCENT), "save", 20);
        JButton cancelButton = Theme.icon(Theme.plainButton("Hủy"), "x", 20);

        setContentPane(PrescriptionLayout.page(
                PrescriptionLayout.form(addServiceButton, infoCard, noteCard),
                PrescriptionLayout.chosen("Dịch vụ đã chọn", chosenServiceTable, removeServiceButton, okButton, cancelButton)));

        // F1 Key binding for adding service
        Action addAction = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addSelectedService();
            }
        };
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F1"), "addServiceAction");
        getRootPane().getActionMap().put("addServiceAction", addAction);

        serviceNameField.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                isSelectionLocked = false;
                showOrUpdateSuggestions();
            }
        });

        serviceNameField.getDocument().addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { 
                if (!isProgrammaticallySettingNameField) {
                    isSelectionLocked = false;
                    SwingUtilities.invokeLater(() -> showOrUpdateSuggestions()); 
                }
            }
            public void removeUpdate(DocumentEvent e) { 
                if (!isProgrammaticallySettingNameField) {
                    isSelectionLocked = false;
                    SwingUtilities.invokeLater(() -> showOrUpdateSuggestions()); 
                }
            }
            public void insertUpdate(DocumentEvent e) { 
                if (!isProgrammaticallySettingNameField) {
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

                    handleServiceTableRowSelection(selectedRow); // Populate fields on any click
                    suggestionPopup.setVisible(false); // Close popup on single click
                    
                    if (e.getClickCount() == 2) {
                        addSelectedService();
                    }
                });
            }
        });

        serviceNameField.addKeyListener(new KeyAdapter() {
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
                                handleServiceTableRowSelection(suggestionTable.getSelectedRow());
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

        PrescriptionInput.keepTypedText(quantitySpinner);
        quantitySpinner.addChangeListener(e -> updateTotalField());

        addServiceButton.addActionListener(e -> addSelectedService());
        removeServiceButton.addActionListener(e -> removeSelectedService());

        noteField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_TAB && e.getModifiersEx() == 0) {
                    e.consume();
                    addSelectedService();
                } else if (e.getKeyCode() == KeyEvent.VK_TAB && e.isShiftDown()) {
                    e.consume();
                    quantitySpinner.requestFocusInWindow();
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
                logger.info("No changes made to service prescription.");
                dispose();
                return;
            }
            
            // If there are changes but no items selected, show a confirmation
            if (servicePrescription == null || servicePrescription.length == 0) {
                int choice = JOptionPane.showConfirmDialog(this, 
                    "Bạn đã xóa tất cả dịch vụ khỏi đơn. Bạn có muốn lưu thay đổi này không?", 
                    "Xác nhận", 
                    JOptionPane.YES_NO_OPTION, 
                    JOptionPane.QUESTION_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) {
                    servicePrescription = originalPrescription; // still the result if the window is closed now
                    return;
                }
            }
            
            logger.info("Service prescription saved.");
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
        String filterText = serviceNameField.getText().trim();
        if (services == null || services.isEmpty()) {
            return;
        }

        if (filterText.isEmpty() && !serviceNameField.isFocusOwner()) {
            suggestionPopup.setVisible(false);
            return;
        }

        filteredServices.clear();
        List<String[]> filteredDisplayData = new ArrayList<>();
        String lowerCaseFilterText = TextUtils.removeAccents(filterText.toLowerCase());

        for (Service service : services) {
            // Check if the service is not deleted and matches the filter text
            if ("0".equals(service.getDeleted()) && 
                (filterText.isEmpty() || TextUtils.removeAccents(service.getName().toLowerCase()).contains(lowerCaseFilterText))) {
                
                filteredServices.add(service);
                // Create a 3-element array for display, excluding the 'deleted' status
                filteredDisplayData.add(new String[]{service.getId(), service.getName(), service.getCost()});
            }
        }

        suggestionTableModel.setDataVector(filteredDisplayData.toArray(new String[0][0]), serviceColumns);
        resizeSuggestionTableColumns();

        if (!filteredDisplayData.isEmpty()) {
            suggestionTable.setRowSelectionInterval(0, 0);
            
            // Set preferred size for the popup's scroll pane
            JScrollPane scrollPane = (JScrollPane) suggestionPopup.getComponent(0);
            int headerHeight = suggestionTable.getTableHeader().getPreferredSize().height;
            int rowsHeight = suggestionTable.getRowCount() * suggestionTable.getRowHeight();
            int height = Math.min(rowsHeight, 7 * suggestionTable.getRowHeight()) + headerHeight;
            int width = Math.max(serviceNameField.getWidth(), 680); // room for long names
            scrollPane.setPreferredSize(new Dimension(width, height));
            
            suggestionPopup.pack();
            suggestionPopup.show(serviceNameField, 0, serviceNameField.getHeight());
            serviceNameField.requestFocusInWindow();
        } else {
            suggestionPopup.setVisible(false);
        }
    }

    private void resizeSuggestionTableColumns() {
        TableColumnModel columnModel = suggestionTable.getColumnModel();
        columnModel.getColumn(0).setPreferredWidth(44);
        columnModel.getColumn(1).setPreferredWidth(510);
        columnModel.getColumn(2).setPreferredWidth(110);
        PrescriptionLayout.showAmounts(suggestionTable, 2);
    }

    private void handleServiceTableRowSelection(int viewRow) {
        if (viewRow < 0 || viewRow >= filteredServices.size()) {
            clearInputFields();
            return;
        }
        Service selectedService = filteredServices.get(viewRow);
        populateFieldsFromService(selectedService);
    }

    private void handleExactMatch() {
        String searchName = serviceNameField.getText().trim();
        if (searchName.isEmpty()) {
            return;
        }

        Service foundService = null;
        String normalizedSearchName = TextUtils.removeAccents(searchName.toLowerCase());

        for (Service service : services) {
            // Also check the deleted flag here for consistency
            if ("0".equals(service.getDeleted()) && TextUtils.removeAccents(service.getName().toLowerCase()).equals(normalizedSearchName)) {
                foundService = service;
                break;
            }
        }

        if (foundService != null) {
            populateFieldsFromService(foundService);
            quantitySpinner.requestFocusInWindow();
        }
    }

    private void populateFieldsFromService(Service service) {
        if (service == null) {
            clearInputFields();
            return;
        }

        isProgrammaticallySettingNameField = true;
        serviceNameField.setText(service.getName());
        isProgrammaticallySettingNameField = false;

        showPrice(service.getCost());
        PrescriptionInput.set(quantitySpinner, 1);
        noteField.setText("");
        updateTotalField();
        isSelectionLocked = true;
    }

    private void clearInputFields(){
        showPrice("");
        totalField.setText("");
        PrescriptionInput.set(quantitySpinner, 1);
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
            totalField.setText("Giá không hợp lệ");
            logger.error("Error parsing price for total: " + price, e);
        }
    }

    /** Takes over the number still being typed in the table. False, after a message, if it is not valid. */
    private boolean finishTableEditing() {
        if (PrescriptionInput.finishEditing(chosenServiceTable)) {
            return true;
        }
        JOptionPane.showMessageDialog(this, "Số lượng trong bảng phải là số nguyên lớn hơn 0.", "Số lượng không hợp lệ", JOptionPane.WARNING_MESSAGE);
        return false;
    }

    private void addSelectedService() {
        if (!finishTableEditing()) {
            return;
        }
        int selectedRowInSuggestionTable = suggestionTable.getSelectedRow();
        String searchName = serviceNameField.getText().trim();

        if (searchName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một dịch vụ.", "Chưa chọn dịch vụ", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String serviceId, name, currentPrice;

        if (suggestionPopup.isVisible() && selectedRowInSuggestionTable != -1) {
            Service selectedService = filteredServices.get(suggestionTable.convertRowIndexToModel(selectedRowInSuggestionTable));
            serviceId = selectedService.getId();
            name = selectedService.getName();
            currentPrice = selectedService.getCost();
        } else {
            Service foundService = null;
            String normalizedSearchName = TextUtils.removeAccents(searchName.toLowerCase());

            for (Service service : services) {
                // Also check the deleted flag here
                if ("0".equals(service.getDeleted()) && TextUtils.removeAccents(service.getName().toLowerCase()).equals(normalizedSearchName)) {
                    foundService = service;
                    break;
                }
            }
            
            if (foundService == null) {
                JOptionPane.showMessageDialog(this, "Không tìm thấy dịch vụ khớp với: '" + searchName + "'. Vui lòng chọn từ danh sách gợi ý.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            serviceId = foundService.getId();
            name = foundService.getName(); 
            currentPrice = foundService.getCost();
        }

        String problem = PrescriptionInput.commit(quantitySpinner, "Số lượng");
        if (problem != null) {
            JOptionPane.showMessageDialog(this, problem, "Số không hợp lệ", JOptionPane.WARNING_MESSAGE);
            quantitySpinner.requestFocusInWindow();
            return;
        }
        int quantity = (Integer) quantitySpinner.getValue();
        String note = noteField.getText();
        String totalAmount = PrescriptionInput.total(quantity, currentPrice);

        if (quantity <= 0) {
            JOptionPane.showMessageDialog(this, "Số lượng phải lớn hơn 0.", "Số lượng không hợp lệ", JOptionPane.WARNING_MESSAGE);
            return;
        }

        for (int i = 0; i < selectedTableModel.getRowCount(); i++) {
            if (selectedTableModel.getValueAt(i, 0).equals(serviceId)) {
                int existingQuantity = Integer.parseInt(selectedTableModel.getValueAt(i, 2).toString());
                selectedTableModel.setValueAt(existingQuantity + quantity, i, 2); // also updates the total
                
                // Clear fields for next entry
                isProgrammaticallySettingNameField = true;
                serviceNameField.setText("");
                isProgrammaticallySettingNameField = false;
                clearInputFields();
                serviceNameField.requestFocusInWindow();
                return;
            }
        }
        selectedTableModel.addRow(new Object[]{serviceId, name, quantity, currentPrice, totalAmount, note});
        
        // Clear fields for next entry
        isProgrammaticallySettingNameField = true;
        serviceNameField.setText("");
        isProgrammaticallySettingNameField = false;
        clearInputFields();
        serviceNameField.requestFocusInWindow();
    }

    private void removeSelectedService() {
        int selectedRow = chosenServiceTable.getSelectedRow();
        if (selectedRow != -1) {
            if (!PrescriptionInput.finishEditing(chosenServiceTable)) {
                chosenServiceTable.getCellEditor().cancelCellEditing(); // or the open cell would move to the next row
            }
            selectedTableModel.removeRow(selectedRow);
        } else {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một dịch vụ từ bảng dưới để xóa.", "Chưa chọn dịch vụ", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void collectPrescriptionData() {
        int rowCount = selectedTableModel.getRowCount();
        List<String[]> prescriptionList = new ArrayList<>();
        for (int i = 0; i < rowCount; i++) {
            String[] rowData = new String[selectedTableModel.getColumnCount()];
            for (int j = 0; j < selectedTableModel.getColumnCount(); j++) {
                Object value = selectedTableModel.getValueAt(i, j);
                rowData[j] = (value != null) ? value.toString() : "";
            }
            prescriptionList.add(rowData);
        }
        this.servicePrescription = prescriptionList.toArray(new String[0][]);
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
        if (originalPrescription.length != servicePrescription.length) {
            return true;
        }
        
        // If both are empty, no changes
        if (originalPrescription.length == 0 && servicePrescription.length == 0) {
            return false;
        }
        
        // Compare each row
        for (int i = 0; i < originalPrescription.length; i++) {
            if (originalPrescription[i].length != servicePrescription[i].length) {
                return true;
            }
            for (int j = 0; j < originalPrescription[i].length; j++) {
                String original = originalPrescription[i][j];
                String current = servicePrescription[i][j];
                if (!java.util.Objects.equals(original, current)) {
                    return true;
                }
            }
        }
        
        return false;
    }

    @Override
    public void dispose() {
        logger.info("Cleaning up ServiceDialog listeners");
        ClientHandler.deleteListener(GetSerInfoResponse.class);
        super.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Test Service Dialog");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(400, 300);
            frame.setLocationRelativeTo(null);

            JButton openDialogButton = new JButton("Open Service Dialog");
            openDialogButton.addActionListener(e -> {
                ServiceDialog dialog = new ServiceDialog(frame);
                dialog.setVisible(true);
                String[][] prescription = dialog.getServicePrescription();
                if (prescription != null && prescription.length > 0) {
                    System.out.println("Service Prescription obtained:");
                    for (String[] item : prescription) {
                        System.out.println(String.join(", ", item));
                    }
                } else {
                    System.out.println("No service prescription or dialog was cancelled.");
                }
            });

            frame.setLayout(new FlowLayout());
            frame.add(openDialogButton);
            frame.setVisible(true);
        });
    }
}