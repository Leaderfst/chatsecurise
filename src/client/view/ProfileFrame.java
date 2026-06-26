package client.view;

import commun.model.Utilisateur;

import javax.swing.*;
import java.awt.*;

/**
 * Fenêtre de profil.
 * CORRECTIONS :
 *  - Suppression de UserStore → reçoit directement l'objet Utilisateur
 *  - Affichage des vraies informations : username, email, statut compte
 */
public class ProfileFrame extends JFrame {

    public ProfileFrame(Utilisateur user) {

        setTitle("Profil - " + user.getUsername());
        setSize(380, 250);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel panel = new JPanel(new GridLayout(5, 2, 8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));

        panel.add(new JLabel("Nom d'utilisateur :"));
        panel.add(new JLabel(user.getUsername()));

        panel.add(new JLabel("Email :"));
        panel.add(new JLabel(user.getEmail()));

        panel.add(new JLabel("Statut :"));
        panel.add(new JLabel(user.isOnline() ? "🟢 En ligne" : "⚫ Hors ligne"));

        panel.add(new JLabel("Compte actif :"));
        panel.add(new JLabel(user.isActive() ? "Oui" : "Non"));

        panel.add(new JLabel("Membre depuis :"));
        panel.add(new JLabel(
                user.getCreatedAt() != null ? user.getCreatedAt().toLocalDate().toString() : "—"
        ));

        JButton closeBtn = new JButton("Fermer");
        closeBtn.addActionListener(e -> dispose());

        setLayout(new BorderLayout());
        add(panel, BorderLayout.CENTER);
        add(closeBtn, BorderLayout.SOUTH);
    }
}