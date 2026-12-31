package BsK.client.ui.component.InfoPage;

import BsK.client.ui.component.common.PhotoPanel;
import BsK.client.ui.component.common.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.net.URISyntaxException;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;

public class InfoDialog extends JDialog {
    // Sizes in pt are pixels here
    private static final String TEXT = """
            <html>
            <style>
            body { font-family: Segoe UI; font-size: 16pt; color: #1f2937; margin: 0 }
            h2 { font-size: 19pt; color: #1d5fcc; margin-top: 18pt; margin-bottom: 5pt }
            p { margin-top: 0; margin-bottom: 8pt }
            ul { margin-top: 0; margin-bottom: 0; margin-left: 24pt }
            li { margin-bottom: 7pt }
            a { color: #1d5fcc }
            </style>
            <body>
            <h2 style='margin-top: 0'>Giới thiệu</h2>
            <p>BSK là phần mềm quản lý phòng khám toàn diện, chuyên biệt hỗ trợ theo dõi bệnh nhân và in kết quả siêu âm.
            Dự án được phát triển bởi <b>Lê Thành Đạt</b> (<a href='https://github.com/lds217'>lds</a>)
            trong những năm đầu đại học với mục tiêu rèn luyện kỹ năng lập trình Java và xử lý backend,
            cùng với sự hỗ trợ quý báu từ <b>Nguyễn Minh Tiến</b> (<a href='https://github.com/tiennm99'>tiennm99</a>).</p>
            <p>Phần mềm hướng tới mục tiêu hiện đại hóa quy trình khám chữa bệnh, đặc biệt trong lĩnh vực siêu âm và sản khoa,
            giúp bệnh nhân dễ dàng tiếp cận thông tin và dịch vụ y tế chất lượng cao.</p>

            <h2>Tính năng nổi bật</h2>
            <ul>
            <li><b>Kết nối mạng nội bộ:</b> Cho phép các máy tính trong phòng khám kết nối liền mạch và đồng bộ dữ liệu.</li>
            <li><b>Tự động phân phối ảnh siêu âm:</b> Tự động theo dõi và gửi hình ảnh siêu âm đến đúng bệnh nhân một cách chính xác.</li>
            <li><b>Giao diện hiện đại:</b> Thiết kế giao diện thân thiện, trực quan và dễ sử dụng cho mọi đối tượng người dùng.</li>
            <li><b>Tích hợp Google Drive:</b> Dễ dàng tải kết quả khám lên Google Drive và chia sẻ trực tiếp với bệnh nhân.</li>
            <li><b>Thông báo tái khám thông minh:</b> Hệ thống nhắc nhở bán tự động giúp bệnh nhân không bỏ lỡ lịch tái khám.</li>
            </ul>

            <h2>Sứ mệnh</h2>
            <p>Đây là một dự án mã nguồn mở được xây dựng cho mục đích sử dụng nội bộ và nghiên cứu.
            Chúng tôi khuyến khích các phòng khám, bệnh viện ứng dụng công nghệ hiện đại để nâng cao chất lượng dịch vụ,
            cải thiện trải nghiệm của bệnh nhân, từ đó góp phần vào sự phát triển bền vững của nền y tế Việt Nam.</p>

            <h2>Bản quyền và Liên hệ</h2>
            <p>Dự án được phát triển và sở hữu bởi <b>Lê Thành Đạt (lds)</b>.
            Mọi ý kiến đóng góp, phản hồi hoặc câu hỏi xin vui lòng liên hệ qua:</p>
            <ul>
            <li><b>GitHub:</b> <a href='https://github.com/lds217'>lds217</a></li>
            <li><b>LinkedIn:</b> <a href='https://www.linkedin.com/in/ldss21/'>Lê Thành Đạt</a></li>
            </ul>

            <h2>Cách đóng góp</h2>
            <p>Chúng tôi luôn chào đón và trân trọng mọi sự đóng góp để cải thiện phần mềm. Bạn có thể hỗ trợ dự án bằng cách:</p>
            <ul>
            <li>Đề xuất tính năng mới hoặc báo cáo lỗi thông qua GitHub Issues.</li>
            <li>Đóng góp code thông qua Pull Requests.</li>
            </ul>
            </body></html>""";

    public InfoDialog() {
        setTitle("Thông tin dự án BSK Clinic Management System");
        setModal(true);
        Theme.size(this, 900, 900);
        setLocationRelativeTo(null);
        setResizable(true);

        PhotoPanel header = new PhotoPanel();
        header.setPreferredSize(new Dimension(0, 116));
        header.add(Theme.label("BSK CLINIC MANAGEMENT SYSTEM", Font.BOLD, 30, Color.WHITE));

        JEditorPane editorPane = new JEditorPane("text/html", TEXT);
        editorPane.setEditable(false);
        editorPane.setBackground(Theme.CARD);
        editorPane.addHyperlinkListener(new HyperlinkListener() {
            @Override
            public void hyperlinkUpdate(HyperlinkEvent e) {
                if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
                    if (Desktop.isDesktopSupported()) {
                        try {
                            Desktop.getDesktop().browse(e.getURL().toURI());
                        } catch (IOException | URISyntaxException ex) {
                            ex.printStackTrace();
                        }
                    }
                }
            }
        });
        JPanel card = Theme.card(new JPanel(new BorderLayout()), null, 4, 8, 4, 0);
        card.add(Theme.scroll(editorPane), BorderLayout.CENTER);

        JButton closeButton = Theme.icon(Theme.plainButton("Đóng"), "x", 20);
        closeButton.setPreferredSize(new Dimension(140, 44));
        closeButton.addActionListener(e -> dispose());
        JPanel buttonPanel = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttonPanel.add(closeButton);

        JPanel page = Theme.page(new BorderLayout(12, 12));
        page.add(card, BorderLayout.CENTER);
        page.add(buttonPanel, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);
        add(page, BorderLayout.CENTER);
    }
}
