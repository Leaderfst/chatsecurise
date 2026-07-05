package serveur.dao;

import commun.model.ChatServerInfo;
import serveur.util.LoggerUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ChatServerDAO {

    public List<ChatServerInfo> findAll() {
        List<ChatServerInfo> servers = new ArrayList<>();
        String sql = "SELECT * FROM CHAT_SERVER ORDER BY name";
        try (Statement st = DatabaseConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) servers.add(mapRow(rs));
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.findAll : " + e.getMessage());
        }
        return servers;
    }

    public List<ChatServerInfo> findRunning() {
        List<ChatServerInfo> servers = new ArrayList<>();
        String sql = "SELECT * FROM CHAT_SERVER WHERE is_running = TRUE ORDER BY name";
        try (Statement st = DatabaseConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) servers.add(mapRow(rs));
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.findRunning : " + e.getMessage());
        }
        return servers;
    }

    public List<ChatServerInfo> findRunningForUser(int userId) {
        List<ChatServerInfo> servers = new ArrayList<>();
        String sql = """
            SELECT cs.*
            FROM CHAT_SERVER cs
            JOIN USER_SERVER_ACCESS usa ON usa.server_id = cs.server_id
            WHERE usa.user_id = ? AND cs.is_running = TRUE
            ORDER BY cs.name
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) servers.add(mapRow(rs));
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.findRunningForUser : " + e.getMessage());
        }
        return servers;
    }

    public ChatServerInfo findById(int serverId) {
        String sql = "SELECT * FROM CHAT_SERVER WHERE server_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, serverId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.findById : " + e.getMessage());
        }
        return null;
    }

    public boolean setRunning(int serverId, boolean running) {
        String sql = """
            UPDATE CHAT_SERVER
            SET is_running = ?, updated_at = CURRENT_TIMESTAMP
            WHERE server_id = ?
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setBoolean(1, running);
            ps.setInt(2, serverId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.setRunning : " + e.getMessage());
        }
        return false;
    }

    public boolean userHasAccess(int userId, int serverId) {
        String sql = """
            SELECT 1
            FROM USER_SERVER_ACCESS
            WHERE user_id = ? AND server_id = ?
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, serverId);
            return ps.executeQuery().next();
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.userHasAccess : " + e.getMessage());
        }
        return false;
    }

    public boolean grantUserAccess(int userId, int serverId) {
        String sql = """
            INSERT INTO USER_SERVER_ACCESS (user_id, server_id)
            VALUES (?, ?)
            ON CONFLICT (user_id, server_id) DO NOTHING
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, serverId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.grantUserAccess : " + e.getMessage());
        }
        return false;
    }

    public boolean revokeUserAccess(int userId, int serverId) {
        String sql = "DELETE FROM USER_SERVER_ACCESS WHERE user_id = ? AND server_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, serverId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.revokeUserAccess : " + e.getMessage());
        }
        return false;
    }

    public int create(ChatServerInfo server) {
        String sql = """
            INSERT INTO CHAT_SERVER (name, description, host, port, is_running)
            VALUES (?, ?, ?, ?, TRUE)
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, server.getName());
            ps.setString(2, server.getDescription());
            ps.setString(3, server.getHost());
            ps.setInt(4, server.getPort());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getInt(1);
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.create : " + e.getMessage());
        }
        return -1;
    }

    public boolean update(int serverId, String name, String description) {
        String sql = """
            UPDATE CHAT_SERVER SET name = ?, description = ?, updated_at = CURRENT_TIMESTAMP
            WHERE server_id = ?
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setInt(3, serverId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.update : " + e.getMessage());
        }
        return false;
    }

    public boolean delete(int serverId) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Supprimer les acces utilisateurs d'abord
                PreparedStatement ps1 = conn.prepareStatement(
                        "DELETE FROM USER_SERVER_ACCESS WHERE server_id = ?");
                ps1.setInt(1, serverId);
                ps1.executeUpdate();
                // Supprimer le serveur
                PreparedStatement ps2 = conn.prepareStatement(
                        "DELETE FROM CHAT_SERVER WHERE server_id = ?");
                ps2.setInt(1, serverId);
                int rows = ps2.executeUpdate();
                conn.commit();
                return rows > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.delete : " + e.getMessage());
        }
        return false;
    }

    public List<Integer> findMemberIds(int serverId) {
        List<Integer> userIds = new ArrayList<>();
        String sql = "SELECT user_id FROM USER_SERVER_ACCESS WHERE server_id = ? ORDER BY user_id";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, serverId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) userIds.add(rs.getInt("user_id"));
        } catch (SQLException e) {
            LoggerUtil.error("ChatServerDAO.findMemberIds : " + e.getMessage());
        }
        return userIds;
    }

    private ChatServerInfo mapRow(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        return new ChatServerInfo(
                rs.getInt("server_id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getString("host"),
                rs.getInt("port"),
                rs.getBoolean("is_running"),
                created != null ? created.toLocalDateTime() : null,
                updated != null ? updated.toLocalDateTime() : null
        );
    }
}
