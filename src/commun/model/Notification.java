package commun.model;


import java.time.LocalDateTime;

public class Notification {

    private String message;
    private String type;
    private LocalDateTime time;

    public Notification(String message, String type) {
        this.message = message;
        this.type = type;
        this.time = LocalDateTime.now();
    }

    public String getMessage() {
        return message;
    }

    public String getType() {
        return type;
    }

    public LocalDateTime getTime() {
        return time;
    }
}
