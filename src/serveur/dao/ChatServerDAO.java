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
