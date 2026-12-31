package BsK.client.ui.component.common;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Collections;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.MenuElement;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingConstants;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import org.jdatepicker.impl.JDatePickerImpl;

/**
 * Gives a date picker the look of the other fields: a calendar as its button, and days that are large enough to hit.
 * The picker itself has no settings for this, so its parts are found by their type.
 */
public final class DateFields {
    private static final Color CHOSEN = new Color(10, 36, 106); // how the picker's own painter marks the chosen day
    private static final String[] DAY_NAMES = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};
    private static final int DAY_HEIGHT = Theme.isLowScreen() ? 30 : 36;

    private DateFields() {
    }

    public static JDatePickerImpl style(JDatePickerImpl picker) {
        JFormattedTextField field = picker.getJFormattedTextField();
        for (Component child : picker.getComponents()) {
            if (child instanceof JButton button) {
                picker.setLayout(new BorderLayout(4, 0));
                picker.add(field, BorderLayout.CENTER);
                picker.add(button, BorderLayout.EAST);
                Theme.paintPlain(button);
                button.setText(null);
                button.setIcon(Icons.of("calendar", 20, Theme.ACCENT));
                button.setBorder(BorderFactory.createEmptyBorder());
                button.setPreferredSize(Theme.fieldSize(42));
                button.setToolTipText("Chọn ngày trên lịch");
            }
        }
        picker.setOpaque(false);
        field.setColumns(9);
        field.setPreferredSize(null); // from the font and the columns, as in the other fields
        JComponent calendar = (JComponent) picker.getJDateInstantPanel();
        calendar.setBorder(BorderFactory.createLineBorder(Theme.FIELD_LINE));
        styleCalendar(calendar, picker);
        return picker;
    }

    private static void styleCalendar(Container container, JDatePickerImpl picker) {
        for (Component part : container.getComponents()) {
            if (part instanceof JTable days) {
                styleDays(days);
            } else if (part instanceof JTableHeader names) {
                names.setPreferredSize(new Dimension(0, DAY_HEIGHT));
                TableCellRenderer painter = names.getDefaultRenderer();
                names.setDefaultRenderer((table, value, selected, focused, row, index) ->
                        styleDayName((JLabel) painter.getTableCellRendererComponent(table, value, false, false, row, index), index));
            } else if (part instanceof JButton arrow) {
                Icon icon = arrow.getIcon();
                Theme.paintPlain(arrow);
                arrow.setIcon(icon);
                arrow.setBorder(BorderFactory.createEmptyBorder());
                arrow.setPreferredSize(new Dimension(40, 34));
            } else if (part instanceof JSpinner year) {
                year.setFont(Theme.font(Font.BOLD, 15));
                year.setPreferredSize(new Dimension(100, 34));
            } else if (part instanceof JLabel label) {
                styleLabel(label, picker);
            } else if (part instanceof JPanel panel) {
                if (panel.getPreferredSize().equals(new Dimension(200, 180))) { // the calendar itself
                    panel.setPreferredSize(new Dimension(340, 7 * DAY_HEIGHT + 94));
                } else {
                    panel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
                }
                panel.setBackground(Theme.CARD);
                styleCalendar(panel, picker);
            }
        }
    }

    /** The month above the days, and below them today's date and the way to empty the field. */
    private static void styleLabel(JLabel label, JDatePickerImpl picker) {
        label.setFont(Theme.font(Font.BOLD, 15));
        label.setForeground(Theme.ACCENT);
        label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (label.getIcon() != null) {
            label.setText("Xóa ngày");
            label.setIcon(Icons.of("x", 18, Theme.RED));
            label.setForeground(Theme.RED);
        } else if (label.getText().contains(":")) {
            label.setText("Hôm nay: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        } else {
            Runnable translate = () -> label.setText("Tháng " + (picker.getModel().getMonth() + 1));
            translate.run();
            label.addPropertyChangeListener("text", e -> translate.run());
            label.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) { // the picker has just opened its list of months
                    translateMonths();
                }
            });
        }
    }

    private static void translateMonths() {
        for (MenuElement element : MenuSelectionManager.defaultManager().getSelectedPath()) {
            if (element instanceof JPopupMenu months) {
                for (int i = 0; i < months.getComponentCount(); i++) {
                    if (months.getComponent(i) instanceof JMenuItem month) {
                        month.setText("Tháng " + (i + 1));
                    }
                }
                months.pack();
            }
        }
    }

    private static void styleDays(JTable days) {
        days.setRowHeight(DAY_HEIGHT);
        days.setPreferredSize(new Dimension(300, 6 * DAY_HEIGHT));
        for (TableColumn column : Collections.list(days.getColumnModel().getColumns())) {
            TableCellRenderer painter = column.getCellRenderer();
            column.setCellRenderer((table, value, selected, focused, row, index) ->
                    styleDay((JLabel) painter.getTableCellRendererComponent(table, value, false, false, row, index)));
        }
    }

    private static JLabel styleDayName(JLabel name, int column) {
        name.setText(DAY_NAMES[(Calendar.getInstance().getFirstDayOfWeek() - 1 + column) % 7]);
        name.setFont(Theme.font(Font.BOLD, 14));
        name.setBackground(Theme.HEADER);
        name.setForeground(Theme.INK);
        return name;
    }

    private static JLabel styleDay(JLabel day) {
        boolean chosen = CHOSEN.equals(day.getBackground());
        boolean today = Color.RED.equals(day.getForeground());
        boolean otherMonth = Color.LIGHT_GRAY.equals(day.getForeground());
        day.setHorizontalAlignment(SwingConstants.CENTER);
        day.setFont(Theme.font(today || chosen ? Font.BOLD : Font.PLAIN, 15));
        day.setBackground(chosen ? Theme.ACCENT : Theme.CARD);
        day.setForeground(chosen ? Color.WHITE : today ? Theme.RED : otherMonth ? new Color(150, 160, 175) : Theme.INK);
        return day;
    }
}
