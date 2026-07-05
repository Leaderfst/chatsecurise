package client.view;

import client.controller.LoginController;
import client.styles.Theme;
import client.util.Session;
import commun.model.Utilisateur;
import serveur.security.RSAKeyManager;
import serveur.security.SessionKeyDeriver;

import javax.crypto.SecretKey;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.security.KeyPair;
import serveur.util.LoggerUtil;

/**
 * Fenetre de connexion — design sombre inspire de relay-javafx.
 */
public class LoginFrame extends JFrame {

    private JTextField     usernameField;
    private JPasswordField passwordField;
    private JLabel         errorLabel;

    private final LoginController loginController = new LoginController();

    public LoginFrame() {
        setTitle("Relay — Connexion");
        setIconImages(Theme.appIcons());
        setSize(Theme.LOGIN_SIZE);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        // Fond sombre avec la carte centree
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
        card.setMaximumSize(new Dimension(360, 500));

        // Logo (carre arrondi or genere par le theme)
        JLabel logo = new JLabel(new ImageIcon(Theme.appIcon(44)));
        logo.setPreferredSize(new Dimension(44, 44));
        logo.setMaximumSize(new Dimension(44, 44));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Bon retour");
        title.setFont(new Font("Segoe UI", Font.BOLD, 19));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setBorder(new EmptyBorder(14, 0, 0, 0));

        JLabel subtitle = new JLabel("Connectez-vous pour retrouver vos salons et messages.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setBorder(new EmptyBorder(4, 0, 0, 0));

        // Champs
        errorLabel = new JLabel(" ");
        errorLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        errorLabel.setForeground(new Color(0xe2, 0x68, 0x5f));
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel userLabel = new JLabel("Nom d'utilisateur ou email");
        userLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        userLabel.setForeground(Theme.TEXT_MUTED);
        userLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        usernameField = authInput("marcus.chen");
        usernameField.setAlignmentX(Component.CENTER_ALIGNMENT);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JLabel passLabel = new JLabel("Mot de passe");
        passLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        passLabel.setForeground(Theme.TEXT_MUTED);
        passLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        passwordField = new JPasswordField();
        passwordField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        passwordField.setBackground(Theme.BG_INPUT);
        passwordField.setForeground(Theme.TEXT_PRIMARY);
        passwordField.setCaretColor(Theme.ACCENT);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        passwordField.setAlignmentX(Component.CENTER_ALIGNMENT);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        passwordField.addActionListener(e -> doLogin());

        JButton loginBtn = new JButton("Connexion");
        loginBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        loginBtn.setBackground(Theme.ACCENT);
        loginBtn.setForeground(new Color(0x1a, 0x1a, 0x1a));
        loginBtn.setFocusPainted(false);
        loginBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        loginBtn.setBorder(new EmptyBorder(10, 0, 10, 0));
        loginBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        loginBtn.addActionListener(e -> doLogin());

        JLabel registerLink = new JLabel("S'inscrire");
        registerLink.setFont(new Font("Segoe UI", Font.BOLD, 12));
        registerLink.setForeground(Theme.ACCENT);
        registerLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        registerLink.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                new RegisterFrame().setVisible(true);
                dispose();
            }
        });

        JLabel registerText = new JLabel("Pas encore de compte ? ");
        registerText.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        registerText.setForeground(Theme.TEXT_DIM);

        JPanel registerRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        registerRow.setOpaque(false);
        registerRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerRow.add(registerText);
        registerRow.add(registerLink);

        card.add(logo);
        card.add(title);
        card.add(subtitle);
        card.add(Box.createVerticalStrut(22));
        card.add(userLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(14));
        card.add(passLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(8));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(loginBtn);
        card.add(Box.createVerticalStrut(18));
        card.add(registerRow);

        return card;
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

    private void doLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Saisissez votre nom d'utilisateur et mot de passe.");
            return;
        }

        errorLabel.setText("Connexion en cours...");
        errorLabel.setForeground(Theme.TEXT_MUTED);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        // Execution de l'auth en arriere-plan pour ne pas bloquer l'UI
        new Thread(() -> {
            try {
                Utilisateur user = loginController.login(username, password);
                SwingUtilities.invokeLater(() -> {
                    setCursor(Cursor.getDefaultCursor());
                    if (user != null) {
                        try {
                            SecretKey sessionKey = SessionKeyDeriver.derive(password, username);
                            // Charger la cle publique existante ou en generer une nouvelle
                            // Tester la cle existante en base, sinon en generer une nouvelle
                            String existingKey = user.getPublicKeyRsa();
                            KeyPair keyPair = null;
                            if (existingKey != null && !existingKey.isBlank()
                                    && existingKey.matches("^[A-Za-z0-9+/=]{100,}$")) {
                                try {
                                    java.security.PublicKey pubKey = RSAKeyManager.stringToPublicKey(existingKey);
                                    // Tester que la cle est utilisable (chiffrement factice)
                                    RSAKeyManager.encryptWithPublicKey(new byte[]{0}, pubKey);
                                    LoggerUtil.log("Cle RSA existante valide pour " + username);
                                } catch (Exception e) {
                                    LoggerUtil.warn("Cle RSA existante invalide pour " + username + " : " + e.getMessage());
                                    existingKey = null;
                                }
                            }
                            keyPair = RSAKeyManager.generateKeyPair();
                            String pubKeyB64 = RSAKeyManager.publicKeyToString(keyPair.getPublic());
                            new serveur.service.UserService().updatePublicKey(user.getUserId(), pubKeyB64);
                            RSAKeyManager.addPublicKey(username, keyPair.getPublic());
                            Session.getInstance().open(user, sessionKey, keyPair.getPrivate());
                            LoggerUtil.log("Paire RSA fraiche generee pour " + username
                                    + (existingKey == null ? " (ancienne cle invalide ou absente)" : ""));
                            new ChatFrame(user).setVisible(true);
                            dispose();
                        } catch (Exception ex) {
                            errorLabel.setForeground(new Color(0xe2, 0x68, 0x5f));
                            errorLabel.setText("Erreur de session : " + ex.getMessage());
                            ex.printStackTrace();
                        }
                    } else {
                        errorLabel.setForeground(new Color(0xe2, 0x68, 0x5f));
                        errorLabel.setText("Invalid credentials or account locked.");
                        passwordField.setText("");
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    setCursor(Cursor.getDefaultCursor());
                    errorLabel.setForeground(new Color(0xe2, 0x68, 0x5f));
                    errorLabel.setText("Error: " + ex.getMessage());
                    ex.printStackTrace();
                });
            }
        }).start();
    }
}
