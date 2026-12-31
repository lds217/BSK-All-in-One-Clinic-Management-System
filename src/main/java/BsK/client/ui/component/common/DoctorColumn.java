package BsK.client.ui.component.common;

import javax.swing.JTable;
import javax.swing.table.TableColumn;

/** The column with the names of the doctors: many of them only differ at the end, so that must not be cut off. */
public final class DoctorColumn {
    private static final double LARGEST_SHARE = 0.32; // of the table, or there would be too little for the rest

    private DoctorColumn() {
    }

    /** Makes room for the longest name in the table. To be called when the rows have changed. */
    public static void fit(JTable table, int modelColumn) {
        int column = table.convertColumnIndexToView(modelColumn);
        int width = 0;
        for (int row = 0; row < table.getRowCount(); row++) {
            width = Math.max(width, table.prepareRenderer(table.getCellRenderer(row, column), row, column).getPreferredSize().width);
        }
        if (table.getParent() != null && table.getParent().getWidth() > 0) {
            width = Math.min(width, (int) (table.getParent().getWidth() * LARGEST_SHARE));
        }
        TableColumn doctor = table.getColumnModel().getColumn(column);
        doctor.setMinWidth(Math.max(60, width));
    }
}
