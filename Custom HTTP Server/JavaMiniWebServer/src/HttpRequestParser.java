import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Minimal HTTP/1.1 request parser.
 *
 * Request parsing:
 * - Reads bytes from the socket until the end-of-headers marker CRLFCRLF ("\r\n\r\n").
 * - Splits the header section into the request line and header lines.
 * - Extracts method, path, HTTP version, and headers into a structured object.
 *
 * Note: This server only supports GET and does not parse request bodies.
 */
public final class HttpRequestParser {
    private HttpRequestParser() {}

    public record HttpRequest(
            String method,
            String path,
            String httpVersion,
            Map<String, String> headers
    ) {}

    public static HttpRequest parse(InputStream in) throws IOException {
        byte[] headerBytes = readUntilEndOfHeaders(in, 64 * 1024); // 64KB cap
        if (headerBytes == null) return null;

        String headerText = new String(headerBytes, StandardCharsets.US_ASCII);
        String[] lines = headerText.split("\r\n");
        if (lines.length == 0 || lines[0].isBlank()) return null;

        String[] parts = lines[0].split("\\s+");
        if (parts.length < 3) {
            // Malformed request line; treat as bad request.
            return new HttpRequest("", "", "", Collections.emptyMap());
        }

        String method = parts[0].trim();
        String path = parts[1].trim();
        String version = parts[2].trim();

        Map<String, String> headers = new LinkedHashMap<>();
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.isEmpty()) break;
            int idx = line.indexOf(':');
            if (idx <= 0) continue;
            String name = line.substring(0, idx).trim().toLowerCase();
            String value = line.substring(idx + 1).trim();
            headers.put(name, value);
        }

        return new HttpRequest(method, path, version, Collections.unmodifiableMap(headers));
    }

    private static byte[] readUntilEndOfHeaders(InputStream in, int maxBytes) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int state = 0; // tracks \r\n\r\n

        while (buffer.size() < maxBytes) {
            int b = in.read();
            if (b == -1) {
                return buffer.size() == 0 ? null : buffer.toByteArray();
            }
            buffer.write(b);

            // Detect CRLFCRLF sequence.
            if (state == 0 && b == '\r') state = 1;
            else if (state == 1 && b == '\n') state = 2;
            else if (state == 2 && b == '\r') state = 3;
            else if (state == 3 && b == '\n') return buffer.toByteArray();
            else state = (b == '\r') ? 1 : 0;
        }

        // Header too large; return what we have (caller can decide how to handle).
        return buffer.toByteArray();
    }
}
