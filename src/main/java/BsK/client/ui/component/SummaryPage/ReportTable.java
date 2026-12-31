package BsK.client.ui.component.SummaryPage;

import BsK.client.ui.component.common.Theme;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

/** Sortable read-only table in the style of the dashboard. */
class ReportTable extends JScrollPane {

    /** The type decides the format: String, Integer (12.345), Long (12.345 đ), LocalDate or PlainNumber. */
    record Column(String title, Class<?> type, int width) {}

    /** An ID or a year, shown without thousands separators. */
    record PlainNumber(int value) implements Comparable<PlainNumber> {
        @Override
        public int compareTo(PlainNumber other) {
            return Integer.compare(value, other.value);
        }

        @Override
        public String toString() {
            return String.valueOf(value);
        }
    }

    private final DefaultTableModel model;

    ReportTable(int sortedColumn, Column... columns) {
        this(sortedColumn, false, columns);
    }

    /** A wide table scrolls sideways if its columns do not fit; otherwise they get narrower. */
    ReportTable(int sortedColumn, boolean wide, Column... columns) {
        model = new DefaultTableModel(Arrays.stream(columns).map(Column::title).toArray(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return columns[column].type();
            }
        };
        JTable table = new JTable(model) {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return wide ? getPreferredSize().width < getParent().getWidth() : super.getScrollableTracksViewportWidth();
            }

            @Override
            protected JTableHeader createDefaultTableHeader() {
                return new JTableHeader(columnModel) {
                    @Override
                    public Dimension getPreferredSize() { // Swing only measures the first title
                        Dimension size = super.getPreferredSize();
                        for (Column column : columns) {
                            size.height = Math.max(size.height, getDefaultRenderer().getTableCellRendererComponent(
                                    getTable(), column.title(), false, false, -1, 0).getPreferredSize().height);
                        }
                        return size;
                    }

                    @Override
                    protected TableCellRenderer createDefaultRenderer() { // numbers are to the right, so are their titles
                        TableCellRenderer renderer = super.createDefaultRenderer();
                        return (table, title, selected, focused, row, column) -> {
                            JLabel label = (JLabel) renderer.getTableCellRendererComponent(table, title, selected, focused, row, column);
                            boolean text = columns[table.convertColumnIndexToModel(column)].type() == String.class;
                            label.setHorizontalAlignment(text ? SwingConstants.LEFT : SwingConstants.RIGHT);
                            return label;
                        };
                    }
                };
            }
        };
        table.setRowHeight(34);
        table.setFont(Theme.font(Font.BOLD, 15));
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 14));
        table.getTableHeader().setReorderingAllowed(false);
        table.setAutoCreateRowSorter(true);
        table.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(sortedColumn, SortOrder.DESCENDING)));
        for (Class<?> type : new Class<?>[] {Integer.class, Long.class, PlainNumber.class, LocalDate.class}) {
            table.setDefaultRenderer(type, new ValueRenderer());
        }
        for (int i = 0; i < columns.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(columns[i].width());
        }
        setViewportView(table);
        setBorder(BorderFactory.createEmptyBorder());
        getViewport().setBackground(Color.WHITE);
    }

    void show(List<Object[]> rows) {
        model.setRowCount(0);
        rows.forEach(model::addRow);
    }

    private static final class ValueRenderer extends DefaultTableCellRenderer {
        private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused,
                                                       int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setText(switch (value) {
                case null -> "";
                case Integer count -> Ui.number(count);
                case Long amount -> Ui.money(amount);
                case LocalDate day -> DAY.format(day);
                default -> value.toString();
            });
            setHorizontalAlignment(SwingConstants.RIGHT);
            return this;
        }
    }
}
