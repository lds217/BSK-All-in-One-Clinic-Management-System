package BsK.client.ui.component.DataDialog;

import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.client.ui.component.common.Theme;
import BsK.common.entity.User;
import BsK.common.packet.req.AddUserRequest;
import BsK.common.packet.req.EditUserRequest;
import BsK.common.packet.req.GetAllUserInfoRequest;
import BsK.common.packet.res.GetAllUserInfoResponse;
import BsK.common.util.network.NetworkUtil;
import BsK.common.util.text.TextUtils;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class UserManagementPanel extends JPanel {

    // --- UI Components ---
    private JTable userTable;
    private DefaultTableModel userTableModel;
    private JTextField userSearchField;

    // --- Input Fields ---
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JTextField passwordHashField;
    private JTextField lastNameField;
    private JTextField firstNameField;
    private JComboBox<String> roleComboBox;
    private JCheckBox chkIsDeleted;
    private boolean isPasswordVisible = false; // State for password visibility

    // --- Action Buttons ---
    private JButton btnAdd, btnEdit, btnClear;

    // --- Data & State ---
    private List<User> allUsers = new ArrayList<>();
    private String selectedUserId = null;

    // --- Networking ---
    private final ResponseListener<GetAllUserInfoResponse> getAllUserInfoListener = this::handleGetAllUserInfoResponse;

    public UserManagementPanel() {
        super(new BorderLayout(12, 12));
        initComponents();
        setupNetworking();
    }

    private void initComponents() {
        this.add(createUserInputPanel(), BorderLayout.WEST);
        this.add(createUserListPanel(), BorderLayout.CENTER);
    }

    private void setupNetworking() {
        ClientHandler.addResponseListener(GetAllUserInfoResponse.class, getAllUserInfoListener);
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetAllUserInfoRequest());
    }

    private JPanel createUserInputPanel() {
        usernameField = new JTextField(15);
        passwordHashField = new JTextField(15);
        passwordHashField.setEditable(false);
        passwordHashField.setToolTipText("Mật khẩu chỉ được lưu dưới dạng mã băm và không thể xem lại.");
        lastNameField = new JTextField(15);
        firstNameField = new JTextField(15);
        roleComboBox = new JComboBox<>(new String[]{"ADMIN", "USER"});

        JPanel inputPanel = FormAndList.form("Thông tin người dùng");
        FormAndList.addField(inputPanel, "Tên đăng nhập:", usernameField);
        FormAndList.addField(inputPanel, "Mật khẩu mới:", createPasswordPanel());
        FormAndList.addField(inputPanel, "Mã băm:", passwordHashField);
        FormAndList.addField(inputPanel, "Họ:", lastNameField);
        FormAndList.addField(inputPanel, "Tên:", firstNameField);
        FormAndList.addField(inputPanel, "Vai trò:", roleComboBox);
        addUserButtons(inputPanel);
        return inputPanel;
    }

    private JPanel createPasswordPanel() {
        passwordField = new JPasswordField(15);
        passwordField.setToolTipText("Để trống nếu không muốn đổi mật khẩu.");

        JButton viewPasswordButton = Theme.icon(Theme.plainButton(null), "eye", 22);
        viewPasswordButton.setBorder(BorderFactory.createEmptyBorder());
        viewPasswordButton.setPreferredSize(Theme.fieldSize(46));
        viewPasswordButton.setToolTipText("Hiện hoặc ẩn mật khẩu");

        viewPasswordButton.addActionListener(e -> {
            isPasswordVisible = !isPasswordVisible; // Toggle the state
            if (isPasswordVisible) {
                passwordField.setEchoChar((char) 0); // Show password
            } else {
                passwordField.setEchoChar('•'); // Hide password
            }
        });

        JPanel passwordPanel = Theme.transparent(new BorderLayout(6, 0));
        passwordPanel.add(passwordField, BorderLayout.CENTER);
        passwordPanel.add(viewPasswordButton, BorderLayout.EAST);
        return passwordPanel;
    }

    private void addUserButtons(JPanel inputPanel) {
        btnAdd = FormAndList.addButton();
        btnEdit = FormAndList.editButton();
        btnClear = FormAndList.clearButton();
        chkIsDeleted = new JCheckBox("Xoá (Ẩn)");
        FormAndList.addButtons(inputPanel, btnAdd, btnEdit, btnClear, chkIsDeleted);

        // Button Actions
        btnClear.addActionListener(e -> clearUserFields());
        btnAdd.addActionListener(e -> addUser());
        btnEdit.addActionListener(e -> editUser());

        btnEdit.setEnabled(false);
        chkIsDeleted.setEnabled(false);
    }

    private JPanel createUserListPanel() {
        String[] userColumns = {"ID", "Tên đăng nhập", "Họ và Tên", "Vai trò", "Trạng thái"};
        userTableModel = new DefaultTableModel(userColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        userTable = new JTable(userTableModel);
        userTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        FormAndList.setColumns(userTable, 60, 190, 230, 100, 130);
        userTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && userTable.getSelectedRow() != -1) {
                int viewRow = userTable.getSelectedRow();
                String userId = (String) userTableModel.getValueAt(viewRow, 0);
                allUsers.stream()
                        .filter(user -> user.getId().equals(userId))
                        .findFirst()
                        .ifPresent(this::populateUserFields);
            }
        });

        userSearchField = new JTextField(25);
        userSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterUserTable(); }
            @Override public void removeUpdate(DocumentEvent e) { filterUserTable(); }
            @Override public void changedUpdate(DocumentEvent e) { filterUserTable(); }
        });

        return FormAndList.list("Danh Sách Người Dùng", "Tìm kiếm người dùng:", userSearchField, "Nhập tên đăng nhập hoặc họ tên", userTable);
    }

    private void handleGetAllUserInfoResponse(GetAllUserInfoResponse response) {
        SwingUtilities.invokeLater(() -> {
            allUsers.clear();
            if (response != null && response.getUserInfo() != null) {
                for (String[] userData : response.getUserInfo()) {
                    allUsers.add(new User(userData));
                }
            }
            filterUserTable();
        });
    }

    private void filterUserTable() {
        String filterText = userSearchField.getText().trim();
        String lowerCaseFilterText = TextUtils.removeAccents(filterText.toLowerCase());
        userTableModel.setRowCount(0);

        for (User user : allUsers) {
            String fullName = user.getLastName() + " " + user.getFirstName();
            if (filterText.isEmpty() ||
                TextUtils.removeAccents(user.getUserName().toLowerCase()).contains(lowerCaseFilterText) ||
                TextUtils.removeAccents(fullName.toLowerCase()).contains(lowerCaseFilterText))
            {
                String status = "0".equals(user.getDeleted()) ? "Hoạt động" : "Đã ẩn";
                userTableModel.addRow(new Object[]{
                        user.getId(),
                        user.getUserName(),
                        fullName,
                        user.getRole(),
                        status
                });
            }
        }
    }

    private void populateUserFields(User user) {
        if (user == null) return;
        selectedUserId = user.getId();
        usernameField.setText(user.getUserName());
        lastNameField.setText(user.getLastName());
        firstNameField.setText(user.getFirstName());
        roleComboBox.setSelectedItem(user.getRole());
        chkIsDeleted.setSelected("1".equals(user.getDeleted()));

        // --- Password field population ---
        isPasswordVisible = false; // Reset visibility state
        passwordField.setEchoChar('•'); // Ensure it's hidden
        passwordField.setText(""); // Only filled in when changing the password
        passwordHashField.setText(user.getPassword());
        passwordHashField.setCaretPosition(0);

        btnAdd.setEnabled(false);
        btnEdit.setEnabled(true);
        chkIsDeleted.setEnabled(true);
    }

    private void clearUserFields() {
        selectedUserId = null;
        usernameField.setText("");
        lastNameField.setText("");
        firstNameField.setText("");
        roleComboBox.setSelectedIndex(0);
        chkIsDeleted.setSelected(false);
        
        // --- Clear password and reset visibility ---
        isPasswordVisible = false;
        passwordField.setEchoChar('•');
        passwordField.setText("");
        passwordHashField.setText("");

        userTable.clearSelection();
        usernameField.requestFocusInWindow();

        btnAdd.setEnabled(true);
        btnEdit.setEnabled(false);
        chkIsDeleted.setEnabled(false);
    }

    private void addUser() {
        String userName = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (userName.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tên đăng nhập và mật khẩu không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        AddUserRequest request = new AddUserRequest(
                userName,
                password,
                lastNameField.getText().trim(),
                firstNameField.getText().trim(),
                (String) roleComboBox.getSelectedItem(),
                false // New users are never deleted by default
        );
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);
        JOptionPane.showMessageDialog(this, "Yêu cầu thêm người dùng '" + userName + "' đã được gửi.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
        clearUserFields();
    }

    private void editUser() {
        if (selectedUserId == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn người dùng để chỉnh sửa.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String userName = usernameField.getText().trim();
        if (userName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tên đăng nhập không được để trống.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Only send a password if the field is not empty, otherwise send empty string
        String password = new String(passwordField.getPassword());
        
        EditUserRequest request = new EditUserRequest(
                selectedUserId,
                userName,
                password, // Server should handle if this is empty (i.e., don't change password)
                lastNameField.getText().trim(),
                firstNameField.getText().trim(),
                (String) roleComboBox.getSelectedItem(),
                chkIsDeleted.isSelected()
        );
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);
        JOptionPane.showMessageDialog(this, "Yêu cầu cập nhật người dùng '" + userName + "' đã được gửi.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
        clearUserFields();
    }
    
    public void cleanup() {
        ClientHandler.deleteListener(GetAllUserInfoResponse.class, getAllUserInfoListener);
    }
}