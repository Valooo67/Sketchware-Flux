package pro.sketchware.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** OpenAI-compatible chat-completions transport used by Flux AI Core. */
public final class FluxAiClient {
    private static final int MAX_RESPONSE_BYTES = 1024 * 1024;
    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 90000;

    private FluxAiClient() {
    }

    public interface StreamListener {
        void onRoundStart();
        void onText(String delta);
    }

    public static final class Message {
        public final String role;
        public final String content;
        public final String toolCallId;
        public final JsonArray toolCalls;

        public Message(String role, String content) {
            this(role, content, null, null);
        }

        private Message(String role, String content, String toolCallId, JsonArray toolCalls) {
            this.role = role;
            this.content = content;
            this.toolCallId = toolCallId;
            this.toolCalls = toolCalls == null ? null : toolCalls.deepCopy();
        }

        public static Message assistantToolCalls(String content, JsonArray calls) {
            return new Message("assistant", content, null, calls);
        }

        public static Message toolResult(String callId, String content) {
            return new Message("tool", content, callId, null);
        }

        JsonObject toJson() {
            JsonObject object = new JsonObject();
            object.addProperty("role", role);
            if (content == null) object.add("content", com.google.gson.JsonNull.INSTANCE);
            else object.addProperty("content", content);
            if (toolCallId != null) object.addProperty("tool_call_id", toolCallId);
            if (toolCalls != null) object.add("tool_calls", toolCalls.deepCopy());
            return object;
        }

        public static Message fromJson(JsonObject object) {
            String role = object.has("role") ? object.get("role").getAsString() : "";
            String content = object.has("content") && !object.get("content").isJsonNull()
                    ? object.get("content").getAsString() : null;
            String callId = object.has("tool_call_id")
                    ? object.get("tool_call_id").getAsString() : null;
            JsonArray calls = object.has("tool_calls") && object.get("tool_calls").isJsonArray()
                    ? object.getAsJsonArray("tool_calls") : null;
            return new Message(role, content, callId, calls);
        }
    }

    public static final class ToolCall {
        public final String id;
        public final String name;
        public final JsonObject arguments;

        ToolCall(String id, String name, JsonObject arguments) {
            this.id = id;
            this.name = name;
            this.arguments = arguments;
        }
    }

    public static final class Completion {
        public final String content;
        public final List<ToolCall> toolCalls;
        public final JsonArray rawToolCalls;

        Completion(String content, List<ToolCall> toolCalls, JsonArray rawToolCalls) {
            this.content = content == null ? "" : content;
            this.toolCalls = toolCalls;
            this.rawToolCalls = rawToolCalls;
        }

        public Message asAssistantMessage() {
            return rawToolCalls == null || rawToolCalls.size() == 0
                    ? new Message("assistant", content)
                    : Message.assistantToolCalls(content, rawToolCalls);
        }
    }

    private static final class PartialToolCall {
        String id = "";
        String name = "";
        final StringBuilder arguments = new StringBuilder();
    }

    public static String complete(FluxAiSettings.Config config, List<Message> messages)
            throws Exception {
        return completeResponse(config, messages, null, null).content;
    }

    public static Completion completeResponse(FluxAiSettings.Config config, List<Message> messages,
                                               List<FluxMcpClient.Tool> tools,
                                               StreamListener listener) throws Exception {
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
            if (message != null) history.add(message.toJson());
        }
        payload.add("messages", history);
        payload.addProperty("temperature", config.temperature);
        payload.addProperty("max_tokens", config.maxTokens);

        if (tools != null && !tools.isEmpty()) {
            JsonArray definitions = new JsonArray();
            for (FluxMcpClient.Tool tool : tools) {
                if (tool == null || tool.name == null || tool.name.isEmpty()) continue;
                JsonObject function = new JsonObject();
                function.addProperty("name", tool.name);
                function.addProperty("description", tool.description == null ? "" : tool.description);
                function.add("parameters", tool.inputSchema == null
                        ? emptyObjectSchema() : tool.inputSchema.deepCopy());
                JsonObject definition = new JsonObject();
                definition.addProperty("type", "function");
                definition.add("function", function);
                definitions.add(definition);
            }
            if (definitions.size() > 0) {
                payload.add("tools", definitions);
                payload.addProperty("tool_choice", "auto");
            }
        }

        if (config.apiKey.length() > 8192) {
            throw new IllegalArgumentException("The API key is too long.");
        }
        boolean streaming = listener != null;
        if (streaming) {
            payload.addProperty("stream", true);
            listener.onRoundStart();
        }

        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        try {
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", streaming
                    ? "text/event-stream, application/json" : "application/json");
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
            if (status < 200 || status >= 300) {
                String response = readBounded(responseStream);
                throw new ApiException(status, extractError(response, status));
            }
            String contentType = connection.getContentType();
            if (streaming && contentType != null
                    && contentType.toLowerCase(java.util.Locale.ROOT).contains("text/event-stream")) {
                return readEventStream(responseStream, listener);
            }
            String response = readBounded(responseStream);
            Completion completion = parseCompletion(response);
            if (streaming && !completion.content.isEmpty()) {
                listener.onText(completion.content);
            }
            return completion;
        } finally {
            connection.disconnect();
        }
    }

    static Completion parseCompletion(String response) {
        JsonObject root = JsonParser.parseString(response).getAsJsonObject();
        JsonArray choices = root.getAsJsonArray("choices");
        if (choices == null || choices.size() == 0) {
            throw new IllegalStateException("The API returned no choices.");
        }
        JsonObject choice = choices.get(0).getAsJsonObject();
        JsonObject message = choice.has("message") && choice.get("message").isJsonObject()
                ? choice.getAsJsonObject("message") : new JsonObject();
        String content = extractContent(message.get("content"));
        JsonArray rawCalls = message.has("tool_calls") && message.get("tool_calls").isJsonArray()
                ? message.getAsJsonArray("tool_calls").deepCopy() : new JsonArray();
        return new Completion(content, parseToolCalls(rawCalls), rawCalls);
    }

    private static Completion readEventStream(InputStream input, StreamListener listener)
            throws Exception {
        StringBuilder content = new StringBuilder();
        Map<Integer, PartialToolCall> partialCalls = new TreeMap<>();
        int total = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                total += line.length() + 1;
                if (total > MAX_RESPONSE_BYTES) {
                    throw new IllegalStateException("The API response exceeded 1 MiB.");
                }
                if (!line.startsWith("data:")) continue;
                String data = line.substring(5).trim();
                if (data.isEmpty()) continue;
                if ("[DONE]".equals(data)) break;
                JsonObject event;
                try {
                    event = JsonParser.parseString(data).getAsJsonObject();
                } catch (Exception ignored) {
                    continue;
                }
                JsonArray choices = event.has("choices") && event.get("choices").isJsonArray()
                        ? event.getAsJsonArray("choices") : null;
                if (choices == null || choices.size() == 0) continue;
                JsonObject choice = choices.get(0).getAsJsonObject();
                JsonObject delta = choice.has("delta") && choice.get("delta").isJsonObject()
                        ? choice.getAsJsonObject("delta") : new JsonObject();

                if (delta.has("content")) {
                    String chunk = extractContent(delta.get("content"));
                    if (!chunk.isEmpty()) {
                        content.append(chunk);
                        listener.onText(chunk);
                    }
                }
                if (delta.has("tool_calls") && delta.get("tool_calls").isJsonArray()) {
                    for (JsonElement element : delta.getAsJsonArray("tool_calls")) {
                        if (!element.isJsonObject()) continue;
                        JsonObject part = element.getAsJsonObject();
                        int index = part.has("index") ? part.get("index").getAsInt() : 0;
                        PartialToolCall target = partialCalls.get(index);
                        if (target == null) {
                            target = new PartialToolCall();
                            partialCalls.put(index, target);
                        }
                        if (part.has("id")) target.id += part.get("id").getAsString();
                        if (part.has("function") && part.get("function").isJsonObject()) {
                            JsonObject function = part.getAsJsonObject("function");
                            if (function.has("name")) target.name += function.get("name").getAsString();
                            if (function.has("arguments")) {
                                target.arguments.append(function.get("arguments").getAsString());
                            }
                        }
                    }
                }
            }
        }

        JsonArray rawCalls = new JsonArray();
        for (PartialToolCall partial : partialCalls.values()) {
            if (partial.id.isEmpty() || partial.name.isEmpty()) continue;
            JsonObject function = new JsonObject();
            function.addProperty("name", partial.name);
            function.addProperty("arguments", partial.arguments.toString());
            JsonObject call = new JsonObject();
            call.addProperty("id", partial.id);
            call.addProperty("type", "function");
            call.add("function", function);
            rawCalls.add(call);
        }
        return new Completion(content.toString(), parseToolCalls(rawCalls), rawCalls);
    }

    private static List<ToolCall> parseToolCalls(JsonArray rawCalls) {
        List<ToolCall> result = new ArrayList<>();
        if (rawCalls == null) return result;
        for (JsonElement element : rawCalls) {
            if (!element.isJsonObject()) continue;
            JsonObject call = element.getAsJsonObject();
            JsonObject function = call.has("function") && call.get("function").isJsonObject()
                    ? call.getAsJsonObject("function") : new JsonObject();
            String id = call.has("id") ? call.get("id").getAsString() : "";
            String name = function.has("name") ? function.get("name").getAsString() : "";
            if (id.isEmpty() || name.isEmpty() || !name.matches("[A-Za-z0-9_.-]{1,128}")) {
                continue;
            }
            String argumentsText = function.has("arguments")
                    ? function.get("arguments").getAsString() : "{}";
            JsonObject arguments;
            try {
                JsonElement parsed = JsonParser.parseString(argumentsText);
                if (!parsed.isJsonObject()) throw new IllegalArgumentException("Arguments must be an object.");
                arguments = parsed.getAsJsonObject();
            } catch (Exception e) {
                arguments = new JsonObject();
                arguments.addProperty("_flux_parse_error",
                        "The model returned invalid JSON arguments. Ask it to retry with a valid object.");
            }
            result.add(new ToolCall(id, name, arguments));
        }
        return result;
    }

    private static JsonObject emptyObjectSchema() {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        schema.add("properties", new JsonObject());
        return schema;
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
