package client.view;

import client.network.ClientSocket;
import client.styles.Components;
import client.styles.Theme;
import client.util.Session;
import commun.model.ChatServerInfo;
import commun.model.Utilisateur;
import serveur.dao.DatabaseConnection;
import serveur.service.ChatServerService;
import serveur.util.LoggerUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Fenetre principale orientee salons.
 */
public class ChatFrame extends JFrame {

    private final Utilisateur currentUser;
    private final ChatServerService chatServerService = new ChatServerService();
    private final ClientSocket clientSocket;

    private DefaultListModel<ChatServerInfo> serverModel;
    private JList<ChatServerInfo> serverList;
    private JPanel messagesPanel;
    private JScrollPane messagesScroll;
    private JTextField messageField;
    private JLabel headerName;
    private JLabel headerStatus;
    private JButton sendBtn;
    private JButton leaveBtn;
    private JButton startBtn;
    private JButton stopBtn;
    private JButton broadcastBtn;
    private JButton logoutBtn;

    private ChatServerInfo selectedServer;
    private final Set<Integer> unreadServerIds = new HashSet<>();

    public ChatFrame(Utilisateur user) {
        this.currentUser = user;
        String host = DatabaseConnection.getConfig("server.host", "SERVER_HOST");
        int port = DatabaseConnection.getIntConfig("server.port", "SERVER_PORT", 5000);
        this.clientSocket = new ClientSocket(host.isBlank() ? "localhost" : host, port);

        buildUI();
        loadServers();
        if (clientSocket.isConnected()) {
            this.clientSocket.register(user.getUsername());
            startReceiver();
        } else {
            headerStatus.setText("Serveur socket indisponible sur " + host + ":" + port);
            setMessagingEnabled(false);
            JOptionPane.showMessageDialog(this,
                    "Impossible de se connecter au serveur " + host + ":" + port
                            + ". Demarrez MainServer avant d'ouvrir le chat.",
                    "Connexion refusee",
                    JOptionPane.ERROR_MESSAGE);
        }

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnectFromServer();
                clientSocket.close();
            }
        });

        LoggerUtil.log("Chat ouvert pour " + user.getUsername());
    }

    private void startReceiver() {
        Thread t = new Thread(() -> {
            while (clientSocket.isConnected()) {
                String line = clientSocket.receive();
                if (line == null) break;
                SwingUtilities.invokeLater(() -> handleServerLine(line));
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private void handleServerLine(String line) {
        if (line.startsWith("OK:")) {
            headerStatus.setText(line.substring(3));
            return;
        }
        if (line.startsWith("JOINED:")) {
            String[] parts = line.split(":", 3);
            if (parts.length == 3) {
                headerName.setText(parts[2]);
                headerStatus.setText("Connecte au serveur");
                addSystemMessage("Vous avez rejoint " + parts[2] + ".");
                setMessagingEnabled(true);
            }
            return;
        }
        if ("LEFT_SERVER".equals(line)) {
            addSystemMessage("Session serveur deconnectee.");
            clearSelectedServer();
            return;
        }
        if (line.startsWith("FROM_SERVER:")) {
            String[] parts = line.split(":", 4);
            if (parts.length == 4) {
                int serverId = parseServerId(parts[1]);
                if (selectedServer != null && selectedServer.getServerId() == serverId) {
                    addBubble(parts[3], currentUser.getUsername().equals(parts[2]), parts[2]);
                } else if (serverId > 0) {
                    markServerUnread(serverId);
                }
            }
            return;
        }
        if (line.startsWith("SERVER_BADGE:")) {
            int serverId = parseServerId(line.substring(13));
            if (serverId > 0 && (selectedServer == null || selectedServer.getServerId() != serverId)) {
                markServerUnread(serverId);
            }
            return;
        }
        if (line.startsWith("ADMIN_BROADCAST:")) {
            String[] parts = line.split(":", 3);
            if (parts.length == 3) {
                addSystemMessage("[Admin " + parts[1] + "] " + parts[2]);
            }
            return;
        }
        if (line.startsWith("SERVER_STOPPED:")) {
            String serverId = line.substring(15);
            if (selectedServer != null
                    && Integer.toString(selectedServer.getServerId()).equals(serverId)) {
                addSystemMessage("Ce serveur a ete arrete par un administrateur.");
                clearSelectedServer();
            }
            loadServers();
            return;
        }
        if (line.startsWith("ADMIN_OK:")) {
            addSystemMessage(line.substring(9));
            loadServers();
            return;
        }
        if (line.startsWith("ERROR:")) {
            JOptionPane.showMessageDialog(this, line.substring(6), "Erreur",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void buildUI() {
        setTitle("ChatSecurise - " + currentUser.getUsername());
        setSize(Theme.CHAT_SIZE);
        setMinimumSize(new Dimension(760, 520));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG_APP);

        add(buildSidebar(), BorderLayout.WEST);
        add(buildChatArea(), BorderLayout.CENTER);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.DIVIDER));

        JPanel sideHeader = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.PRIMARY);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        sideHeader.setOpaque(false);
        sideHeader.setBorder(new EmptyBorder(14, 16, 14, 16));
        sideHeader.setPreferredSize(new Dimension(0, Theme.HEADER_HEIGHT));

        JLabel title = new JLabel(currentUser.isAdmin() ? "Administration" : "Serveurs");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Color.WHITE);
        sideHeader.add(title, BorderLayout.CENTER);
        sideHeader.add(Components.roundAvatar(currentUser.getUsername(), 34), BorderLayout.EAST);

        serverModel = new DefaultListModel<>();
        serverList = new JList<>(serverModel);
        serverList.setBackground(Theme.BG_SIDEBAR);
        serverList.setFixedCellHeight(Theme.CONTACT_HEIGHT);
        serverList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        serverList.setCellRenderer(new ServerRenderer());
        serverList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && serverList.getSelectedValue() != null) {
                joinSelectedServer(serverList.getSelectedValue());
            }
        });

        JScrollPane scroll = new JScrollPane(serverList);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        sidebar.add(sideHeader, BorderLayout.NORTH);
        sidebar.add(scroll, BorderLayout.CENTER);
        sidebar.add(buildSidebarFooter(), BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildSidebarFooter() {
        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBackground(Theme.BG_SIDEBAR);
        footer.setBorder(new EmptyBorder(10, 12, 12, 12));

        leaveBtn = Theme.secondaryButton("Se deconnecter du serveur");
        leaveBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        leaveBtn.addActionListener(e -> disconnectFromServer());
        footer.add(leaveBtn);

        footer.add(Box.createVerticalStrut(8));
        logoutBtn = Theme.secondaryButton("Se deconnecter");
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        logoutBtn.addActionListener(e -> logout());
        footer.add(logoutBtn);

        if (currentUser.isAdmin()) {
            footer.add(Box.createVerticalStrut(8));
            startBtn = Theme.primaryButton("Demarrer");
            stopBtn = Theme.secondaryButton("Arreter");
            broadcastBtn = Theme.primaryButton("Diffuser");
            startBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            stopBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            broadcastBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            startBtn.addActionListener(e -> adminSetSelectedServer(true));
            stopBtn.addActionListener(e -> adminSetSelectedServer(false));
            broadcastBtn.addActionListener(e -> adminBroadcast());
            footer.add(startBtn);
            footer.add(Box.createVerticalStrut(6));
            footer.add(stopBtn);
            footer.add(Box.createVerticalStrut(6));
            footer.add(broadcastBtn);
        }
        return footer;
    }

    private JPanel buildChatArea() {
        JPanel area = new JPanel(new BorderLayout());
        area.setBackground(Theme.BG_APP);

        JPanel header = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.PRIMARY);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 20, 0, 20));
        header.setPreferredSize(new Dimension(0, Theme.HEADER_HEIGHT));

        headerName = new JLabel("Selectionnez un serveur");
        headerStatus = new JLabel("Un utilisateur ne peut etre connecte qu'a un serveur a la fois.");
        headerName.setFont(Theme.FONT_SUBTITLE);
        headerName.setForeground(Color.WHITE);
        headerStatus.setFont(Theme.FONT_SMALL);
        headerStatus.setForeground(new Color(220, 210, 245));

        JPanel headerText = new JPanel(new GridLayout(2, 1, 0, 2));
        headerText.setOpaque(false);
        headerText.add(headerName);
        headerText.add(headerStatus);
        header.add(Components.roundAvatar("#", Theme.AVATAR_SIZE), BorderLayout.WEST);
        header.add(headerText, BorderLayout.CENTER);

        messagesPanel = new JPanel();
        messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
        messagesPanel.setBackground(Theme.BG_APP);
        messagesPanel.setBorder(new EmptyBorder(8, 0, 8, 0));

        messagesScroll = new JScrollPane(messagesPanel);
        messagesScroll.setBorder(BorderFactory.createEmptyBorder());
        messagesScroll.setBackground(Theme.BG_APP);
        messagesScroll.getViewport().setBackground(Theme.BG_APP);
        messagesScroll.getVerticalScrollBar().setUnitIncrement(20);

        area.add(header, BorderLayout.NORTH);
        area.add(messagesScroll, BorderLayout.CENTER);
        area.add(buildInputBar(), BorderLayout.SOUTH);
        setMessagingEnabled(false);
        return area;
    }

    private JPanel buildInputBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setBackground(Theme.BG_WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.DIVIDER),
                new EmptyBorder(10, 16, 10, 16)));
        bar.setPreferredSize(new Dimension(0, Theme.INPUT_HEIGHT));

        messageField = Theme.styledField("");
        messageField.setFont(Theme.FONT_BODY);

        sendBtn = Theme.primaryButton("Envoyer");
        sendBtn.setPreferredSize(new Dimension(110, 40));
        sendBtn.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());

        bar.add(messageField, BorderLayout.CENTER);
        bar.add(sendBtn, BorderLayout.EAST);
        return bar;
    }

    private void loadServers() {
        List<ChatServerInfo> servers = currentUser.isAdmin()
                ? chatServerService.findAll()
                : chatServerService.findAvailableForUser();
        serverModel.clear();
        servers.forEach(serverModel::addElement);
    }

    private void joinSelectedServer(ChatServerInfo server) {
        if (!clientSocket.isConnected()) {
            JOptionPane.showMessageDialog(this, "Le serveur socket n'est pas connecte.");
            return;
        }
        if (selectedServer != null && selectedServer.getServerId() == server.getServerId()) {
            return;
        }
        messagesPanel.removeAll();
        messagesPanel.revalidate();
        messagesPanel.repaint();
        selectedServer = server;
        unreadServerIds.remove(server.getServerId());
        serverList.repaint();
        headerName.setText(server.getName());
        headerStatus.setText("Connexion en cours...");
        setMessagingEnabled(false);
        clientSocket.joinServer(server.getServerId());
    }

    private void sendMessage() {
        if (!clientSocket.isConnected()) {
            JOptionPane.showMessageDialog(this, "Le serveur socket n'est pas connecte.");
            return;
        }
        if (selectedServer == null) {
            JOptionPane.showMessageDialog(this, "Selectionnez un serveur d'abord.");
            return;
        }
        String text = messageField.getText().trim();
        if (text.isEmpty()) return;
        clientSocket.sendServerMessage(text);
        addBubble(text, true, currentUser.getUsername());
        messageField.setText("");
    }

    private void disconnectFromServer() {
        if (selectedServer != null) {
            clientSocket.leaveServer();
        }
    }

    private void logout() {
        disconnectFromServer();
        clientSocket.close();
        Session.getInstance().close();
        new LoginFrame().setVisible(true);
        dispose();
    }

    private void clearSelectedServer() {
        selectedServer = null;
        serverList.clearSelection();
        headerName.setText("Selectionnez un serveur");
        headerStatus.setText("Deconnecte");
        setMessagingEnabled(false);
    }

    private void setMessagingEnabled(boolean enabled) {
        if (messageField != null) messageField.setEnabled(enabled);
        if (sendBtn != null) sendBtn.setEnabled(enabled);
        if (leaveBtn != null) leaveBtn.setEnabled(enabled);
    }

    private void adminSetSelectedServer(boolean running) {
        ChatServerInfo server = serverList.getSelectedValue();
        if (server == null) {
            JOptionPane.showMessageDialog(this, "Selectionnez un serveur.");
            return;
        }
        if (running) {
            clientSocket.adminStartServer(server.getServerId());
        } else {
            clientSocket.adminStopServer(server.getServerId());
        }
    }

    private void adminBroadcast() {
        String content = JOptionPane.showInputDialog(this, "Message a diffuser :");
        if (content != null && !content.trim().isEmpty()) {
            clientSocket.adminBroadcast(content.trim());
        }
    }

    private void addBubble(String text, boolean isMine, String sender) {
        JPanel row = Components.messageRow(text, isMine, sender, getWidth());
        messagesPanel.add(row);
        messagesPanel.revalidate();
        messagesPanel.repaint();
        scrollBottom();
    }

    private void addSystemMessage(String text) {
        JPanel row = Components.systemMessageRow(text);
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

    private int parseServerId(String serverIdText) {
        try {
            return Integer.parseInt(serverIdText.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void markServerUnread(int serverId) {
        unreadServerIds.add(serverId);
        serverList.repaint();
    }

    private class ServerRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                                                      int idx, boolean selected, boolean focused) {
            ChatServerInfo server = (ChatServerInfo) value;
            JPanel cell = new JPanel(new BorderLayout(12, 0));
            cell.setOpaque(true);
            cell.setBackground(selected ? Theme.PRIMARY_LIGHT : Theme.BG_SIDEBAR);
            cell.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
                    new EmptyBorder(10, 14, 10, 14)));

            JPanel info = new JPanel(new GridLayout(2, 1, 0, 2));
            info.setOpaque(false);
            JLabel nameLabel = new JLabel(server.getName());
            nameLabel.setFont(Theme.FONT_SUBTITLE);
            nameLabel.setForeground(selected ? Theme.PRIMARY : Theme.TEXT_PRIMARY);
            JLabel statusLabel = new JLabel(server.isRunning() ? "En ligne" : "Arrete");
            statusLabel.setFont(Theme.FONT_SMALL);
            statusLabel.setForeground(server.isRunning()
                    ? new Color(35, 135, 80)
                    : new Color(170, 70, 70));
            info.add(nameLabel);
            info.add(statusLabel);

            JPanel leading = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            leading.setOpaque(false);
            leading.add(unreadBadge(server.getServerId()));
            leading.add(Box.createHorizontalStrut(6));
            leading.add(Components.roundAvatar(server.getName(), Theme.AVATAR_SIZE));

            cell.add(leading, BorderLayout.WEST);
            cell.add(info, BorderLayout.CENTER);
            return cell;
        }

        private JComponent unreadBadge(int serverId) {
            boolean unread = unreadServerIds.contains(serverId);
            JPanel badge = new JPanel() {
                @Override protected void paintComponent(Graphics g) {
                    if (!unread) return;
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(220, 55, 70));
                    g2.fillOval(1, 16, 10, 10);
                    g2.dispose();
                }
            };
            badge.setOpaque(false);
            badge.setPreferredSize(new Dimension(12, Theme.AVATAR_SIZE));
            return badge;
        }
    }
}
