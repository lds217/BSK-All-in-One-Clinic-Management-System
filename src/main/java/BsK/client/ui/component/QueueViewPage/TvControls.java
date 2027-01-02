package BsK.client.ui.component.QueueViewPage;

import BsK.client.ui.component.common.Theme;
import BsK.common.packet.req.CallPatientRequest;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.util.RoomCalls;

import javax.swing.*;
import java.awt.*;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

/** Small window beside the program: switches the TV on and off, and calls ticket numbers into the rooms. */
class TvControls extends JDialog {
    /** A double click must not call two patients. */
    private static final int CALL_PAUSE_MS = 1000;

    private final JButton tvButton = Theme.icon(button("", Theme.TEAL), "monitor", 22);
    private final JButton fullScreenButton = button("", Theme.TEAL);
    private final JCheckBox sound = new JCheckBox("Đọc số bằng giọng nói");
    private final JSpinner number = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
    private int suggested = 1;

    private final List<JButton> callButtons = new ArrayList<>();
    private final JLabel[] roomLabels = new JLabel[TvQueue.ROOMS];
    private final JButton[] againButtons = new JButton[TvQueue.ROOMS];
    private final JButton[] freeButtons = new JButton[TvQueue.ROOMS];
    private final Timer callPause = new Timer(CALL_PAUSE_MS, e -> refresh());

    TvControls(Window app) {
        super(app, "Màn hình chờ TV", ModalityType.MODELESS);
        callPause.setRepeats(false);

        JPanel content = Theme.page(new BorderLayout(0, 12));
        content.add(tvPanel(app), BorderLayout.NORTH);
        content.add(callPanel(), BorderLayout.CENTER);
        setContentPane(content);

        refresh();
        pack();
        setResizable(false);
        setLocationRelativeTo(app);
    }

    private JPanel tvPanel(Window app) {
        tvButton.addActionListener(e -> TvQueue.toggleTv(app));

        JPanel panel = Theme.card(new JPanel(new GridBagLayout()), "Màn hình TV");
        panel.add(tvButton, at(0, 0, 2));
        fullScreenButton.addActionListener(e -> TvQueue.toggleFullScreen());
        panel.add(fullScreenButton, at(2, 0, 1));
        sound.setFont(Theme.font(Font.BOLD, 16));
        sound.setOpaque(false);
        sound.addActionListener(e -> TvQueue.setSoundOn(sound.isSelected()));
        panel.add(sound, at(0, 1, 3));
        return panel;
    }

    private JPanel callPanel() {
        JPanel panel = Theme.card(new JPanel(new GridBagLayout()), "Gọi số");

        panel.add(Theme.label("Số tiếp theo:", Font.BOLD, 18, Theme.INK), at(0, 0, 1));
        number.setFont(Theme.font(Font.BOLD, 34));
        ((JSpinner.DefaultEditor) number.getEditor()).getTextField().setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(number, at(1, 0, 2));

        JPanel callRow = Theme.transparent(new GridLayout(1, TvQueue.ROOMS, 10, 0));
        for (int i = 1; i <= TvQueue.ROOMS; i++) {
            int room = i;
            JButton call = Theme.iconAbove(button("Gọi vào Phòng " + room, Theme.ACCENT), "volume-2", 28);
            call.setPreferredSize(new Dimension(175, 86));
            call.addActionListener(e -> callNumber(room));
            callButtons.add(call);
            callRow.add(call);
        }
        panel.add(callRow, at(0, 1, 3));

        for (int i = 0; i < TvQueue.ROOMS; i++) {
            int room = i + 1;
            roomLabels[i] = Theme.label("", Font.BOLD, 18, Theme.INK);
            againButtons[i] = Theme.icon(button("Gọi lại", Theme.ACCENT), "volume-2", 22);
            againButtons[i].addActionListener(e -> callAgain(room));
            freeButtons[i] = Theme.icon(button("Phòng trống", Theme.GREEN), "check", 22);
            freeButtons[i].addActionListener(e -> TvQueue.send(RoomCalls.free(room)));
            roomLabels[i].setPreferredSize(againButtons[i].getPreferredSize()); // for three equal columns
            panel.add(roomLabels[i], at(0, 2 + i, 1));
            panel.add(againButtons[i], at(1, 2 + i, 1));
            panel.add(freeButtons[i], at(2, 2 + i, 1));
        }

        JButton startOver = Theme.icon(button("Bắt đầu lại từ số 1", Theme.GRAY), "refresh-cw", 22);
        startOver.addActionListener(e -> startOver());
        panel.add(startOver, at(0, 2 + TvQueue.ROOMS, 3));
        return panel;
    }

    private void callNumber(int room) {
        try {
            number.commitEdit(); // a number that was typed without pressing Enter
        } catch (ParseException e) {
            ((JSpinner.DefaultEditor) number.getEditor()).getTextField().setValue(number.getValue());
            Toolkit.getDefaultToolkit().beep();
            return;
        }
        int chosen = (Integer) number.getValue();
        if (chosen == suggested) {
            TvQueue.callNext(room);
        } else {
            TvQueue.call(RoomCalls.ticket(room, chosen));
        }
        number.setValue(suggested); // moves on when the call comes back from the server
        callPause.restart();
        refresh();
    }

    private void callAgain(int room) {
        CallPatientResponse call = TvQueue.inRoom(room);
        if (call != null) {
            TvQueue.send(new CallPatientRequest(room, call.getPatientId(), call.getQueueNumber(), call.getStatus()));
        }
    }

    private void startOver() {
        int answer = JOptionPane.showConfirmDialog(this, "Đánh dấu tất cả phòng trống và gọi lại từ số 1?",
                "Bắt đầu lại", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            TvQueue.send(RoomCalls.startOver());
        }
    }

    void refresh() {
        tvButton.setText(TvQueue.isTvOpen() ? "Tắt màn hình TV" : "Mở màn hình TV");
        fullScreenButton.setText(TvQueue.isFullScreen() ? "Thu nhỏ" : "Toàn màn hình");
        Theme.icon(fullScreenButton, TvQueue.isFullScreen() ? "minimize" : "maximize", 20);
        fullScreenButton.setEnabled(TvQueue.isTvOpen());
        sound.setSelected(TvQueue.isSoundOn());
        callButtons.forEach(button -> button.setEnabled(!callPause.isRunning()));
        for (int i = 0; i < TvQueue.ROOMS; i++) {
            CallPatientResponse call = TvQueue.inRoom(i + 1);
            roomLabels[i].setText("Phòng " + (i + 1) + ": " + (call == null ? "trống" : call.getQueueNumber()));
            againButtons[i].setEnabled(call != null);
            freeButtons[i].setEnabled(call != null);
        }
        // Another room may call while a number is being typed here: that number stays
        JTextField typed = ((JSpinner.DefaultEditor) number.getEditor()).getTextField();
        boolean untouched = typed.getText().trim().equals(String.valueOf(suggested));
        suggested = Math.min(999, TvQueue.nextNumber());
        if (untouched) {
            number.setValue(suggested);
        }
    }

    /** A place in one of the rows, which all have three columns. */
    private static GridBagConstraints at(int column, int row, int width) {
        return new GridBagConstraints(column, row, width, 1, 1, 0, GridBagConstraints.CENTER, GridBagConstraints.HORIZONTAL,
                new Insets(row == 0 ? 0 : 10, column == 0 ? 0 : 10, 0, 0), 0, 0);
    }

    private static JButton button(String text, Color color) {
        JButton button = Theme.button(text, color);
        button.setFont(Theme.font(Font.BOLD, 16));
        button.setPreferredSize(new Dimension(165, 46));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
