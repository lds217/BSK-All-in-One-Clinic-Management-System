package BsK.client.ui.component.common;

import java.awt.Color;
import java.awt.Component;
import java.text.DecimalFormat;
import java.text.ParseException;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.Border;
import javax.swing.event.TableModelEvent;
import javax.swing.table.TableModel;

/** Quantities and totals in the medicine and service windows, including numbers typed without pressing Enter. */
public final class PrescriptionInput {

    private PrescriptionInput() {
    }

    /** Price for the quantity, as text without decimals. A missing price counts as 0. */
    public static String total(int quantity, Object price) {
        String text = price == null ? "" : price.toString().trim();
        return String.format("%.0f", quantity * (text.isEmpty() ? 0 : Double.parseDouble(text)));
    }

    /** The amount as it is shown, like 320,000. Only for the screen: what is calculated with and saved is the plain number. */
    public static String amount(Object value) {
        String text = value == null ? "" : value.toString();
        try {
            return text.isBlank() ? "" : new DecimalFormat("#,##0.##").format(Double.parseDouble(text));
        } catch (NumberFormatException e) {
            return text;
        }
    }

    /**
     * The quantity column accepts only whole numbers from 1, and changing one updates the total of its row.
     * Rows whose quantity is not changed keep their total: it can be from before a price change.
     */
    public static void setUpQuantity(JTable table, int quantityColumn, int priceColumn, int totalColumn) {
        table.getColumnModel().getColumn(quantityColumn).setCellEditor(new QuantityEditor());
        TableModel model = table.getModel();
        model.addTableModelListener(e -> {
            if (e.getType() == TableModelEvent.UPDATE && e.getColumn() == quantityColumn) {
                int row = e.getFirstRow();
                int quantity = Integer.parseInt(model.getValueAt(row, quantityColumn).toString().trim());
                model.setValueAt(total(quantity, model.getValueAt(row, priceColumn)), row, totalColumn);
            }
        });
    }

    /** Takes over what is typed in the open table cell. False if it is not valid; the cell then stays open. */
    public static boolean finishEditing(JTable table) {
        return !table.isEditing() || table.getCellEditor().stopCellEditing();
    }

    /** Lets a number that is out of range stay visible when leaving the field, instead of silently undoing it. */
    public static void keepTypedText(JSpinner... spinners) {
        for (JSpinner spinner : spinners) {
            textField(spinner).setFocusLostBehavior(JFormattedTextField.COMMIT);
        }
    }

    /** Sets the number and removes anything else that was typed. */
    public static void set(JSpinner spinner, int value) {
        spinner.setValue(value);
        textField(spinner).setValue(value);
    }

    /** Takes over the typed number. Returns the message to show if it is not valid, otherwise null. */
    public static String commit(JSpinner spinner, String name) {
        try {
            JFormattedTextField field = textField(spinner);
            // A number set by the program, such as a medicine's usual dose, may be out of range.
            if (!field.getText().equals(field.getFormatter().valueToString(spinner.getValue()))) {
                spinner.commitEdit();
            }
            return null;
        } catch (ParseException e) {
            SpinnerNumberModel range = (SpinnerNumberModel) spinner.getModel();
            return name + " phải là số từ " + range.getMinimum() + " đến " + range.getMaximum() + ".";
        }
    }

    /** The frame of an open table cell. The space keeps the text about where it was. */
    static Border cellBorder(Color color) {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(color, 2), BorderFactory.createEmptyBorder(0, 6, 0, 2));
    }

    private static JFormattedTextField textField(JSpinner spinner) {
        return ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
    }

    private static final class QuantityEditor extends DefaultCellEditor {

        private String before;

        QuantityEditor() {
            super(new JTextField());
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean selected, int row, int column) {
            JTextField field = (JTextField) super.getTableCellEditorComponent(table, value, selected, row, column);
            field.setBorder(cellBorder(Theme.ACCENT));
            before = field.getText();
            return field;
        }

        @Override
        public boolean stopCellEditing() {
            JTextField field = (JTextField) getComponent();
            if (field.getText().trim().equals(before)) {
                cancelCellEditing(); // not changed, so the total must not change either
                return true;
            }
            try {
                int quantity = Integer.parseInt(field.getText().trim());
                if (quantity >= 1) {
                    field.setText(String.valueOf(quantity));
                    return super.stopCellEditing();
                }
            } catch (NumberFormatException e) {
                // Not a whole number: marked below.
            }
            field.setBorder(cellBorder(Theme.RED));
            return false;
        }
    }
}
