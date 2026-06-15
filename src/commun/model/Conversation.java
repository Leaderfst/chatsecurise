package commun.model;



import java.util.ArrayList;
import java.util.List;

public class Conversation {

    private String id;
    private List<Utilisateur> participants;
    private List<Message> messages;

    public Conversation(String id) {
        this.id = id;
        this.participants = new ArrayList<>();
        this.messages = new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public List<Utilisateur> getParticipants() {
        return participants;
    }

    public List<Message> getMessages() {
        return messages;
    }

    public void addParticipant(Utilisateur user) {
        participants.add(user);
    }

    public void addMessage(Message message) {
        messages.add(message);
    }
}
