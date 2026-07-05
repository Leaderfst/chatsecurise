package client.styles;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Composants visuels reutilisables.
 * Les composants standard (boutons, champs) sont delegues a FlatLaf via Theme.
 * Seuls les elements applicatifs specifiques (bulles, avatars, panneaux repliables)
 * gardent un rendu personnalise.
 */
public class Components {

    // ── Avatar rond avec initiale ─────────────────────────────────
    public static JPanel roundAvatar(String name, int size) {
        return roundAvatar(name, size, false, false);
    }

    /** Avatar intelligent : utilise l'image si disponible, sinon initiale. */
    public static JPanel smartAvatar(String name, int size, String picPath) {
        if (picPath != null && !picPath.isBlank()) {
            JPanel img = imageAvatar(picPath, size);
            if (img != null) return img;
        }
        return roundAvatar(name, size);
    }

    /** Avatar a partir d'un fichier image. */
    private static JPanel imageAvatar(String path, int size) {
        try {
            java.io.File f = new java.io.File(path);
            if (f.isFile()) {
                ImageIcon icon = new ImageIcon(path);
                // new ImageIcon(...) force le chargement synchrone (MediaTracker) : sinon
                // getScaledInstance est paresseux et le cercle se dessine vide.
                final Image scaled = new ImageIcon(
                        icon.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH)).getImage();
                Dimension d = new Dimension(size, size);
                // Rendu circulaire (facon relay) : la photo est masquee par un cercle.
                JPanel p = new JPanel() {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setClip(new java.awt.geom.Ellipse2D.Float(0, 0, size, size));
                        g2.drawImage(scaled, 0, 0, size, size, this);
                        g2.dispose();
                    }
                };
                p.setOpaque(false);
                // Borne la taille, sinon BoxLayout etire le conteneur horizontalement
                // (decalait les noms/roles a droite et centrait la photo).
                p.setPreferredSize(d);
                p.setMinimumSize(d);
                p.setMaximumSize(d);
                return p;
            }
        } catch (Exception ignored) {}
        return null;
    }

    /** Avatar avec point de statut optionnel. */
    public static JPanel roundAvatar(String name, int size, boolean showStatus, boolean online) {
        String initial = (name != null && !name.isEmpty())
                ? name.substring(0, 1).toUpperCase() : "?";

        int dotSize = Math.max(8, size / 4);
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                // Dégradé simple
                g2.setColor(new Color(74, 78, 88));
                g2.fillOval(0, 0, size - 1, size - 1);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, size / 2 + 2));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (size - fm.stringWidth(initial)) / 2;
                int ty = (size - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(initial, tx, ty);
                // Point de statut
                if (showStatus) {
                    g2.setColor(online ? Theme.ONLINE : Theme.TEXT_DIM);
                    g2.fillOval(size - dotSize + 2, size - dotSize + 2, dotSize - 4, dotSize - 4);
                    g2.setColor(Theme.BG_SIDEBAR);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawOval(size - dotSize + 2, size - dotSize + 2, dotSize - 4, dotSize - 4);
                }
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(size + (showStatus ? 4 : 0), size + (showStatus ? 4 : 0)));
        panel.setMinimumSize(new Dimension(size + (showStatus ? 4 : 0), size + (showStatus ? 4 : 0)));
        panel.setMaximumSize(new Dimension(size + (showStatus ? 4 : 0), size + (showStatus ? 4 : 0)));
        return panel;
    }

    // ── Bulle de message ──────────────────────────────────────────
    public static JPanel messageBubble(String text, boolean isSent, int maxWidth) {
        Color bgColor   = isSent ? Theme.BUBBLE_SENT  : Theme.BUBBLE_RECV;
        Color textColor = isSent ? Theme.TEXT_SENT    : Theme.TEXT_RECV;
        int   radius    = Theme.BUBBLE_RADIUS;

        String html = "<html><div style='width:" + (maxWidth - 20) + "px; "
                + "font-family:Segoe UI,Arial; font-size:12px;'>"
                + escapeHtml(text) + "</div></html>";
        JLabel label = new JLabel(html);
        label.setForeground(textColor);
        label.setBorder(new EmptyBorder(4, 8, 4, 8));

        JPanel bubble = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1,
                        radius, radius);
                g2.dispose();
            }
            @Override protected void paintChildren(Graphics g) {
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
        int maxBubble = (int)(frameWidth * 0.44);
        if (maxBubble < 180) maxBubble = 180;

        JPanel bubble = messageBubble(text, isSent, maxBubble);
        JLabel senderLabel = new JLabel(senderName == null ? "" : senderName);
        senderLabel.setFont(Theme.FONT_SMALL);
        senderLabel.setForeground(Theme.TEXT_SECONDARY);

        JPanel messageStack = new JPanel();
        messageStack.setLayout(new BoxLayout(messageStack, BoxLayout.Y_AXIS));
        messageStack.setOpaque(false);
        messageStack.add(bubble);
        messageStack.add(Box.createVerticalStrut(2));
        senderLabel.setAlignmentX(isSent ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
        bubble.setAlignmentX(isSent ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
        messageStack.add(senderLabel);

        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(2, 12, 5, 12));

        if (isSent) {
            row.add(Box.createHorizontalGlue());
            row.add(messageStack);
        } else {
            JPanel av = roundAvatar(senderName, 26);
            row.add(av);
            row.add(Box.createHorizontalStrut(6));
            row.add(messageStack);
            row.add(Box.createHorizontalGlue());
        }

        return row;
    }

    // ── Message systeme (centre, lignes horizontales) ─────────────
    public static JPanel systemMessageRow(String text) {
        JLabel label = new JLabel(escapeHtml(text));
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(Theme.TEXT_DIM);
        label.setBorder(new EmptyBorder(0, 10, 0, 10));

        JPanel row = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.BORDER);
                int y = getHeight() / 2;
                g.drawLine(20, y, getWidth() - 20, y);
            }
        };
        row.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(14, 12, 14, 12));
        // Meme alignementX que les lignes de message : un melange 0.5/0.0 casse
        // le BoxLayout du panneau (lignes non etirees, decalees a droite).
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setOpaque(true);
        label.setBackground(Theme.BG_MAIN);
        row.add(label);
        return row;
    }

    // ── Carte blanche (fond de formulaire) ────────────────────────
    public static JPanel cardPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(Theme.BG_WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.DIVIDER, 1, true),
                new EmptyBorder(12, 12, 12, 12)));
        Theme.registerPanel(panel, "card");
        return panel;
    }

    // ── Panneau repliable (collapsible) ───────────────────────────
    public static JPanel collapsiblePanel(String title, JComponent content, boolean startExpanded) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.BG_SIDEBAR);
        Theme.registerPanel(panel, "sidebar");

        // Header cliquable
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setBackground(Theme.BG_SIDEBAR);
        Theme.registerPanel(header, "sidebar");
        header.setBorder(new EmptyBorder(8, 14, 8, 14));
        header.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        titleLabel.setForeground(Theme.TEXT_SECONDARY);

        JLabel chevron = new JLabel(startExpanded ? "▼" : "▶");
        chevron.setFont(Theme.FONT_SMALL);
        chevron.setForeground(Theme.TEXT_SECONDARY);

        header.add(titleLabel, BorderLayout.WEST);
        header.add(chevron, BorderLayout.EAST);

        // Contenu
        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Theme.BG_SIDEBAR);
        Theme.registerPanel(body, "sidebar");
        body.setVisible(startExpanded);
        body.add(content, BorderLayout.CENTER);

        // Toggle action
        header.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                boolean expanded = body.isVisible();
                body.setVisible(!expanded);
                chevron.setText(expanded ? "▶" : "▼");
                panel.revalidate();
                panel.repaint();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                header.setBackground(Theme.BG_MUTED);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                header.setBackground(Theme.BG_SIDEBAR);
            }
        });

        panel.add(header, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    // ── Bouton toggle moderne (delegue a FlatLaf) ─────────────────
    public static JToggleButton createToggle(String text) {
        JToggleButton toggle = new JToggleButton(text);
        toggle.setFont(Theme.FONT_BUTTON);
        toggle.setFocusPainted(false);
        toggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        toggle.setBorder(new EmptyBorder(8, 14, 8, 14));
        // FlatLaf gere le style selectionne / non-selectionne
        return toggle;
    }

    // ── Groupe de messages : avatar + auteur/heure + texte ───────────
    private static final int AVATAR_SZ = 28;
    private static final int GAP = 8;

    // Largeur de la gouttiere avatar (avatar 36 + espacement 12) — reference relay.
    private static final int MSG_AVATAR = 36;
    private static final int MSG_GUTTER = MSG_AVATAR + 12;

    public static JPanel messageGroupStart(String author, java.time.LocalTime time,
                                           String text, boolean isMine, boolean isYou,
                                           int frameWidth, String profilePicPath) {
        // Mes propres messages sont alignes a droite ; ceux des autres a gauche.
        final float ax = isMine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT;

        JComponent avatar = smartAvatar(author, MSG_AVATAR, profilePicPath);
        avatar.setAlignmentY(Component.TOP_ALIGNMENT);

        JLabel authorLabel = new JLabel(isYou ? "you" : author);
        authorLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        authorLabel.setForeground(isYou ? Theme.ACCENT : Theme.TEXT_PRIMARY);

        JLabel timeLabel = new JLabel(formatTime(time));
        timeLabel.setFont(new Font("Consolas", Font.PLAIN, 11));
        timeLabel.setForeground(Theme.TEXT_DIM);

        JPanel metaRow = new JPanel(new FlowLayout(isMine ? FlowLayout.RIGHT : FlowLayout.LEFT, 8, 0));
        metaRow.setOpaque(false);
        metaRow.setAlignmentX(ax);
        if (isMine) { metaRow.add(timeLabel); metaRow.add(authorLabel); }   // nom pres de l'avatar (a droite)
        else        { metaRow.add(authorLabel); metaRow.add(timeLabel); }
        metaRow.setMaximumSize(metaRow.getPreferredSize());

        int maxText = Math.max((int) (frameWidth * 0.58), 200);
        JComponent content = buildMessageContent(text, maxText);
        content.setAlignmentX(ax);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setAlignmentY(Component.TOP_ALIGNMENT);
        body.add(metaRow);
        body.add(content);

        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(8, 20, 2, 12));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (isMine) {
            row.add(Box.createHorizontalGlue());
            row.add(body);
            row.add(Box.createHorizontalStrut(12));
            row.add(avatar);
        } else {
            row.add(avatar);
            row.add(Box.createHorizontalStrut(12));
            row.add(body);
            row.add(Box.createHorizontalGlue());
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    // ── Suite d'un groupe ────────────────────────────────────────────
    public static JPanel messageContinuation(java.time.LocalTime time, String text,
                                             int frameWidth, boolean isMine) {
        // Heure inline dans la gouttiere avatar, puis texte aligne sous le groupe.
        JLabel timeLabel = new JLabel(formatTimeShort(time), SwingConstants.CENTER);
        timeLabel.setFont(new Font("Consolas", Font.PLAIN, 10));
        timeLabel.setForeground(Theme.TEXT_DIM);
        Dimension tw = new Dimension(MSG_GUTTER, 20);
        timeLabel.setPreferredSize(tw);
        timeLabel.setMinimumSize(tw);
        timeLabel.setMaximumSize(tw);
        timeLabel.setAlignmentY(Component.TOP_ALIGNMENT);

        int maxText = Math.max((int) (frameWidth * 0.58), 200);
        JComponent content = buildMessageContent(text, maxText);
        content.setAlignmentY(Component.TOP_ALIGNMENT);

        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(0, 20, 2, 12));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (isMine) {                       // miroir : texte a droite, heure dans la gouttiere de droite
            row.add(Box.createHorizontalGlue());
            row.add(content);
            row.add(timeLabel);
        } else {
            row.add(timeLabel);
            row.add(content);
            row.add(Box.createHorizontalGlue());
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private static String colorHex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    // ── Separateur de date (ligne traversante avec texte centre) ────
    public static JPanel dateDivider(String label) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(Theme.TEXT_DIM);

        JPanel row = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.BORDER);
                int y = getHeight() / 2;
                g.drawLine(24, y, getWidth() - 24, y);
            }
        };
        row.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(10, 12, 16, 12));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);   // coherent avec les lignes de message
        lbl.setOpaque(true);
        lbl.setBackground(Theme.BG_MAIN);
        lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
        row.add(lbl);
        return row;
    }

    /** Retourne un composant texte ou image selon le contenu. */
    private static JComponent buildMessageContent(String text, int maxWidth) {
        if (text.startsWith("IMG:")) {
            try {
                String[] parts = text.split(":", 3);
                if (parts.length == 3) {
                    byte[] imgBytes = java.util.Base64.getDecoder().decode(parts[2]);
                    ImageIcon icon = new ImageIcon(imgBytes);
                    int maxImgW = Math.min(maxWidth, 300);
                    Image scaled = icon.getImage().getScaledInstance(maxImgW, -1, Image.SCALE_SMOOTH);
                    JLabel imgLabel = new JLabel(new ImageIcon(scaled));
                    imgLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                    imgLabel.setAlignmentY(Component.TOP_ALIGNMENT);   // fixed: top-align like avatar/timeLabel
                    imgLabel.setBorder(new EmptyBorder(2, 0, 2, 0));
                    return imgLabel;
                }
                // fixed: malformed IMG: payload now gets an explicit placeholder, not raw base64 as text
                text = "[image malformee]";
            } catch (Exception e) {
                text = "[image illisible]";   // fixed: no longer falls through to raw base64 text
            }
        }

        JTextArea textArea = new JTextArea(text);
        textArea.setEditable(false);
        textArea.setFocusable(false);
        textArea.setOpaque(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setBorder(null);
        Font font = new Font("Segoe UI", Font.PLAIN, 13);
        textArea.setFont(font);
        textArea.setForeground(Theme.TEXT_PRIMARY);
        textArea.setAlignmentY(Component.TOP_ALIGNMENT);   // top-align like avatar/timeLabel

        // Largeur ajustee au contenu (cap a maxWidth) : indispensable pour que
        // l'alignement a droite se lise correctement (sinon le bloc reste pleine largeur).
        FontMetrics fm = textArea.getFontMetrics(font);
        int widest = 0;
        for (String line : text.split("\n", -1)) widest = Math.max(widest, fm.stringWidth(line));
        int w = Math.min(widest + 6, maxWidth);
        if (w < 16) w = 16;
        textArea.setSize(new Dimension(w, Short.MAX_VALUE));
        Dimension d = new Dimension(w, textArea.getPreferredSize().height);
        textArea.setPreferredSize(d);
        textArea.setMaximumSize(d);
        textArea.setMinimumSize(d);

        return textArea;
    }

    private static String formatTime(java.time.LocalTime time) {
        int h = time.getHour();
        int m = time.getMinute();
        String ampm = h >= 12 ? "PM" : "AM";
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return h12 + ":" + (m < 10 ? "0" : "") + m + " " + ampm;
    }

    /** Heure courte 24h (HH:mm) pour les lignes de continuation, facon relay. */
    private static String formatTimeShort(java.time.LocalTime time) {
        return String.format("%02d:%02d", time.getHour(), time.getMinute());
    }

    // ── Separateur horizontal ─────────────────────────────────────
    public static JSeparator divider() {
        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.DIVIDER);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return sep;
    }

    // ── Utilitaire HTML ───────────────────────────────────────────
    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
    }
}
