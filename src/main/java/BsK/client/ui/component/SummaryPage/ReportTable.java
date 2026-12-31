package BsK.client.ui.component.SummaryPage;

import BsK.client.ui.component.common.Theme;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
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
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

/** Sortable read-only table in the style of the dashboard. */
class ReportTable extends JScrollPane {

    /** The type decides the format: String, Integer (12.345), Long (12.345 đ), LocalDate or PlainNumber. */
    record Column(String title, Class<?> type, int width, Group group) {
        Column(String title, Class<?> type, int width) {
            this(title, type, width, null);
        }
    }

    /** Neighbouring columns that belong together. Their name stands in a bar above them, and all have its colour. */
    record Group(String name, Color color) {}

    private static final int GROUP_BAR = 30;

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
        boolean grouped = Arrays.stream(columns).anyMatch(c -> c.group() != null);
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
                    protected void paintComponent(Graphics g) {
                        super.paintComponent(g);
                        paintGroups((Graphics2D) g, this, columns);
                    }

                    @Override
                    protected TableCellRenderer createDefaultRenderer() { // numbers are to the right, so are their titles
                        TableCellRenderer renderer = super.createDefaultRenderer();
                        return (table, title, selected, focused, row, column) -> {
                            JLabel label = (JLabel) renderer.getTableCellRendererComponent(table, title, selected, focused, row, column);
                            boolean text = columns[table.convertColumnIndexToModel(column)].type() == String.class;
                            label.setHorizontalAlignment(text ? SwingConstants.LEFT : SwingConstants.RIGHT);
                            if (grouped) {
                                label.setBorder(BorderFactory.createEmptyBorder(GROUP_BAR + 4, 6, 4, 8));
                            }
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
            table.setDefaultRenderer(type, new ValueRenderer(columns));
        }
        for (int i = 0; i < columns.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(columns[i].width());
        }
        setViewportView(table);
        setBorder(BorderFactory.createEmptyBorder());
        getViewport().setBackground(Color.WHITE);
        if (grouped) { // the names of the groups stay in sight
            getHorizontalScrollBar().addAdjustmentListener(e -> table.getTableHeader().repaint());
        }
    }

    private static void paintGroups(Graphics2D g, JTableHeader header, Column[] columns) {
        for (int first = 0; first < columns.length; first++) {
            Group group = columns[first].group();
            if (group == null || first > 0 && group.equals(columns[first - 1].group())) {
                continue;
            }
            int last = first;
            while (last + 1 < columns.length && group.equals(columns[last + 1].group())) {
                last++;
            }
            Rectangle bar = header.getHeaderRect(first).union(header.getHeaderRect(last));
            g.setColor(group.color());
            g.fillRect(bar.x + 1, 0, bar.width - 2, GROUP_BAR);
            Rectangle seen = bar.intersection(header.getVisibleRect());
            Graphics2D text = (Graphics2D) g.create();
            text.clip(new Rectangle(bar.x, 0, bar.width, GROUP_BAR));
            text.setColor(Theme.textOn(group.color()));
            text.setFont(Theme.font(Font.BOLD, 15));
            FontMetrics metrics = text.getFontMetrics();
            BasicGraphicsUtils.drawString(header, text, group.name(), seen.x + 10,
                    (GROUP_BAR - metrics.getHeight()) / 2f + metrics.getAscent());
            text.dispose();
        }
    }

    void show(List<Object[]> rows) {
        model.setRowCount(0);
        rows.forEach(model::addRow);
    }

    private static final class ValueRenderer extends DefaultTableCellRenderer {
        private final Column[] columns;

        ValueRenderer(Column[] columns) {
            this.columns = columns;
        }

        private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused,
                                                       int row, int column) {
            Group group = columns[table.convertColumnIndexToModel(column)].group();
            setBackground(group == null ? null : Theme.tint(group.color()));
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
