package commun.model;



import java.time.LocalDateTime;

public class Message {

    private String sender;
    private String content;
    private LocalDateTime timestamp;
    private boolean encrypted;

    public Message(String sender, String content, boolean encrypted) {
        this.sender = sender;
        this.content = content;
        this.encrypted = encrypted;
        this.timestamp = LocalDateTime.now();
    }

    public String getSender() {
        return sender;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public boolean isEncrypted() {
        return encrypted;
    }
}
