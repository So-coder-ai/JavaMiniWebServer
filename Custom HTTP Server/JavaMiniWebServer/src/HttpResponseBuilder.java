import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds basic HTTP/1.1 responses.
 *
 * Socket communication:
 * - HTTP responses are just bytes written to the client socket:
 *   Status-Line + Headers + CRLF + Body
 */
public final class HttpResponseBuilder {
    private HttpResponseBuilder() {}

    public static final class Response {
        private final byte[] bytes;

        public Response(byte[] bytes) {
            this.bytes = bytes;
        }

        public byte[] toBytes() {
            return bytes;
        }
    }

    public static Response ok(byte[] body, String contentType) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Type", contentType);
        headers.put("Content-Length", String.valueOf(body.length));
        headers.put("Connection", "close");
        return build(200, "OK", headers, body);
    }

    public static Response plainText(int code, String reason, String text) {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Type", "text/plain; charset=utf-8");
        headers.put("Content-Length", String.valueOf(body.length));
        headers.put("Connection", "close");
        return build(code, reason, headers, body);
    }

    public static Response build(int code, String reason, Map<String, String> headers, byte[] body) {
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 ").append(code).append(' ').append(reason).append("\r\n");
        sb.append("Date: ").append(DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now())).append("\r\n");
        sb.append("Server: JavaMiniWebServer\r\n");
        for (Map.Entry<String, String> e : headers.entrySet()) {
            sb.append(e.getKey()).append(": ").append(e.getValue()).append("\r\n");
        }
        sb.append("\r\n");

        byte[] head = sb.toString().getBytes(StandardCharsets.US_ASCII);
        byte[] out = new byte[head.length + (body == null ? 0 : body.length)];
        System.arraycopy(head, 0, out, 0, head.length);
        if (body != null) System.arraycopy(body, 0, out, head.length, body.length);
        return new Response(out);
    }

    public static String guessContentType(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        if (name.endsWith(".html") || name.endsWith(".htm")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".json")) return "application/json; charset=utf-8";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".gif")) return "image/gif";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".txt")) return "text/plain; charset=utf-8";
        return "application/octet-stream";
    }
}
