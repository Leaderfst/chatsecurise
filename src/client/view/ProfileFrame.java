package client.view;

import commun.model.UserStore;

import javax.swing.*;
import java.awt.*;

public class ProfileFrame extends JFrame {

    private JTextArea bioArea;
    private String username;

    public ProfileFrame(String username) {
        this.username = username;

        setTitle("Profile - " + username);
        setSize(350, 250);
        setLocationRelativeTo(null);

        bioArea = new JTextArea(UserStore.getProfile(username));

        JButton saveBtn = new JButton("Save");

        setLayout(new BorderLayout());
        add(new JScrollPane(bioArea), BorderLayout.CENTER);
        add(saveBtn, BorderLayout.SOUTH);

        saveBtn.addActionListener(e -> {
            UserStore.updateProfile(username, bioArea.getText());
            JOptionPane.showMessageDialog(this, "Profil mis à jour !");
        });
    }
}
