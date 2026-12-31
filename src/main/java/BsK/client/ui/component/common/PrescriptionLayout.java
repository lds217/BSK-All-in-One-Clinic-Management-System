package BsK.client.ui.component.common;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.event.TableModelEvent;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;
import javax.swing.text.View;

/**
 * The look that the medicine window and the service window share: on the left the form for one item, on the right the
 * table of what was chosen.
 */
public final class PrescriptionLayout {
    private static final int GAP = Theme.isLowScreen() ? 10 : 12;
    private static final int BUTTON_HEIGHT = Theme.isLowScreen() ? 42 : 48;
    private static final int NAME_WIDTH = 100; // the longest name of a field, so that all fields start at the same place

    private PrescriptionLayout() {
    }

    // ----- The form -----

    /** A card for fields with their names in front of them. */
    public static JPanel card(String title) {
        GridBagLayout columns = new GridBagLayout();
        columns.columnWidths = new int[] {NAME_WIDTH};
        return Theme.card(new JPanel(columns), title);
    }

    /** Puts the name into this column and the field into the next one or more. */
    public static void addField(JPanel card, int row, int column, int width, String name, JComponent field) {
        boolean severalLines = field instanceof JScrollPane;
        boolean oneLine = field instanceof JTextField || field instanceof JSpinner || field instanceof JComboBox;
        int space = row == 0 ? 0 : GAP - 2;
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = column;
        cell.gridy = row;
        cell.anchor = severalLines ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        cell.insets = new Insets(severalLines ? space + 6 : space, column == 0 ? 0 : 12, 0, 8);
        card.add(Theme.fieldLabel(name), cell);

        if (oneLine) {
            Dimension size = field.getPreferredSize();
            field.setPreferredSize(new Dimension(size.width, Math.max(size.height, Theme.fieldHeight())));
        }
        if (field instanceof JSpinner spinner) {
            keepFocus(spinner);
        }
        cell.gridx = column + 1;
        cell.gridwidth = width;
        cell.weightx = 1;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.insets = new Insets(space, 0, 0, 0);
        card.add(field, cell);
    }

    /**
     * FlatLaf would pass the focus on to the number at once. But people press Tab for that, as they always had to. That Tab
     * would now leave the field, and the quantity they type after it would be lost.
     */
    private static void keepFocus(JSpinner spinner) {
        for (FocusListener listener : spinner.getFocusListeners()) {
            spinner.removeFocusListener(listener);
        }
        spinner.addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                spinner.repaint(); // the frame shows the focus
            }

            @Override
            public void focusLost(FocusEvent e) {
                spinner.repaint();
            }
        });
    }

    public static JTextArea textArea(int rows) {
        JTextArea area = new JTextArea(rows, 10);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    /** Shows the amounts of these columns below each other, so that they are easy to compare. */
    public static void showAmounts(JTable table, int... columns) {
        for (int i : columns) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setCellRenderer(new Amount());
            TableCellRenderer heading = new JTableHeader().getDefaultRenderer(); // its own, because the other headings stay on the left
            ((JLabel) heading).setHorizontalAlignment(SwingConstants.RIGHT);
            column.setHeaderRenderer(heading);
        }
    }

    /** A field for an amount that the program fills in. */
    public static JTextField amountField() {
        JTextField field = new JTextField(6);
        field.setEditable(false);
        JLabel currency = Theme.label("VNĐ", Font.PLAIN, 14, Theme.MUTED);
        currency.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        field.putClientProperty("JTextField.trailingComponent", currency);
        return field;
    }

    /** The same for the most important amount. */
    public static JTextField totalField() {
        JTextField field = amountField();
        field.setFont(Theme.font(Font.BOLD, 20));
        field.setForeground(Theme.RED);
        return field;
    }

    /** The list that opens below the name field. */
    public static JPopupMenu suggestionPopup(JTable suggestions) {
        JScrollPane scroll = new JScrollPane(suggestions);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        JPopupMenu popup = new JPopupMenu();
        popup.setLayout(new BorderLayout());
        popup.setBorder(BorderFactory.createLineBorder(Theme.FIELD_LINE));
        popup.add(scroll, BorderLayout.CENTER);
        popup.setFocusable(false);
        return popup;
    }

    // ----- The table -----

    /**
     * The table of what was chosen. The widths are those of the texts. The columns of long texts get what is left over,
     * and their texts go on in the next line, so that names and notes can always be read to the end.
     */
    public static JTable table(TableModel model, int[] widths, int... longTexts) {
        JTable table = new ChosenTable(model);
        table.putClientProperty("FlatLaf.style", Map.of("cellFocusColor", Theme.ACCENT)); // shows where typing goes
        Insets margins = UIManager.getInsets("Table.cellMargins");
        for (int i = 0; i < widths.length; i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            int width = widths[i] + margins.left + margins.right;
            column.setPreferredWidth(width);
            column.setMinWidth(width);
            column.setMaxWidth(2 * width);
        }
        for (int i : longTexts) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setMinWidth(column.getPreferredWidth() / 2);
            column.setMaxWidth(Integer.MAX_VALUE);
            column.setCellRenderer(new LongText());
        }
        return table;
    }

    private static final class ChosenTable extends JTable {

        ChosenTable(TableModel model) {
            super(model);
        }

        @Override
        public void tableChanged(TableModelEvent e) {
            super.tableChanged(e);
            revalidate(); // the row may need another height
        }

        /** Makes every row as high as its longest text needs. */
        @Override
        public void doLayout() {
            super.doLayout();
            for (int row = 0; row < getRowCount(); row++) {
                int height = getRowHeight();
                for (int column = 0; column < getColumnCount(); column++) {
                    Component cell = prepareRenderer(getCellRenderer(row, column), row, column);
                    cell.setSize(getColumnModel().getColumn(column).getWidth(), height);
                    height = Math.max(height, cell.getPreferredSize().height + 8);
                }
                if (height != getRowHeight(row)) {
                    setRowHeight(row, height);
                }
            }
        }

        /** A small window gets a scroll bar instead of amounts that are cut off. */
        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getMinimumSize().width <= getParent().getWidth();
        }

        @Override
        public Component prepareEditor(TableCellEditor editor, int row, int column) {
            JComponent field = (JComponent) super.prepareEditor(editor, row, column);
            field.setBorder(PrescriptionInput.cellBorder(Theme.ACCENT));
            return field;
        }
    }

    private static final class Amount extends DefaultTableCellRenderer {

        Amount() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        protected void setValue(Object value) {
            setText(PrescriptionInput.amount(value));
        }
    }

    /** A text on as many lines as it needs. */
    private static final class LongText extends DefaultTableCellRenderer {

        @Override
        protected void setValue(Object value) {
            String text = value == null ? "" : value.toString();
            setText("<html>" + text.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>"));
        }

        @Override
        public void setBounds(int x, int y, int width, int height) {
            super.setBounds(x, y, width, height);
            Insets insets = getInsets();
            if (width > insets.left + insets.right) {
                ((View) getClientProperty(BasicHTML.propertyKey)).setSize(width - insets.left - insets.right, 0); // sets its height too
            }
        }
    }

    // ----- The window -----

    /** The cards one below the other and, always in sight below them, the button that adds the item to the table. */
    public static JPanel form(JButton add, JPanel... cards) {
        JPanel column = Theme.transparent(new GridBagLayout());
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = 0;
        cell.weightx = 1;
        cell.fill = GridBagConstraints.BOTH;
        for (int i = 0; i < cards.length; i++) {
            cell.weighty = i == cards.length - 1 ? 1 : 0; // the note gets the height that is left over
            column.add(cards[i], cell);
            cell.insets = new Insets(GAP, 0, 0, 0);
        }
        JScrollPane scroll = Theme.scroll(column);
        scroll.setViewportBorder(null); // the cards are as wide as the button

        add.setPreferredSize(new Dimension(0, BUTTON_HEIGHT));
        JPanel form = Theme.transparent(new BorderLayout(0, GAP));
        form.add(scroll, BorderLayout.CENTER);
        form.add(add, BorderLayout.SOUTH);
        form.setPreferredSize(new Dimension(Theme.isNarrowScreen() ? 424 : 500, 0));
        form.setMinimumSize(form.getPreferredSize());
        return form;
    }

    /** The card with the table, and below it the buttons that close the window. */
    public static JPanel chosen(String title, JTable table, JButton remove, JButton save, JButton cancel) {
        JPanel card = Theme.card(new JPanel(new BorderLayout(0, GAP)), title);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        card.add(right(remove), BorderLayout.SOUTH);

        save.setPreferredSize(new Dimension(150, BUTTON_HEIGHT));
        JPanel chosen = Theme.transparent(new BorderLayout(0, GAP));
        chosen.add(card, BorderLayout.CENTER);
        chosen.add(right(save, cancel), BorderLayout.SOUTH);
        return chosen;
    }

    private static JPanel right(JButton... buttons) {
        JPanel row = Theme.transparent(new GridLayout(1, 0, GAP, 0));
        for (JButton button : buttons) {
            row.add(button);
        }
        JPanel right = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.add(row);
        return right;
    }

    /** What the window is filled with. The form keeps its width, and the table gets the rest. */
    public static JPanel page(JPanel form, JPanel chosen) {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, form, chosen);
        split.setOpaque(false);
        split.setBorder(null);
        JPanel page = Theme.page(new BorderLayout());
        page.add(split, BorderLayout.CENTER);
        return page;
    }
}
