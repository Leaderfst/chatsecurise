package client.view;

import client.controller.RegisterController;
import client.styles.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Fenetre d'inscription — design sombre inspire de relay-javafx.
 * Ajoute un champ "Display name" et retire la case admin.
 */
public class RegisterFrame extends JFrame {

    private JTextField     displayNameField;
    private JTextField     usernameField;
    private JTextField     emailField;
    private JPasswordField passwordField;
    private JPasswordField confirmField;
    private JLabel         errorLabel;

    private final RegisterController registerController = new RegisterController();

    public RegisterFrame() {
        setTitle("Relay — Inscription");
        setIconImages(Theme.appIcons());
        setSize(Theme.REGISTER_SIZE);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel screen = new JPanel();
        screen.setLayout(new BoxLayout(screen, BoxLayout.X_AXIS));
        screen.setBackground(new Color(0x17, 0x19, 0x1f));
        screen.add(Box.createHorizontalGlue());
        screen.add(buildCard());
        screen.add(Box.createHorizontalGlue());
        setContentPane(screen);
    }

    private JPanel buildCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(new Color(0x1d, 0x20, 0x27));
        Theme.registerPanel(card, "card");
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                new EmptyBorder(36, 36, 30, 36)));
        card.setMaximumSize(new Dimension(360, 620));

        // Logo (carre arrondi or genere par le theme)
        JLabel logo = new JLabel(new ImageIcon(Theme.appIcon(44)));
        logo.setPreferredSize(new Dimension(44, 44));
        logo.setMaximumSize(new Dimension(44, 44));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Create your account");
        title.setFont(new Font("Segoe UI", Font.BOLD, 19));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setBorder(new EmptyBorder(14, 0, 0, 0));

        JLabel subtitle = new JLabel("Join a server, or spin one up for your team.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setBorder(new EmptyBorder(4, 0, 0, 0));

        errorLabel = new JLabel(" ");
        errorLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        errorLabel.setForeground(new Color(0xe2, 0x68, 0x5f));
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        Dimension maxW = new Dimension(Integer.MAX_VALUE, 40);

        // Display name (nouveau champ)
        displayNameField = authInput("Marcus Chen");
        displayNameField.setMaximumSize(maxW);
        displayNameField.setAlignmentX(Component.CENTER_ALIGNMENT);

        usernameField = authInput("marcus.chen");
        usernameField.setMaximumSize(maxW);
        usernameField.setAlignmentX(Component.CENTER_ALIGNMENT);

        emailField = authInput("marcus@example.com");
        emailField.setMaximumSize(maxW);
        emailField.setAlignmentX(Component.CENTER_ALIGNMENT);

        passwordField = authPassword();
        passwordField.setMaximumSize(maxW);
        passwordField.setAlignmentX(Component.CENTER_ALIGNMENT);

        confirmField = authPassword();
        confirmField.setMaximumSize(maxW);
        confirmField.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton registerBtn = new JButton("Creer un compte");
        registerBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        registerBtn.setBackground(Theme.ACCENT);
        registerBtn.setForeground(new Color(0x1a, 0x1a, 0x1a));
        registerBtn.setFocusPainted(false);
        registerBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        registerBtn.setBorder(new EmptyBorder(10, 0, 10, 0));
        registerBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        registerBtn.addActionListener(e -> doRegister());

        JLabel loginLink = new JLabel("Se connecter");
        loginLink.setFont(new Font("Segoe UI", Font.BOLD, 12));
        loginLink.setForeground(Theme.ACCENT);
        loginLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        loginLink.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                new LoginFrame().setVisible(true);
                dispose();
            }
        });

        JLabel loginText = new JLabel("Deja un compte ? ");
        loginText.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        loginText.setForeground(Theme.TEXT_DIM);

        JPanel loginRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        loginRow.setOpaque(false);
        loginRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginRow.add(loginText);
        loginRow.add(loginLink);

        // Assemblage
        card.add(logo);
        card.add(title);
        card.add(subtitle);
        card.add(Box.createVerticalStrut(22));
        card.add(fieldLabel("Nom d'affichage"));
        card.add(Box.createVerticalStrut(6));
        card.add(displayNameField);
        card.add(Box.createVerticalStrut(12));
        card.add(fieldLabel("Nom d'utilisateur"));
        card.add(Box.createVerticalStrut(6));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(12));
        card.add(fieldLabel("Email"));
        card.add(Box.createVerticalStrut(6));
        card.add(emailField);
        card.add(Box.createVerticalStrut(12));
        card.add(fieldLabel("Mot de passe"));
        card.add(Box.createVerticalStrut(6));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(12));
        card.add(fieldLabel("Confirmer le mot de passe"));
        card.add(Box.createVerticalStrut(6));
        card.add(confirmField);
        card.add(Box.createVerticalStrut(8));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(registerBtn);
        card.add(Box.createVerticalStrut(18));
        card.add(loginRow);

        return card;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 11));
        l.setForeground(Theme.TEXT_MUTED);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private JTextField authInput(String placeholder) {
        JTextField f = new JTextField();
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setBackground(Theme.BG_INPUT);
        f.setForeground(Theme.TEXT_PRIMARY);
        f.setCaretColor(Theme.ACCENT);
        f.putClientProperty("JTextField.placeholderText", placeholder);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        return f;
    }

    private JPasswordField authPassword() {
        JPasswordField f = new JPasswordField();
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setBackground(Theme.BG_INPUT);
        f.setForeground(Theme.TEXT_PRIMARY);
        f.setCaretColor(Theme.ACCENT);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        return f;
    }

    private void doRegister() {
        String displayName = displayNameField.getText().trim();
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());

        if (displayName.isEmpty() || username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Remplissez tous les champs.");
            return;
        }
        if (!password.equals(confirm)) {
            errorLabel.setText("Les mots de passe ne correspondent pas.");
            passwordField.setText("");
            confirmField.setText("");
            return;
        }
        if (password.length() < 6) {
            errorLabel.setText("Mot de passe trop court (min. 6 caracteres).");
            return;
        }

        // Note: admin=false par defaut (l'admin est un role, pas une option d'inscription)
        if (registerController.register(username, email, password, false)) {
            JOptionPane.showMessageDialog(this, "Compte crée ! Vous pouvez maintenant vous connecter.");
            new LoginFrame().setVisible(true);
            dispose();
        } else {
            errorLabel.setText("Nom d'utilisateur ou émail déjà utilisé.");
        }
    }
}
