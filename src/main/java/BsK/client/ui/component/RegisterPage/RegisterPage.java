package BsK.client.ui.component.RegisterPage;

import BsK.client.ui.component.MainFrame;
import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.PhotoPanel;
import BsK.client.ui.component.common.Theme;

import javax.swing.*;
import java.awt.*;

public class RegisterPage extends JPanel {
    public RegisterPage(MainFrame mainFrame) {
        setLayout(new BorderLayout());

        JButton backButton = Theme.icon(Theme.button("Trở về", Theme.ACCENT), "arrow-left", 24);
        backButton.setFont(Theme.font(Font.BOLD, 18));
        backButton.setPreferredSize(new Dimension(220, 56));
        backButton.addActionListener(e -> mainFrame.showPage("LandingPage"));

        JPanel card = Theme.card(new JPanel(new GridBagLayout()), null, 28, 36, 28, 36);
        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        card.add(new JLabel(Icons.of("user-plus", 56, Theme.ACCENT)), row);
        row.insets = new Insets(20, 0, 28, 0);
        card.add(Theme.label("Hãy liên hệ với Admin để tạo tài khoản", Font.BOLD, 22, Theme.INK), row);
        row.insets = new Insets(0, 0, 0, 0);
        card.add(backButton, row);

        PhotoPanel photo = new PhotoPanel();
        photo.add(card);
        add(photo, BorderLayout.CENTER);
    }
}
