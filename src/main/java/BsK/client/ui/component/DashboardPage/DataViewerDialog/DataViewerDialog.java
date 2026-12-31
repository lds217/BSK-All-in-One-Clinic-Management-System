package BsK.client.ui.component.DashboardPage.DataViewerDialog;

import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.client.ui.component.common.Theme;
import BsK.common.entity.Medicine;
import BsK.common.entity.Service;
import BsK.common.packet.req.GetMedInfoRequest;
import BsK.common.packet.req.GetSerInfoRequest;
import BsK.common.packet.res.GetMedInfoResponse;
import BsK.common.packet.res.GetSerInfoResponse;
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

@Slf4j
public class DataViewerDialog extends JDialog {

    // --- UI Components ---
    private JTable medicineTable;
    private DefaultTableModel medicineTableModel;
    private JTextField medicineSearchField;
    private JTable serviceTable;
    private DefaultTableModel serviceTableModel;
    private JTextField serviceSearchField;

    // --- Data Lists ---
    private List<Medicine> allMedicines = new ArrayList<>();
    private List<Service> allServices = new ArrayList<>();

    // --- Networking ---
    private final ResponseListener<GetMedInfoResponse> getMedInfoResponseListener = this::handleGetMedInfoResponse;
    private final ResponseListener<GetSerInfoResponse> getSerInfoResponseListener = this::handleGetSerInfoResponse;


    public DataViewerDialog(Frame parent) {
        super(parent, "Danh sách Thuốc & Dịch vụ", true);
        initUI();
        setupNetworking();
    }

    private void initUI() {
        Theme.size(this, 1400, 760);
        setLocationRelativeTo(getParent());

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                createListPanel("Danh sách thuốc", true), createListPanel("Danh sách dịch vụ", false));
        splitPane.setResizeWeight(0.55); // the medicines have one more column
        splitPane.setBorder(null);
        splitPane.setOpaque(false);

        JPanel page = Theme.page(new BorderLayout());
        page.add(splitPane, BorderLayout.CENTER);
        setContentPane(page);
    }

    private JPanel createListPanel(String title, boolean isMedicine) {
        JTextField searchField = Theme.search(new JTextField(), isMedicine ? "Gõ tên thuốc, không cần dấu" : "Gõ tên dịch vụ, không cần dấu");
        searchField.setPreferredSize(Theme.fieldSize(0));

        // Table Setup
        DefaultTableModel tableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(tableModel);
        table.setFont(Theme.font(Font.BOLD, 15));
        table.getTableHeader().setReorderingAllowed(false);

        if (isMedicine) {
            this.medicineTable = table;
            this.medicineTableModel = tableModel;
            this.medicineSearchField = searchField;
            medicineTableModel.setColumnIdentifiers(new String[]{"Mã", "Tên thuốc", "ĐVT", "Đơn giá"});
            setColumnWidths(table, 50, 420, 64, 96);
        } else {
            this.serviceTable = table;
            this.serviceTableModel = tableModel;
            this.serviceSearchField = searchField;
            serviceTableModel.setColumnIdentifiers(new String[]{"Mã", "Tên dịch vụ", "Đơn giá"});
            setColumnWidths(table, 50, 420, 96);
        }

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                if (isMedicine) filterMedicineTable(); else filterServiceTable();
            }
            @Override
            public void removeUpdate(DocumentEvent e) {
                if (isMedicine) filterMedicineTable(); else filterServiceTable();
            }
            @Override
            public void changedUpdate(DocumentEvent e) {
                if (isMedicine) filterMedicineTable(); else filterServiceTable();
            }
        });

        JPanel panel = Theme.card(new JPanel(new BorderLayout(0, 10)), title);
        panel.add(searchField, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    /** Only the names get wider when there is more space. */
    private static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            if (i != 1) {
                table.getColumnModel().getColumn(i).setMaxWidth(widths[i] * 2);
            }
        }
    }

    // --- Networking and Data Handling ---

    private void setupNetworking() {
        ClientHandler.addResponseListener(GetMedInfoResponse.class, getMedInfoResponseListener);
        ClientHandler.addResponseListener(GetSerInfoResponse.class, getSerInfoResponseListener);

        log.info("Requesting medicine and service lists for viewer.");
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetMedInfoRequest());
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetSerInfoRequest());
    }
    
    private void handleGetMedInfoResponse(GetMedInfoResponse response) {
        SwingUtilities.invokeLater(() -> {
            allMedicines = response.getMedicines();
            filterMedicineTable();
        });
    }

    private void handleGetSerInfoResponse(GetSerInfoResponse response) {
        SwingUtilities.invokeLater(() -> {
            allServices = response.getServices();
            filterServiceTable();
        });
    }

    private void filterMedicineTable() {
        String filterText = medicineSearchField.getText().trim();
        String lowerCaseFilterText = TextUtils.removeAccents(filterText.toLowerCase());
        medicineTableModel.setRowCount(0);

        if (allMedicines == null) return;

        for (Medicine med : allMedicines) {
            boolean isDeleted = "1".equals(med.getDeleted());
            boolean nameMatches = filterText.isEmpty() || TextUtils.removeAccents(med.getName().toLowerCase()).contains(lowerCaseFilterText);

            if (!isDeleted && nameMatches) {
                medicineTableModel.addRow(new Object[]{
                    med.getId(),
                    med.getName(),
                    med.getUnit(),
                    med.getSellingPrice()
                });
            }
        }
    }

    private void filterServiceTable() {
        String filterText = serviceSearchField.getText().trim();
        String lowerCaseFilterText = TextUtils.removeAccents(filterText.toLowerCase());
        serviceTableModel.setRowCount(0);

        if (allServices == null) return;

        for (Service service : allServices) {
            boolean isDeleted = "1".equals(service.getDeleted());
            boolean nameMatches = filterText.isEmpty() || TextUtils.removeAccents(service.getName().toLowerCase()).contains(lowerCaseFilterText);
            
            if (!isDeleted && nameMatches) {
                serviceTableModel.addRow(new Object[]{
                    service.getId(),
                    service.getName(),
                    service.getCost()
                });
            }
        }
    }

    @Override
    public void dispose() {
        log.info("Closing DataViewerDialog, removing listeners.");
        ClientHandler.deleteListener(GetMedInfoResponse.class, getMedInfoResponseListener);
        ClientHandler.deleteListener(GetSerInfoResponse.class, getSerInfoResponseListener);
        super.dispose();
    }
}