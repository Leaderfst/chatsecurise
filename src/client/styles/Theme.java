package client.styles;

import java.awt.*;

/**
 * Thème visuel centralisé — équivalent d'un fichier CSS pour Swing.
 * Toutes les couleurs, polices et tailles sont définies ici.
 * Pour changer le look de l'application, modifiez uniquement ce fichier.
 */
public class Theme {

    // ── Couleurs principales ──────────────────────────────────────
    public static final Color PRIMARY        = new Color(108, 63, 197);   // violet principal
    public static final Color PRIMARY_DARK   = new Color(80,  45, 155);   // violet foncé (hover)
    public static final Color PRIMARY_LIGHT  = new Color(237, 231, 252);  // violet très clair
    public static final Color ACCENT         = new Color(255, 255, 255);  // blanc (texte sur violet)

    // ── Fond et surface ──────────────────────────────────────────
    public static final Color BG_APP         = new Color(245, 243, 250);  // fond général
    public static final Color BG_SIDEBAR     = new Color(250, 248, 255);  // fond sidebar
    public static final Color BG_WHITE       = Color.WHITE;               // surface carte
    public static final Color DIVIDER        = new Color(225, 218, 240);  // séparateurs

    // ── Texte ─────────────────────────────────────────────────────
    public static final Color TEXT_PRIMARY   = new Color(25,  20,  40);   // texte principal
    public static final Color TEXT_SECONDARY = new Color(120, 110, 150);  // texte secondaire
    public static final Color TEXT_ON_VIOLET = Color.WHITE;

    // ── Bulles de messages ────────────────────────────────────────
    public static final Color BUBBLE_SENT    = new Color(108, 63, 197);   // bulle expéditeur
    public static final Color BUBBLE_RECV    = new Color(240, 237, 250);  // bulle destinataire
    public static final Color TEXT_SENT      = Color.WHITE;
    public static final Color TEXT_RECV      = new Color(25,  20,  40);

    // ── Champs de saisie ──────────────────────────────────────────
    public static final Color INPUT_BG       = Color.WHITE;
    public static final Color INPUT_BORDER   = new Color(210, 200, 235);
    public static final Color INPUT_FOCUS    = new Color(108, 63, 197);

    // ── Polices ───────────────────────────────────────────────────
    public static final Font FONT_TITLE      = new Font("Segoe UI", Font.BOLD,  18);
    public static final Font FONT_SUBTITLE   = new Font("Segoe UI", Font.BOLD,  14);
    public static final Font FONT_BODY       = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_SMALL      = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BUTTON     = new Font("Segoe UI", Font.BOLD,  14);
    public static final Font FONT_AVATAR     = new Font("Segoe UI", Font.BOLD,  16);

    // ── Tailles ───────────────────────────────────────────────────
    public static final int SIDEBAR_WIDTH    = 260;
    public static final int HEADER_HEIGHT    = 64;
    public static final int INPUT_HEIGHT     = 60;
    public static final int AVATAR_SIZE      = 42;
    public static final int BUBBLE_RADIUS    = 18;
    public static final int CONTACT_HEIGHT   = 68;

    // ── Fenêtres ──────────────────────────────────────────────────
    public static final Dimension CHAT_SIZE     = new Dimension(960, 660);
    public static final Dimension LOGIN_SIZE    = new Dimension(420, 500);
    public static final Dimension REGISTER_SIZE = new Dimension(420, 560);

    // ── Méthodes utilitaires ─────────────────────────────────────

    /** Créer un bouton stylé avec fond violet */
    public static javax.swing.JButton primaryButton(String text) {
        javax.swing.JButton btn = new javax.swing.JButton(text);
        btn.setFont(FONT_BUTTON);
        btn.setBackground(PRIMARY);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 24, 12, 24));
        return btn;
    }

    /** Créer un bouton secondaire (contour violet) */
    public static javax.swing.JButton secondaryButton(String text) {
        javax.swing.JButton btn = new javax.swing.JButton(text);
        btn.setFont(FONT_BUTTON);
        btn.setBackground(BG_WHITE);
        btn.setForeground(PRIMARY);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(PRIMARY, 1, true),
                javax.swing.BorderFactory.createEmptyBorder(11, 23, 11, 23)
        ));
        return btn;
    }

    /** Créer un champ texte stylé */
    public static javax.swing.JTextField styledField(String placeholder) {
        javax.swing.JTextField field = new javax.swing.JTextField();
        field.setFont(FONT_BODY);
        field.setBackground(INPUT_BG);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(PRIMARY);
        field.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(INPUT_BORDER, 1, true),
                javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        return field;
    }

    /** Créer un champ mot de passe stylé */
    public static javax.swing.JPasswordField styledPasswordField() {
        javax.swing.JPasswordField field = new javax.swing.JPasswordField();
        field.setFont(FONT_BODY);
        field.setBackground(INPUT_BG);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(PRIMARY);
        field.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(INPUT_BORDER, 1, true),
                javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        return field;
    }

    /** Disque coloré avec initiale (avatar) */
    public static javax.swing.JLabel avatarLabel(String name, int size) {
        String initial = name != null && !name.isEmpty()
                ? name.substring(0, 1).toUpperCase() : "?";
        javax.swing.JLabel lbl = new javax.swing.JLabel(initial,
                javax.swing.SwingConstants.CENTER);
        lbl.setFont(FONT_AVATAR);
        lbl.setForeground(Color.WHITE);
        lbl.setOpaque(false);
        lbl.setPreferredSize(new Dimension(size, size));
        lbl.setMinimumSize(new Dimension(size, size));
        lbl.setMaximumSize(new Dimension(size, size));
        return lbl;
    }
}