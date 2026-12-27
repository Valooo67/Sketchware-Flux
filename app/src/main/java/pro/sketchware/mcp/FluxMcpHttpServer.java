package pro.sketchware.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Minimal Streamable HTTP transport for the stateless MCP 2026-07-28 revision.
 * It accepts only POST /mcp, authenticates every request, validates Origin/Host,
 * and binds to loopback unless the user explicitly enables LAN access.
 */
public final class FluxMcpHttpServer implements Runnable {
    private static final String PATH = "/mcp";
    private static final int MAX_HEADER_BYTES = 16 * 1024;
    private static final int MAX_BODY_BYTES = 8 * 1024 * 1024;

    private final String bindAddress;
    private final int port;
    private final String token;
    private final boolean allowLan;
    private final FluxMcpProtocol protocol;
    private final Runnable onStarted;
    private final ThreadPoolExecutor clients = new ThreadPoolExecutor(
            2, 4, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(16),
            new ThreadPoolExecutor.AbortPolicy());
    private volatile boolean stopped;
    private volatile ServerSocket serverSocket;

    public FluxMcpHttpServer(String projectId, String token, int port, boolean allowLan)
            throws IOException {
        this(projectId, token, port, allowLan, null);
    }

    public FluxMcpHttpServer(String projectId, String token, int port, boolean allowLan,
                             Runnable onStarted) throws IOException {
        if (token == null || token.length() < 32) {
            throw new IllegalArgumentException("The MCP authentication token is missing or too short.");
        }
        if (port < 1024 || port > 65535) {
            throw new IllegalArgumentException("MCP port must be between 1024 and 65535.");
        }
        this.token = token;
        this.port = port;
        this.allowLan = allowLan;
        this.onStarted = onStarted;
        this.bindAddress = allowLan ? "0.0.0.0" : "127.0.0.1";
        this.protocol = new FluxMcpProtocol(new FluxMcpWorkspace(projectId));
    }

    @Override
    public void run() {
        try (ServerSocket server = new ServerSocket()) {
            server.setReuseAddress(true);
            server.bind(new java.net.InetSocketAddress(
                    InetAddress.getByName(bindAddress), port), 16);
            serverSocket = server;
            if (onStarted != null) onStarted.run();
            while (!stopped) {
                try {
                    Socket socket = server.accept();
                    socket.setSoTimeout(15000);
                    try {
                        clients.execute(() -> handleClient(socket));
                    } catch (RejectedExecutionException e) {
                        // Never let an overload grow an unbounded queue of open sockets.
                        socket.close();
                    }
                } catch (IOException e) {
                    if (!stopped) throw e;
                }
            }
        } catch (IOException e) {
            if (!stopped) throw new ServerStartException(e);
        } finally {
            stopped = true;
            clients.shutdownNow();
            serverSocket = null;
        }
    }

    public void stop() {
        stopped = true;
        ServerSocket current = serverSocket;
        if (current != null) {
            try {
                current.close();
            } catch (IOException ignored) {
            }
        }
        clients.shutdownNow();
    }

    private void handleClient(Socket socket) {
        try (Socket client = socket) {
            InputStream input = client.getInputStream();
            OutputStream output = client.getOutputStream();
            String requestLine = readLine(input, MAX_HEADER_BYTES);
            if (requestLine == null || requestLine.trim().isEmpty()) return;
            String[] requestParts = requestLine.split(" ");
            if (requestParts.length != 3 || !requestParts[2].startsWith("HTTP/1.")) {
                writeResponse(output, 400, "Bad Request", jsonError(null, -32600, "Invalid HTTP request."));
                return;
            }

            Map<String, String> headers = new HashMap<>();
            int headerBytes = requestLine.length();
            String line;
            while ((line = readLine(input, MAX_HEADER_BYTES - headerBytes)) != null && !line.isEmpty()) {
                headerBytes += line.length() + 2;
                if (headerBytes > MAX_HEADER_BYTES) {
                    writeResponse(output, 431, "Request Header Fields Too Large", jsonError(null, -32600, "Headers are too large."));
                    return;
                }
                int colon = line.indexOf(':');
                if (colon <= 0) continue;
                String name = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
                String value = line.substring(colon + 1).trim();
                headers.put(name, value);
            }

            String method = requestParts[0].toUpperCase(Locale.ROOT);
            String target = requestParts[1];
            String requestPath = target.split("\\?", 2)[0];
            if (!PATH.equals(requestPath)) {
                writeResponse(output, 404, "Not Found", jsonError(null, -32601, "MCP endpoint not found."));
                return;
            }
            if (!"POST".equals(method)) {
                writeResponse(output, 405, "Method Not Allowed", jsonError(null, -32600,
                        "This MCP endpoint accepts POST requests only."));
                return;
            }

            if (!isAllowedHost(headers.get("host"))) {
                writeResponse(output, 403, "Forbidden", jsonError(null, -32600, "Host header is not allowed."));
                return;
            }
            if (!isValidOrigin(headers.get("origin"))) {
                writeResponse(output, 403, "Forbidden", jsonError(null, -32600, "Origin is not allowed."));
                return;
            }
            if (!authorized(headers.get("authorization"))) {
                writeResponse(output, 401, "Unauthorized", jsonError(null, -32600, "Missing or invalid MCP bearer token."));
                return;
            }

            String contentType = headers.get("content-type");
            if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("application/json")) {
                writeResponse(output, 415, "Unsupported Media Type", jsonError(null, -32600, "Content-Type must be application/json."));
                return;
            }
            String accept = headers.get("accept");
            String acceptedTypes = accept == null ? "" : accept.toLowerCase(Locale.ROOT);
            if (!acceptedTypes.contains("application/json") || !acceptedTypes.contains("text/event-stream")) {
                writeResponse(output, 406, "Not Acceptable", jsonError(null, -32600,
                        "Accept must include application/json and text/event-stream."));
                return;
            }
            if (headers.containsKey("transfer-encoding")) {
                writeResponse(output, 400, "Bad Request", jsonError(null, -32600, "Transfer-Encoding is not supported."));
                return;
            }

            int length;
            try {
                length = Integer.parseInt(headers.getOrDefault("content-length", "-1"));
            } catch (NumberFormatException e) {
                length = -1;
            }
            if (length < 0 || length > MAX_BODY_BYTES) {
                writeResponse(output, length > MAX_BODY_BYTES ? 413 : 411,
                        length > MAX_BODY_BYTES ? "Payload Too Large" : "Length Required",
                        jsonError(null, -32600, "A valid Content-Length up to 8 MiB is required."));
                return;
            }
            byte[] body = readFully(input, length);
            String bodyText = new String(body, StandardCharsets.UTF_8);
            JsonObject request;
            try {
                JsonElement parsed = JsonParser.parseString(bodyText);
                if (!parsed.isJsonObject()) throw new IllegalArgumentException("JSON-RPC body must be an object.");
                request = parsed.getAsJsonObject();
            } catch (Exception e) {
                writeResponse(output, 400, "Bad Request", jsonError(null, -32700, "Invalid JSON-RPC JSON body."));
                return;
            }

            JsonObject params = request.has("params") && request.get("params").isJsonObject()
                    ? request.getAsJsonObject("params") : new JsonObject();
            String requestMethod = request.has("method") && request.get("method").isJsonPrimitive()
                    && request.getAsJsonPrimitive("method").isString()
                    ? request.get("method").getAsString() : "";
            JsonObject requestMeta = getMeta(params);
            String bodyVersion = getMetaString(params, "io.modelcontextprotocol/protocolVersion");
            String headerVersion = headers.get("mcp-protocol-version");
            String methodHeader = decodeSentinel(headers.get("mcp-method"));
            if (requestMeta == null
                    || !requestMeta.has("io.modelcontextprotocol/clientCapabilities")
                    || !requestMeta.get("io.modelcontextprotocol/clientCapabilities").isJsonObject()) {
                writeResponse(output, 400, "Bad Request",
                        jsonError(request.get("id"), -32600,
                                "Every MCP request must include an object at _meta.io.modelcontextprotocol/clientCapabilities."));
                return;
            }
            if (bodyVersion == null || headerVersion == null) {
                writeResponse(output, 400, "Bad Request",
                        jsonError(request.get("id"), -32600,
                                "The MCP protocol version is required in both request _meta and MCP-Protocol-Version."));
                return;
            }
            if (!headerVersion.equals(bodyVersion)) {
                writeResponse(output, 400, "Bad Request",
                        jsonError(request.get("id"), -32020,
                                "MCP-Protocol-Version does not match the request _meta protocolVersion."));
                return;
            }
            if (!FluxMcpProtocol.PROTOCOL_VERSION.equals(bodyVersion)) {
                writeResponse(output, 400, "Bad Request",
                        unsupportedProtocolVersionError(request.get("id"), bodyVersion));
                return;
            }
            if (methodHeader == null || !requestMethod.equals(methodHeader)) {
                writeResponse(output, 400, "Bad Request",
                        jsonError(request.get("id"), -32020,
                                "Mcp-Method header does not match the JSON-RPC method."));
                return;
            }

            if ("tools/call".equals(requestMethod)) {
                String bodyName = params.has("name") && params.get("name").isJsonPrimitive()
                        && params.getAsJsonPrimitive("name").isString()
                        ? params.get("name").getAsString() : null;
                String headerName = decodeSentinel(headers.get("mcp-name"));
                if (bodyName == null || headerName == null || !bodyName.equals(headerName)) {
                    writeResponse(output, 400, "Bad Request",
                            jsonError(request.get("id"), -32020,
                                    "Mcp-Name header does not match params.name."));
                    return;
                }
            } else if (("server/discover".equals(requestMethod) || "tools/list".equals(requestMethod))
                    && headers.containsKey("mcp-name")) {
                writeResponse(output, 400, "Bad Request",
                        jsonError(request.get("id"), -32020, "Mcp-Name is not expected for this method."));
                return;
            }

            JsonObject response = protocol.handle(request);
            if (response == null) {
                writeEmptyResponse(output, 202, "Accepted");
            } else if (isMethodNotFound(response)) {
                writeResponse(output, 404, "Not Found", response);
            } else {
                writeResponse(output, 200, "OK", response);
            }
        } catch (Exception ignored) {
            // A broken or disconnected client must not terminate the MCP listener.
        }
    }

    private boolean authorized(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) return false;
        byte[] expected = token.getBytes(StandardCharsets.UTF_8);
        byte[] actual = authorization.substring(7).trim().getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, actual);
    }

    private boolean isAllowedHost(String value) {
        if (value == null || value.isEmpty()) return false;
        String host = extractHost(value);
        if (isLoopbackHost(host)) return true;
        return allowLan && isLocalInterfaceAddress(host);
    }

    private boolean isValidOrigin(String value) {
        if (value == null) return true;
        try {
            URI origin = URI.create(value);
            String scheme = origin.getScheme();
            String host = origin.getHost();
            if (scheme == null || host == null || !("http".equalsIgnoreCase(scheme)
                    || "https".equalsIgnoreCase(scheme))) return false;
            if (isLoopbackHost(host)) return true;
            return allowLan && isLocalInterfaceAddress(host);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isLocalInterfaceAddress(String host) {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) return false;
            for (NetworkInterface network : Collections.list(interfaces)) {
                if (!network.isUp() || network.isLoopback()) continue;
                for (InetAddress address : Collections.list(network.getInetAddresses())) {
                    if (host.equalsIgnoreCase(address.getHostAddress())) return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private static boolean isLoopbackHost(String host) {
        if (host == null) return false;
        return "localhost".equalsIgnoreCase(host)
                || "127.0.0.1".equals(host)
                || "::1".equals(host)
                || "0:0:0:0:0:0:0:1".equals(host);
    }

    private static String extractHost(String hostHeader) {
        String value = hostHeader.trim();
        if (value.startsWith("[")) {
            int end = value.indexOf(']');
            return end > 0 ? value.substring(1, end) : "";
        }
        int colon = value.lastIndexOf(':');
        if (colon > 0 && value.indexOf(':') == colon) return value.substring(0, colon);
        return value;
    }


    private static JsonObject getMeta(JsonObject params) {
        if (!params.has("_meta") || !params.get("_meta").isJsonObject()) return null;
        return params.getAsJsonObject("_meta");
    }

    private static String getMetaString(JsonObject params, String key) {
        JsonObject meta = getMeta(params);
        return meta != null && meta.has(key) && meta.get(key).isJsonPrimitive()
                && meta.getAsJsonPrimitive(key).isString()
                ? meta.get(key).getAsString() : null;
    }

    private static JsonObject unsupportedProtocolVersionError(JsonElement id, String requested) {
        JsonObject response = new JsonObject();
        response.addProperty("jsonrpc", "2.0");
        if (id == null || id.isJsonNull()) response.add("id", com.google.gson.JsonNull.INSTANCE);
        else response.add("id", id.deepCopy());

        JsonObject error = new JsonObject();
        error.addProperty("code", -32022);
        error.addProperty("message", "Unsupported protocol version");
        JsonObject data = new JsonObject();
        JsonArray supported = new JsonArray();
        supported.add(FluxMcpProtocol.PROTOCOL_VERSION);
        data.add("supported", supported);
        data.addProperty("requested", requested);
        error.add("data", data);
        response.add("error", error);
        return response;
    }

    private static String decodeSentinel(String value) {
        if (value == null) return null;
        if (value.startsWith("=?base64?") && value.endsWith("?=")) {
            try {
                byte[] decoded = java.util.Base64.getDecoder().decode(
                        value.substring(9, value.length() - 2));
                return new String(decoded, StandardCharsets.UTF_8);
            } catch (Exception e) {
                return null;
            }
        }
        return value;
    }

    private static boolean isMethodNotFound(JsonObject response) {
        return response.has("error") && response.get("error").isJsonObject()
                && response.getAsJsonObject("error").has("code")
                && response.getAsJsonObject("error").get("code").getAsInt() == -32601;
    }

    private static JsonObject jsonError(JsonElement id, int code, String message) {
        JsonObject response = new JsonObject();
        response.addProperty("jsonrpc", "2.0");
        if (id == null || id.isJsonNull()) response.add("id", com.google.gson.JsonNull.INSTANCE);
        else response.add("id", id.deepCopy());
        JsonObject error = new JsonObject();
        error.addProperty("code", code);
        error.addProperty("message", message);
        response.add("error", error);
        return response;
    }

    private static byte[] readFully(InputStream input, int length) throws IOException {
        byte[] result = new byte[length];
        int offset = 0;
        while (offset < length) {
            int count = input.read(result, offset, length - offset);
            if (count < 0) throw new IOException("Unexpected end of request body.");
            offset += count;
        }
        return result;
    }

    private static String readLine(InputStream input, int maximum) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int value;
        boolean carriageReturn = false;
        while ((value = input.read()) != -1) {
            if (carriageReturn) {
                if (value == '\n') break;
                bytes.write('\r');
                carriageReturn = false;
            }
            if (value == '\r') carriageReturn = true;
            else bytes.write(value);
            if (bytes.size() > maximum) throw new IOException("HTTP header line is too long.");
        }
        if (value == -1 && bytes.size() == 0) return null;
        return bytes.toString(StandardCharsets.US_ASCII.name());
    }

    private static void writeResponse(OutputStream output, int status, String reason,
                                      JsonObject body) throws IOException {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        String headers = "HTTP/1.1 " + status + " " + reason + "\r\n"
                + "Content-Type: application/json; charset=utf-8\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Cache-Control: no-store\r\n"
                + "Connection: close\r\n\r\n";
        output.write(headers.getBytes(StandardCharsets.US_ASCII));
        output.write(bytes);
        output.flush();
    }

    private static void writeEmptyResponse(OutputStream output, int status, String reason)
            throws IOException {
        String headers = "HTTP/1.1 " + status + " " + reason + "\r\n"
                + "Content-Length: 0\r\n"
                + "Connection: close\r\n\r\n";
        output.write(headers.getBytes(StandardCharsets.US_ASCII));
        output.flush();
    }

    public static final class ServerStartException extends RuntimeException {
        ServerStartException(IOException cause) {
            super(cause);
        }
    }
}
