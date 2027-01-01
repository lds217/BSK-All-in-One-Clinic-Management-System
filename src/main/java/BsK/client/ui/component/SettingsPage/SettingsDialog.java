package BsK.client.ui.component.SettingsPage;

import BsK.client.Client;
import BsK.client.LocalStorage;
import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.client.ui.component.CheckUpPage.CheckUpPage;
import BsK.client.ui.component.MainFrame;
import BsK.client.ui.component.common.Theme;
import BsK.common.packet.req.SaveClinicInfoRequest;
import BsK.common.packet.res.SaveClinicInfoResponse;
import BsK.common.util.network.NetworkUtil;
import lombok.extern.slf4j.Slf4j;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;
import java.util.Properties;

@Slf4j
public class SettingsDialog extends JDialog {
    // Existing fields
    private JTextField mediaDirectoryField;
    private JTextField ultrasoundFolderField;
    private JCheckBox autoChangeStatusCheckBox;
    private JCheckBox printUltrasoundQrCheckBox;

    // Fields for additional settings
    private JTextField clinicNameField;
    private JTextField clinicAddressField;
    private JTextField clinicPhoneField;
    private JTextField clinicPrefixField;
    private JTextField serverAddressField;
    private JTextField serverPortField;
    
    // <<< REMOVED: Google Drive UI fields are gone

    private Properties originalProps;
    private boolean hasChanges = false;
    private final javax.swing.event.DocumentListener changeListener = new javax.swing.event.DocumentListener() {
        public void insertUpdate(javax.swing.event.DocumentEvent e) { hasChanges = true; }
        public void removeUpdate(javax.swing.event.DocumentEvent e) { hasChanges = true; }
        public void changedUpdate(javax.swing.event.DocumentEvent e) { hasChanges = true; }
    };

    private JButton saveButton;
    private final ResponseListener<SaveClinicInfoResponse> clinicListener = response -> SwingUtilities.invokeLater(
            () -> clinicSaved(response.isSuccess() ? null : response.getMessage()));
    private final Timer noAnswer = new Timer(10_000, e -> clinicSaved("Máy chủ không trả lời. Hãy mở lại Cài đặt để xem thông tin đã được lưu chưa."));
    
    public SettingsDialog(JFrame parent) {
        super(parent, "Cài đặt hệ thống", true); // Modal dialog
        Theme.size(this, 780, 860);
        setLocationRelativeTo(parent);
        
        // Create two main sections
        JPanel normalSettingsPanel = Theme.card(new JPanel(new GridBagLayout()), "Cài đặt");
        JPanel clinicPanel = Theme.card(new JPanel(new GridBagLayout()), "Phòng khám (chung cho tất cả các máy)");
        JPanel restartSettingsPanel = Theme.card(new JPanel(new GridBagLayout()), "Cài đặt cần khởi động lại");
        
        // Add normal settings (no restart required)
        addNormalSettings(normalSettingsPanel);
        
        addClinicSettings(clinicPanel);
        
        // Add restart-required settings
        addRestartSettings(restartSettingsPanel);
        
        // Load current settings
        loadSettings();
        
        JPanel contentPanel = Theme.transparent(new BorderLayout(0, 12));
        JPanel noRestart = Theme.transparent(new BorderLayout(0, 12));
        noRestart.add(normalSettingsPanel, BorderLayout.NORTH);
        noRestart.add(clinicPanel, BorderLayout.CENTER);
        contentPanel.add(noRestart, BorderLayout.NORTH);
        contentPanel.add(restartSettingsPanel, BorderLayout.CENTER);
        JScrollPane scrollPane = Theme.scroll(contentPanel);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED); // if the window is made narrower by hand
        
        JButton cancelButton = Theme.icon(Theme.plainButton("Hủy"), "x", 20);
        cancelButton.addActionListener(e -> {
            if (hasChanges) {
                int choice = JOptionPane.showConfirmDialog(this,
                    "Bạn có chắc muốn hủy các thay đổi không?",
                    "Xác nhận",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
                    
                if (choice == JOptionPane.YES_OPTION) {
                    dispose();
                }
            } else {
                dispose();
            }
        });
        
        saveButton = Theme.icon(Theme.button("Lưu", Theme.ACCENT), "save", 20);
        saveButton.addActionListener(e -> saveSettings());
        noAnswer.setRepeats(false);
        ClientHandler.addResponseListener(SaveClinicInfoResponse.class, clinicListener);
        
        JPanel buttonPanel = Theme.transparent(new GridLayout(1, 2, 12, 0));
        buttonPanel.setPreferredSize(new Dimension(300, 46));
        buttonPanel.add(cancelButton);
        buttonPanel.add(saveButton);
        JPanel bottomPanel = Theme.transparent(new BorderLayout());
        bottomPanel.add(buttonPanel, BorderLayout.EAST);
        
        JPanel page = Theme.page(new BorderLayout(12, 12));
        page.add(scrollPane, BorderLayout.CENTER);
        page.add(bottomPanel, BorderLayout.SOUTH);
        setContentPane(page);
    }
    
    private void addNormalSettings(JPanel parent) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        autoChangeStatusCheckBox = new JCheckBox("Tự động chuyển trạng thái thành 'Hoàn thành' khi in");
        autoChangeStatusCheckBox.setSelected(LocalStorage.autoChangeStatusToFinished);
        autoChangeStatusCheckBox.addActionListener(e -> hasChanges = true);
        parent.add(autoChangeStatusCheckBox, gbc);
        gbc.insets = new Insets(2, 32, 12, 0); // under the text of the check box
        parent.add(createHint("Khi bật, trạng thái khám bệnh sẽ tự động chuyển thành 'Hoàn thành' sau khi in hóa đơn"), gbc);
        printUltrasoundQrCheckBox = new JCheckBox("Mặc định gửi phiếu và ảnh lên Google Drive, in mã QR trên phiếu siêu âm");
        printUltrasoundQrCheckBox.setSelected(LocalStorage.printUltrasoundQr);
        printUltrasoundQrCheckBox.addActionListener(e -> hasChanges = true);
        gbc.insets = new Insets(0, 0, 0, 0);
        parent.add(printUltrasoundQrCheckBox, gbc);
    }
    
    @Override
    public void dispose() {
        noAnswer.stop();
        ClientHandler.deleteListener(SaveClinicInfoResponse.class, clinicListener);
        super.dispose();
    }

    /** These are in the database, not in the file of this computer. */
    private void addClinicSettings(JPanel parent) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        clinicPrefixField = addTextFieldSetting(parent, gbc, 0, "Dòng trên tên phòng khám:", LocalStorage.ClinicPrefix, null, changeListener);
        clinicNameField = addTextFieldSetting(parent, gbc, 1, "Tên phòng khám:", LocalStorage.ClinicName, null, changeListener);
        clinicAddressField = addTextFieldSetting(parent, gbc, 2, "Địa chỉ phòng khám:", LocalStorage.ClinicAddress, null, changeListener);
        clinicPhoneField = addTextFieldSetting(parent, gbc, 3, "SĐT phòng khám:", LocalStorage.ClinicPhone, LocalStorage.isAdmin()
                ? "Lưu vào cơ sở dữ liệu, dùng cho phiếu in và màn hình TV." : "Chỉ quản trị viên được sửa.", changeListener);
        for (JTextField field : new JTextField[] {clinicNameField, clinicAddressField, clinicPhoneField, clinicPrefixField}) {
            field.setEditable(LocalStorage.isAdmin());
        }
    }

    private boolean isClinicChanged() {
        return !clinicNameField.getText().trim().equals(Objects.toString(LocalStorage.ClinicName, "").trim())
                || !clinicAddressField.getText().trim().equals(Objects.toString(LocalStorage.ClinicAddress, "").trim())
                || !clinicPhoneField.getText().trim().equals(Objects.toString(LocalStorage.ClinicPhone, "").trim())
                || !clinicPrefixField.getText().trim().equals(Objects.toString(LocalStorage.ClinicPrefix, "").trim());
    }

    /** The clinic goes to the server first; the settings of this computer are saved once the server has it. */
    private void saveSettings() {
        if (!isClinicChanged()) {
            saveLocalSettings(false);
            return;
        }
        if (clinicNameField.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Tên phòng khám không được để trống.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            clinicNameField.requestFocusInWindow();
            return;
        }
        saveButton.setEnabled(false);
        noAnswer.restart();
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new SaveClinicInfoRequest(clinicNameField.getText().trim(),
                clinicAddressField.getText().trim(), clinicPhoneField.getText().trim(), clinicPrefixField.getText().trim()));
    }

    private void clinicSaved(String problem) {
        if (saveButton.isEnabled()) {
            return; // the answer came after the message that there was none
        }
        noAnswer.stop();
        saveButton.setEnabled(true);
        if (problem != null) {
            JOptionPane.showMessageDialog(this, problem, "Chưa lưu được", JOptionPane.ERROR_MESSAGE);
            return;
        }
        saveLocalSettings(true);
    }

    private void addRestartSettings(JPanel parent) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        int y = 0;

        
        // --- Server Connection ---
        serverAddressField = addTextFieldSetting(parent, gbc, y++, "Địa chỉ máy chủ:", LocalStorage.serverAddress, "Địa chỉ IP hoặc tên miền của máy chủ.", changeListener);
        serverPortField = addTextFieldSetting(parent, gbc, y++, "Cổng máy chủ (Port):", LocalStorage.serverPort, "Cổng kết nối tới máy chủ.", changeListener);

        // --- Storage Settings ---
        mediaDirectoryField = addTextFieldSettingWithBrowse(parent, gbc, y++, "Thư mục lưu trữ ảnh khám bệnh:", LocalStorage.checkupMediaBaseDir, "Thư mục chứa ảnh được chụp trong quá trình khám bệnh.", changeListener);
        ultrasoundFolderField = addTextFieldSettingWithBrowse(parent, gbc, y++, "Thư mục theo dõi ảnh siêu âm:", LocalStorage.ULTRASOUND_FOLDER_PATH, "Chỉ cho máy siêu âm. Tệp cũ hơn 8 giờ sẽ bị dọn.", changeListener);

        // <<< REMOVED: Google Drive Integration UI is gone.

        // Vertical glue to push all content up
        gbc.gridy = y * 3; // Adjust glue position
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.VERTICAL;
        parent.add(Box.createVerticalGlue(), gbc);
    }

    private JTextField addTextFieldSetting(JPanel parent, GridBagConstraints gbc, int yPos, String labelText, String initialValue, String description, javax.swing.event.DocumentListener listener) {
        gbc.gridy = yPos * 3; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.insets = new Insets(yPos == 0 ? 0 : 16, 0, 4, 0);
        parent.add(Theme.fieldLabel(labelText), gbc);

        gbc.gridy = yPos * 3 + 1; gbc.insets = new Insets(0, 0, 4, 0);
        JTextField textField = new JTextField(initialValue, 20); // with a fixed width, as a long text would make the window's contents wider
        textField.getDocument().addDocumentListener(listener);
        parent.add(textField, gbc);

        gbc.gridy = yPos * 3 + 2;
        if (description != null) {
            parent.add(createHint(description), gbc);
        }
        
        return textField;
    }

    private JTextField addTextFieldSettingWithBrowse(JPanel parent, GridBagConstraints gbc, int yPos, String labelText, String initialValue, String description, javax.swing.event.DocumentListener listener) {
        JTextField textField = addTextFieldSetting(parent, gbc, yPos, labelText, initialValue, description, listener);
        parent.remove(textField);

        JPanel inputPanel = Theme.transparent(new BorderLayout(8, 0));
        inputPanel.add(textField, BorderLayout.CENTER);
        JButton browseButton = Theme.icon(Theme.plainButton("Chọn..."), "folder", 18);
        browseButton.setPreferredSize(Theme.fieldSize(130));
        browseButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            try {
                File currentDir = new File(textField.getText());
                if (currentDir.exists()) {
                    chooser.setCurrentDirectory(currentDir);
                }
            } catch (Exception ex) { /* Ignore */ }

            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                textField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        inputPanel.add(browseButton, BorderLayout.EAST);

        gbc.gridy = yPos * 3 + 1;
        parent.add(inputPanel, gbc);

        return textField;
    }
    
    private static JLabel createHint(String text) {
        return Theme.label(text, Font.PLAIN, 14, Theme.MUTED);
    }
    
    private void loadSettings() {
        try {
            originalProps = new Properties();
            File configFile = new File("config/config.properties");
            if (configFile.exists()) {
                try (var input = Files.newInputStream(configFile.toPath())) {
                    originalProps.load(new InputStreamReader(input, StandardCharsets.UTF_8));
                }
            }
            applyConfigToFields();
            hasChanges = false;
        } catch (IOException e) {
            log.error("Error loading config", e);
            JOptionPane.showMessageDialog(this, "Lỗi khi tải cài đặt: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Refreshes dialog fields from config/config.properties (with LocalStorage fallback). */
    private void applyConfigToFields() {
        if (originalProps == null || originalProps.isEmpty()) {
            return;
        }
        Client.applyConfigToLocalStorage(originalProps);

        applyFieldFromConfig(serverAddressField, "server.address", "server_address", LocalStorage.serverAddress);
        applyFieldFromConfig(serverPortField, "server.port", null, LocalStorage.serverPort);
        applyFieldFromConfig(mediaDirectoryField, "storage.checkup_media_base_dir", null, LocalStorage.checkupMediaBaseDir);
        applyFieldFromConfig(ultrasoundFolderField, "storage.ultrasound_folder_path", null, LocalStorage.ULTRASOUND_FOLDER_PATH);

        String autoStatus = originalProps.getProperty("app.auto_change_status_to_finished");
        if (autoStatus != null && !autoStatus.isBlank()) {
            autoChangeStatusCheckBox.setSelected(Boolean.parseBoolean(autoStatus.trim()));
        } else {
            autoChangeStatusCheckBox.setSelected(LocalStorage.autoChangeStatusToFinished);
        }
        printUltrasoundQrCheckBox.setSelected(LocalStorage.printUltrasoundQr);
    }

    private void applyFieldFromConfig(JTextField field, String primaryKey, String aliasKey, String fallback) {
        if (field == null) {
            return;
        }
        String value = originalProps.getProperty(primaryKey);
        if ((value == null || value.isBlank()) && aliasKey != null) {
            value = originalProps.getProperty(aliasKey);
        }
        if (value != null && !value.isBlank()) {
            field.setText(value.trim());
        } else if (fallback != null) {
            field.setText(fallback);
        }
    }
    
    private void saveLocalSettings(boolean isClinicSaved) {
        // <<< MODIFIED: Removed Google Drive fields from change detection
        boolean restartRequiredChanges = 
            !mediaDirectoryField.getText().trim().equals(LocalStorage.checkupMediaBaseDir) ||
            !ultrasoundFolderField.getText().trim().equals(LocalStorage.ULTRASOUND_FOLDER_PATH) ||
            !serverAddressField.getText().trim().equals(LocalStorage.serverAddress) ||
            !serverPortField.getText().trim().equals(LocalStorage.serverPort);
            
        boolean noRestartChanges = autoChangeStatusCheckBox.isSelected() != LocalStorage.autoChangeStatusToFinished
                || printUltrasoundQrCheckBox.isSelected() != LocalStorage.printUltrasoundQr;

        if (!restartRequiredChanges && !noRestartChanges && isClinicSaved) {
            JOptionPane.showMessageDialog(this, "Đã lưu thông tin phòng khám cho tất cả các máy.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
            dispose();
            return;
        }
        if (!restartRequiredChanges && !noRestartChanges) {
            JOptionPane.showMessageDialog(this, "Không có thay đổi nào để lưu.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        try {
            Properties props = new Properties();
            if (originalProps != null) {
                props.putAll(originalProps);
            }
            
            // Server
            props.setProperty("server.address", serverAddressField.getText().trim());
            props.setProperty("server.port", serverPortField.getText().trim());

            // Storage
            props.setProperty("storage.checkup_media_base_dir", mediaDirectoryField.getText().trim());
            props.setProperty("storage.ultrasound_folder_path", ultrasoundFolderField.getText().trim());

            // <<< REMOVED: Saving of Google Drive properties
            
            // App settings (no restart)
            boolean newAutoStatus = autoChangeStatusCheckBox.isSelected();
            props.setProperty("app.auto_change_status_to_finished", String.valueOf(newAutoStatus));
            LocalStorage.autoChangeStatusToFinished = newAutoStatus;
            props.setProperty("app.print_ultrasound_qr", String.valueOf(printUltrasoundQrCheckBox.isSelected()));
            
            // Save properties to file
            new File("config").mkdirs();
            File configFile = new File("config/config.properties");
            try (var output = Files.newOutputStream(configFile.toPath())) {
                props.store(output, "BSK Clinic Management System Configuration - Updated via Settings Dialog");
            }

            Client.applyConfigToLocalStorage(props);
            if (getOwner() instanceof MainFrame mainFrame && mainFrame.getCurrentPage() instanceof CheckUpPage page) {
                page.updateQrButton(); // it may show the default
            }
            
            if (restartRequiredChanges) {
                int choice = JOptionPane.showConfirmDialog(this,
                    "Cài đặt đã được lưu. Một số thay đổi cần khởi động lại ứng dụng để có hiệu lực.\n\nBạn có muốn khởi động lại ngay bây giờ không?",
                    "Cần khởi động lại",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
                    
                if (choice == JOptionPane.YES_OPTION
                        && (!(getOwner() instanceof MainFrame mainFrame) || mainFrame.confirmLeavingPage())) {
                    System.exit(0);
                } else {
                    dispose();
                }
            } else {
                JOptionPane.showMessageDialog(this, "Cài đặt đã được lưu thành công.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            }
            
            hasChanges = false;
            
        } catch (IOException ex) {
            log.error("Error saving settings", ex);
            JOptionPane.showMessageDialog(this, "Lỗi khi lưu cài đặt: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
}