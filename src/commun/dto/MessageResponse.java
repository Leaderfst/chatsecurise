package commun.dto;

public class MessageResponse {

    private boolean success;
    private String message;
    private String encryptedContent;

    public MessageResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public MessageResponse(boolean success, String message, String encryptedContent) {
        this.success = success;
        this.message = message;
        this.encryptedContent = encryptedContent;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getEncryptedContent() {
        return encryptedContent;
    }
}
