package commun.model;

import java.time.LocalDateTime;

public class ChatServerInfo {

    private int serverId;
    private String name;
    private String description;
    private String host;
    private int port;
    private boolean running;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ChatServerInfo(int serverId, String name, String description, String host,
                          int port, boolean running, LocalDateTime createdAt,
                          LocalDateTime updatedAt) {
        this.serverId = serverId;
        this.name = name;
        this.description = description;
        this.host = host;
        this.port = port;
        this.running = running;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public int getServerId() { return serverId; }
    public void setServerId(int serverId) { this.serverId = serverId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public boolean isRunning() { return running; }
    public void setRunning(boolean running) { this.running = running; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    @Override
    public String toString() {
        return name + (running ? " (en ligne)" : " (arrete)");
    }
}
