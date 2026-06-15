package client.network;

public class Receiver extends Thread {

    private ClientSocket client;

    public Receiver(ClientSocket client) {
        this.client = client;
    }

    @Override
    public void run() {

        while (true) {
            try {
                String message = client.receive();

                if (message != null) {
                    System.out.println("📩 Message reçu: " + message);
                }

            } catch (Exception e) {
                System.out.println("Erreur réception: " + e.getMessage());
                break;
            }
        }
    }
}
