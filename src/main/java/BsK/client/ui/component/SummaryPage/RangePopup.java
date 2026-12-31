package BsK.client.ui.component.SummaryPage;

import BsK.client.ui.component.common.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

/** Date range picker: named periods on the left; two months to click the first and the last day on the right. */
class RangePopup extends JPopupMenu {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LocalDate today;
    private final Consumer<DateRange> onPick;
    private final JLabel hint = Theme.label("Bấm ngày bắt đầu, rồi bấm ngày kết thúc.", Font.PLAIN, 15, Theme.INK);
    private final MonthGrid left = new MonthGrid();
    private final MonthGrid right = new MonthGrid();
    private YearMonth leftMonth;
    private DateRange shown;
    private LocalDate start; // first day clicked, while the second is still missing
    private LocalDate hovered;

    RangePopup(DateRange current, LocalDate today, Consumer<DateRange> onPick) {
        this.today = today;
        this.onPick = onPick;
        this.shown = current;
        leftMonth = current.isAll() ? YearMonth.from(today).minusMonths(1) : YearMonth.from(current.first());

        JPanel presets = Theme.transparent(new GridLayout(0, 1, 0, 4));
        DateRange.Preset selected = current.preset(today);
        for (DateRange.Preset preset : DateRange.Preset.values()) {
            JButton button = Ui.choice(preset.title);
            button.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));
            Ui.setSelected(button, preset == selected);
            button.addActionListener(e -> pick(preset.on(today)));
            presets.add(button);
        }

        JPanel months = Theme.transparent(new FlowLayout(FlowLayout.CENTER, 16, 0));
        months.add(left);
        months.add(right);
        JPanel navigation = Theme.transparent(new BorderLayout());
        navigation.add(arrows("«", -12, "‹", -1), BorderLayout.WEST);
        navigation.add(arrows("›", 1, "»", 12), BorderLayout.EAST);
        JPanel hintRow = Theme.transparent(new FlowLayout());
        hintRow.add(hint);
        JPanel calendar = Theme.transparent(new BorderLayout(0, 6));
        calendar.add(navigation, BorderLayout.NORTH);
        calendar.add(months, BorderLayout.CENTER);
        calendar.add(hintRow, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(14, 0));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));
        content.add(presets, BorderLayout.WEST);
        content.add(calendar, BorderLayout.CENTER);
        add(content);
        showMonths(0);
    }

    private JPanel arrows(String first, int firstStep, String second, int secondStep) {
        JPanel panel = Theme.transparent(new FlowLayout(FlowLayout.CENTER, 4, 0));
        JButton a = Ui.choice(first);
        a.addActionListener(e -> showMonths(firstStep));
        JButton b = Ui.choice(second);
        b.addActionListener(e -> showMonths(secondStep));
        panel.add(a);
        panel.add(b);
        return panel;
    }

    private void showMonths(int step) {
        leftMonth = leftMonth.plusMonths(step);
        left.month = leftMonth;
        right.month = leftMonth.plusMonths(1);
        repaint();
    }

    private void pick(DateRange range) {
        setVisible(false);
        onPick.accept(range);
    }

    private void click(LocalDate day) {
        if (start == null) {
            start = day;
            hovered = day;
            hint.setText("Từ " + DAY.format(day) + " – bấm ngày kết thúc.");
            repaint();
        } else {
            pick(between(start, day));
        }
    }

    private static DateRange between(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? new DateRange(b, a) : new DateRange(a, b);
    }

    /** The days of one month, Monday to Sunday. */
    private final class MonthGrid extends JComponent {
        private static final int CELL_WIDTH = 42;
        private static final int CELL_HEIGHT = 36;
        private static final int HEADER = 60;
        private static final String[] WEEKDAYS = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

        private YearMonth month;

        MonthGrid() {
            setPreferredSize(new Dimension(7 * CELL_WIDTH, HEADER + 6 * CELL_HEIGHT));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    LocalDate day = dayAt(e);
                    if (day != null) {
                        click(day);
                    }
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    LocalDate day = dayAt(e);
                    if (start != null && day != null && !day.equals(hovered)) {
                        hovered = day;
                        RangePopup.this.repaint();
                    }
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        private int offset() {
            return month.atDay(1).getDayOfWeek().getValue() - 1;
        }

        private LocalDate dayAt(MouseEvent e) {
            if (e.getX() < 0 || e.getX() >= 7 * CELL_WIDTH || e.getY() < HEADER) {
                return null;
            }
            int day = (e.getY() - HEADER) / CELL_HEIGHT * 7 + e.getX() / CELL_WIDTH - offset() + 1;
            return month.isValidDay(day) ? month.atDay(day) : null;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Theme.INK);
            g.setFont(Theme.font(Font.BOLD, 16));
            centered(g, "Tháng " + DateTimeFormatter.ofPattern("MM/yyyy").format(month), 7 * CELL_WIDTH / 2, 18);
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.MUTED);
            for (int i = 0; i < 7; i++) {
                centered(g, WEEKDAYS[i], i * CELL_WIDTH + CELL_WIDTH / 2, 48);
            }

            DateRange marked = start == null ? shown : between(start, hovered);
            g.setFont(Theme.font(Font.PLAIN, 15));
            for (int d = 1; d <= month.lengthOfMonth(); d++) {
                LocalDate day = month.atDay(d);
                int cell = offset() + d - 1;
                int x = cell % 7 * CELL_WIDTH;
                int y = HEADER + cell / 7 * CELL_HEIGHT;
                boolean inside = !marked.isAll() && !day.isBefore(marked.first()) && !day.isAfter(marked.last());
                boolean end = inside && (day.equals(marked.first()) || day.equals(marked.last()));
                if (inside) {
                    g.setColor(end ? Theme.ACCENT : Theme.SELECTED);
                    g.fillRoundRect(x + 1, y + 1, CELL_WIDTH - 2, CELL_HEIGHT - 2, 8, 8);
                }
                if (day.equals(today)) {
                    g.setColor(Theme.ACCENT);
                    g.drawRoundRect(x + 1, y + 1, CELL_WIDTH - 3, CELL_HEIGHT - 3, 8, 8);
                }
                g.setColor(end ? Color.WHITE : Theme.INK);
                centered(g, String.valueOf(d), x + CELL_WIDTH / 2, y + CELL_HEIGHT / 2 + 5);
            }
            g.dispose();
        }

        private static void centered(Graphics2D g, String text, int middle, int y) {
            g.drawString(text, middle - g.getFontMetrics().stringWidth(text) / 2, y);
        }
    }
}
