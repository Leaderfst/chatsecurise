package commun.model;



import java.util.ArrayList;
import java.util.List;

public class Utilisateur {

    private String username;
    private String passwordHash;
    private Profil profil;
    private boolean online;

    private List<Message> messages = new ArrayList<>();

    public Utilisateur(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.profil = new Profil();
        this.online = false;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Profil getProfil() {
        return profil;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public List<Message> getMessages() {
        return messages;
    }

    public void addMessage(Message msg) {
        messages.add(msg);
    }
}