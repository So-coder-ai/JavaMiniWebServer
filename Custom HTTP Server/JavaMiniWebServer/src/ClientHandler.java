import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;

/**
 * Handles a single client connection.
 *
 * Socket communication:
 * - Read raw bytes from the socket input stream (the HTTP request).
 * - Write raw bytes to the socket output stream (the HTTP response).
 *
 * Thread handling:
 * - Each ClientHandler is executed on its own thread created by {@link Server}.
 * - This keeps the server responsive to concurrent connections.
 */
public class ClientHandler implements Runnable {
    private static final Path PUBLIC_DIR = Paths.get("public").toAbsolutePath().normalize();

    private final Socket socket;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        String remote = String.valueOf(socket.getRemoteSocketAddress());
        try (Socket s = socket;
             InputStream in = s.getInputStream();
             OutputStream out = new BufferedOutputStream(s.getOutputStream())) {

            HttpRequestParser.HttpRequest request = HttpRequestParser.parse(in);
            if (request == null) {
                return; // client disconnected before sending a full request line/headers
            }

            logRequest(remote, request);

            HttpResponseBuilder.Response response = handleRequest(request);
            out.write(response.toBytes());
            out.flush();
        } catch (IOException e) {
            System.err.println("[" + Instant.now() + "] " + remote + " error: " + e.getMessage());
        }
    }

    private HttpResponseBuilder.Response handleRequest(HttpRequestParser.HttpRequest request) throws IOException {
        if (!"GET".equals(request.method())) {
            return HttpResponseBuilder.plainText(
                    405,
                    "Method Not Allowed",
                    "Only GET is supported.\n"
            );
        }

        String rawPath = request.path();
        String pathNoQuery = rawPath;
        int q = rawPath.indexOf('?');
        if (q >= 0) pathNoQuery = rawPath.substring(0, q);

        // Serve index.html by default.
        if ("/".equals(pathNoQuery) || pathNoQuery.isEmpty()) {
            pathNoQuery = "/index.html";
        }

        // Basic path normalization to prevent directory traversal.
        String relative = pathNoQuery.startsWith("/") ? pathNoQuery.substring(1) : pathNoQuery;
        Path target = PUBLIC_DIR.resolve(relative).normalize();
        if (!target.startsWith(PUBLIC_DIR)) {
            return HttpResponseBuilder.plainText(
                    403,
                    "Forbidden",
                    "Access denied.\n"
            );
        }

        if (!Files.exists(target) || Files.isDirectory(target)) {
            return HttpResponseBuilder.plainText(
                    404,
                    "Not Found",
                    "File not found.\n"
            );
        }

        byte[] body = Files.readAllBytes(target);
        String contentType = HttpResponseBuilder.guessContentType(target);
        return HttpResponseBuilder.ok(body, contentType);
    }

    private void logRequest(String remote, HttpRequestParser.HttpRequest req) {
        System.out.println("[" + Instant.now() + "] " + remote + " \"" + req.method() + " " + req.path() + " " + req.httpVersion() + "\"");
    }
}
