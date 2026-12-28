package pro.sketchware.ai;

import android.util.Base64;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Client for Flux's stateless MCP Streamable HTTP endpoint. */
public final class FluxMcpClient {
    public static final String PROTOCOL_VERSION = "2026-07-28";
    private static final AtomicInteger REQUEST_IDS = new AtomicInteger(1);
    private static final int MAX_RESPONSE_BYTES = 2 * 1024 * 1024;

    private FluxMcpClient() {
    }

    public static final class Tool {
        public final String name;
        public final String description;
        public final JsonObject inputSchema;
        public final boolean readOnly;
        public final boolean destructive;
        public final boolean requiresConfirmation;

        Tool(JsonObject value) {
            name = value.has("name") ? value.get("name").getAsString() : "";
            description = value.has("description") ? value.get("description").getAsString() : "";
            inputSchema = value.has("inputSchema") && value.get("inputSchema").isJsonObject()
                    ? value.getAsJsonObject("inputSchema") : new JsonObject();
            JsonObject annotations = value.has("annotations") && value.get("annotations").isJsonObject()
                    ? value.getAsJsonObject("annotations") : new JsonObject();
            readOnly = annotations.has("readOnlyHint")
                    && annotations.get("readOnlyHint").getAsBoolean();
            destructive = annotations.has("destructiveHint")
                    && annotations.get("destructiveHint").getAsBoolean();
            // Unknown tools are treated as write-capable. Reading file contents also needs
            // approval because those contents are returned to the configured AI provider.
            boolean sendsSourceContent = "flux_file_read".equals(name)
                    || "flux_file_search".equals(name);
            requiresConfirmation = destructive || !readOnly || sendsSourceContent;
        }
    }

    public static List<Tool> listTools(String endpoint, String bearerToken) throws Exception {
        JsonObject response = request(endpoint, bearerToken, "tools/list", null, null);
        JsonObject result = requireResult(response);
        JsonArray tools = result.has("tools") && result.get("tools").isJsonArray()
                ? result.getAsJsonArray("tools") : new JsonArray();
        List<Tool> parsed = new ArrayList<>();
        for (JsonElement element : tools) {
            if (element.isJsonObject()) parsed.add(new Tool(element.getAsJsonObject()));
        }
        return parsed;
    }

    public static String callTool(String endpoint, String bearerToken,
                                  String name, JsonObject arguments) throws Exception {
        if (name == null || !name.matches("[A-Za-z0-9_.-]{1,128}")) {
            throw new IllegalArgumentException("Invalid MCP tool name.");
        }
        JsonObject params = new JsonObject();
        params.addProperty("name", name);
        params.add("arguments", arguments == null ? new JsonObject() : arguments);
        JsonObject response = request(endpoint, bearerToken, "tools/call", name, params);
        JsonObject result = requireResult(response);
        if (result.has("isError") && result.get("isError").getAsBoolean()) {
            throw new IllegalStateException(readTextContent(result));
        }
        return readTextContent(result);
    }

    private static JsonObject request(String endpoint, String bearerToken, String method,
                                      String toolName, JsonObject extraParams) throws Exception {
        if (endpoint == null || endpoint.trim().isEmpty() || endpoint.length() > 2048) {
            throw new IllegalArgumentException("Enter a valid MCP endpoint (maximum 2048 characters).");
        }
        if (bearerToken == null || bearerToken.trim().isEmpty() || bearerToken.length() > 4096) {
            throw new IllegalArgumentException("Enter a valid MCP bearer token (maximum 4096 characters).");
        }
        URI uri = URI.create(endpoint.trim());
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (host == null || scheme == null || !("https".equalsIgnoreCase(scheme)
                || ("http".equalsIgnoreCase(scheme) && isLoopback(host)))) {
            throw new IllegalArgumentException(
                    "Use HTTPS for remote MCP servers. Plain HTTP is allowed only for localhost.");
        }
        if (uri.getUserInfo() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("MCP endpoint cannot contain credentials or a fragment.");
        }

        JsonObject params = extraParams == null ? new JsonObject() : extraParams.deepCopy();
        JsonObject meta = new JsonObject();
        meta.addProperty("io.modelcontextprotocol/protocolVersion", PROTOCOL_VERSION);
        meta.add("io.modelcontextprotocol/clientCapabilities", new JsonObject());
        JsonObject clientInfo = new JsonObject();
        clientInfo.addProperty("name", "sketchware-flux-ai");
        clientInfo.addProperty("version", "0.1.0");
        meta.add("io.modelcontextprotocol/clientInfo", clientInfo);
        params.add("_meta", meta);

        JsonObject body = new JsonObject();
        body.addProperty("jsonrpc", "2.0");
        body.addProperty("id", REQUEST_IDS.getAndIncrement());
        body.addProperty("method", method);
        body.add("params", params);

        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        try {
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(30000);
            connection.setInstanceFollowRedirects(false);
            connection.setDoOutput(true);
            connection.setRequestProperty("Authorization", "Bearer " + bearerToken.trim());
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "application/json, text/event-stream");
            connection.setRequestProperty("MCP-Protocol-Version", PROTOCOL_VERSION);
            connection.setRequestProperty("Mcp-Method", encodeHeader(method));
            if (toolName != null) connection.setRequestProperty("Mcp-Name", encodeHeader(toolName));

            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            if (bytes.length > MAX_RESPONSE_BYTES) {
                throw new IllegalArgumentException("MCP request exceeded 2 MiB.");
            }
            connection.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(bytes);
            }

            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String response = readBounded(stream);
            if (status < 200 || status >= 300) {
                throw new IllegalStateException("MCP request failed (HTTP " + status + "): "
                        + extractError(response));
            }
            JsonElement parsed = JsonParser.parseString(response);
            if (!parsed.isJsonObject()) throw new IllegalStateException("MCP returned invalid JSON-RPC.");
            JsonObject object = parsed.getAsJsonObject();
            if (object.has("error")) throw new IllegalStateException(extractError(response));
            return object;
        } finally {
            connection.disconnect();
        }
    }

    private static JsonObject requireResult(JsonObject response) {
        if (!response.has("result") || !response.get("result").isJsonObject()) {
            throw new IllegalStateException("MCP response has no result object.");
        }
        return response.getAsJsonObject("result");
    }

    private static String readTextContent(JsonObject result) {
        StringBuilder text = new StringBuilder();
        if (result.has("content") && result.get("content").isJsonArray()) {
            for (JsonElement item : result.getAsJsonArray("content")) {
                if (item.isJsonObject() && item.getAsJsonObject().has("text")) {
                    if (text.length() > 0) text.append('\n');
                    text.append(item.getAsJsonObject().get("text").getAsString());
                }
            }
        }
        if (text.length() == 0 && result.has("structuredContent")) {
            return result.get("structuredContent").toString();
        }
        return text.toString();
    }

    private static String extractError(String response) {
        try {
            JsonObject object = JsonParser.parseString(response).getAsJsonObject();
            if (object.has("error") && object.get("error").isJsonObject()) {
                JsonElement message = object.getAsJsonObject("error").get("message");
                if (message != null) return message.getAsString();
            }
        } catch (Exception ignored) {
        }
        return "The MCP server returned an error.";
    }

    private static String readBounded(InputStream input) throws Exception {
        if (input == null) return "";
        try (InputStream stream = input; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int total = 0;
            int count;
            while ((count = stream.read(buffer)) != -1) {
                total += count;
                if (total > MAX_RESPONSE_BYTES) {
                    throw new IllegalStateException("MCP response exceeded 2 MiB.");
                }
                output.write(buffer, 0, count);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static String encodeHeader(String value) {
        if (value.matches("[A-Za-z0-9_./-]{1,128}")) return value;
        return "=?base64?" + Base64.encodeToString(value.getBytes(StandardCharsets.UTF_8),
                Base64.NO_WRAP) + "?=";
    }

    private static boolean isLoopback(String host) {
        return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)
                || "::1".equals(host) || "[::1]".equals(host);
    }
}
