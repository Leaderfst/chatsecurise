package serveur.dao;

import commun.model.Conversation;

import java.sql.*;

public class ConversationDAO {

    public boolean createConversation(String id) {

        String sql = "INSERT INTO conversations(id) VALUES(?)";

        try {
            PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql);

            ps.setString(1, id);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Erreur ConversationDAO: " + e.getMessage());
        }

        return false;
    }

    public Conversation findById(String id) {
        String sql = "SELECT * FROM conversations WHERE id=?";

        try {
            PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql);

            ps.setString(1, id);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new Conversation(id);
            }

        } catch (SQLException e) {
            System.out.println("Erreur find conversation: " + e.getMessage());
        }

        return null;
    }
}
