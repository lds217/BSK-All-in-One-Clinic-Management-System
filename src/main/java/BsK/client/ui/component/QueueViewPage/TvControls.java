package BsK.client.ui.component.QueueViewPage;

import BsK.common.packet.req.CallPatientRequest;
import BsK.common.packet.res.CallPatientResponse;
import BsK.common.util.RoomCalls;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

/** Small window beside the program: switches the TV on and off, and calls ticket numbers into the rooms. */
class TvControls extends JDialog {
    private static final Color TEAL = new Color(0, 150, 136);
    private static final Color BLUE = new Color(33, 150, 243);
    private static final Color GREEN = new Color(46, 204, 113);
    private static final Color GRAY = new Color(120, 120, 120);
    /** A double click must not call two patients. */
    private static final int CALL_PAUSE_MS = 1000;

    private final JButton tvButton = button("", TEAL);
    private final JCheckBox sound = new JCheckBox("Đọc số bằng giọng nói", TvQueue.isSoundOn());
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

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        content.add(tvPanel(app));
        content.add(Box.createVerticalStrut(8));
        content.add(callPanel());
        setContentPane(content);

        refresh();
        pack();
        setResizable(false);
        setLocationRelativeTo(app);
    }

    private JPanel tvPanel(Window app) {
        tvButton.addActionListener(e -> TvQueue.toggleTv(app));

        JPanel panel = section("Màn hình TV");
        GridBagConstraints c = constraints();
        panel.add(tvButton, c);

        sound.setFont(new Font("Arial", Font.BOLD, 14));
        sound.setFocusPainted(false);
        sound.addActionListener(e -> TvQueue.setSoundOn(sound.isSelected()));
        c.gridy = 1;
        panel.add(sound, c);
        return panel;
    }

    private JPanel callPanel() {
        JPanel panel = section("Gọi số");
        GridBagConstraints c = constraints();

        JLabel nextLabel = new JLabel("Số tiếp theo:", SwingConstants.RIGHT);
        nextLabel.setFont(new Font("Arial", Font.BOLD, 16));
        panel.add(nextLabel, c);
        number.setFont(new Font("Arial", Font.BOLD, 34));
        ((JSpinner.DefaultEditor) number.getEditor()).getTextField().setHorizontalAlignment(SwingConstants.CENTER);
        c.gridx = 1;
        c.gridwidth = 2;
        panel.add(number, c);

        c.gridy = 1;
        c.gridx = 0;
        c.gridwidth = 3;
        JPanel callRow = new JPanel(new GridLayout(1, TvQueue.ROOMS, 10, 0));
        for (int i = 1; i <= TvQueue.ROOMS; i++) {
            int room = i;
            JButton call = button("Gọi vào Phòng " + room, BLUE);
            call.setFont(new Font("Arial", Font.BOLD, 16));
            call.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
            call.addActionListener(e -> callNumber(room));
            callButtons.add(call);
            callRow.add(call);
        }
        panel.add(callRow, c);

        c.gridwidth = 1;
        for (int i = 0; i < TvQueue.ROOMS; i++) {
            int room = i + 1;
            roomLabels[i] = new JLabel();
            roomLabels[i].setFont(new Font("Arial", Font.BOLD, 16));
            againButtons[i] = button("Gọi lại", BLUE);
            againButtons[i].addActionListener(e -> callAgain(room));
            freeButtons[i] = button("Phòng trống", GREEN);
            freeButtons[i].addActionListener(e -> TvQueue.send(RoomCalls.free(room)));
            c.gridy = 2 + i;
            c.gridx = 0;
            panel.add(roomLabels[i], c);
            c.gridx = 1;
            panel.add(againButtons[i], c);
            c.gridx = 2;
            panel.add(freeButtons[i], c);
        }

        JButton startOver = button("Bắt đầu lại từ số 1", GRAY);
        startOver.addActionListener(e -> startOver());
        c.gridx = 0;
        c.gridy++;
        c.gridwidth = 3;
        panel.add(startOver, c);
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

    private static JPanel section(String title) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), title,
                TitledBorder.LEADING, TitledBorder.TOP, new Font("Arial", Font.BOLD, 14), new Color(50, 50, 50)));
        return panel;
    }

    private static GridBagConstraints constraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 8, 5, 8);
        return c;
    }

    private static JButton button(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
