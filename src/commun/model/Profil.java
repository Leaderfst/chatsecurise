package commun.model;


public class Profil {

    private String bio;
    private String avatar;
    private String status;

    public Profil() {
        this.bio = "Aucune bio";
        this.status = "Offline";
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
