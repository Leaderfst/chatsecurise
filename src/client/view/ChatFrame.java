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
import client.crypto.AESUtil;
import client.crypto.RoomCipher;
import serveur.security.RSAKeyManager;

import javax.crypto.SecretKey;
import java.awt.*;
import java.awt.event.*;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.LocalTime;
import java.util.List;
import java.util.*;

/**
 * Fenetre principale — layout 4 colonnes :
 * [server rail] [sidebar rooms] [chat] [members toujours visible]
 */
public class ChatFrame extends JFrame {

    private final Utilisateur currentUser;
    private final ChatServerService chatServerService = new ChatServerService();
    private final ClientSocket clientSocket;

    // Modeles
    private final DefaultListModel<ChatServerInfo> serverModel = new DefaultListModel<>();
    private final DefaultListModel<String> privateListModel = new DefaultListModel<>();
    private JList<ChatServerInfo> serverList;
    private JList<String> privateList;
    private final Map<Integer, List<Msg>> roomMessages = new HashMap<>();
    private final Map<String, List<Msg>> privateMessages = new HashMap<>();
    private final Set<Integer> unreadServerIds = new HashSet<>();
    private final Map<String, String> profilePics = new HashMap<>(); // username → picPath
    private final Set<String> onlineUsernames = java.util.concurrent.ConcurrentHashMap.newKeySet(); // presence temps reel

    // UI components
    private JPanel titleBar, serverIconList, memberPanel, memberListContainer;
    private JPanel messagesPanel;
    private JScrollPane messagesScroll;
    private JTextField messageField;
    private JLabel headerName, headerStatus, headerHash, sidebarSubtitle;

    // Etat
    private ChatServerInfo selectedServer;
    private String selectedPrivatePeer;
    private Point titleDragOffset;

    public ChatFrame(Utilisateur user) {
        this.currentUser = user;
        String host = DatabaseConnection.getConfig("client.connect.host", "CLIENT_CONNECT_HOST");
        int port = DatabaseConnection.getIntConfig("client.connect.port", "CLIENT_CONNECT_PORT", 5000);
        this.clientSocket = new ClientSocket(host.isBlank() ? "localhost" : host, port);

        buildUI();
        loadServers();
        if (clientSocket.isConnected()) {
            clientSocket.register(user.getUsername());
            startReceiver();
            SwingUtilities.invokeLater(this::refreshMemberPanel);
        } else {
            headerStatus.setText("Serveur socket indisponible");
            setMessagingEnabled(false);
            JOptionPane.showMessageDialog(this,
                    "Impossible de se connecter au serveur " + host + ":" + port
                            + ". Demarrez MainServer avant d'ouvrir le chat.",
                    "Connexion refusee", JOptionPane.ERROR_MESSAGE);
        }

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                disconnectFromServer();
                clientSocket.close();
            }
        });
        LoggerUtil.log("Chat ouvert pour " + user.getUsername());
    }

    // ═══════════════════════════════════════════════════════════════
    //  RESEAU
    // ═══════════════════════════════════════════════════════════════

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
        if (line.startsWith("OK:")) { headerStatus.setText(line.substring(3)); return; }
        if (line.startsWith("ONLINE_USERS:")) {
            String csv = line.substring(13);
            onlineUsernames.clear();
            if (!csv.isBlank())
                for (String u : csv.split(",")) if (!u.isBlank()) onlineUsernames.add(u.trim());
            refreshMemberPanel();
            return;
        }
        if (line.startsWith("JOINED:")) {
            String[] p = line.split(":", 3);
            if (p.length == 3) {
                headerHash.setText("#");
                headerName.setText(p[2]);
                headerStatus.setText("Connecte");
                addRoomSystemMsg(parseServerId(p[1]), "Vous avez rejoint " + p[2] + ".");
                renderMessages(); refreshMemberPanel(); setMessagingEnabled(true);
            }
            return;
        }
        if ("LEFT_SERVER".equals(line)) { addSystemMsg("Session serveur deconnectee."); clearSelectedServer(); return; }
        if (line.startsWith("FROM_SERVER:")) {
            String[] p = line.split(":", 4);
            if (p.length == 4) {
                int sid = parseServerId(p[1]);
                boolean mine = currentUser.getUsername().equals(p[2]);
                String content = p[3];
                if (RoomCipher.isSealed(content)) {
                    try {
                        content = RoomCipher.open(content, currentUser.getUsername(),
                                Session.getInstance().getPrivateKey());
                        LoggerUtil.log("[AES] Message de salon dechiffre (de " + p[2] + ")");
                    } catch (Exception e) {
                        LoggerUtil.error("[CRYPTO] Dechiffrement salon impossible : " + e.getMessage());
                        content = RoomCipher.UNDECIPHERABLE;
                    }
                }
                addRoomBubble(sid, content, mine, p[2]);
                if (sid > 0 && !isActiveRoom(sid)) markServerUnread(sid);
            }
            return;
        }
        if (line.startsWith("FROM:")) {
            String[] p = line.split(":", 3);
            if (p.length == 3) showPrivateMsg(p[1], p[2], false);
            return;
        }
        if (line.startsWith("PRIVATE_SENT:")) {
            String[] p = line.split(":", 3);
            if (p.length == 3) showPrivateMsg(p[1], p[2], true);
            return;
        }
        if (line.startsWith("SERVER_BADGE:")) {
            int sid = parseServerId(line.substring(13));
            if (sid > 0 && (selectedServer == null || selectedServer.getServerId() != sid))
                markServerUnread(sid);
            return;
        }
        if (line.startsWith("ADMIN_BROADCAST:")) {
            String[] p = line.split(":", 3);
            if (p.length == 3) addSystemMsg("Annonce admin [" + p[1] + "] " + p[2]);
            return;
        }
        if (line.startsWith("SERVER_STOPPED:")) {
            if (selectedServer != null && Integer.toString(selectedServer.getServerId()).equals(line.substring(15))) {
                addSystemMsg("Ce serveur a ete arrete."); clearSelectedServer();
            }
            loadServers(); return;
        }
        if (line.startsWith("ADMIN_OK:")) { addSystemMsg(line.substring(9)); loadServers(); return; }
        if (line.startsWith("ERROR:")) {
            JOptionPane.showMessageDialog(this, line.substring(6), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ═══════════════════════════════════════════════════════════════
    //  UI PRINCIPALE
    // ═══════════════════════════════════════════════════════════════

    private void buildUI() {
        setTitle("ChatSecurise - " + currentUser.getUsername());
        setIconImages(Theme.appIcons());
        setUndecorated(true);
        setSize(Theme.CHAT_SIZE);
        setMinimumSize(new Dimension(900, 520));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG_RAIL);
        root.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1));
        setContentPane(root);

        titleBar = buildTitleBar();
        root.add(titleBar, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.X_AXIS));
        body.setBackground(Theme.BG_RAIL);
        body.add(buildServerRail());
        body.add(buildSidebar());
        body.add(buildChatArea());
        body.add(buildMemberPanel());
        root.add(body, BorderLayout.CENTER);
    }

    // ── BARRE DE TITRE ──────────────────────────────────────────

    private JPanel buildTitleBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.BG_SIDEBAR);
        Theme.registerPanel(bar, "sidebar");
        bar.setPreferredSize(new Dimension(0, 34));
        bar.setBorder(new EmptyBorder(0, 10, 0, 4));

        titleDragOffset = new Point();
        bar.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) { titleDragOffset.setLocation(e.getPoint()); }
        });
        bar.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseDragged(MouseEvent e) {
                Point p = e.getLocationOnScreen();
                setLocation(p.x - titleDragOffset.x, p.y - titleDragOffset.y);
            }
        });

        JLabel appLabel = new JLabel("  ChatSecurise");
        appLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        appLabel.setForeground(Theme.TEXT_SECONDARY);
        bar.add(appLabel, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 1, 0));
        right.setOpaque(false);

        JButton minBtn = Theme.titleBarButton(" — ");
        minBtn.addActionListener(e -> setState(Frame.ICONIFIED));
        JButton maxBtn = Theme.titleBarButton(" ☐ ");
        maxBtn.addActionListener(e -> setExtendedState(
                (getExtendedState() & Frame.MAXIMIZED_BOTH) != 0 ? Frame.NORMAL : Frame.MAXIMIZED_BOTH));
        JButton closeBtn = Theme.titleBarButton(" ✕ ");
        closeBtn.addActionListener(e -> { disconnectFromServer(); clientSocket.close(); Session.getInstance().close(); dispose(); });

        right.add(minBtn); right.add(maxBtn); right.add(closeBtn);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ── SERVER RAIL ─────────────────────────────────────────────

    private JPanel buildServerRail() {
        JPanel rail = new JPanel();
        rail.setLayout(new BoxLayout(rail, BoxLayout.Y_AXIS));
        rail.setBackground(Theme.BG_RAIL);
        Theme.registerPanel(rail, "rail");
        rail.setPreferredSize(new Dimension(Theme.RAIL_WIDTH, Integer.MAX_VALUE));
        rail.setMaximumSize(new Dimension(Theme.RAIL_WIDTH, Integer.MAX_VALUE));
        rail.setBorder(new EmptyBorder(12, 0, 12, 0));

        serverIconList = new JPanel();
        serverIconList.setLayout(new BoxLayout(serverIconList, BoxLayout.Y_AXIS));
        serverIconList.setBackground(Theme.BG_RAIL);
        serverIconList.setAlignmentX(Component.CENTER_ALIGNMENT);

        rail.add(serverIconList);
        refreshServerRail();

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Theme.BG_RAIL);
        wrapper.setPreferredSize(new Dimension(Theme.RAIL_WIDTH, Integer.MAX_VALUE));
        wrapper.setMaximumSize(new Dimension(Theme.RAIL_WIDTH, Integer.MAX_VALUE));
        wrapper.add(rail, BorderLayout.NORTH);
        return wrapper;
    }

    private void refreshServerRail() {
        serverIconList.removeAll();
        for (int i = 0; i < serverModel.size(); i++) {
            serverIconList.add(buildServerIcon(serverModel.get(i)));
            serverIconList.add(Box.createVerticalStrut(10));
        }
        if (currentUser.isAdmin()) {
            JSeparator sep = new JSeparator(SwingConstants.HORIZONTAL);
            sep.setForeground(Theme.BORDER);
            sep.setMaximumSize(new Dimension(32, 1));
            sep.setAlignmentX(Component.CENTER_ALIGNMENT);
            serverIconList.add(sep);
            serverIconList.add(Box.createVerticalStrut(10));
            JLabel addBtn = new JLabel("+", SwingConstants.CENTER);
            addBtn.setFont(new Font("Segoe UI", Font.PLAIN, 20));
            addBtn.setForeground(Theme.ACCENT);
            Dimension d = new Dimension(Theme.SERVER_ICON_SIZE, Theme.SERVER_ICON_SIZE);
            addBtn.setPreferredSize(d); addBtn.setMaximumSize(d);
            addBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            addBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            addBtn.setToolTipText("Nouveau salon");
            addBtn.setBorder(BorderFactory.createDashedBorder(Theme.ACCENT_DIM, 2, 2, 16, true));
            addBtn.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) { showCreateServerDialog(); }
            });
            serverIconList.add(addBtn);
        }
        serverIconList.revalidate(); serverIconList.repaint();
    }

    private JPanel buildServerIcon(ChatServerInfo server) {
        boolean active = selectedServer != null && selectedServer.getServerId() == server.getServerId();
        String initials = server.getName().length() >= 2
                ? server.getName().substring(0, 2).toUpperCase() : server.getName().toUpperCase();

        JPanel icon = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (active) { g2.setColor(Theme.ACCENT); g2.fillRoundRect(4, 10, 4, 26, 4, 4); }
                g2.setColor(active ? Theme.ACCENT_DIM : new Color(50, 55, 68));
                int arc = active ? 14 : 16;
                g2.fillRoundRect(8, 0, Theme.SERVER_ICON_SIZE - 1, Theme.SERVER_ICON_SIZE - 1, arc, arc);
                g2.setColor(active ? Theme.ACCENT : Theme.TEXT_MUTED);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                int tx = 8 + (Theme.SERVER_ICON_SIZE - fm.stringWidth(initials)) / 2;
                int ty = (Theme.SERVER_ICON_SIZE - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(initials, tx, ty);
                g2.dispose();
            }
        };
        icon.setOpaque(false);
        icon.setPreferredSize(new Dimension(Theme.SERVER_ICON_SIZE + 12, Theme.SERVER_ICON_SIZE));
        icon.setMaximumSize(new Dimension(Theme.SERVER_ICON_SIZE + 12, Theme.SERVER_ICON_SIZE));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        icon.setCursor(new Cursor(Cursor.HAND_CURSOR));
        icon.setToolTipText(server.getName());
        icon.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e) && currentUser.isAdmin())
                    showServerContextMenu(server, e.getComponent(), e.getX(), e.getY());
                else if (!SwingUtilities.isRightMouseButton(e))
                    joinSelectedServer(server);
            }
        });
        return icon;
    }

    private void showServerContextMenu(ChatServerInfo server, Component comp, int x, int y) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem toggle = new JMenuItem(server.isRunning() ? "Arreter le serveur" : "Demarrer le serveur");
        toggle.addActionListener(e -> {
            if (server.isRunning()) clientSocket.adminStopServer(server.getServerId());
            else clientSocket.adminStartServer(server.getServerId());
        });
        menu.add(toggle);
        menu.addSeparator();
        JMenuItem edit = new JMenuItem("Modifier le salon");
        edit.addActionListener(e -> showEditServerDialog(server));
        menu.add(edit);
        JMenuItem access = new JMenuItem("Gerer les acces");
        access.addActionListener(e -> openAdminUsersDialog());
        menu.add(access);
        menu.addSeparator();
        JMenuItem del = new JMenuItem("Supprimer le salon");
        del.setForeground(Theme.DANGER);
        del.addActionListener(e -> confirmDeleteServer(server));
        menu.add(del);
        menu.show(comp, x, y);
    }

    // ── SIDEBAR (rooms uniquement) ──────────────────────────────

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.BG_SIDEBAR);
        Theme.registerPanel(sidebar, "sidebar");
        sidebar.setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, Integer.MAX_VALUE));
        sidebar.setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH, Integer.MAX_VALUE));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));

        JPanel sideHeader = new JPanel(new BorderLayout());
        sideHeader.setBackground(Theme.BG_SIDEBAR);
        Theme.registerPanel(sideHeader, "sidebar");
        sideHeader.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(16, 16, 12, 16),
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER)));
        JLabel title = new JLabel("ChatSecurise");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebarSubtitle = new JLabel(" ");
        sidebarSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sidebarSubtitle.setForeground(Theme.TEXT_DIM);
        sidebarSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebarSubtitle.setBorder(new EmptyBorder(2, 0, 0, 0));

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);
        titleStack.add(title);
        titleStack.add(sidebarSubtitle);
        sideHeader.add(titleStack, BorderLayout.CENTER);

        JTextField searchField = new JTextField();
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        searchField.setBackground(Theme.BG_INPUT);
        searchField.setForeground(Theme.TEXT_DIM);
        searchField.setCaretColor(Theme.ACCENT);
        searchField.putClientProperty("JTextField.placeholderText", "Rechercher salons et personnes");
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        JPanel searchWrapper = new JPanel(new BorderLayout());
        searchWrapper.setBackground(Theme.BG_SIDEBAR);
        searchWrapper.setBorder(new EmptyBorder(12, 14, 12, 14));
        searchWrapper.add(searchField);

        serverList = new JList<>(serverModel);
        serverList.setBackground(Theme.BG_SIDEBAR);
        serverList.setFixedCellHeight(38);
        serverList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        serverList.setCellRenderer(new ServerRenderer());
        serverList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && serverList.getSelectedValue() != null)
                joinSelectedServer(serverList.getSelectedValue());
        });
        JScrollPane roomScroll = new JScrollPane(serverList);
        roomScroll.setBorder(BorderFactory.createEmptyBorder());
        roomScroll.getViewport().setBackground(Theme.BG_SIDEBAR);

        JPanel roomsPanel = new JPanel(new BorderLayout());
        roomsPanel.setBackground(Theme.BG_SIDEBAR);
        JLabel roomsLabel = new JLabel("SALONS");
        roomsLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        roomsLabel.setForeground(Theme.TEXT_DIM);
        roomsLabel.setBorder(new EmptyBorder(14, 22, 6, 8));
        roomsPanel.add(roomsLabel, BorderLayout.NORTH);
        roomsPanel.add(roomScroll, BorderLayout.CENTER);

        // Liste des conversations privees
        privateList = new JList<>(privateListModel);
        privateList.setBackground(Theme.BG_SIDEBAR);
        privateList.setFixedCellHeight(36);
        privateList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        privateList.setCellRenderer(new PrivateConvRenderer());
        privateList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && privateList.getSelectedValue() != null)
                startDM(privateList.getSelectedValue());
        });
        JScrollPane privateScroll = new JScrollPane(privateList);
        privateScroll.setBorder(BorderFactory.createEmptyBorder());
        privateScroll.getViewport().setBackground(Theme.BG_SIDEBAR);

        JPanel dmPanel = new JPanel(new BorderLayout());
        dmPanel.setBackground(Theme.BG_SIDEBAR);
        JLabel dmLabel = new JLabel("CONVERSATIONS PRIVEES");
        dmLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        dmLabel.setForeground(Theme.TEXT_DIM);
        dmLabel.setBorder(new EmptyBorder(8, 22, 6, 8));
        dmPanel.add(dmLabel, BorderLayout.NORTH);
        dmPanel.add(privateScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, roomsPanel, dmPanel);
        split.setDividerLocation(0.55);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        split.setOpaque(false);
        split.setBackground(Theme.BG_SIDEBAR);

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setBackground(Theme.BG_SIDEBAR);
        topSection.add(sideHeader, BorderLayout.NORTH);
        topSection.add(searchWrapper, BorderLayout.CENTER);

        sidebar.add(topSection, BorderLayout.NORTH);
        sidebar.add(split, BorderLayout.CENTER);
        sidebar.add(buildUserFooter(), BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildUserFooter() {
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(Theme.BG_SIDEBAR);
        Theme.registerPanel(footer, "sidebar");
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                new EmptyBorder(10, 12, 10, 12)));

        JPanel left = new JPanel(new BorderLayout(8, 0));
        left.setOpaque(false);
        left.add(Components.smartAvatar(currentUser.getUsername(), Theme.AVATAR_SMALL, currentUser.getProfilePicturePath()), BorderLayout.WEST);
        JPanel nameStack = new JPanel(new GridLayout(2, 1, 0, 1));
        nameStack.setOpaque(false);
        JLabel nameLbl = new JLabel(currentUser.getUsername());
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nameLbl.setForeground(Theme.TEXT_PRIMARY);
        JLabel statusLbl = new JLabel("En ligne");
        statusLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLbl.setForeground(Theme.ONLINE);
        nameStack.add(nameLbl); nameStack.add(statusLbl);
        left.add(nameStack, BorderLayout.CENTER);
        footer.add(left, BorderLayout.CENTER);

        JButton gearBtn = new JButton("⚙");
        gearBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        gearBtn.setForeground(Theme.TEXT_DIM);
        gearBtn.setFocusPainted(false); gearBtn.setContentAreaFilled(false);
        gearBtn.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        gearBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        gearBtn.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            JMenuItem prof = new JMenuItem("Profil"); prof.addActionListener(ev -> openProfile()); menu.add(prof);
            if (currentUser.isAdmin()) {
                JMenuItem adm = new JMenuItem("Gerer les acces"); adm.addActionListener(ev -> openAdminUsersDialog()); menu.add(adm);
                menu.addSeparator();
            }
            JMenuItem out = new JMenuItem("Deconnexion"); out.addActionListener(ev -> logout()); menu.add(out);
            menu.show(gearBtn, 0, -menu.getPreferredSize().height);
        });
        footer.add(gearBtn, BorderLayout.EAST);
        return footer;
    }

    // ── CHAT AREA ───────────────────────────────────────────────

    private JPanel buildChatArea() {
        JPanel area = new JPanel(new BorderLayout());
        area.setBackground(Theme.BG_MAIN);

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(Theme.BG_SIDEBAR);
        Theme.registerPanel(header, "sidebar");
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                new EmptyBorder(0, 18, 0, 18)));
        header.setPreferredSize(new Dimension(0, 52));

        headerHash = new JLabel("#");
        headerHash.setFont(new Font("Segoe UI", Font.BOLD, 17));
        headerHash.setForeground(Theme.TEXT_DIM);
        headerName = new JLabel("Selectionnez un serveur");
        headerName.setFont(new Font("Segoe UI", Font.BOLD, 15));
        headerName.setForeground(Theme.TEXT_PRIMARY);
        JPanel headerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        headerLeft.setOpaque(false); headerLeft.add(headerHash); headerLeft.add(headerName);

        headerStatus = new JLabel();
        headerStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        headerStatus.setForeground(Theme.TEXT_DIM);
        headerStatus.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, Theme.BORDER),
                new EmptyBorder(0, 12, 20, 0)));

        JLabel membersIcon = new JLabel("👥");
        membersIcon.setCursor(new Cursor(Cursor.HAND_CURSOR));
        membersIcon.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (memberPanel != null) { memberPanel.setVisible(!memberPanel.isVisible()); revalidate(); }
            }
        });
        JPanel rightIcons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        rightIcons.setOpaque(false); rightIcons.add(membersIcon);

        JPanel headerCenter = new JPanel(new BorderLayout());
        headerCenter.setOpaque(false);
        headerCenter.add(headerLeft, BorderLayout.WEST);
        headerCenter.add(headerStatus, BorderLayout.CENTER);
        headerCenter.add(rightIcons, BorderLayout.EAST);
        header.add(headerCenter, BorderLayout.CENTER);

        messagesPanel = new JPanel();
        messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
        messagesPanel.setBackground(Theme.BG_MAIN);

        messagesScroll = new JScrollPane(messagesPanel);
        messagesScroll.setBorder(BorderFactory.createEmptyBorder());
        messagesScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        messagesScroll.getViewport().setBackground(Theme.BG_MAIN);
        messagesScroll.getVerticalScrollBar().setUnitIncrement(20);

        area.add(header, BorderLayout.NORTH);
        area.add(messagesScroll, BorderLayout.CENTER);
        area.add(buildInputBar(), BorderLayout.SOUTH);
        setMessagingEnabled(false);
        return area;
    }

    private JPanel buildInputBar() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Theme.BG_MAIN);
        wrapper.setBorder(new EmptyBorder(10, 20, 18, 20));

        JPanel box = new JPanel(new BorderLayout(10, 0));
        box.setBackground(Theme.BG_INPUT);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        JLabel plusBtn = new JLabel("+", SwingConstants.CENTER);
        plusBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        plusBtn.setForeground(Theme.TEXT_MUTED);
        plusBtn.setPreferredSize(new Dimension(24, 24));
        plusBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        plusBtn.setToolTipText("Envoyer une image");
        plusBtn.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { chooseAndSendImage(); }
        });

        messageField = new JTextField();
        messageField.setFont(Theme.FONT_BODY);
        messageField.setBackground(Theme.BG_INPUT);
        messageField.setForeground(Theme.TEXT_PRIMARY);
        messageField.setCaretColor(Theme.ACCENT);
        messageField.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        messageField.putClientProperty("JTextField.placeholderText", "Message");
        messageField.addActionListener(e -> sendMessage());

        JLabel emojiBtn = new JLabel("😊");
        emojiBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        emojiBtn.setToolTipText("Emojis");
        emojiBtn.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { showEmojiPicker(emojiBtn); }
        });

        JPanel rightIcons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightIcons.setOpaque(false);
        rightIcons.add(emojiBtn); rightIcons.add(new JLabel("📎"));

        box.add(plusBtn, BorderLayout.WEST);
        box.add(messageField, BorderLayout.CENTER);
        box.add(rightIcons, BorderLayout.EAST);
        wrapper.add(box);
        return wrapper;
    }

    // ── Selecteur d'emojis ──────────────────────────────────────────

    private static final String[] EMOJIS = {
            "😀","😁","😂","🤣","😊","😍","😎","😘","🤔","🙄","😴","😅",
            "😉","😋","😜","🤗","🤩","😢","😭","😡","😱","🥳","👀","🙏",
            "👍","👎","👏","💪","🔥","🎉","❤️","💯","✅","❌","🚀","☕"
    };

    private void showEmojiPicker(Component anchor) {
        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1));
        JPanel grid = new JPanel(new GridLayout(0, 6, 2, 2));
        grid.setBackground(Theme.BG_INPUT);
        grid.setBorder(new EmptyBorder(6, 6, 6, 6));
        Font emojiFont = new Font("Segoe UI Emoji", Font.PLAIN, 18);
        for (String em : EMOJIS) {
            // Sauter les emojis que la police disponible ne sait pas afficher
            // (canDisplay ment avec la substitution de police : on teste le rendu reel).
            if (!emojiRenders(em, emojiFont)) continue;
            JButton b = new JButton(em);
            b.setFont(emojiFont);
            b.setFocusPainted(false);
            b.setBorderPainted(false);
            b.setContentAreaFilled(false);
            b.setOpaque(false);
            b.setMargin(new Insets(2, 2, 2, 2));
            b.setCursor(new Cursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> { insertEmoji(em); popup.setVisible(false); });
            b.addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { b.setContentAreaFilled(true); b.setBackground(Theme.BG_HOVER); }
                public void mouseExited(MouseEvent e)  { b.setContentAreaFilled(false); }
            });
            grid.add(b);
        }
        popup.add(grid);
        Dimension d = grid.getPreferredSize();
        popup.show(anchor, anchor.getWidth() - d.width, -d.height - 10);   // au-dessus du bouton
    }

    private void insertEmoji(String emoji) {
        if (messageField == null) return;
        try {
            int pos = messageField.getCaretPosition();
            messageField.getDocument().insertString(pos, emoji, null);
        } catch (Exception ex) {
            messageField.setText(messageField.getText() + emoji);
        }
        messageField.requestFocusInWindow();
    }

    private final Map<String, Boolean> emojiRenderCache = new HashMap<>();

    /** Vrai si la police dessine reellement le glyphe (rasterisation, plus fiable que canDisplay). */
    private boolean emojiRenders(String emoji, Font font) {
        Boolean cached = emojiRenderCache.get(emoji);
        if (cached != null) return cached;
        java.awt.image.BufferedImage img =
                new java.awt.image.BufferedImage(28, 28, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setFont(font);
        g.drawString(emoji, 2, 22);
        g.dispose();
        int painted = 0;
        for (int y = 0; y < 28 && painted < 6; y++)
            for (int x = 0; x < 28 && painted < 6; x++)
                if ((img.getRGB(x, y) >>> 24) != 0) painted++;
        boolean ok = painted >= 6;   // seuil : ignore le bruit d'anti-aliasing
        emojiRenderCache.put(emoji, ok);
        return ok;
    }

    // ── MEMBER PANEL (toujours visible) ─────────────────────────

    private JPanel buildMemberPanel() {
        memberPanel = new JPanel(new BorderLayout());
        memberPanel.setBackground(Theme.BG_SIDEBAR);
        Theme.registerPanel(memberPanel, "sidebar");
        memberPanel.setPreferredSize(new Dimension(Theme.MEMBERS_WIDTH, 0));           // fixed: no more MAX_VALUE height
        memberPanel.setMaximumSize(new Dimension(Theme.MEMBERS_WIDTH, Integer.MAX_VALUE));
        memberPanel.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, Theme.BORDER));

        memberListContainer = new JPanel();
        memberListContainer.setLayout(new BoxLayout(memberListContainer, BoxLayout.Y_AXIS));
        memberListContainer.setBackground(Theme.BG_SIDEBAR);
        memberListContainer.setBorder(new EmptyBorder(16, 12, 16, 12));

        JScrollPane scroll = new JScrollPane(memberListContainer);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.BG_SIDEBAR);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        memberPanel.add(scroll);
        return memberPanel;
    }

    private void refreshMemberPanel() {
        if (memberListContainer == null) return;
        memberListContainer.removeAll();

        // Tous les utilisateurs actifs du systeme
        serveur.service.UserService userService = new serveur.service.UserService();
        List<Utilisateur> allUsers = userService.findAllActive();
        allUsers.forEach(u -> profilePics.put(u.getUsername(),
                u.getProfilePicturePath() != null ? u.getProfilePicturePath() : ""));

        // Presence temps reel : le serveur diffuse ONLINE_USERS a chaque (de)connexion.
        // L'utilisateur courant est toujours considere en ligne (il utilise l'app).
        java.util.function.Predicate<Utilisateur> onlineTest =
                u -> onlineUsernames.contains(u.getUsername())
                        || u.getUserId() == currentUser.getUserId();
        List<Utilisateur> online = allUsers.stream().filter(onlineTest).toList();
        List<Utilisateur> offline = allUsers.stream().filter(onlineTest.negate()).toList();

        if (sidebarSubtitle != null) {
            sidebarSubtitle.setText(allUsers.size() + " membres · " + online.size() + " en ligne");
        }

        if (!online.isEmpty()) {
            memberListContainer.add(sectionLabel("ONLINE \u2014 " + online.size()));   // fixed: mojibake -> escaped em dash
            for (Utilisateur u : online) {
                memberListContainer.add(buildMemberRow(u));
                memberListContainer.add(vgap(2));
            }
        }
        if (!offline.isEmpty()) {
            if (!online.isEmpty()) memberListContainer.add(vgap(12));
            memberListContainer.add(sectionLabel("OFFLINE \u2014 " + offline.size())); // fixed: mojibake -> escaped em dash
            for (Utilisateur u : offline) {
                memberListContainer.add(buildMemberRow(u));
                memberListContainer.add(vgap(2));
            }
        }

        // Ressort de fin a largeur nulle : absorbe l'espace restant sans decaler les lignes.
        memberListContainer.add(new Box.Filler(new Dimension(0, 0), new Dimension(0, 0),
                new Dimension(0, Short.MAX_VALUE)));
        memberListContainer.revalidate();
        memberListContainer.repaint();
    }

    /** Espacement vertical a largeur nulle (ne perturbe pas l'alignement BoxLayout). */
    private Component vgap(int h) {
        return Box.createRigidArea(new Dimension(0, h));
    }

    private JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 11));
        l.setForeground(Theme.TEXT_DIM);
        l.setBorder(new EmptyBorder(0, 4, 8, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);   // fixed: aligne comme les lignes -> plus de decalage a droite
        return l;
    }

    private JPanel buildMemberRow(Utilisateur member) {
        boolean isYou = member.getUserId() == currentUser.getUserId();
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 4, 4, 4));      // restored: gives rows breathing room + a real hit target
        row.setCursor(new Cursor(Cursor.HAND_CURSOR));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        row.add(Components.smartAvatar(member.getUsername(), 20, member.getProfilePicturePath()));
        row.add(Box.createHorizontalStrut(2));

        JLabel nameLbl = new JLabel(isYou ? "you" : member.getUsername());
        nameLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        nameLbl.setForeground(member.isOnline() ? Theme.TEXT_PRIMARY : Theme.TEXT_DIM);
        row.add(nameLbl);

        row.add(Box.createHorizontalGlue());

        if (member.isAdmin()) {
            JLabel role = new JLabel("ADMIN");
            role.setFont(new Font("Consolas", Font.PLAIN, 10));
            role.setForeground(Theme.ACCENT);
            row.add(role);
        }

        // Click -> DM (sauf soi-meme)                     fixed: mojibake -> arrow
        if (!isYou) {
            row.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) { startDM(member.getUsername()); }
            });
        }

        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));  // fixed: caps stretch bug
        return row;
}

    // ═══════════════════════════════════════════════════════════════
    //  LOGIQUE SALONS / MESSAGES / DM
    // ═══════════════════════════════════════════════════════════════

    private void loadServers() {
        List<ChatServerInfo> servers = currentUser.isAdmin()
                ? chatServerService.findAll()
                : chatServerService.findAvailableForUser(currentUser.getUserId());
        serverModel.clear(); servers.forEach(serverModel::addElement);
        refreshServerRail(); refreshMemberPanel();
        if (!currentUser.isAdmin() && servers.isEmpty()) {
            headerName.setText("Aucun salon assigne");
            headerStatus.setText("Un administrateur doit vous assigner a un salon.");
        }
    }

    private void joinSelectedServer(ChatServerInfo server) {
        if (!clientSocket.isConnected()) { JOptionPane.showMessageDialog(this, "Serveur socket deconnecte."); return; }
        selectedPrivatePeer = null;
        unreadServerIds.remove(server.getServerId()); serverList.repaint();
        if (selectedServer != null && selectedServer.getServerId() == server.getServerId()) {
            headerName.setText(server.getName());
            renderMessages(); setMessagingEnabled(true); return;
        }
        selectedServer = server;
        roomMessages.put(server.getServerId(), new ArrayList<>());
        renderMessages();
        headerHash.setText("#");
        headerName.setText(server.getName());
        headerStatus.setText("Connexion en cours...");
        setMessagingEnabled(false);
        clientSocket.joinServer(server.getServerId());
    }

    private void startDM(String peer) {
        selectedPrivatePeer = peer;
        selectedServer = null;
        privateMessages.computeIfAbsent(peer, k -> new ArrayList<>());
        serverList.clearSelection();
        addPrivatePeer(peer);
        headerHash.setText("@");
        headerName.setText(peer);
        headerStatus.setText("Conversation privee");
        renderMessages();
        setMessagingEnabled(clientSocket.isConnected());
    }

    private void sendMessage() {
        if (!clientSocket.isConnected()) return;
        String text = messageField.getText().trim();
        if (text.isEmpty()) return;
        if (selectedPrivatePeer != null) {
            sendPrivateMsg(selectedPrivatePeer, text);
        } else if (selectedServer != null) {
            if (sendRoomMsg(text))
                addRoomBubble(selectedServer.getServerId(), text, true, currentUser.getUsername());
        } else { JOptionPane.showMessageDialog(this, "Selectionnez un salon ou un contact."); return; }
        messageField.setText("");
    }

    private void disconnectFromServer() { if (selectedServer != null) clientSocket.leaveServer(); }

    private void logout() { disconnectFromServer(); clientSocket.close(); Session.getInstance().close(); new LoginFrame().setVisible(true); dispose(); }

    private void clearSelectedServer() {
        selectedServer = null; selectedPrivatePeer = null;
        serverList.clearSelection();
        headerHash.setText("#");
        headerName.setText("Selectionnez un serveur");
        headerStatus.setText("Deconnecte");
        renderMessages(); setMessagingEnabled(false);
    }

    private void setMessagingEnabled(boolean e) { if (messageField != null) messageField.setEnabled(e); }

    // ── Messages ─────────────────────────────────────────────────

    private void addRoomBubble(int serverId, String text, boolean mine, String sender) {
        roomMessages.computeIfAbsent(serverId, k -> new ArrayList<>()).add(new Msg(sender, text, mine, LocalTime.now()));
        if (isActiveRoom(serverId)) renderMessages();
    }

    private void addRoomSystemMsg(int serverId, String text) {
        roomMessages.computeIfAbsent(serverId, k -> new ArrayList<>()).add(new Msg(text));
        if (isActiveRoom(serverId)) renderMessages();
    }

    private void addSystemMsg(String text) {
        if (selectedPrivatePeer != null) privateMessages.computeIfAbsent(selectedPrivatePeer, k -> new ArrayList<>()).add(new Msg(text));
        else if (selectedServer != null) roomMessages.computeIfAbsent(selectedServer.getServerId(), k -> new ArrayList<>()).add(new Msg(text));
        renderMessages();
    }

    private void chooseAndSendImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choisir une image");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Images (JPEG, PNG, GIF)", "jpg", "jpeg", "png", "gif"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                java.io.File file = chooser.getSelectedFile();
                byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
                String b64 = Base64.getEncoder().encodeToString(bytes);
                String ext = file.getName().substring(file.getName().lastIndexOf('.') + 1);
                String payload = "IMG:" + ext + ":" + b64;
                if (selectedPrivatePeer != null) {
                    sendPrivateMsg(selectedPrivatePeer, payload);
                } else if (selectedServer != null) {
                    if (sendRoomMsg(payload))
                        addRoomBubble(selectedServer.getServerId(), payload, true, currentUser.getUsername());
                }
            } catch (Exception ex) {
                LoggerUtil.error("Erreur envoi image : " + ex.getMessage());
            }
        }
    }

    /**
     * Chiffre et envoie un message dans le salon courant (voir RoomCipher) :
     * clé AES-256 aléatoire par message, enveloppée RSA pour chaque membre.
     * Retourne false (rien n'est envoyé) si le chiffrement échoue — pas de
     * repli en clair pour les salons.
     */
    private boolean sendRoomMsg(String text) {
        try {
            Map<String, PublicKey> recipients = roomRecipients(selectedServer.getServerId());
            String sealed = RoomCipher.seal(text, recipients);
            clientSocket.sendServerMessage(sealed);
            LoggerUtil.log("[AES] Message de salon chiffre pour " + recipients.size()
                    + " membre(s) : " + String.join(", ", recipients.keySet()));
            return true;
        } catch (Exception e) {
            LoggerUtil.error("[CRYPTO] Chiffrement salon impossible : " + e.getMessage());
            addSystemMsg("Message non envoye : chiffrement impossible (" + e.getMessage() + ")");
            return false;
        }
    }

    /**
     * Destinataires d'un message de salon : membres ayant acces (USER_SERVER_ACCESS)
     * plus les administrateurs actifs (qui contournent le controle d'acces cote
     * serveur), soi-meme inclus. Les cles publiques invalides (ex. placeholder
     * du compte admin initial) sont ignorees.
     */
    private Map<String, PublicKey> roomRecipients(int serverId) {
        Map<String, PublicKey> recipients = new LinkedHashMap<>();
        List<Utilisateur> users = new ArrayList<>(chatServerService.findMembers(serverId));
        for (Utilisateur u : new serveur.service.UserService().findAllActive()) {
            if (u.isAdmin()) users.add(u);
        }
        users.add(currentUser);
        for (Utilisateur u : users) {
            if (recipients.containsKey(u.getUsername())) continue;
            String keyStr = u.getPublicKeyRsa();
            if (keyStr == null || !keyStr.matches("^[A-Za-z0-9+/=]{100,}$")) continue;
            try {
                PublicKey pubKey = RSAKeyManager.stringToPublicKey(keyStr);
                recipients.put(u.getUsername(), pubKey);
            } catch (Exception e) {
                LoggerUtil.warn("[RSA] Cle publique invalide pour " + u.getUsername()
                        + " — membre exclu du chiffrement");
            }
        }
        return recipients;
    }

    private void sendPrivateMsg(String to, String text) {
        try {
            // ═══ ETAPE 1 : Chiffrement AES du message ═══
            SecretKey aesKey = Session.getInstance().getSessionKey();
            byte[] iv = AESUtil.generateIv();
            String ciphertext = AESUtil.encrypt(text, aesKey, iv);
            LoggerUtil.log("[AES] Message chiffre avec la cle de session AES-256-GCM");
            LoggerUtil.log("[AES] IV  : " + AESUtil.ivToHex(iv));
            LoggerUtil.log("[AES] CT  : " + ciphertext.substring(0, Math.min(60, ciphertext.length())) + "...");

            // ═══ ETAPE 2 : Chiffrement RSA de la cle AES ═══
            PublicKey recipientPubKey = RSAKeyManager.getPublicKey(to);
            if (recipientPubKey == null) {
                // Fallback : charger la cle depuis la base de donnees
                Utilisateur recipientUser = new serveur.service.UserService().findByUsername(to);
                if (recipientUser != null && recipientUser.getPublicKeyRsa() != null
                        && !recipientUser.getPublicKeyRsa().isBlank()) {
                    try {
                        String keyStr = recipientUser.getPublicKeyRsa();
                        if (keyStr.matches("^[A-Za-z0-9+/=]{100,}$")) {
                            recipientPubKey = RSAKeyManager.stringToPublicKey(keyStr);
                            // Test rapide que la cle fonctionne
                            RSAKeyManager.encryptWithPublicKey(new byte[]{0}, recipientPubKey);
                            RSAKeyManager.addPublicKey(to, recipientPubKey);
                            LoggerUtil.log("[RSA] Cle publique de " + to + " chargee depuis la base");
                        }
                    } catch (Exception ex) {
                        LoggerUtil.warn("[RSA] Cle publique de " + to + " invalide en base: " + ex.getMessage());
                    }
                }
            }
            if (recipientPubKey == null) {
                LoggerUtil.warn("[RSA] Cle publique de " + to + " introuvable — envoi en clair");
                clientSocket.sendTo(to, currentUser.getUsername(), "PLAIN:" + text);
                return;
            }
            String encryptedAesKey = RSAKeyManager.encryptWithPublicKey(aesKey.getEncoded(), recipientPubKey);
            LoggerUtil.log("[RSA] Cle AES chiffree avec la cle publique RSA-2048 de " + to);
            LoggerUtil.log("[RSA] Cle AES chiffree : " + encryptedAesKey.substring(0, Math.min(60, encryptedAesKey.length())) + "...");

            // ═══ ETAPE 3 : Envoi du payload chiffre ═══
            String payload = encryptedAesKey + "|" + AESUtil.ivToHex(iv) + "|" + ciphertext;
            clientSocket.sendTo(to, currentUser.getUsername(), payload);
            LoggerUtil.log("[ENVOI] Message chiffre envoye a " + to);

            // Ajout local (le texte en clair pour l'affichage)
            privateMessages.computeIfAbsent(to, k -> new ArrayList<>())
                    .add(new Msg(currentUser.getUsername(), text, true, LocalTime.now()));
            addPrivatePeer(to);
            if (to.equals(selectedPrivatePeer)) renderMessages();

        } catch (Exception e) {
            LoggerUtil.error("[CRYPTO] Echec chiffrement : " + e.getMessage());
            clientSocket.sendTo(to, currentUser.getUsername(), "PLAIN:" + text);
        }
    }

    private void showPrivateMsg(String from, String text, boolean mine) {
        if (mine) {
            // Message deja ajoute en local dans sendPrivateMsg, rien a faire
            if (from.equals(selectedPrivatePeer)) renderMessages();
            return;
        }
        String displayText;
        try {
            if (text.startsWith("PLAIN:")) {
                displayText = text.substring(6);
                LoggerUtil.log("[RECU] Message en clair de " + from);
            } else {
                // --- ETAPE 1 : Dechiffrement RSA de la cle AES ---
                String[] parts = text.split("\\|", 3);
                if (parts.length != 3) {
                    displayText = "[message mal forme / indechiffrable]";   // fixed: no more silent return
                    LoggerUtil.error("[CRYPTO] Format de message invalide recu de " + from);
                } else {
                    PrivateKey myPrivateKey = Session.getInstance().getPrivateKey();
                    byte[] aesKeyBytes = RSAKeyManager.decryptWithPrivateKey(parts[0], myPrivateKey);
                    SecretKey aesKey = new javax.crypto.spec.SecretKeySpec(aesKeyBytes, "AES");
                    LoggerUtil.log("[RSA] Cle AES dechiffree avec ma cle privee RSA-2048");
                    // --- ETAPE 2 : Dechiffrement AES du message ---
                    byte[] iv = AESUtil.hexToIv(parts[1]);
                    displayText = AESUtil.decrypt(parts[2], aesKey, iv);
                    LoggerUtil.log("[AES] Message dechiffre et authentifie (AES-256-GCM) de " + from);
                }
            }
        } catch (Exception e) {
            LoggerUtil.error("[CRYPTO] Echec dechiffrement : " + e.getMessage());
            displayText = "[message chiffre indechiffrable]";
        }
        privateMessages.computeIfAbsent(from, k -> new ArrayList<>())
                .add(new Msg(from, displayText, false, LocalTime.now()));
        addPrivatePeer(from);
        if (from.equals(selectedPrivatePeer)) renderMessages();
    }

    private void renderMessages() {
        messagesPanel.removeAll();
        List<Msg> lines = List.of();
        if (selectedPrivatePeer != null) lines = privateMessages.getOrDefault(selectedPrivatePeer, List.of());
        else if (selectedServer != null) lines = roomMessages.getOrDefault(selectedServer.getServerId(), List.of());
        String lastAuthor = "";
        LocalTime lastTime = null;
        for (Msg m : lines) {
            if (m.system) { messagesPanel.add(Components.systemMessageRow(m.text)); lastAuthor = ""; continue; }
            boolean newGroup = !m.author.equals(lastAuthor) || lastTime == null
                    || java.time.Duration.between(lastTime, m.time).toMinutes() >= 5;
            if (newGroup) {
                boolean isYou = m.author.equals(currentUser.getUsername());
                String picPath = profilePics.getOrDefault(m.author,
                        isYou ? currentUser.getProfilePicturePath() : null);
                messagesPanel.add(Components.messageGroupStart(m.author, m.time, m.text, m.mine, isYou, getWidth(), picPath));
            } else {
                messagesPanel.add(Components.messageContinuation(m.time, m.text, getWidth(), m.mine));
            }
            lastAuthor = m.author; lastTime = m.time;
        }
        messagesPanel.add(Box.createRigidArea(new Dimension(0, 8))); // largeur nulle : n'affecte pas l'alignement
        messagesPanel.revalidate(); messagesPanel.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = messagesScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private boolean isActiveRoom(int serverId) {
        return selectedPrivatePeer == null && selectedServer != null && selectedServer.getServerId() == serverId;
    }

    private void markServerUnread(int serverId) { unreadServerIds.add(serverId); serverList.repaint(); }
    private int parseServerId(String s) { try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return -1; } }

    // ═══════════════════════════════════════════════════════════════
    //  DIALOGUES ADMIN
    // ═══════════════════════════════════════════════════════════════

    private void showCreateServerDialog() {
        JTextField nameF = new JTextField(20), descF = new JTextField(20);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBorder(new EmptyBorder(10, 0, 0, 0));
        form.add(new JLabel("Nom :")); form.add(nameF);
        form.add(new JLabel("Description :")); form.add(descF);
        if (JOptionPane.showConfirmDialog(this, form, "Nouveau salon", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION
                && !nameF.getText().trim().isEmpty()) {
            chatServerService.createServer(nameF.getText().trim(), descF.getText().trim());
            loadServers();
        }
    }

    private void showEditServerDialog(ChatServerInfo srv) {
        JTextField nameF = new JTextField(srv.getName(), 20);
        JTextField descF = new JTextField(srv.getDescription() != null ? srv.getDescription() : "", 20);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBorder(new EmptyBorder(10, 0, 0, 0));
        form.add(new JLabel("Nom :")); form.add(nameF);
        form.add(new JLabel("Description :")); form.add(descF);
        if (JOptionPane.showConfirmDialog(this, form, "Modifier", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION
                && !nameF.getText().trim().isEmpty()) {
            chatServerService.updateServer(srv.getServerId(), nameF.getText().trim(), descF.getText().trim());
            loadServers();
        }
    }

    private void confirmDeleteServer(ChatServerInfo srv) {
        if (JOptionPane.showConfirmDialog(this, "Supprimer \"" + srv.getName() + "\" ?", "Confirmation",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION) {
            chatServerService.deleteServer(srv.getServerId());
            if (selectedServer != null && selectedServer.getServerId() == srv.getServerId()) clearSelectedServer();
            loadServers();
        }
    }

    private void openAdminUsersDialog() { new AdminUsersDialog(this).setVisible(true); }

    private void openProfile() {
        new ProfileFrame(currentUser, u -> {
            setTitle("ChatSecurise - " + u.getUsername());
            clientSocket.register(u.getUsername());
            serverList.repaint();
        }).setVisible(true);
    }

    // ═══════════════════════════════════════════════════════════════
    //  RENDERERS
    // ═══════════════════════════════════════════════════════════════

    private class ServerRenderer extends DefaultListCellRenderer {
        public Component getListCellRendererComponent(JList<?> list, Object value, int idx, boolean sel, boolean foc) {
            ChatServerInfo srv = (ChatServerInfo) value;
            boolean unread = unreadServerIds.contains(srv.getServerId());
            JPanel cell = new JPanel(new BorderLayout(9, 0));
            cell.setOpaque(true);
            cell.setBackground(sel ? Theme.BG_ACTIVE : Theme.BG_SIDEBAR);
            cell.setBorder(new EmptyBorder(7, 14, 7, 14));
            JLabel hash = new JLabel("#");
            hash.setFont(new Font("Segoe UI", Font.BOLD, 14)); hash.setForeground(Theme.TEXT_DIM);
            hash.setPreferredSize(new Dimension(16, 20));
            JLabel name = new JLabel(srv.getName());
            name.setFont(unread ? new Font("Segoe UI", Font.BOLD, 14) : new Font("Segoe UI", Font.PLAIN, 14));
            name.setForeground(unread ? Theme.TEXT_PRIMARY : Theme.TEXT_MUTED);
            JPanel left = new JPanel(new BorderLayout(2, 0));
            left.setOpaque(false); left.add(hash, BorderLayout.WEST); left.add(name, BorderLayout.CENTER);
            cell.add(left, BorderLayout.CENTER);
            if (unread) { JLabel badge = new JLabel(" "); badge.setOpaque(true); badge.setBackground(Theme.ACCENT);
                badge.setPreferredSize(new Dimension(18, 18)); cell.add(badge, BorderLayout.EAST); }
            return cell;
        }
    }

    private class PrivateConvRenderer extends DefaultListCellRenderer {
        public Component getListCellRendererComponent(JList<?> list, Object value, int idx, boolean sel, boolean foc) {
            String peer = (String) value;
            boolean active = peer.equals(selectedPrivatePeer);
            JPanel cell = new JPanel(new BorderLayout(9, 0));
            cell.setOpaque(true);
            cell.setBackground(active ? Theme.BG_ACTIVE : sel ? Theme.BG_HOVER : Theme.BG_SIDEBAR);
            cell.setBorder(new EmptyBorder(7, 14, 7, 14));
            JPanel left = new JPanel(new BorderLayout(9, 0));
            left.setOpaque(false);
            left.add(Components.smartAvatar(peer, 20, null), BorderLayout.WEST);
            JLabel name = new JLabel(peer);
            name.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            name.setForeground(Theme.TEXT_MUTED);
            left.add(name, BorderLayout.CENTER);
            cell.add(left, BorderLayout.CENTER);
            return cell;
        }
    }

    private void addPrivatePeer(String peer) {
        if (!privateListModel.contains(peer)) {
            privateListModel.add(0, peer);
        }
    }

    // ═══════════════════════════════════════════════════════════════
    //  MODELES
    // ═══════════════════════════════════════════════════════════════

    private static class Msg {
        final String author, text;
        final boolean mine, system;
        final LocalTime time;
        Msg(String author, String text, boolean mine, LocalTime time) { this.author = author; this.text = text; this.mine = mine; this.system = false; this.time = time; }
        Msg(String text) { this.author = ""; this.text = text; this.mine = false; this.system = true; this.time = LocalTime.now(); }
    }

    private class AdminUsersDialog extends JDialog {
        private final DefaultListModel<Utilisateur> usersModel = new DefaultListModel<>();
        private final JList<Utilisateur> usersList = new JList<>(usersModel);
        private final JComboBox<ChatServerInfo> serversCombo = new JComboBox<>();

        AdminUsersDialog(Frame owner) {
            super(owner, "Utilisateurs et salons", true);
            setSize(560, 420); setLocationRelativeTo(owner);
            setLayout(new BorderLayout(10, 10));
            usersList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            usersList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
                JLabel l = new JLabel(value.getUsername() + " - " + value.getEmail() + " - " + value.getRole());
                l.setOpaque(true); l.setBorder(new EmptyBorder(8, 10, 8, 10));
                l.setBackground(isSelected ? Theme.BG_ACTIVE : Theme.BG_SIDEBAR);
                l.setForeground(Theme.TEXT_PRIMARY);
                return l;
            });
            JPanel top = new JPanel(new BorderLayout(8, 0)); top.setBorder(new EmptyBorder(10, 10, 0, 10));
            top.add(new JLabel("Salon :"), BorderLayout.WEST); top.add(serversCombo, BorderLayout.CENTER);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            JButton grantBtn = new JButton("Donner acces"), revokeBtn = new JButton("Retirer acces"), closeBtn = new JButton("Fermer");
            grantBtn.addActionListener(e -> assignSelected(true)); revokeBtn.addActionListener(e -> assignSelected(false));
            closeBtn.addActionListener(e -> dispose());
            actions.add(grantBtn); actions.add(revokeBtn); actions.add(closeBtn);
            add(top, BorderLayout.NORTH); add(new JScrollPane(usersList), BorderLayout.CENTER); add(actions, BorderLayout.SOUTH);
            loadData();
        }

        private void loadData() {
            usersModel.clear();
            new serveur.service.UserService().findAllActive().forEach(usersModel::addElement);
            serversCombo.removeAllItems();
            chatServerService.findAll().forEach(serversCombo::addItem);
        }

        private void assignSelected(boolean grant) {
            Utilisateur u = usersList.getSelectedValue();
            ChatServerInfo s = (ChatServerInfo) serversCombo.getSelectedItem();
            if (u == null || s == null) { JOptionPane.showMessageDialog(this, "Selectionnez un utilisateur et un salon."); return; }
            boolean ok = grant ? chatServerService.grantUserAccess(u.getUserId(), s.getServerId())
                    : chatServerService.revokeUserAccess(u.getUserId(), s.getServerId());
            JOptionPane.showMessageDialog(this, ok ? "Affectation mise a jour." : "Erreur.");
        }
    }
}
