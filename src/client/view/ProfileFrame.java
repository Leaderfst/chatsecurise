package client.view;

import client.controller.ProfileController;
import client.styles.Theme;
import commun.model.Utilisateur;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.util.function.Consumer;

/**
 * Fenetre de profil editable.
 */
public class ProfileFrame extends JFrame {

    private final Utilisateur user;
    private final Consumer<Utilisateur> onSaved;
    private final ProfileController profileController = new ProfileController();

    private JTextField usernameField;
    private JLabel pictureLabel;
    private String picturePath;

    public ProfileFrame(Utilisateur user, Consumer<Utilisateur> onSaved) {
        this.user = user;
        this.onSaved = onSaved;
        this.picturePath = user.getProfilePicturePath();

        setTitle("Profil - " + user.getUsername());
        setSize(440, 390);
        setLocationRelativeTo(null);
        setResizable(false);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG_MAIN);

        add(buildForm(), BorderLayout.CENTER);
        add(buildActions(), BorderLayout.SOUTH);
    }

    public ProfileFrame(Utilisateur user) {
        this(user, null);
    }

    private JPanel buildForm() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Theme.BG_WHITE);
        Theme.registerPanel(panel, "card");
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.DIVIDER, 1, true),
                new EmptyBorder(20, 24, 20, 24)));

        pictureLabel = new JLabel("", SwingConstants.CENTER);
        pictureLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        pictureLabel.setPreferredSize(new Dimension(96, 96));
        pictureLabel.setMaximumSize(new Dimension(96, 96));
        pictureLabel.setBorder(BorderFactory.createLineBorder(Theme.DIVIDER, 1, true));
        refreshPicture();

        JButton choosePictureBtn = Theme.subtleButton("Changer la photo");
        choosePictureBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        choosePictureBtn.addActionListener(e -> choosePicture());

        usernameField = Theme.styledField("Nom d'utilisateur");
        usernameField.setText(user.getUsername());
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        panel.add(pictureLabel);
        panel.add(Box.createVerticalStrut(10));
        panel.add(choosePictureBtn);
        panel.add(Box.createVerticalStrut(18));
        panel.add(label("Nom d'utilisateur"));
        panel.add(Box.createVerticalStrut(6));
        panel.add(usernameField);
        panel.add(Box.createVerticalStrut(16));
        panel.add(label("Email"));
        panel.add(value(user.getEmail()));
        panel.add(Box.createVerticalStrut(10));
        panel.add(label("Membre depuis"));
        panel.add(value(user.getCreatedAt() != null ? user.getCreatedAt().toLocalDate().toString() : "-"));
        return panel;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actions.setBackground(Theme.BG_APP);
        JButton cancelBtn = Theme.subtleButton("Annuler");
        JButton saveBtn = Theme.primaryButton("Enregistrer");
        cancelBtn.addActionListener(e -> dispose());
        saveBtn.addActionListener(e -> saveProfile());
        actions.add(cancelBtn);
        actions.add(saveBtn);
        return actions;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_SMALL);
        label.setForeground(Theme.TEXT_SECONDARY);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    private JLabel value(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BODY);
        label.setForeground(Theme.TEXT_PRIMARY);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    private void choosePicture() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choisir une photo de profil");
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            picturePath = file.getAbsolutePath();
            refreshPicture();
        }
    }

    private void refreshPicture() {
        if (picturePath != null && !picturePath.isBlank() && new File(picturePath).isFile()) {
            ImageIcon icon = new ImageIcon(picturePath);
            Image scaled = icon.getImage().getScaledInstance(96, 96, Image.SCALE_SMOOTH);
            pictureLabel.setIcon(new ImageIcon(scaled));
            pictureLabel.setText("");
        } else {
            pictureLabel.setIcon(null);
            pictureLabel.setText(user.getUsername().isBlank()
                    ? "?"
                    : user.getUsername().substring(0, 1).toUpperCase());
            pictureLabel.setFont(Theme.FONT_TITLE);
            pictureLabel.setOpaque(true);
            pictureLabel.setBackground(Theme.PRIMARY_LIGHT);
            pictureLabel.setForeground(Theme.PRIMARY);
        }
    }

    private void saveProfile() {
        String username = usernameField.getText().trim();
        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Le nom d'utilisateur est obligatoire.",
                    "Profil", JOptionPane.ERROR_MESSAGE);
            return;
        }
        boolean ok = profileController.updateProfile(user, username, picturePath);
        if (!ok) {
            JOptionPane.showMessageDialog(this, "Impossible d'enregistrer le profil. Le nom est peut-etre deja utilise.",
                    "Profil", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (onSaved != null) onSaved.accept(user);
        dispose();
    }
}
