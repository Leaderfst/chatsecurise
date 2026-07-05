package commun.dto;

/**
 * DTO d'inscription.
 * CORRECTION : ajout du champ email (requis par la table UTILISATEUR).
 */
public class RegisterRequest {

    private String username;
    private String email;
    private String password;

    public RegisterRequest() {}

    public RegisterRequest(String username, String email, String password) {
        this.username = username;
        this.email    = email;
        this.password = password;
    }

    public String getUsername() { return username; }
    public String getEmail()    { return email; }
    public String getPassword() { return password; }
}