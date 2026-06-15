package client.network;

public class Sender extends Thread {

    private ClientSocket client;
    private String message;

    public Sender(ClientSocket client, String message) {
        this.client = client;
        this.message = message;
    }

    @Override
    public void run() {
        client.send(message);
    }
}
