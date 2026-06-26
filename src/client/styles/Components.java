package client.styles;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Composants visuels réutilisables dessinés à la main.
 * Évite les BorderPainted qui cachent le texte.
 */
public class Components {

    // ── Avatar rond avec initiale ─────────────────────────────────
    public static JPanel roundAvatar(String name, int size) {
        String initial = (name != null && !name.isEmpty())
                ? name.substring(0, 1).toUpperCase() : "?";

        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.PRIMARY);
                g2.fillOval(0, 0, size - 1, size - 1);
                g2.setColor(Color.WHITE);
                g2.setFont(Theme.FONT_AVATAR);
                FontMetrics fm = g2.getFontMetrics();
                int tx = (size - fm.stringWidth(initial)) / 2;
                int ty = (size - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(initial, tx, ty);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(size, size));
        panel.setMinimumSize(new Dimension(size, size));
        panel.setMaximumSize(new Dimension(size, size));
        return panel;
    }

    // ── Bulle de message ──────────────────────────────────────────
    // isSent = true  → bulle violette à droite
    // isSent = false → bulle grise à gauche
    public static JPanel messageBubble(String text, boolean isSent, int maxWidth) {
        Color bgColor   = isSent ? Theme.BUBBLE_SENT  : Theme.BUBBLE_RECV;
        Color textColor = isSent ? Theme.TEXT_SENT    : Theme.TEXT_RECV;
        int   radius    = Theme.BUBBLE_RADIUS;

        // Label texte (wrappable via HTML)
        String html = "<html><div style='width:" + (maxWidth - 40) + "px; "
                + "font-family:Segoe UI,Arial; font-size:13px;'>"
                + escapeHtml(text) + "</div></html>";
        JLabel label = new JLabel(html);
        label.setForeground(textColor);
        label.setBorder(new EmptyBorder(9, 14, 9, 14));

        JPanel bubble = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1,
                        radius, radius);
                g2.dispose();
                // NE PAS appeler super.paintComponent pour éviter l'écrasement
            }
            @Override protected void paintChildren(Graphics g) {
                // Peindre les enfants après le fond arrondi
                super.paintChildren(g);
            }
        };
        bubble.setOpaque(false);
        bubble.add(label, BorderLayout.CENTER);
        bubble.setMaximumSize(new Dimension(maxWidth, Integer.MAX_VALUE));

        return bubble;
    }

    // ── Ligne de message (bulle + alignement) ─────────────────────
    public static JPanel messageRow(String text, boolean isSent,
                                    String senderName, int frameWidth) {
        int maxBubble = (int)(frameWidth * 0.60);
        if (maxBubble < 180) maxBubble = 180;

        JPanel bubble = messageBubble(text, isSent, maxBubble);

        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(3, 12, 3, 12));

        if (isSent) {
            row.add(Box.createHorizontalGlue());
            row.add(bubble);
        } else {
            JPanel av = roundAvatar(senderName, 32);
            row.add(av);
            row.add(Box.createHorizontalStrut(6));
            row.add(bubble);
            row.add(Box.createHorizontalGlue());
        }

        return row;
    }

    // ── Séparateur horizontal ─────────────────────────────────────
    public static JSeparator divider() {
        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.DIVIDER);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return sep;
    }

    // Échappement HTML basique
    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
    }
}