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

/**
 * Fenêtre de connexion.
 * CORRECTION CRITIQUE :
 *   AESManager.generateKey() (aléatoire) → SessionKeyDeriver.derive(password, username)
 *   La clé AES est maintenant DÉTERMINISTE : même mot de passe = même clé.
 *   Les messages restent déchiffrables d'une session à l'autre.
 */
public class LoginFrame extends JFrame {

    private JTextField     usernameField;
    private JPasswordField passwordField;
    private JLabel         errorLabel;

    private final LoginController loginController = new LoginController();

    public LoginFrame() {
        setTitle("ChatSécurisé — Connexion");
        setSize(Theme.LOGIN_SIZE);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG_APP);

        add(buildTopBanner(), BorderLayout.NORTH);
        add(buildForm(),      BorderLayout.CENTER);
    }

    private JPanel buildTopBanner() {
        JPanel banner = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.PRIMARY);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS));
        banner.setBorder(new EmptyBorder(36, 0, 28, 0));
        banner.setOpaque(false);

        JLabel icon = new JLabel("💬", SwingConstants.CENTER);
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 44));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("ChatSécurisé", SwingConstants.CENTER);
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Messagerie chiffrée AES-256 + RSA", SwingConstants.CENTER);
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(new Color(210, 195, 240));
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        banner.add(icon);
        banner.add(Box.createVerticalStrut(10));
        banner.add(title);
        banner.add(Box.createVerticalStrut(6));
        banner.add(sub);
        return banner;
    }

    private JPanel buildForm() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.BG_WHITE);
        card.setBorder(new EmptyBorder(28, 36, 28, 36));

        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.FONT_SMALL);
        errorLabel.setForeground(new Color(200, 50, 50));
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        usernameField = Theme.styledField("Nom d'utilisateur");
        passwordField = Theme.styledPasswordField();

        JButton loginBtn    = Theme.primaryButton("Se connecter");
        JButton registerBtn = Theme.secondaryButton("Créer un compte");
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        registerBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        card.add(fieldLabel("Nom d'utilisateur"));
        card.add(Box.createVerticalStrut(6));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(16));
        card.add(fieldLabel("Mot de passe"));
        card.add(Box.createVerticalStrut(6));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(8));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(loginBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(registerBtn);

        loginBtn.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin());
        registerBtn.addActionListener(e -> {
            new RegisterFrame().setVisible(true);
            dispose();
        });

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Theme.BG_APP);
        wrapper.setBorder(new EmptyBorder(20, 24, 20, 24));
        wrapper.add(card, BorderLayout.CENTER);
        return wrapper;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_SMALL);
        l.setForeground(Theme.TEXT_SECONDARY);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void doLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Veuillez remplir tous les champs.");
            return;
        }

        // Désactiver le bouton pendant l'auth
        errorLabel.setText("Connexion en cours...");
        errorLabel.setForeground(Theme.TEXT_SECONDARY);

        SwingUtilities.invokeLater(() -> {
            try {
                Utilisateur user = loginController.login(username, password);

                if (user != null) {
                    // ✅ CORRECTION CRITIQUE : clé AES dérivée du mot de passe
                    //    Même mot de passe = même clé = messages toujours déchiffrables
                    SecretKey sessionKey = SessionKeyDeriver.derive(password, username);

                    // Paire RSA régénérée à chaque session (clé privée jamais stockée)
                    KeyPair keyPair = RSAKeyManager.generateKeyPair();
                    RSAKeyManager.addPublicKey(username, keyPair.getPublic());

                    Session.getInstance().open(user, sessionKey, keyPair.getPrivate());
                    new ChatFrame(user).setVisible(true);
                    dispose();
                } else {
                    errorLabel.setForeground(new Color(200, 50, 50));
                    errorLabel.setText("Identifiants incorrects ou compte verrouillé.");
                    passwordField.setText("");
                }
            } catch (Exception ex) {
                errorLabel.setForeground(new Color(200, 50, 50));
                errorLabel.setText("Erreur : " + ex.getMessage());
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}