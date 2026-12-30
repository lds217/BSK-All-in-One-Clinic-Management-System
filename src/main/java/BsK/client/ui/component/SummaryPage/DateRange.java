package BsK.client.ui.component.SummaryPage;

import BsK.common.packet.req.GetSummaryRequest.Grouping;
import BsK.common.util.date.DateUtils;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

/** A period of whole days, both days included. {@link #ALL} has no days. */
public record DateRange(LocalDate first, LocalDate last) {

    public static final DateRange ALL = new DateRange(null, null);
    private static final int MAX_DAY_COLUMNS = 62;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** The periods offered by name. A running week, month, quarter or year goes to its last day. */
    enum Preset {
        TODAY("Hôm nay"), YESTERDAY("Hôm qua"), THIS_WEEK("Tuần này"), LAST_WEEK("Tuần trước"),
        LAST_7_DAYS("7 ngày qua"), THIS_MONTH("Tháng này"), LAST_MONTH("Tháng trước"), LAST_30_DAYS("30 ngày qua"),
        THIS_QUARTER("Quý này"), THIS_YEAR("Năm nay"), ALL_TIME("Tất cả");

        final String title;

        Preset(String title) {
            this.title = title;
        }

        DateRange on(LocalDate today) {
            LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            LocalDate month = today.withDayOfMonth(1);
            LocalDate quarter = month.minusMonths((today.getMonthValue() - 1) % 3);
            return switch (this) {
                case TODAY -> new DateRange(today, today);
                case YESTERDAY -> new DateRange(today.minusDays(1), today.minusDays(1));
                case THIS_WEEK -> new DateRange(monday, monday.plusDays(6));
                case LAST_WEEK -> new DateRange(monday.minusDays(7), monday.minusDays(1));
                case LAST_7_DAYS -> new DateRange(today.minusDays(6), today);
                case THIS_MONTH -> months(month, 1);
                case LAST_MONTH -> months(month.minusMonths(1), 1);
                case LAST_30_DAYS -> new DateRange(today.minusDays(29), today);
                case THIS_QUARTER -> months(quarter, 3);
                case THIS_YEAR -> months(today.withDayOfYear(1), 12);
                case ALL_TIME -> ALL;
            };
        }
    }

    private static DateRange months(LocalDate first, int count) {
        return new DateRange(first, first.plusMonths(count).minusDays(1));
    }

    public boolean isAll() {
        return first == null;
    }

    /** The first moment of the period at the clinic. */
    public long firstMillis() {
        return millis(first);
    }

    /** The last moment of the period at the clinic. */
    public long lastMillis() {
        return millis(last.plusDays(1)) - 1;
    }

    private static long millis(LocalDate day) {
        return day.atStartOfDay(DateUtils.VIETNAM_ZONE).toInstant().toEpochMilli();
    }

    String text() {
        return isAll() ? "Toàn bộ thời gian"
                : days() == 1 ? DAY.format(first) : DAY.format(first) + " – " + DAY.format(last);
    }

    int days() {
        return (int) ChronoUnit.DAYS.between(first, last) + 1;
    }

    /** The period of the same length before (-1) or after (1) this one. Whole months stay whole months. */
    DateRange step(int direction) {
        if (isAll()) {
            return this;
        }
        if (first.getDayOfMonth() == 1 && last.equals(YearMonth.from(last).atEndOfMonth())) {
            int count = (int) ChronoUnit.MONTHS.between(first, last.plusDays(1));
            return months(first.plusMonths((long) direction * count), count);
        }
        return new DateRange(first.plusDays((long) direction * days()), last.plusDays((long) direction * days()));
    }

    /**
     * The period before this one, for comparison. While this period is still running, only as many days as
     * have passed, because ten days of this month cannot be compared with all of last month.
     */
    DateRange previous(LocalDate today) {
        DateRange previous = step(-1);
        if (isAll() || today.isBefore(first) || !today.isBefore(last)) {
            return previous;
        }
        LocalDate sameDay = previous.first.plusDays(ChronoUnit.DAYS.between(first, today));
        return new DateRange(previous.first, sameDay.isBefore(previous.last) ? sameDay : previous.last);
    }

    Grouping grouping() {
        return isAll() || days() > MAX_DAY_COLUMNS ? Grouping.MONTH : days() == 1 ? Grouping.SHIFT : Grouping.DAY;
    }

    /** The name of this period as of today, or null. */
    Preset preset(LocalDate today) {
        for (Preset preset : Preset.values()) {
            if (preset.on(today).equals(this)) {
                return preset;
            }
        }
        return null;
    }
}
