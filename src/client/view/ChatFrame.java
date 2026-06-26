package client.view;

import client.controller.ChatController;
import client.network.ClientSocket;
import client.styles.Components;
import client.styles.Theme;
import client.util.Session;
import commun.model.Message;
import commun.model.Utilisateur;
import serveur.service.UserService;
import serveur.util.LoggerUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Fenêtre principale de chat.
 * Corrections finales :
 *  - Bulles via Components.messageRow() : fond coloré dessiné AVANT le texte
 *  - Pas de double affichage : l'expéditeur affiche localement,
 *    le receiver n'affiche QUE les FROM: entrants
 *  - clientSocket.register() identifie le client sur le serveur
 *  - clientSocket.sendTo() cible uniquement le destinataire
 */
public class ChatFrame extends JFrame {

    private final Utilisateur        currentUser;
    private Utilisateur              selectedContact;

    private DefaultListModel<String> contactModel;
    private JList<String>            contactList;
    private JPanel                   messagesPanel;
    private JScrollPane              messagesScroll;
    private JTextField               messageField;
    private JLabel                   headerName;
    private JLabel                   headerStatus;

    private final ChatController chatController;
    private final ClientSocket   clientSocket;
    private final UserService    userService = new UserService();

    public ChatFrame(Utilisateur user) {
        this.currentUser  = user;
        Session session   = Session.getInstance();
        this.chatController = new ChatController(
                session.getSessionKey(), session.getPrivateKey());

        this.clientSocket = new ClientSocket("localhost", 5000);
        this.clientSocket.register(user.getUsername());
        startReceiver();

        buildUI();
        loadContacts();
        LoggerUtil.log("Chat ouvert pour " + user.getUsername());
    }

    // ── Thread de réception ──────────────────────────────────────
    private void startReceiver() {
        Thread t = new Thread(() -> {
            while (true) {
                String line = clientSocket.receive();
                if (line == null) break;

                // Seuls les messages "FROM:expediteur:texte" sont affichés
                if (line.startsWith("FROM:")) {
                    String[] parts = line.split(":", 3);
                    if (parts.length == 3) {
                        String from = parts[1];
                        String text = parts[2];
                        SwingUtilities.invokeLater(() -> {
                            if (selectedContact != null
                                    && selectedContact.getUsername().equals(from)) {
                                addBubble(text, false, from);
                            }
                        });
                    }
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    // ── Construction de l'interface ──────────────────────────────
    private void buildUI() {
        setTitle("ChatSécurisé — " + currentUser.getUsername());
        setSize(Theme.CHAT_SIZE);
        setMinimumSize(new Dimension(700, 500));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG_APP);

        add(buildSidebar(),   BorderLayout.WEST);
        add(buildChatArea(),  BorderLayout.CENTER);
    }

    // ── Sidebar contacts ─────────────────────────────────────────
    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.DIVIDER));

        // En-tête sidebar
        JPanel sideHeader = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.PRIMARY);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        sideHeader.setOpaque(false);
        sideHeader.setBorder(new EmptyBorder(14, 16, 14, 16));
        sideHeader.setPreferredSize(new Dimension(0, Theme.HEADER_HEIGHT));

        JLabel title = new JLabel("💬  Messages");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Color.WHITE);

        JPanel av = Components.roundAvatar(currentUser.getUsername(), 34);
        sideHeader.add(title, BorderLayout.CENTER);
        sideHeader.add(av,    BorderLayout.EAST);

        // Liste contacts
        contactModel = new DefaultListModel<>();
        contactList  = new JList<>(contactModel);
        contactList.setBackground(Theme.BG_SIDEBAR);
        contactList.setFixedCellHeight(Theme.CONTACT_HEIGHT);
        contactList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        contactList.setCellRenderer(new ContactRenderer());
        contactList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()
                    && contactList.getSelectedValue() != null) {
                selectedContact = userService.findByUsername(
                        contactList.getSelectedValue());
                headerName.setText(selectedContact.getUsername());
                headerStatus.setText("● En ligne");
                loadConversation();
            }
        });

        JScrollPane scroll = new JScrollPane(contactList);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        sidebar.add(sideHeader, BorderLayout.NORTH);
        sidebar.add(scroll,     BorderLayout.CENTER);
        return sidebar;
    }

    // ── Zone de chat principale ──────────────────────────────────
    private JPanel buildChatArea() {
        JPanel area = new JPanel(new BorderLayout());
        area.setBackground(Theme.BG_APP);

        // En-tête conversation
        JPanel header = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.PRIMARY);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 20, 0, 20));
        header.setPreferredSize(new Dimension(0, Theme.HEADER_HEIGHT));

        JPanel avatarHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 11));
        avatarHolder.setOpaque(false);
        JPanel av = Components.roundAvatar("?", Theme.AVATAR_SIZE);
        avatarHolder.add(av);

        headerName   = new JLabel("Sélectionnez un contact");
        headerStatus = new JLabel("");
        headerName.setFont(Theme.FONT_SUBTITLE);
        headerName.setForeground(Color.WHITE);
        headerStatus.setFont(Theme.FONT_SMALL);
        headerStatus.setForeground(new Color(200, 240, 200));

        JPanel headerText = new JPanel(new GridLayout(2, 1, 0, 2));
        headerText.setOpaque(false);
        headerText.add(headerName);
        headerText.add(headerStatus);

        header.add(avatarHolder, BorderLayout.WEST);
        header.add(headerText,   BorderLayout.CENTER);

        // Zone messages (scrollable)
        messagesPanel = new JPanel();
        messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
        messagesPanel.setBackground(Theme.BG_APP);
        messagesPanel.setBorder(new EmptyBorder(8, 0, 8, 0));

        messagesScroll = new JScrollPane(messagesPanel);
        messagesScroll.setBorder(BorderFactory.createEmptyBorder());
        messagesScroll.setBackground(Theme.BG_APP);
        messagesScroll.getViewport().setBackground(Theme.BG_APP);
        messagesScroll.getVerticalScrollBar().setUnitIncrement(20);

        area.add(header,        BorderLayout.NORTH);
        area.add(messagesScroll,BorderLayout.CENTER);
        area.add(buildInputBar(),BorderLayout.SOUTH);
        return area;
    }

    // ── Barre de saisie ──────────────────────────────────────────
    private JPanel buildInputBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setBackground(Theme.BG_WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.DIVIDER),
                new EmptyBorder(10, 16, 10, 16)));
        bar.setPreferredSize(new Dimension(0, Theme.INPUT_HEIGHT));

        messageField = Theme.styledField("");
        messageField.setFont(Theme.FONT_BODY);

        JButton sendBtn = new JButton("➤") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.PRIMARY);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
                FontMetrics fm = g2.getFontMetrics();
                String txt = "➤";
                g2.drawString(txt,
                        (getWidth() - fm.stringWidth(txt)) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        sendBtn.setPreferredSize(new Dimension(40, 40));
        sendBtn.setBorderPainted(false);
        sendBtn.setContentAreaFilled(false);
        sendBtn.setFocusPainted(false);
        sendBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        bar.add(messageField, BorderLayout.CENTER);
        bar.add(sendBtn,      BorderLayout.EAST);

        sendBtn.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());
        return bar;
    }

    // ── Chargement contacts ──────────────────────────────────────
    private void loadContacts() {
        contactModel.clear();
        userService.findAllActive().stream()
                .filter(u -> u.getUserId() != currentUser.getUserId())
                .forEach(u -> contactModel.addElement(u.getUsername()));
    }

    // ── Chargement conversation depuis DB ────────────────────────
    private void loadConversation() {
        messagesPanel.removeAll();
        if (selectedContact == null) return;

        List<Message> msgs = chatController.getConversation(
                currentUser.getUserId(), selectedContact.getUserId());

        for (Message msg : msgs) {
            String text    = chatController.readMessage(msg);
            boolean isMine = (msg.getSenderId() == currentUser.getUserId());
            String  who    = isMine ? currentUser.getUsername()
                    : selectedContact.getUsername();
            addBubble(text != null ? text : "[chiffré]", isMine, who);

            if (!msg.isRead() && msg.getReceiverId() == currentUser.getUserId())
                chatController.markAsRead(msg.getMessageId());
        }

        messagesPanel.revalidate();
        scrollBottom();
    }

    // ── Envoi d'un message ───────────────────────────────────────
    private void sendMessage() {
        if (selectedContact == null) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un contact d'abord.");
            return;
        }
        String text = messageField.getText().trim();
        if (text.isEmpty()) return;

        Message msg = chatController.sendMessage(
                currentUser.getUserId(), selectedContact.getUserId(), text);

        if (msg != null) {
            // Afficher localement (bulle droite)
            addBubble(text, true, currentUser.getUsername());
            scrollBottom();
            messageField.setText("");
            // Notifier le destinataire via socket
            clientSocket.sendTo(selectedContact.getUsername(),
                    currentUser.getUsername(), text);
        } else {
            JOptionPane.showMessageDialog(this, "Erreur d'envoi.", "Erreur",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Ajouter une bulle ────────────────────────────────────────
    private void addBubble(String text, boolean isMine, String sender) {
        JPanel row = Components.messageRow(text, isMine, sender, getWidth());
        messagesPanel.add(row);
        messagesPanel.revalidate();
        messagesPanel.repaint();
        scrollBottom();
    }

    private void scrollBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = messagesScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    // ── Renderer liste contacts ──────────────────────────────────
    private class ContactRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                                                      int idx, boolean selected, boolean focused) {

            String name = value.toString();
            JPanel cell = new JPanel(new BorderLayout(12, 0));
            cell.setOpaque(true);
            cell.setBackground(selected ? Theme.PRIMARY_LIGHT : Theme.BG_SIDEBAR);
            cell.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
                    new EmptyBorder(10, 14, 10, 14)));

            JPanel av = Components.roundAvatar(name, Theme.AVATAR_SIZE);

            JPanel info = new JPanel(new GridLayout(2, 1, 0, 2));
            info.setOpaque(false);
            JLabel nameLabel = new JLabel(name);
            nameLabel.setFont(Theme.FONT_SUBTITLE);
            nameLabel.setForeground(selected ? Theme.PRIMARY : Theme.TEXT_PRIMARY);
            JLabel statusLabel = new JLabel("Membre");
            statusLabel.setFont(Theme.FONT_SMALL);
            statusLabel.setForeground(Theme.TEXT_SECONDARY);
            info.add(nameLabel);
            info.add(statusLabel);

            cell.add(av,   BorderLayout.WEST);
            cell.add(info, BorderLayout.CENTER);
            return cell;
        }
    }
}