package serveur.dao;

import commun.model.Message;
import serveur.util.LoggerUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO Message aligné sur la table MESSAGE (PostgreSQL).
 * CORRECTIONS :
 *  - Table : messages → MESSAGE
 *  - Colonnes : sender+content+time → sender_id, receiver_id,
 *               encrypted_content, iv, signature, is_read,
 *               deleted_by_sender, deleted_by_receiver
 *  - Ajout getConversation(userId1, userId2), getUnreadMessages,
 *    markAsRead, deleteLogically
 */
public class MessageDAO {

    // ─── INSERT ──────────────────────────────────────────────────
    public boolean saveMessage(Message msg) {
        String sql = """
            INSERT INTO MESSAGE
              (sender_id, receiver_id, encrypted_content, iv, signature)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, msg.getSenderId());
            ps.setInt(2, msg.getReceiverId());
            ps.setString(3, msg.getEncryptedContent());
            ps.setString(4, msg.getIv());
            ps.setString(5, msg.getSignature());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("MessageDAO.saveMessage : " + e.getMessage());
            return false;
        }
    }

    // ─── Conversation entre deux utilisateurs ─────────────────────
    public List<Message> getConversation(int userId1, int userId2) {
        List<Message> messages = new ArrayList<>();
        String sql = """
            SELECT * FROM MESSAGE
            WHERE ((sender_id = ? AND receiver_id = ? AND deleted_by_sender = FALSE)
                OR (sender_id = ? AND receiver_id = ? AND deleted_by_receiver = FALSE))
            ORDER BY created_at ASC
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId1); ps.setInt(2, userId2);
            ps.setInt(3, userId2); ps.setInt(4, userId1);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) messages.add(mapRow(rs));
        } catch (SQLException e) {
            LoggerUtil.error("MessageDAO.getConversation : " + e.getMessage());
        }
        return messages;
    }

    // ─── Messages non lus pour un utilisateur ────────────────────
    public List<Message> getUnreadMessages(int receiverId) {
        List<Message> messages = new ArrayList<>();
        String sql = """
            SELECT * FROM MESSAGE
            WHERE receiver_id = ?
              AND is_read = FALSE
              AND deleted_by_receiver = FALSE
            ORDER BY created_at ASC
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, receiverId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) messages.add(mapRow(rs));
        } catch (SQLException e) {
            LoggerUtil.error("MessageDAO.getUnreadMessages : " + e.getMessage());
        }
        return messages;
    }

    // ─── Marquer un message comme lu ─────────────────────────────
    public boolean markAsRead(int messageId) {
        String sql = "UPDATE MESSAGE SET is_read = TRUE WHERE message_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, messageId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("MessageDAO.markAsRead : " + e.getMessage());
        }
        return false;
    }

    // ─── Suppression logique côté expéditeur ─────────────────────
    public boolean deleteForSender(int messageId) {
        String sql = "UPDATE MESSAGE SET deleted_by_sender = TRUE WHERE message_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, messageId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("MessageDAO.deleteForSender : " + e.getMessage());
        }
        return false;
    }

    // ─── Suppression logique côté destinataire ────────────────────
    public boolean deleteForReceiver(int messageId) {
        String sql = "UPDATE MESSAGE SET deleted_by_receiver = TRUE WHERE message_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, messageId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("MessageDAO.deleteForReceiver : " + e.getMessage());
        }
        return false;
    }

    // ─── Mapping ResultSet → Message ──────────────────────────────
    private Message mapRow(ResultSet rs) throws SQLException {
        return new Message(
                rs.getInt("message_id"),
                rs.getInt("sender_id"),
                rs.getInt("receiver_id"),
                rs.getString("encrypted_content"),
                rs.getString("iv"),
                rs.getString("signature"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getBoolean("is_read"),
                rs.getBoolean("deleted_by_sender"),
                rs.getBoolean("deleted_by_receiver")
        );
    }
}