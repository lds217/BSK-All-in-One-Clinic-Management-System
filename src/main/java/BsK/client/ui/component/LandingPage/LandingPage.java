package BsK.client.ui.component.LandingPage;

import BsK.client.ui.component.MainFrame;
import BsK.client.ui.component.QueueViewPage.TvQueue;
import BsK.client.ui.component.common.PhotoPanel;
import BsK.client.ui.component.common.Theme;

import javax.swing.*;
import java.awt.*;

public class LandingPage extends JPanel {
    public LandingPage(MainFrame mainFrame) {
        setLayout(new BorderLayout());

        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        PhotoPanel photo = new PhotoPanel();
        photo.add(Theme.label("BSK", Font.BOLD, 72, Color.WHITE), row);
        photo.add(Theme.label("by lds217 and miti99", Font.PLAIN, 15, Color.WHITE), row);

        JButton loginButton = createButton(Theme.button("Đăng nhập", Theme.ACCENT), "log-in");
        loginButton.addActionListener(e -> mainFrame.showPage("LoginPage"));
        JButton registerButton = createButton(Theme.plainButton("Đăng ký"), "user-plus");
        registerButton.addActionListener(e -> mainFrame.showPage("RegisterPage"));

        JButton tvButton = createButton(Theme.plainButton("Chỉ mở màn hình TV"), "tv");
        tvButton.addActionListener(e -> TvQueue.openWithoutLogin(mainFrame));

        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setPreferredSize(new Dimension(360, 0));
        row.insets = new Insets(0, 0, 28, 0);
        rightPanel.add(Theme.label("Chào mừng!", Font.BOLD, 30, Theme.INK), row);
        row.insets = new Insets(0, 0, 16, 0);
        rightPanel.add(loginButton, row);
        rightPanel.add(registerButton, row);
        rightPanel.add(tvButton, row);

        add(photo, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);
    }

    private static JButton createButton(JButton button, String icon) {
        Theme.icon(button, icon, 26);
        button.setFont(Theme.font(Font.BOLD, 20));
        button.setIconTextGap(12);
        button.setPreferredSize(new Dimension(280, 64));
        return button;
    }
}
