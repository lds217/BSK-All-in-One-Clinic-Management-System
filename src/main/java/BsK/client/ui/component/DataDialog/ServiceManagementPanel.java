package BsK.client.ui.component.DataDialog;

import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.common.entity.Service;
import BsK.common.packet.req.AddServiceRequest;
import BsK.common.packet.req.EditServiceRequest;
import BsK.common.packet.req.GetSerInfoRequest;
import BsK.common.packet.res.GetSerInfoResponse;
import BsK.common.util.network.NetworkUtil;
import BsK.common.util.text.TextUtils;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A JPanel dedicated to managing services (CRUD operations).
 * It handles its own UI, data fetching, and event handling.
 */
public class ServiceManagementPanel extends JPanel {

    // --- UI Components ---
    private JTable serviceTable;
    private DefaultTableModel serviceTableModel;
    private JTextField serviceSearchField;

    // --- Input Fields (Left Side) ---
    private JTextField serviceNameField;
    private JTextField priceField;
    private JCheckBox chkIsDeleted; // Checkbox for soft delete

    // --- Action Buttons ---
    private JButton btnAdd, btnEdit, btnClear;

    // --- Data & State ---
    private List<Service> allServices = new ArrayList<>();
    private String selectedServiceId = null;

    // --- Networking ---
    private final ResponseListener<GetSerInfoResponse> getSerInfoResponseListener = this::handleGetSerInfoResponse;

    public ServiceManagementPanel() {
        super(new BorderLayout(12, 12));
        initComponents();
        setupNetworking();
    }

    private void initComponents() {
        this.add(createServiceInputPanel(), BorderLayout.WEST);
        this.add(createServiceListPanel(), BorderLayout.CENTER);
    }

    private void setupNetworking() {
        ClientHandler.addResponseListener(GetSerInfoResponse.class, getSerInfoResponseListener);
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetSerInfoRequest());
    }

    /**
     * Creates the left panel with input fields for service details and action buttons.
     */
    private JPanel createServiceInputPanel() {
        serviceNameField = new JTextField(20);
        priceField = new JTextField(10);

        JPanel inputPanel = FormAndList.form("Thông tin dịch vụ");
        FormAndList.addField(inputPanel, "Tên dịch vụ:", serviceNameField);
        FormAndList.addField(inputPanel, "Đơn giá (VNĐ):", priceField);
        addServiceButtons(inputPanel);
        return inputPanel;
    }

    /**
     * Adds the action buttons and the checkbox.
     */
    private void addServiceButtons(JPanel inputPanel) {
        btnAdd = FormAndList.addButton();
        btnEdit = FormAndList.editButton();
        btnClear = FormAndList.clearButton();
        chkIsDeleted = new JCheckBox("Ẩn (Xoá)");
        FormAndList.addButtons(inputPanel, btnAdd, btnEdit, btnClear, chkIsDeleted);

        // Button Actions
        btnClear.addActionListener(e -> clearServiceFields());

        btnAdd.addActionListener(e -> {
            String name = serviceNameField.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Tên dịch vụ không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                serviceNameField.requestFocusInWindow();
                return;
            }
            String priceText = priceField.getText().trim();
            if (priceText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Giá dịch vụ không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                priceField.requestFocusInWindow();
                return;
            }

            Double price;
            try {
                price = Double.parseDouble(priceText);
                if (price < 0) {
                    JOptionPane.showMessageDialog(this, "Giá dịch vụ không được là số âm.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(this, "Giá dịch vụ phải là một con số hợp lệ.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }

            Boolean deleted = false; // New services are active by default
            AddServiceRequest request = new AddServiceRequest(name, price, deleted);
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);

            JOptionPane.showMessageDialog(this, "Yêu cầu thêm dịch vụ '" + name + "' đã được gửi.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
            clearServiceFields();
        });

        btnEdit.addActionListener(e -> {
            if (selectedServiceId == null) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn một dịch vụ để chỉnh sửa.", "Chưa chọn dịch vụ", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String name = serviceNameField.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Tên dịch vụ không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            String priceText = priceField.getText().trim();
            if (priceText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Giá dịch vụ không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }

            Double price;
            try {
                price = Double.parseDouble(priceText);
                if (price < 0) {
                    JOptionPane.showMessageDialog(this, "Giá dịch vụ không được là số âm.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(this, "Giá dịch vụ phải là một con số hợp lệ.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }

            Boolean deleted = chkIsDeleted.isSelected();
            EditServiceRequest request = new EditServiceRequest(selectedServiceId, name, price, deleted);
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);

            JOptionPane.showMessageDialog(this, "Yêu cầu chỉnh sửa dịch vụ '" + name + "' đã được gửi.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
            clearServiceFields();
        });

        // Initial button states
        btnEdit.setEnabled(false);
        chkIsDeleted.setEnabled(false);
    }

    /**
     * Creates the right panel with the search field and the table of all services.
     */
    private JPanel createServiceListPanel() {
        // Table
        String[] serviceColumns = {"ID", "Tên dịch vụ", "Đơn giá (VNĐ)", "Trạng thái"};
        serviceTableModel = new DefaultTableModel(serviceColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        serviceTable = new JTable(serviceTableModel);
        serviceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        FormAndList.setColumns(serviceTable, 60, 380, 140, 120);

        serviceTable.setRowSorter(null);

        serviceTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && serviceTable.getSelectedRow() != -1) {
                int viewRow = serviceTable.getSelectedRow();
                String serviceId = (String) serviceTableModel.getValueAt(viewRow, 0);

                allServices.stream()
                        .filter(service -> service.getId().equals(serviceId))
                        .findFirst()
                        .ifPresent(this::populateServiceFields);
            }
        });

        // Search
        serviceSearchField = new JTextField(25);

        serviceSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterServiceTable(); }
            @Override public void removeUpdate(DocumentEvent e) { filterServiceTable(); }
            @Override public void changedUpdate(DocumentEvent e) { filterServiceTable(); }
        });

        NameSearchSync.install(serviceNameField, serviceSearchField, () -> selectedServiceId == null);

        return FormAndList.list("Danh Sách Dịch Vụ", "Tìm kiếm dịch vụ:", serviceSearchField, "Nhập tên dịch vụ", serviceTable);
    }

    private void handleGetSerInfoResponse(GetSerInfoResponse response) {
        SwingUtilities.invokeLater(() -> {
            if (response != null && response.getServices() != null) {
                allServices = response.getServices();
                populateServiceTable();
            }
        });
    }

    private void populateServiceTable() {
        // Just call the filter method, which will show all items if search is empty
        filterServiceTable();
    }

    private void populateServiceFields(Service service) {
        if (service == null) return;
        selectedServiceId = service.getId();
        serviceNameField.setText(service.getName());
        priceField.setText(service.getCost());

        // Update checkbox state
        chkIsDeleted.setSelected("1".equals(service.getDeleted()));

        // Update button states
        btnAdd.setEnabled(false);
        btnEdit.setEnabled(true);
        chkIsDeleted.setEnabled(true);
    }

    private void clearServiceFields() {
        selectedServiceId = null;
        serviceNameField.setText("");
        priceField.setText("");
        chkIsDeleted.setSelected(false);
        serviceTable.clearSelection();
        serviceNameField.requestFocusInWindow();

        // Reset button states
        btnAdd.setEnabled(true);
        btnEdit.setEnabled(false);
        chkIsDeleted.setEnabled(false);
    }

    private void filterServiceTable() {
        String filterText = serviceSearchField.getText().trim();
        String lowerCaseFilterText = TextUtils.removeAccents(filterText.toLowerCase());

        serviceTableModel.setRowCount(0); // Clear the table before adding filtered results

        for (Service service : allServices) {
            if (filterText.isEmpty() || TextUtils.removeAccents(service.getName().toLowerCase()).contains(lowerCaseFilterText)) {
                String status = "0".equals(service.getDeleted()) ? "Đang bán" : "Đã ẩn";
                serviceTableModel.addRow(new Object[]{
                        service.getId(),
                        service.getName(),
                        service.getCost(),
                        status
                });
            }
        }
    }

    public void cleanup() {
        ClientHandler.deleteListener(GetSerInfoResponse.class, getSerInfoResponseListener);
    }
}