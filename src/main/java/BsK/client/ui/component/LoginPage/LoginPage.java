package BsK.client.ui.component.LoginPage;

import BsK.client.LocalStorage;
import BsK.client.network.handler.ClientHandler;
import BsK.client.ui.component.MainFrame;
import BsK.client.ui.component.common.PhotoPanel;
import BsK.client.ui.component.common.Theme;
import BsK.common.packet.req.ClinicInfoRequest;
import BsK.common.packet.req.GetDoctorGeneralInfo;
import BsK.common.packet.req.GetProvinceRequest;
import BsK.common.Protocol;
import BsK.common.packet.req.LoginRequest;
import BsK.common.packet.res.ErrorResponse;
import BsK.common.packet.res.LoginSuccessResponse;
import BsK.common.util.network.NetworkUtil;
import lombok.extern.slf4j.Slf4j;

import javax.swing.*;
import java.awt.*;

@Slf4j
public class LoginPage extends JPanel {
    private final JToggleButton morningButton = createShiftButton("Ca sáng", "sun");
    private final JToggleButton afternoonButton = createShiftButton("Ca chiều", "moon");

    public LoginPage(MainFrame mainFrame) {
        setLayout(new BorderLayout());

        JTextField loginField = new JTextField();
        loginField.setFont(Theme.font(Font.PLAIN, 18));
        JPasswordField passwordField = new JPasswordField();
        passwordField.setFont(Theme.font(Font.PLAIN, 18));
        passwordField.putClientProperty("FlatLaf.style", "showRevealButton: true");

        ButtonGroup shifts = new ButtonGroup();
        shifts.add(morningButton);
        shifts.add(afternoonButton);
        JPanel shiftPanel = Theme.transparent(new GridLayout(1, 2, 12, 0));
        shiftPanel.add(morningButton);
        shiftPanel.add(afternoonButton);

        JButton backButton = Theme.icon(Theme.plainButton("Trở về"), "arrow-left", 22);
        backButton.setFont(Theme.font(Font.BOLD, 18));
        backButton.addActionListener(e -> mainFrame.showPage("LandingPage"));
        JButton loginButton = Theme.icon(Theme.button("Đăng nhập", Theme.ACCENT), "log-in", 22);
        loginButton.setFont(Theme.font(Font.BOLD, 18));
        JPanel buttonPanel = Theme.transparent(new GridLayout(1, 2, 12, 0));
        buttonPanel.add(backButton);
        buttonPanel.add(loginButton);

        JPanel form = Theme.card(new JPanel(new GridBagLayout()), null, 14, 24, 16, 24);
        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.insets = new Insets(0, 0, 10, 0);
        form.add(Theme.label("Đăng nhập", Font.BOLD, 30, Theme.INK), row);
        row.fill = GridBagConstraints.HORIZONTAL;
        addField(form, "Tên đăng nhập", loginField, row);
        addField(form, "Mật khẩu", passwordField, row);
        addField(form, "Chọn ca", shiftPanel, row);
        row.insets = new Insets(12, 0, 0, 0);
        buttonPanel.setPreferredSize(new Dimension(420, 54));
        form.add(buttonPanel, row);

        PhotoPanel photo = new PhotoPanel();
        photo.add(form);
        add(photo, BorderLayout.CENTER);
        SwingUtilities.invokeLater(loginField::requestFocusInWindow);

        passwordField.addActionListener(e -> loginButton.doClick());

        loginButton.addActionListener(e -> {
            if (selectedShift() < 0) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn ca làm việc.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            char[] passwordChars = passwordField.getPassword();
            String password = new String(passwordChars);
            String username = loginField.getText();
            var loginRequest = new LoginRequest(username, password, selectedShift(), Protocol.VERSION);
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), loginRequest);
        });

        ClientHandler.addResponseListener(LoginSuccessResponse.class, response -> {
            log.info("Login successful, UserId: {}, Role: {}", response.getUserId(), response.getRole());
            LocalStorage.username = loginField.getText();
            LocalStorage.userId = response.getUserId();
            LocalStorage.role = response.getRole();
            LocalStorage.currentShift = selectedShift();
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new ClinicInfoRequest());
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetDoctorGeneralInfo());
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetProvinceRequest());
            ClientHandler.deleteListener(ErrorResponse.class);
            mainFrame.showPage("DashboardPage");
        });

        ClientHandler.addResponseListener(ErrorResponse.class, response -> {
            log.error("Login error: {}", response.getError());
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                    "Đăng nhập thất bại: " + response.getError(), "Lỗi", JOptionPane.ERROR_MESSAGE));
        });
    }

    /** The name above its field. */
    private static void addField(JPanel form, String name, JComponent field, GridBagConstraints row) {
        row.insets = new Insets(0, 0, 4, 0);
        form.add(Theme.label(name, Font.BOLD, 16, Theme.INK), row);
        row.insets = new Insets(0, 0, 14, 0);
        field.setPreferredSize(new Dimension(420, 46));
        form.add(field, row);
    }

    /** White until it is chosen, then blue. */
    private static JToggleButton createShiftButton(String text, String icon) {
        JToggleButton button = Theme.icon(Theme.paintPlain(new JToggleButton(text)), icon, 24);
        button.setFont(Theme.font(Font.BOLD, 18));
        button.addItemListener(e -> {
            button.setBackground(button.isSelected() ? Theme.ACCENT : Theme.CARD);
            button.setForeground(button.isSelected() ? Color.WHITE : Theme.INK);
            Theme.icon(button, icon, 24);
        });
        return button;
    }

    /** 0 for morning, 1 for afternoon, -1 if none is chosen yet. */
    private int selectedShift() {
        return morningButton.isSelected() ? 0 : afternoonButton.isSelected() ? 1 : -1;
    }
}
