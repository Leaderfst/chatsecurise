package client.view;

import javax.swing.*;
import java.awt.*;

public class ChatFrame extends JFrame {

    private JTextArea chatArea;
    private JTextField messageField;
    private String username;

    public ChatFrame(String username) {
        this.username = username;

        setTitle("Chat - " + username);
        setSize(500, 400);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        chatArea = new JTextArea();
        chatArea.setEditable(false);

        messageField = new JTextField();

        JButton sendBtn = new JButton("Send");
        JButton profileBtn = new JButton("Profile");

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(messageField, BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.add(sendBtn);
        buttons.add(profileBtn);

        bottomPanel.add(buttons, BorderLayout.EAST);

        add(new JScrollPane(chatArea), BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        sendBtn.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());

        profileBtn.addActionListener(e -> {
            new ProfileFrame(username).setVisible(true);
        });
    }

    private void sendMessage() {
        String msg = messageField.getText();
        if (!msg.isEmpty()) {
            chatArea.append(username + " : " + msg + "\n");
            messageField.setText("");
        }
    }
}
