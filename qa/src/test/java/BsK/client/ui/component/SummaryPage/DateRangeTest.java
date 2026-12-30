package BsK.client.ui.component.SummaryPage;

import static org.junit.jupiter.api.Assertions.*;

import BsK.client.ui.component.SummaryPage.DateRange.Preset;
import BsK.common.packet.req.GetSummaryRequest.Grouping;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The periods of the report page. */
class DateRangeTest {

  private static final LocalDate TODAY = LocalDate.parse("2026-03-31"); // a Tuesday

  private static DateRange range(String first, String last) {
    return new DateRange(LocalDate.parse(first), LocalDate.parse(last));
  }

  @Test
  @DisplayName("named periods")
  void presets() {
    assertEquals(range("2026-03-31", "2026-03-31"), Preset.TODAY.on(TODAY));
    assertEquals(range("2026-03-30", "2026-04-05"), Preset.THIS_WEEK.on(TODAY));
    assertEquals(range("2026-03-23", "2026-03-29"), Preset.LAST_WEEK.on(TODAY));
    assertEquals(range("2026-03-25", "2026-03-31"), Preset.LAST_7_DAYS.on(TODAY));
    assertEquals(range("2026-02-01", "2026-02-28"), Preset.LAST_MONTH.on(TODAY));
    assertEquals(range("2026-01-01", "2026-03-31"), Preset.THIS_QUARTER.on(TODAY));
    assertEquals(range("2026-10-01", "2026-12-31"), Preset.THIS_QUARTER.on(LocalDate.parse("2026-12-28")));
    assertEquals(range("2026-01-01", "2026-12-31"), Preset.THIS_YEAR.on(TODAY));
    assertEquals(Preset.LAST_MONTH, range("2026-02-01", "2026-02-28").preset(TODAY));
    assertNull(range("2026-02-02", "2026-02-28").preset(TODAY));
  }

  @Test
  @DisplayName("stepping keeps whole months whole and other periods equally long")
  void step() {
    assertEquals(range("2026-02-01", "2026-02-28"), range("2026-03-01", "2026-03-31").step(-1));
    assertEquals(range("2026-03-01", "2026-03-31"), range("2026-02-01", "2026-02-28").step(1));
    assertEquals(range("2025-10-01", "2025-12-31"), range("2026-01-01", "2026-03-31").step(-1));
    assertEquals(range("2026-03-05", "2026-03-09"), range("2026-03-10", "2026-03-14").step(-1));
    assertEquals(DateRange.ALL, DateRange.ALL.step(1));
  }

  @Test
  @DisplayName("a running period is compared with the same number of days before")
  void previous() {
    LocalDate tenth = LocalDate.parse("2026-03-10");
    assertEquals(range("2026-02-01", "2026-02-10"), Preset.THIS_MONTH.on(tenth).previous(tenth));
    assertEquals(range("2026-02-01", "2026-02-28"), range("2026-03-01", "2026-03-31").previous(TODAY));
    assertEquals(range("2026-02-01", "2026-02-28"),
        range("2026-03-01", "2026-03-31").previous(LocalDate.parse("2026-03-30"))); // February is shorter
    assertEquals(range("2026-01-01", "2026-01-31"), range("2026-02-01", "2026-02-28").previous(TODAY));
  }

  @Test
  @DisplayName("chart columns are shifts, days or months, depending on the length")
  void grouping() {
    assertEquals(Grouping.SHIFT, range("2026-03-01", "2026-03-01").grouping());
    assertEquals(Grouping.DAY, range("2026-03-01", "2026-03-02").grouping());
    assertEquals(Grouping.DAY, range("2026-07-01", "2026-08-31").grouping());
    assertEquals(Grouping.MONTH, range("2026-01-01", "2026-03-31").grouping());
    assertEquals(Grouping.MONTH, DateRange.ALL.grouping());
  }

  @Test
  @DisplayName("a period starts and ends at midnight of the clinic")
  void moments() {
    DateRange march = range("2026-03-01", "2026-03-31");
    assertEquals(java.time.Instant.parse("2026-02-28T17:00:00Z").toEpochMilli(), march.firstMillis());
    assertEquals(java.time.Instant.parse("2026-03-31T17:00:00Z").toEpochMilli() - 1, march.lastMillis());
    assertEquals(march.lastMillis() + 1, march.step(1).firstMillis());
    assertEquals("01/03/2026 – 31/03/2026", march.text());
    assertEquals("05/03/2026", range("2026-03-05", "2026-03-05").text());
  }
}
