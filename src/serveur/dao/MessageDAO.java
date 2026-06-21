package serveur.dao;


import commun.model.Message;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MessageDAO {

    public boolean saveMessage(Message msg) {

        String sql = "INSERT INTO messages(sender, content, time) VALUES(?, ?, ?)";

        try {
            PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql);

            ps.setString(1, msg.getSender());
            ps.setString(2, msg.getContent());
            ps.setString(3, msg.getTimestamp().toString());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Erreur MessageDAO: " + e.getMessage());
        }

        return false;
    }

    public List<Message> getAllMessages() {

        List<Message> messages = new ArrayList<>();

        String sql = "SELECT * FROM messages";

        try {
            Statement st = DatabaseConnection.getConnection().createStatement();

            ResultSet rs = st.executeQuery(sql);

            while (rs.next()) {
                messages.add(new Message(
                        rs.getString("sender"),
                        rs.getString("content"),
                        false
                ));
            }

        } catch (SQLException e) {
            System.out.println("Erreur get messages: " + e.getMessage());
        }

        return messages;
    }
}
