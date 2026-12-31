package BsK.client.ui.component.CheckUpPage.PrintDialog;

import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.Theme;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ListResourceBundle;
import java.util.Map;
import java.util.ResourceBundle;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import net.sf.jasperreports.engine.DefaultJasperReportsContext;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.swing.JRViewerToolbar;
import net.sf.jasperreports.view.JasperViewer;

/**
 * The window that shows a report before it is printed: the viewer of JasperReports with Vietnamese words and the look
 * of the program. The viewer has no settings for its look, so its parts are found by their type.
 */
public final class Preview {

    private static final String PRINT = "In";
    private static final Map<String, String> ICONS = Map.of("Lưu thành tệp", "save", PRINT, "printer", "Tải lại", "refresh-cw",
            "Trang trước", "chevron-left", "Trang sau", "chevron-right");

    private static final ResourceBundle WORDS = new ListResourceBundle() {
        {
            setParent(ResourceBundle.getBundle("net.sf.jasperreports.view.viewer")); // for the types of files
        }

        @Override
        protected Object[][] getContents() {
            return new Object[][] {{"save", "Lưu thành tệp"}, {"print", PRINT}, {"reload", "Tải lại"},
                    {"first.page", "Đầu"}, {"previous.page", "Trang trước"}, {"next.page", "Trang sau"}, {"last.page", "Cuối"},
                    {"go.to.page", "Đến trang"}, {"page", "Trang {0} / {1}"}, {"no.pages", "Báo cáo không có trang nào."},
                    {"actual.size", "Cỡ thật"}, {"fit.page", "Cả trang"}, {"fit.width", "Vừa ngang"},
                    {"zoom.in", "Phóng to"}, {"zoom.out", "Thu nhỏ"}, {"zoom.ratio", "Cỡ hiển thị"},
                    {"error.saving", "Không thể lưu tệp."}, {"error.printing", "Không thể in."},
                    {"error.displaying", "Không thể hiển thị trang này."},
                    {"file.exists", "Tệp {0} đã có. Bạn có muốn thay thế không?"}};
        }
    };

    private Preview() {
    }

    /** Not visible yet. Closing it does not end the program. */
    public static JasperViewer of(JasperPrint report) {
        JasperViewer viewer = new JasperViewer(DefaultJasperReportsContext.getInstance(), report, false, null, WORDS);
        viewer.setTitle("Xem trước khi in");
        style(viewer.getContentPane());
        Theme.size(viewer, 1200, 900);
        viewer.setMinimumSize(new Dimension(Math.min(1100, viewer.getWidth()), 400)); // else some buttons are not seen
        viewer.setLocationRelativeTo(null);
        return viewer;
    }

    private static void style(Container parent) {
        for (Component part : parent.getComponents()) {
            if (part instanceof JRViewerToolbar toolbar) {
                styleToolbar(toolbar);
                continue;
            }
            if (part instanceof JPanel) {
                part.setBackground(Theme.PAGE);
            } else if (part instanceof JScrollPane scroll) {
                scroll.setBorder(BorderFactory.createEmptyBorder());
                scroll.getVerticalScrollBar().setUnitIncrement(20);
            } else if (part instanceof JLabel) {
                part.setFont(Theme.font(Font.PLAIN, 14));
            }
            style((Container) part);
        }
    }

    private static void styleToolbar(JRViewerToolbar toolbar) {
        toolbar.setBackground(Theme.CARD);
        toolbar.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        ((FlowLayout) toolbar.getLayout()).setHgap(5);
        for (Component part : toolbar.getComponents()) {
            if (part instanceof JTextField) {
                part.setPreferredSize(Theme.fieldSize(56));
            } else if (part instanceof JComboBox) {
                part.setPreferredSize(Theme.fieldSize(110));
            } else if (part instanceof AbstractButton button) {
                String word = button.getToolTipText();
                String icon = ICONS.get(word);
                if (word.equals(PRINT)) {
                    Theme.paint(button, Theme.PURPLE);
                } else {
                    Theme.paintPlain(button);
                }
                button.setIcon(icon == null ? null : Icons.of(icon, 20, button.getForeground()));
                button.setText(icon == null || word.equals(PRINT) ? word : null);
                button.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
                button.setPreferredSize(null); // it was made for small icons
                if (button instanceof JToggleButton) {
                    button.addItemListener(e -> button.setBackground(button.isSelected() ? Theme.SELECTED : Theme.CARD));
                }
            }
        }
    }
}
