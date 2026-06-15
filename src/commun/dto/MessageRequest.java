package commun.dto;


public class MessageRequest {

    private String sender;
    private String receiver;
    private String content;

    public MessageRequest() {}

    public MessageRequest(String sender, String receiver, String content) {
        this.sender = sender;
        this.receiver = receiver;
        this.content = content;
    }

    public String getSender() {
        return sender;
    }

    public String getReceiver() {
        return receiver;
    }

    public String getContent() {
        return content;
    }
}
