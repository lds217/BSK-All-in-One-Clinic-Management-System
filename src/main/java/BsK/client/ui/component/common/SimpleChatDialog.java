package BsK.client.ui.component.common;

import BsK.client.LocalStorage;
import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.common.packet.req.SimpleMessageRequest;
import BsK.common.packet.res.SimpleMessageResponse;
import BsK.common.util.network.NetworkUtil;
import BsK.common.util.date.DateUtils; // Added import

import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class SimpleChatDialog extends JDialog {

    private JTextArea chatArea;
    private JTextField messageField;
    private JButton sendButton;
    private final NavBar navBar; // <-- MODIFIED: This field is now used

    // Listener for incoming chat messages
    private final ResponseListener<SimpleMessageResponse> messageListener = this::handleNewMessage;

    // --- MODIFIED CONSTRUCTOR ---
    public SimpleChatDialog(Frame parent, NavBar navBar) {
        super(parent, "Tin nhắn Nội bộ", true);
        this.navBar = navBar; // Store the NavBar instance

        Theme.size(this, 680, 740);
        setLocationRelativeTo(parent);

        // --- Disclaimer ---
        JLabel disclaimerLabel = Theme.label(
            "Lưu ý: Tin nhắn chỉ lưu cục bộ, không được lưu ở máy chủ và sẽ bị xoá khi tắt app.",
            Font.PLAIN, 14, Theme.MUTED
        );

        // --- UI Components ---
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(Theme.font(Font.PLAIN, 16));
        chatArea.setBackground(Theme.CARD);
        chatArea.setMargin(new Insets(10, 12, 10, 12));

        messageField = new JTextField();
        messageField.setFont(Theme.font(Font.PLAIN, 16));
        messageField.putClientProperty("JTextField.placeholderText", "Nhập tin nhắn");
        messageField.addActionListener(e -> sendMessage());

        sendButton = Theme.icon(Theme.button("Gửi", Theme.ACCENT), "send", 20);
        sendButton.setFont(Theme.font(Font.BOLD, 16));
        sendButton.addActionListener(e -> sendMessage());

        // --- Layout ---
        JPanel bottomPanel = Theme.transparent(new BorderLayout(10, 0));
        bottomPanel.setPreferredSize(new Dimension(0, 46));
        bottomPanel.add(messageField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);

        JPanel card = Theme.card(new JPanel(new BorderLayout(0, 10)), null);
        card.add(disclaimerLabel, BorderLayout.NORTH);
        card.add(new JScrollPane(chatArea), BorderLayout.CENTER);
        card.add(bottomPanel, BorderLayout.SOUTH);
        JPanel page = Theme.page(new BorderLayout());
        page.add(card, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        // --- Networking and History ---
        setupNetworking();
        loadHistory();
    }

    // --- MODIFIED setupNetworking METHOD ---
    private void setupNetworking() {
        // Disable the NavBar's notification listener when this dialog opens
        if (this.navBar != null) {
            this.navBar.disableMessageListener();
        }

        // Register this dialog's listener to update the chat area
        ClientHandler.addResponseListener(SimpleMessageResponse.class, messageListener);

        // Re-enable the NavBar's listener when this dialog closes
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                ClientHandler.deleteListener(SimpleMessageResponse.class, messageListener);
                if (navBar != null) {
                    navBar.enableMessageListener();
                }
            }
        });
    }

    private void loadHistory() {
        chatArea.setText(""); // Clear the area first
        for (String message : LocalStorage.chatHistory) {
            chatArea.append(message); // Append each saved message
        }
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void sendMessage() {
        String messageText = messageField.getText().trim();
        if (!messageText.isEmpty()) {
            SimpleMessageRequest request = new SimpleMessageRequest(LocalStorage.username, messageText);
            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);
            messageField.setText("");
        }
    }

    // --- MODIFIED handleNewMessage METHOD ---
    private void handleNewMessage(SimpleMessageResponse response) {
        SwingUtilities.invokeLater(() -> {
            // Use Vietnam timezone for timestamp
            String timestamp = DateUtils.createVietnamDateFormat("HH:mm").format(new Date());
            String formattedMessage = String.format("[%s] %s: %s\n",
                    timestamp,
                    response.getSenderName(),
                    response.getMessage()
            );

            LocalStorage.chatHistory.add(formattedMessage);
            chatArea.append(formattedMessage);
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }
}