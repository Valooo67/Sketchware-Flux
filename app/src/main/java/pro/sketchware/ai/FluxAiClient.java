package pro.sketchware.ai;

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
import java.util.List;

/** OpenAI-compatible chat-completions transport used by Flux AI Core. */
public final class FluxAiClient {
    private static final int MAX_RESPONSE_BYTES = 1024 * 1024;
    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 90000;

    private FluxAiClient() {
    }

    public static final class Message {
        public final String role;
        public final String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    public static String complete(FluxAiSettings.Config config, List<Message> messages)
            throws Exception {
        if (config == null) throw new IllegalArgumentException("AI configuration is missing.");
        if (config.endpoint.isEmpty()) throw new IllegalArgumentException("Set an API endpoint first.");
        if (config.model.isEmpty()) throw new IllegalArgumentException("Set a model ID first.");
        if (messages == null || messages.isEmpty()) {
            throw new IllegalArgumentException("There are no messages to send.");
        }

        URI uri = URI.create(config.chatCompletionsUrl());
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (host == null || scheme == null || uri.getUserInfo() != null
                || uri.getFragment() != null || uri.getQuery() != null
                || !("https".equalsIgnoreCase(scheme)
                || ("http".equalsIgnoreCase(scheme) && isLoopback(host)))) {
            throw new IllegalArgumentException(
                    "Use HTTPS for remote APIs. Plain HTTP is allowed only for localhost.");
        }

        JsonObject payload = new JsonObject();
        payload.addProperty("model", config.model);
        JsonArray history = new JsonArray();
        for (Message message : messages) {
            if (message == null || message.content == null) continue;
            JsonObject item = new JsonObject();
            item.addProperty("role", message.role);
            item.addProperty("content", message.content);
            history.add(item);
        }
        payload.add("messages", history);
        payload.addProperty("temperature", config.temperature);
        payload.addProperty("max_tokens", config.maxTokens);

        if (config.apiKey.length() > 8192) {
            throw new IllegalArgumentException("The API key is too long.");
        }
        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        try {
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "application/json");
            if (!config.apiKey.isEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer " + config.apiKey);
            }
            byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
            if (body.length > MAX_RESPONSE_BYTES) {
                throw new IllegalArgumentException("The chat request exceeded 1 MiB.");
            }
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }

            int status = connection.getResponseCode();
            InputStream responseStream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String response = readBounded(responseStream);
            if (status < 200 || status >= 300) {
                throw new ApiException(status, extractError(response, status));
            }
            JsonObject root = JsonParser.parseString(response).getAsJsonObject();
            JsonArray choices = root.getAsJsonArray("choices");
            if (choices == null || choices.size() == 0) {
                throw new IllegalStateException("The API returned no choices.");
            }
            JsonObject message = choices.get(0).getAsJsonObject().getAsJsonObject("message");
            if (message == null || !message.has("content")) {
                throw new IllegalStateException("The API response has no message content.");
            }
            return extractContent(message.get("content"));
        } finally {
            connection.disconnect();
        }
    }

    private static String extractContent(JsonElement content) {
        if (content == null || content.isJsonNull()) return "";
        if (content.isJsonPrimitive()) return content.getAsString();
        if (content.isJsonArray()) {
            StringBuilder result = new StringBuilder();
            for (JsonElement part : content.getAsJsonArray()) {
                if (part.isJsonObject() && part.getAsJsonObject().has("text")) {
                    if (result.length() > 0) result.append('\n');
                    result.append(part.getAsJsonObject().get("text").getAsString());
                }
            }
            return result.toString();
        }
        return content.toString();
    }

    private static String extractError(String response, int status) {
        try {
            JsonObject root = JsonParser.parseString(response).getAsJsonObject();
            JsonElement error = root.get("error");
            if (error != null && error.isJsonObject()) {
                JsonElement message = error.getAsJsonObject().get("message");
                if (message != null && message.isJsonPrimitive()) return message.getAsString();
            }
            if (error != null && error.isJsonPrimitive()) return error.getAsString();
        } catch (Exception ignored) {
        }
        return "API request failed (HTTP " + status + ").";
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
                    throw new IllegalStateException("The API response exceeded 1 MiB.");
                }
                output.write(buffer, 0, count);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static boolean isLoopback(String host) {
        return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)
                || "::1".equals(host) || "[::1]".equals(host);
    }

    public static final class ApiException extends Exception {
        public final int statusCode;

        ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }
    }
}
