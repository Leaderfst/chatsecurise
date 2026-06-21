package serveur.dao;

import commun.model.Utilisateur;

import java.sql.*;

public class UserDAO {

    public boolean saveUser(Utilisateur user) {
        String sql = "INSERT INTO users(username, password) VALUES(?, ?)";

        try {
            PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql);

            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Erreur UserDAO: " + e.getMessage());
        }

        return false;
    }

    public Utilisateur findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username=?";

        try {
            PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql);

            ps.setString(1, username);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new Utilisateur(
                        rs.getString("username"),
                        rs.getString("password")
                );
            }

        } catch (SQLException e) {
            System.out.println("Erreur find user: " + e.getMessage());
        }

        return null;
    }
}
