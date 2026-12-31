package BsK.client.ui.component.SummaryPage;

import BsK.client.ui.component.SummaryPage.DateRange.Preset;
import BsK.client.ui.component.common.Theme;
import BsK.common.util.date.DateUtils;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JPanel;

/** Buttons to choose a period: the usual ones by name, any other from {@link RangePopup}, or one step back or forward. */
public class RangeBar extends JPanel {

    private static final Preset[] QUICK = {Preset.TODAY, Preset.THIS_WEEK, Preset.THIS_MONTH, Preset.ALL_TIME};

    private final Map<Preset, JButton> quickButtons = new EnumMap<>(Preset.class);
    private final JButton rangeButton = Theme.icon(Ui.choice(""), "calendar", 20);
    private final JButton previousButton = Ui.iconChoice("chevron-left");
    private final JButton nextButton = Ui.iconChoice("chevron-right");
    private final Consumer<DateRange> onPick;
    private DateRange range;

    /** @param align FlowLayout.LEFT or FlowLayout.RIGHT */
    public RangeBar(int align, DateRange range, Consumer<DateRange> onPick) {
        super(new FlowLayout(align, 8, 8));
        this.onPick = onPick;
        setOpaque(false);
        for (Preset preset : QUICK) {
            JButton button = Ui.choice(preset.title);
            button.addActionListener(e -> pick(preset.on(today())));
            quickButtons.put(preset, button);
            add(button);
        }
        add(Box.createHorizontalStrut(6));
        add(previousButton);
        add(rangeButton);
        add(nextButton);

        previousButton.setToolTipText("Kỳ trước");
        nextButton.setToolTipText("Kỳ sau");
        rangeButton.setToolTipText("Chọn khoảng thời gian khác");
        previousButton.addActionListener(e -> pick(this.range.step(-1)));
        nextButton.addActionListener(e -> pick(this.range.step(1)));
        rangeButton.addActionListener(e -> {
            RangePopup popup = new RangePopup(this.range, today(), this::pick);
            int x = align == FlowLayout.LEFT ? 0 : rangeButton.getWidth() - popup.getPreferredSize().width;
            popup.show(rangeButton, x, rangeButton.getHeight() + 4);
        });
        setRange(range);
    }

    static LocalDate today() {
        return LocalDate.now(DateUtils.VIETNAM_ZONE);
    }

    public DateRange getRange() {
        return range;
    }

    /** Only shows the period; nobody is told. */
    public final void setRange(DateRange range) {
        this.range = range;
        Preset preset = range.preset(today());
        quickButtons.forEach((p, button) -> Ui.setSelected(button, p == preset));
        boolean quick = preset != null && quickButtons.containsKey(preset);
        Ui.setSelected(rangeButton, !quick);
        rangeButton.setText(quick ? "Chọn ngày khác..." : (preset == null ? "" : preset.title + ": ") + range.text());
        previousButton.setVisible(!range.isAll());
        nextButton.setVisible(!range.isAll());
    }

    private void pick(DateRange range) {
        setRange(range);
        onPick.accept(range);
    }
}
