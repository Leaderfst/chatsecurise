package client.styles;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import serveur.dao.DatabaseConnection;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Gestionnaire de theme centre base sur FlatLaf.
 * L'accent est charge depuis database.properties (app.accent, defaut #d6a24a = or).
 * Supporte les modes CLAIR et SOMBRE avec basculement a chaud.
 */
public class Theme {

    // ── Accent (charge depuis la config, modifiable a chaud) ──────────
    public static Color ACCENT     = new Color(0xd6, 0xa2, 0x4a);
    public static Color ACCENT_DIM = new Color(0x6e, 0x5a, 0x30);

    // ── Couleurs principales ─────────────────────────────────────────
    public static Color PRIMARY       = new Color(0xd6, 0xa2, 0x4a);
    public static Color PRIMARY_DARK  = new Color(0x6e, 0x5a, 0x30);
    public static Color PRIMARY_LIGHT = new Color(0x6e, 0x5a, 0x30);
    public static Color SUCCESS       = new Color(0x5f, 0xb9, 0x8a);
    public static Color DANGER        = new Color(0xe2, 0x68, 0x5f);
    public static Color ONLINE        = new Color(0x5f, 0xb9, 0x8a);

    // ── Fond et surface ──────────────────────────────────────────────
    public static Color BG_RAIL    = new Color(0x17, 0x19, 0x1f);
    public static Color BG_SIDEBAR = new Color(0x1d, 0x20, 0x27);
    public static Color BG_MAIN    = new Color(0x22, 0x25, 0x2c);
    public static Color BG_APP     = new Color(0x22, 0x25, 0x2c);
    public static Color BG_WHITE   = new Color(0x1d, 0x20, 0x27);
    public static Color BG_INPUT   = new Color(0x2a, 0x2e, 0x37);
    public static Color BG_HOVER   = new Color(0x2a, 0x2e, 0x37);
    public static Color BG_ACTIVE  = new Color(0x32, 0x37, 0x44);
    public static Color BG_MUTED   = new Color(0x2a, 0x2e, 0x37);
    public static Color BORDER     = new Color(0x2e, 0x32, 0x3b);
    public static Color DIVIDER    = new Color(0x2e, 0x32, 0x3b);

    // ── Texte ────────────────────────────────────────────────────────
    public static Color TEXT_PRIMARY   = new Color(0xe7, 0xe8, 0xea);
    public static Color TEXT_MUTED     = new Color(0x8b, 0x8f, 0x99);
    public static Color TEXT_DIM       = new Color(0x5c, 0x60, 0x6a);
    public static Color TEXT_SECONDARY = new Color(0x8b, 0x8f, 0x99);

    // ── Bulles ───────────────────────────────────────────────────────
    public static Color BUBBLE_SENT = new Color(0x2a, 0x2e, 0x37);
    public static Color BUBBLE_RECV = new Color(0x2a, 0x2e, 0x37);
    public static Color TEXT_SENT   = new Color(0xe7, 0xe8, 0xea);
    public static Color TEXT_RECV   = new Color(0xe7, 0xe8, 0xea);

    // ── Polices (finales) ────────────────────────────────────────────
    public static final Font FONT_TITLE    = new Font("Segoe UI", Font.BOLD,  20);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD,  14);
    public static final Font FONT_BODY     = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_SMALL    = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BUTTON   = new Font("Segoe UI", Font.BOLD,  13);
    public static final Font FONT_AVATAR   = new Font("Segoe UI", Font.BOLD,  16);

    // ── Tailles ──────────────────────────────────────────────────────
    public static final int SIDEBAR_WIDTH    = 248;
    public static final int RAIL_WIDTH       = 68;
    public static final int MEMBERS_WIDTH    = 216;
    public static final int HEADER_HEIGHT    = 52;
    public static final int INPUT_HEIGHT     = 60;
    public static final int AVATAR_SIZE      = 36;
    public static final int AVATAR_SMALL     = 26;
    public static final int BUBBLE_RADIUS    = 12;
    public static final int CONTACT_HEIGHT   = 46;
    public static final int SERVER_ICON_SIZE = 46;

    // ── Fenetres ─────────────────────────────────────────────────────
    public static final Dimension CHAT_SIZE     = new Dimension(1200, 760);
    public static final Dimension LOGIN_SIZE    = new Dimension(480, 640);
    public static final Dimension REGISTER_SIZE = new Dimension(480, 720);

    // ── Etat ─────────────────────────────────────────────────────────
    private static boolean darkMode = true; // sombre par defaut
    private static Color accentBase;       // conservee pour recalculer ACCENT_DIM

    private static final Map<Container, String> panelRoles = new WeakHashMap<>();

    // ── API publique ─────────────────────────────────────────────────

    public static boolean isDarkMode() { return darkMode; }

    public static void registerPanel(Container panel, String role) {
        panelRoles.put(panel, role);
    }

    /** Installe FlatLaf avec le jeu de couleurs courant. */
    public static void install() {
        loadAccent();
        if (darkMode) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        updateColorConstants();
        applyCommonSettings();
    }

    /** Bascule clair/sombre. */
    public static void toggleDarkMode() {
        darkMode = !darkMode;
        install();
        FlatLaf.updateUI();

        for (Map.Entry<Container, String> entry : panelRoles.entrySet()) {
            Container panel = entry.getKey();
            if (!panel.isDisplayable()) continue;
            switch (entry.getValue()) {
                case "rail"    -> panel.setBackground(BG_RAIL);
                case "sidebar" -> panel.setBackground(BG_SIDEBAR);
                case "main"    -> panel.setBackground(BG_MAIN);
                case "card"    -> panel.setBackground(BG_WHITE);
                case "input"   -> panel.setBackground(BG_INPUT);
                case "muted"   -> panel.setBackground(BG_MUTED);
                case "border"  -> panel.setBackground(BORDER);
            }
        }
    }

    // ── Fabriques de boutons ─────────────────────────────────────────

    public static JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BUTTON);
        btn.setBackground(ACCENT);
        btn.setForeground(darkMode ? new Color(26, 26, 26) : Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(10, 18, 10, 18));
        return btn;
    }

    public static JButton secondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BUTTON);
        btn.setBackground(BG_WHITE);
        btn.setForeground(TEXT_PRIMARY);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(10, 18, 10, 18)));
        return btn;
    }

    public static JButton subtleButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BUTTON);
        btn.setBackground(BG_MUTED);
        btn.setForeground(TEXT_PRIMARY);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(10, 18, 10, 18));
        return btn;
    }

    public static JButton dangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BUTTON);
        btn.setBackground(DANGER);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(10, 18, 10, 18));
        return btn;
    }

    public static JButton titleBarButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btn.setForeground(TEXT_MUTED);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setForeground(TEXT_PRIMARY);
                btn.setBackground(BG_HOVER);
                btn.setContentAreaFilled(true);
                btn.setOpaque(true);
            }
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setForeground(TEXT_MUTED);
                btn.setContentAreaFilled(false);
                btn.setOpaque(false);
            }
        });
        return btn;
    }

    // ── Champs texte ─────────────────────────────────────────────────

    public static JTextField styledField(String placeholder) {
        JTextField field = new JTextField();
        field.setFont(FONT_BODY);
        field.putClientProperty("JTextField.placeholderText", placeholder);
        return field;
    }

    public static JPasswordField styledPasswordField() {
        JPasswordField field = new JPasswordField();
        field.setFont(FONT_BODY);
        return field;
    }

    // ── Icone de l'application ───────────────────────────────────────

    /** Genere le logo de l'app : carre arrondi or (facon relay) avec l'initiale. */
    public static BufferedImage appIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int arc = Math.round(size * 0.28f);
        g.setColor(ACCENT_DIM);
        g.fillRoundRect(0, 0, size, size, arc, arc);
        g.setColor(ACCENT);
        g.setFont(new Font("Segoe UI", Font.BOLD, Math.round(size * 0.55f)));
        FontMetrics fm = g.getFontMetrics();
        String letter = "R";
        int tx = (size - fm.stringWidth(letter)) / 2;
        int ty = (size - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(letter, tx, ty);
        g.dispose();
        return img;
    }

    /** Jeu d'icones multi-tailles pour JFrame.setIconImages (net a toutes les echelles). */
    public static List<Image> appIcons() {
        List<Image> icons = new ArrayList<>();
        for (int s : new int[]{16, 20, 24, 32, 48, 64, 128, 256}) icons.add(appIcon(s));
        return icons;
    }

    // ── Avatar texte ─────────────────────────────────────────────────

    public static JLabel avatarLabel(String name, int size) {
        String initial = name != null && !name.isEmpty()
                ? name.substring(0, 1).toUpperCase() : "?";
        JLabel lbl = new JLabel(initial, SwingConstants.CENTER);
        lbl.setFont(FONT_AVATAR);
        lbl.setForeground(Color.WHITE);
        lbl.setOpaque(false);
        lbl.setPreferredSize(new Dimension(size, size));
        lbl.setMinimumSize(new Dimension(size, size));
        lbl.setMaximumSize(new Dimension(size, size));
        return lbl;
    }

    // ── Interne ──────────────────────────────────────────────────────

    private static void loadAccent() {
        accentBase = DatabaseConnection.getColorConfig(
                "app.accent", "APP_ACCENT", new Color(0xd6, 0xa2, 0x4a));
        ACCENT = accentBase;
        ACCENT_DIM = darken(accentBase, 0.45f);
    }

    private static void applyCommonSettings() {
        UIManager.put("Button.arc", 8);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("ScrollBar.thumbArc", 8);
        UIManager.put("ScrollBar.trackArc", 8);

        UIManager.put("Panel.background", BG_MAIN);
        UIManager.put("ScrollPane.background", BG_MAIN);
        UIManager.put("Viewport.background", BG_MAIN);

        UIManager.put("List.background", BG_SIDEBAR);
        UIManager.put("List.selectionBackground", BG_ACTIVE);
        UIManager.put("List.selectionForeground", TEXT_PRIMARY);

        UIManager.put("OptionPane.background", BG_WHITE);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("Label.foreground", TEXT_PRIMARY);

        UIManager.put("TextField.background", BG_INPUT);
        UIManager.put("TextField.foreground", TEXT_PRIMARY);
        UIManager.put("TextField.caretForeground", ACCENT);
        UIManager.put("PasswordField.background", BG_INPUT);
        UIManager.put("PasswordField.foreground", TEXT_PRIMARY);
        UIManager.put("PasswordField.caretForeground", ACCENT);

        // Bordure de focus accent
        UIManager.put("Component.focusedBorderColor", ACCENT);
    }

    @SuppressWarnings("ConstantValue")
    private static void updateColorConstants() {
        if (darkMode) {
            // ── Palette sombre (reference relay-javafx) ──
            PRIMARY        = ACCENT;
            PRIMARY_DARK   = darken(ACCENT, 0.7f);
            PRIMARY_LIGHT  = ACCENT_DIM;
            SUCCESS        = new Color(0x5f, 0xb9, 0x8a);
            DANGER         = new Color(0xe2, 0x68, 0x5f);
            ONLINE         = SUCCESS;

            BG_RAIL    = new Color(0x17, 0x19, 0x1f);
            BG_SIDEBAR = new Color(0x1d, 0x20, 0x27);
            BG_MAIN    = new Color(0x22, 0x25, 0x2c);
            BG_WHITE   = new Color(0x1d, 0x20, 0x27); // carte sombre
            BG_INPUT   = new Color(0x2a, 0x2e, 0x37);
            BG_HOVER   = new Color(0x2a, 0x2e, 0x37);
            BG_ACTIVE  = new Color(0x32, 0x37, 0x44);
            BG_MUTED   = new Color(0x2a, 0x2e, 0x37);
            BORDER     = new Color(0x2e, 0x32, 0x3b);

            TEXT_PRIMARY   = new Color(0xe7, 0xe8, 0xea);
            TEXT_MUTED     = new Color(0x8b, 0x8f, 0x99);
            TEXT_DIM       = new Color(0x5c, 0x60, 0x6a);

            BUBBLE_SENT = BG_INPUT;
            BUBBLE_RECV = BG_INPUT;
            TEXT_SENT   = TEXT_PRIMARY;
            TEXT_RECV   = TEXT_PRIMARY;
        } else {
            // ── Palette claire ──
            PRIMARY        = ACCENT;
            PRIMARY_DARK   = darken(ACCENT, 0.7f);
            PRIMARY_LIGHT  = new Color(0xfe, 0xf3, 0xc7); // or clair
            SUCCESS        = new Color(0x16, 0xa3, 0x4a);
            DANGER         = new Color(0xdc, 0x26, 0x26);
            ONLINE         = SUCCESS;

            BG_RAIL    = new Color(0xe8, 0xea, 0xed);
            BG_SIDEBAR = new Color(0xf2, 0xf3, 0xf5);
            BG_MAIN    = new Color(0xff, 0xff, 0xff);
            BG_WHITE   = Color.WHITE;
            BG_INPUT   = new Color(0xf1, 0xf5, 0xf9);
            BG_HOVER   = new Color(0xe2, 0xe8, 0xf0);
            BG_ACTIVE  = new Color(0xdb, 0xe4, 0xee);
            BG_MUTED   = new Color(0xf1, 0xf5, 0xf9);
            BORDER     = new Color(0xe2, 0xe8, 0xf0);

            TEXT_PRIMARY   = new Color(0x0f, 0x17, 0x2a);
            TEXT_MUTED     = new Color(0x64, 0x74, 0x8b);
            TEXT_DIM       = new Color(0x94, 0xa3, 0xb8);

            BUBBLE_SENT = PRIMARY_LIGHT;
            BUBBLE_RECV = BG_INPUT;
            TEXT_SENT   = TEXT_PRIMARY;
            TEXT_RECV   = TEXT_PRIMARY;
        }

        // Aliases (compatibilite descendante)
        BG_APP         = BG_MAIN;
        DIVIDER        = BORDER;
        TEXT_SECONDARY = TEXT_MUTED;
    }

    // ── Utilitaire couleur ───────────────────────────────────────────

    /** Assombrit une couleur d'un facteur [0..1] (0 = identique, 1 = noir). */
    public static Color darken(Color c, float factor) {
        if (c == null) return Color.BLACK;
        factor = Math.clamp(factor, 0f, 1f);
        return new Color(
                Math.round(c.getRed()   * (1f - factor)),
                Math.round(c.getGreen() * (1f - factor)),
                Math.round(c.getBlue()  * (1f - factor)));
    }

    /** Eclaircit une couleur d'un facteur [0..1]. */
    public static Color lighten(Color c, float factor) {
        if (c == null) return Color.WHITE;
        factor = Math.clamp(factor, 0f, 1f);
        return new Color(
                Math.round(c.getRed()   + (255 - c.getRed())   * factor),
                Math.round(c.getGreen() + (255 - c.getGreen()) * factor),
                Math.round(c.getBlue()  + (255 - c.getBlue())  * factor));
    }
}
