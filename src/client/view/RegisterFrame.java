package client.view;

import client.controller.RegisterController;
import client.styles.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Fenêtre d'inscription — design violet.
 */
public class RegisterFrame extends JFrame {

    private JTextField     usernameField;
    private JTextField     emailField;
    private JPasswordField passwordField;
    private JPasswordField confirmField;
    private JCheckBox      adminCheck;
    private JLabel         errorLabel;

    private final RegisterController registerController = new RegisterController();

    public RegisterFrame() {
        setTitle("ChatSécurisé — Inscription");
        setSize(Theme.REGISTER_SIZE);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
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
        banner.setBorder(new EmptyBorder(24, 0, 20, 0));
        banner.setOpaque(false);

        JLabel title = new JLabel("Créer un compte", SwingConstants.CENTER);
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Rejoignez ChatSécurisé", SwingConstants.CENTER);
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(new Color(210, 195, 240));
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        banner.add(title);
        banner.add(Box.createVerticalStrut(6));
        banner.add(sub);
        return banner;
    }

    private JPanel buildForm() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.BG_WHITE);
        card.setBorder(new EmptyBorder(24, 36, 24, 36));

        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.FONT_SMALL);
        errorLabel.setForeground(new Color(200, 50, 50));
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        usernameField = Theme.styledField("ex: alice");
        emailField    = Theme.styledField("ex: alice@email.com");
        passwordField = Theme.styledPasswordField();
        confirmField  = Theme.styledPasswordField();
        adminCheck    = new JCheckBox("Créer un compte administrateur");
        adminCheck.setFont(Theme.FONT_SMALL);
        adminCheck.setForeground(Theme.TEXT_SECONDARY);
        adminCheck.setBackground(Theme.BG_WHITE);
        adminCheck.setFocusPainted(false);

        Dimension maxW = new Dimension(Integer.MAX_VALUE, 44);
        usernameField.setMaximumSize(maxW);
        emailField.setMaximumSize(maxW);
        passwordField.setMaximumSize(maxW);
        confirmField.setMaximumSize(maxW);

        JButton registerBtn = Theme.primaryButton("Créer mon compte");
        JButton backBtn     = Theme.secondaryButton("Déjà un compte ? Se connecter");
        registerBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        backBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        backBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        card.add(label("Nom d'utilisateur"));
        card.add(Box.createVerticalStrut(6));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(14));
        card.add(label("Adresse email"));
        card.add(Box.createVerticalStrut(6));
        card.add(emailField);
        card.add(Box.createVerticalStrut(14));
        card.add(label("Mot de passe"));
        card.add(Box.createVerticalStrut(6));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(14));
        card.add(label("Confirmer le mot de passe"));
        card.add(Box.createVerticalStrut(6));
        card.add(confirmField);
        card.add(Box.createVerticalStrut(10));
        card.add(adminCheck);
        card.add(Box.createVerticalStrut(8));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(registerBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(backBtn);

        registerBtn.addActionListener(e -> doRegister());
        backBtn.addActionListener(e -> { new LoginFrame().setVisible(true); dispose(); });

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Theme.BG_APP);
        wrapper.setBorder(new EmptyBorder(16, 24, 16, 24));
        wrapper.add(card, BorderLayout.CENTER);
        return wrapper;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_SMALL);
        l.setForeground(Theme.TEXT_SECONDARY);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void doRegister() {
        String username = usernameField.getText().trim();
        String email    = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirm  = new String(confirmField.getPassword());

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Tous les champs sont obligatoires.");
            return;
        }
        if (!password.equals(confirm)) {
            errorLabel.setText("Les mots de passe ne correspondent pas.");
            passwordField.setText("");
            confirmField.setText("");
            return;
        }
        if (password.length() < 6) {
            errorLabel.setText("Mot de passe trop court (min. 6 caractères).");
            return;
        }

        if (registerController.register(username, email, password, adminCheck.isSelected())) {
            JOptionPane.showMessageDialog(this, "Compte créé ! Vous pouvez vous connecter.");
            new LoginFrame().setVisible(true);
            dispose();
        } else {
            errorLabel.setText("Nom d'utilisateur ou email déjà utilisé.");
        }
    }
}
