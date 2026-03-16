import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Entry point for the mini web server.
 *
 * Socket communication:
 * - A {@link ServerSocket} listens for incoming TCP connections on a port.
 * - Each accepted {@link Socket} represents one client connection.
 *
 * Thread handling:
 * - This server creates a new thread per client connection (thread-per-connection model).
 * - The thread runs a {@link ClientHandler} which reads the HTTP request and writes the HTTP response.
 */
public class Server {
    public static final int PORT = 8080;

    public static void main(String[] args) {
        System.out.println("JavaMiniWebServer starting on http://localhost:" + PORT);
        System.out.println("Serving static files from ./public");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();

                // Thread per client connection.
                Thread thread = new Thread(new ClientHandler(clientSocket));
                thread.start();
            }
        } catch (IOException e) {
            System.err.println("Server failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
