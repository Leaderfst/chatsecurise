package serveur.dao;

import serveur.util.LoggerUtil;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * DAO pour la table SESSION_KEY.
 * AJOUT : Ce DAO n'existait pas dans le projet original.
 * Il gère le stockage des clés AES chiffrées par RSA.
 */
public class SessionKeyDAO {

    // ─── INSERT ──────────────────────────────────────────────────
    public boolean saveSessionKey(int userId, String encryptedAesKey) {
        // Expiration dans 1 heure (conforme au schéma SQL)
        String sql = """
            INSERT INTO SESSION_KEY (user_id, encrypted_aes_key, expires_at)
            VALUES (?, ?, ?)
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, encryptedAesKey);
            ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now().plusHours(1)));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("SessionKeyDAO.saveSessionKey : " + e.getMessage());
            return false;
        }
    }

    // ─── SELECT clé active pour un user ──────────────────────────
    public String getActiveKey(int userId) {
        String sql = """
            SELECT encrypted_aes_key FROM SESSION_KEY
            WHERE user_id = ? AND expires_at > NOW()
            ORDER BY created_at DESC
            LIMIT 1
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("encrypted_aes_key");
        } catch (SQLException e) {
            LoggerUtil.error("SessionKeyDAO.getActiveKey : " + e.getMessage());
        }
        return null;
    }

    // ─── Supprimer les clés expirées (maintenance) ────────────────
    public int deleteExpiredKeys() {
        String sql = "DELETE FROM SESSION_KEY WHERE expires_at <= NOW()";
        try (Statement st = DatabaseConnection.getConnection().createStatement()) {
            return st.executeUpdate(sql);
        } catch (SQLException e) {
            LoggerUtil.error("SessionKeyDAO.deleteExpiredKeys : " + e.getMessage());
        }
        return 0;
    }
}