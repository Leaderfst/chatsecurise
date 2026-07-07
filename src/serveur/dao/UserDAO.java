package serveur.dao;

import commun.model.Utilisateur;
import serveur.util.LoggerUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO Utilisateur aligné sur la table UTILISATEUR (PostgreSQL).
 * CORRECTIONS :
 *  - Table : users → UTILISATEUR
 *  - Colonnes : username+password → toutes les colonnes du schéma SQL
 *  - Ajout findById, findAll, updateLastLogin, updateFailedAttempts,
 *    lockAccount, updatePublicKey, delete
 *  - Utilisation de PreparedStatement partout (sécurité SQL injection)
 */
public class UserDAO {

    // ─── INSERT ──────────────────────────────────────────────────
    public boolean saveUser(Utilisateur user) {
        String sql = """
            INSERT INTO UTILISATEUR
              (username, email, password_hash, public_key_rsa, role, current_server_id, is_active, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getPublicKeyRsa());
            ps.setString(5, user.getRole() != null ? user.getRole() : "USER");
            if (user.getCurrentServerId() == null) {
                ps.setNull(6, Types.INTEGER);
            } else {
                ps.setInt(6, user.getCurrentServerId());
            }
            ps.setBoolean(7, user.isActive());
            ps.setTimestamp(8, Timestamp.valueOf(
                    user.getCreatedAt() != null ? user.getCreatedAt() : LocalDateTime.now()));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.saveUser : " + e.getMessage());
            return false;
        }
    }

    // ─── SELECT par username ──────────────────────────────────────
    public Utilisateur findByUsername(String username) {
        String sql = "SELECT * FROM UTILISATEUR WHERE username = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.findByUsername : " + e.getMessage());
        }
        return null;
    }

    // ─── SELECT par ID ────────────────────────────────────────────
    public Utilisateur findById(int userId) {
        String sql = "SELECT * FROM UTILISATEUR WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.findById : " + e.getMessage());
        }
        return null;
    }

    // ─── SELECT tous les utilisateurs actifs ──────────────────────
    public List<Utilisateur> findAllActive() {
        List<Utilisateur> list = new ArrayList<>();
        String sql = "SELECT * FROM UTILISATEUR WHERE is_active = TRUE ORDER BY username";
        try (Statement st = DatabaseConnection.getConnection().createStatement()) {
            ResultSet rs = st.executeQuery(sql);
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.findAllActive : " + e.getMessage());
        }
        return list;
    }

    // ─── Vérifier existence ───────────────────────────────────────
    public boolean existsByUsername(String username) {
        return findByUsername(username) != null;
    }

    public boolean existsByEmail(String email) {
        String sql = "SELECT 1 FROM UTILISATEUR WHERE email = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, email);
            return ps.executeQuery().next();
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.existsByEmail : " + e.getMessage());
        }
        return false;
    }

    // ─── Mettre à jour last_login ─────────────────────────────────
    public boolean updateLastLogin(int userId) {
        String sql = "UPDATE UTILISATEUR SET last_login = ? WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.updateLastLogin : " + e.getMessage());
        }
        return false;
    }

    // ─── Incrémenter tentatives échouées ──────────────────────────
    public boolean incrementFailedAttempts(int userId) {
        String sql = """
            UPDATE UTILISATEUR
            SET failed_login_attempts = failed_login_attempts + 1
            WHERE user_id = ?
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.incrementFailedAttempts : " + e.getMessage());
        }
        return false;
    }

    // ─── Réinitialiser tentatives et verrouillage ─────────────────
    public boolean resetFailedAttempts(int userId) {
        String sql = """
            UPDATE UTILISATEUR
            SET failed_login_attempts = 0, account_locked_until = NULL
            WHERE user_id = ?
            """;
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.resetFailedAttempts : " + e.getMessage());
        }
        return false;
    }

    // ─── Verrouiller le compte (ex: 15 min) ───────────────────────
    public boolean lockAccount(int userId, LocalDateTime until) {
        String sql = "UPDATE UTILISATEUR SET account_locked_until = ? WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(until));
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.lockAccount : " + e.getMessage());
        }
        return false;
    }

    // ─── Désactiver le compte ─────────────────────────────────────
    public boolean deactivateUser(int userId) {
        String sql = "UPDATE UTILISATEUR SET is_active = FALSE WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.deactivateUser : " + e.getMessage());
        }
        return false;
    }

    public boolean updateCurrentServer(int userId, Integer serverId) {
        String sql = "UPDATE UTILISATEUR SET current_server_id = ? WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            if (serverId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, serverId);
            }
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.updateCurrentServer : " + e.getMessage());
        }
        return false;
    }

    public boolean updateProfile(int userId, String username, String profilePicturePath) {
        String sql = "UPDATE UTILISATEUR SET username = ?, profile_picture_path = ? WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            if (profilePicturePath == null || profilePicturePath.isBlank()) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, profilePicturePath);
            }
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.updateProfile : " + e.getMessage());
        }
        return false;
    }

    public boolean updatePublicKey(int userId, String publicKeyBase64) {
        String sql = "UPDATE UTILISATEUR SET public_key_rsa = ? WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, publicKeyBase64);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.updatePublicKey : " + e.getMessage());
        }
        return false;
    }

    public boolean updateKeyMaterial(int userId, String publicKeyBase64,
                                     String encryptedPrivateKey, String privateKeyIvHex) {
        String sql = "UPDATE UTILISATEUR SET public_key_rsa = ?, encrypted_private_key = ?, "
                + "private_key_iv = ? WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, publicKeyBase64);
            ps.setString(2, encryptedPrivateKey);
            ps.setString(3, privateKeyIvHex);
            ps.setInt(4, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.updateKeyMaterial : " + e.getMessage());
        }
        return false;
    }

    /** Retourne {clé privée chiffrée, IV hexadécimal} ou null si absent. */
    public String[] getPrivateKeyMaterial(int userId) {
        String sql = "SELECT encrypted_private_key, private_key_iv FROM UTILISATEUR WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String enc = rs.getString("encrypted_private_key");
                String iv  = rs.getString("private_key_iv");
                if (enc != null && !enc.isBlank() && iv != null && !iv.isBlank()) {
                    return new String[]{enc, iv};
                }
            }
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.getPrivateKeyMaterial : " + e.getMessage());
        }
        return null;
    }

    public boolean isUsernameAvailable(String username, int currentUserId) {
        String sql = "SELECT 1 FROM UTILISATEUR WHERE username = ? AND user_id <> ?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setInt(2, currentUserId);
            return !ps.executeQuery().next();
        } catch (SQLException e) {
            LoggerUtil.error("UserDAO.isUsernameAvailable : " + e.getMessage());
        }
        return false;
    }

    // ─── Mapping ResultSet → Utilisateur ──────────────────────────
    private Utilisateur mapRow(ResultSet rs) throws SQLException {
        Timestamp lastLogin      = rs.getTimestamp("last_login");
        Timestamp lastPwdChange  = rs.getTimestamp("last_password_change");
        Timestamp lockedUntil    = rs.getTimestamp("account_locked_until");

        Integer currentServerId = null;
        int serverId = rs.getInt("current_server_id");
        if (!rs.wasNull()) currentServerId = serverId;

        return new Utilisateur(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("public_key_rsa"),
                rs.getString("role"),
                currentServerId,
                getNullableString(rs, "profile_picture_path"),
                rs.getBoolean("is_active"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                lastLogin     != null ? lastLogin.toLocalDateTime()     : null,
                lastPwdChange != null ? lastPwdChange.toLocalDateTime() : null,
                rs.getInt("failed_login_attempts"),
                lockedUntil   != null ? lockedUntil.toLocalDateTime()   : null
        );
    }

    private String getNullableString(ResultSet rs, String column) {
        try {
            return rs.getString(column);
        } catch (SQLException e) {
            return null;
        }
    }
}
