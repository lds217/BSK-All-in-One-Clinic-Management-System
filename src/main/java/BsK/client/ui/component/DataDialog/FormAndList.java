package BsK.client.ui.component.DataDialog;

import BsK.client.ui.component.common.Theme;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;

/** The look that the tabs for medicines, services, users and doctors share: a form on the left, a list on the right. */
final class FormAndList {
    private static final int FORM_WIDTH = 550;
    private static final int NAME_WIDTH = 124;

    private FormAndList() {
    }

    /** The card for the fields of one item. */
    static JPanel form(String title) {
        JPanel form = Theme.card(new JPanel(new GridBagLayout()), title);
        form.setPreferredSize(new Dimension(FORM_WIDTH, 0));
        return form;
    }

    /** Adds a field with its name in front of it, below the fields already there. */
    static void addField(JPanel form, String name, JComponent field) {
        JLabel label = Theme.fieldLabel(name);
        label.setPreferredSize(new Dimension(NAME_WIDTH, label.getPreferredSize().height));
        boolean severalLines = field instanceof JScrollPane;
        GridBagConstraints cell = new GridBagConstraints();
        cell.anchor = severalLines ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        cell.insets = new Insets(severalLines ? 10 : 4, 0, 4, 0);
        form.add(label, cell);
        cell.insets = new Insets(4, 0, 4, 0);
        cell.weightx = 1;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.gridwidth = GridBagConstraints.REMAINDER;
        form.add(field, cell);
    }

    static JButton addButton() {
        return Theme.icon(Theme.button("Thêm mới", Theme.GREEN), "plus", 20);
    }

    static JButton editButton() {
        return Theme.icon(Theme.button("Chỉnh sửa", Theme.ORANGE), "edit-3", 20);
    }

    static JButton clearButton() {
        return Theme.icon(Theme.plainButton("Làm mới"), "refresh-cw", 20);
    }

    /** Adds the last part of the form: the check boxes in line with the fields, and the buttons below them. */
    static void addButtons(JPanel form, JButton add, JButton edit, JButton clear, JCheckBox... boxes) {
        JPanel boxRow = Theme.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        boxRow.setBorder(BorderFactory.createEmptyBorder(6, NAME_WIDTH, 14, 0));
        for (JCheckBox box : boxes) {
            boxRow.add(box);
            box.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 24));
        }
        JPanel buttonRow = Theme.transparent(new GridLayout(1, 3, 10, 0));
        buttonRow.setPreferredSize(new Dimension(0, 46));
        buttonRow.add(add);
        buttonRow.add(edit);
        buttonRow.add(clear);

        JPanel buttonPanel = Theme.transparent(new BorderLayout());
        buttonPanel.add(boxRow, BorderLayout.NORTH);
        buttonPanel.add(buttonRow, BorderLayout.CENTER);
        GridBagConstraints rest = new GridBagConstraints();
        rest.gridwidth = GridBagConstraints.REMAINDER;
        rest.fill = GridBagConstraints.HORIZONTAL;
        rest.anchor = GridBagConstraints.NORTH;
        rest.weighty = 1; // keeps everything at the top
        form.add(buttonPanel, rest);
    }

    /** The card with all items and the field that searches them. */
    static JPanel list(String title, String searchName, JTextField searchField, String hint, JTable table) {
        JPanel searchPanel = Theme.transparent(new BorderLayout(10, 0));
        searchPanel.add(Theme.fieldLabel(searchName), BorderLayout.WEST);
        searchPanel.add(Theme.search(searchField, hint), BorderLayout.CENTER);
        JPanel list = Theme.card(new JPanel(new BorderLayout(0, 10)), title);
        list.add(searchPanel, BorderLayout.NORTH);
        list.add(new JScrollPane(table), BorderLayout.CENTER);
        return list;
    }

    /** Sets the widths of the columns. The last one is the status, which gets its colour. */
    static void setColumns(JTable table, int... widths) {
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(widths.length - 1).setCellRenderer(new StatusRenderer());
    }

    private static final class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setFont(Theme.font(Font.BOLD, 15));
            setForeground("Đã ẩn".equals(value) ? Theme.MUTED : Theme.GREEN);
            return this;
        }
    }
}
