package commun.model;

import java.time.LocalDateTime;

/**
 * Modèle Utilisateur aligné sur la table UTILISATEUR (PostgreSQL).
 * CORRECTIONS :
 *  - Ajout : email, publicKeyRsa, isActive, userId
 *  - Ajout : createdAt, lastLogin, failedLoginAttempts, accountLockedUntil
 *  - Suppression : List<Message> messages (relation gérée côté DAO)
 *  - Suppression : Profil profil (champ bio intégré dans Profil, non stocké en DB ici)
 */
public class Utilisateur {

    private int    userId;
    private String username;
    private String email;
    private String passwordHash;
    private String publicKeyRsa;      // Clé publique RSA en Base64
    private String role;
    private Integer currentServerId;
    private String profilePicturePath;
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime lastLogin;
    private LocalDateTime lastPasswordChange;
    private int    failedLoginAttempts;
    private LocalDateTime accountLockedUntil;
    private boolean online;           // état en mémoire (non stocké en DB)

    // Constructeur minimal (création compte)
    public Utilisateur(String username, String email, String passwordHash, String publicKeyRsa) {
        this.username      = username;
        this.email         = email;
        this.passwordHash  = passwordHash;
        this.publicKeyRsa  = publicKeyRsa;
        this.role          = "USER";
        this.profilePicturePath = null;
        this.isActive      = true;
        this.createdAt     = LocalDateTime.now();
        this.failedLoginAttempts = 0;
        this.online        = false;
    }

    // Constructeur complet (lecture depuis DB)
    public Utilisateur(int userId, String username, String email, String passwordHash,
                       String publicKeyRsa, boolean isActive, LocalDateTime createdAt,
                       LocalDateTime lastLogin, LocalDateTime lastPasswordChange,
                       int failedLoginAttempts, LocalDateTime accountLockedUntil) {
        this(userId, username, email, passwordHash, publicKeyRsa, "USER", null,
                null, isActive, createdAt, lastLogin, lastPasswordChange,
                failedLoginAttempts, accountLockedUntil);
    }

    public Utilisateur(int userId, String username, String email, String passwordHash,
                       String publicKeyRsa, String role, Integer currentServerId,
                       boolean isActive, LocalDateTime createdAt,
                       LocalDateTime lastLogin, LocalDateTime lastPasswordChange,
                       int failedLoginAttempts, LocalDateTime accountLockedUntil) {
        this(userId, username, email, passwordHash, publicKeyRsa, role, currentServerId,
                null, isActive, createdAt, lastLogin, lastPasswordChange,
                failedLoginAttempts, accountLockedUntil);
    }

    public Utilisateur(int userId, String username, String email, String passwordHash,
                       String publicKeyRsa, String role, Integer currentServerId,
                       String profilePicturePath, boolean isActive, LocalDateTime createdAt,
                       LocalDateTime lastLogin, LocalDateTime lastPasswordChange,
                       int failedLoginAttempts, LocalDateTime accountLockedUntil) {
        this.userId               = userId;
        this.username             = username;
        this.email                = email;
        this.passwordHash         = passwordHash;
        this.publicKeyRsa         = publicKeyRsa;
        this.role                 = role != null ? role : "USER";
        this.currentServerId      = currentServerId;
        this.profilePicturePath   = profilePicturePath;
        this.isActive             = isActive;
        this.createdAt            = createdAt;
        this.lastLogin            = lastLogin;
        this.lastPasswordChange   = lastPasswordChange;
        this.failedLoginAttempts  = failedLoginAttempts;
        this.accountLockedUntil   = accountLockedUntil;
        this.online               = false;
    }

    // ─── Getters / Setters ───────────────────────────────────────
    public int    getUserId()               { return userId; }
    public void   setUserId(int userId)     { this.userId = userId; }

    public String getUsername()             { return username; }
    public void   setUsername(String u)     { this.username = u; }

    public String getEmail()               { return email; }
    public void   setEmail(String e)       { this.email = e; }

    public String getPasswordHash()        { return passwordHash; }
    public void   setPasswordHash(String h){ this.passwordHash = h; }

    public String getPublicKeyRsa()        { return publicKeyRsa; }
    public void   setPublicKeyRsa(String k){ this.publicKeyRsa = k; }

    public String getRole()                { return role; }
    public void   setRole(String role)     { this.role = role; }
    public boolean isAdmin()               { return "ADMIN".equalsIgnoreCase(role); }

    public Integer getCurrentServerId()    { return currentServerId; }
    public void setCurrentServerId(Integer currentServerId) { this.currentServerId = currentServerId; }

    public String getProfilePicturePath() { return profilePicturePath; }
    public void setProfilePicturePath(String profilePicturePath) { this.profilePicturePath = profilePicturePath; }

    public boolean isActive()              { return isActive; }
    public void    setActive(boolean a)    { this.isActive = a; }

    public LocalDateTime getCreatedAt()    { return createdAt; }

    public LocalDateTime getLastLogin()    { return lastLogin; }
    public void setLastLogin(LocalDateTime t) { this.lastLogin = t; }

    public LocalDateTime getLastPasswordChange()       { return lastPasswordChange; }
    public void setLastPasswordChange(LocalDateTime t) { this.lastPasswordChange = t; }

    public int  getFailedLoginAttempts()   { return failedLoginAttempts; }
    public void setFailedLoginAttempts(int n) { this.failedLoginAttempts = n; }
    public void incrementFailedAttempts()  { this.failedLoginAttempts++; }
    public void resetFailedAttempts()      { this.failedLoginAttempts = 0; }

    public LocalDateTime getAccountLockedUntil()      { return accountLockedUntil; }
    public void setAccountLockedUntil(LocalDateTime t){ this.accountLockedUntil = t; }

    public boolean isOnline()              { return online; }
    public void    setOnline(boolean o)    { this.online = o; }

    public boolean isLocked() {
        return accountLockedUntil != null && LocalDateTime.now().isBefore(accountLockedUntil);
    }

    @Override
    public String toString() {
        return "Utilisateur{id=" + userId + ", username='" + username + "', email='" + email
                + "', role='" + role + "'}";
    }
}
