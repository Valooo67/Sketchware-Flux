package pro.sketchware.ai;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FluxAiClientTest {

    @Test
    public void appendsChatCompletionsToOpenAiV1Endpoint() {
        FluxAiSettings.Config config = new FluxAiSettings.Config(
                "https://api.openai.com/v1/", "gpt-custom", "secret", 0.7f, 2048);
        assertEquals("https://api.openai.com/v1/chat/completions",
                config.chatCompletionsUrl());
    }

    @Test
    public void preservesFullChatCompletionsEndpoint() {
        FluxAiSettings.Config config = new FluxAiSettings.Config(
                "https://example.test/custom/chat/completions", "model", "", 0.7f, 2048);
        assertEquals("https://example.test/custom/chat/completions",
                config.chatCompletionsUrl());
    }

    @Test
    public void replacesNonFiniteTemperatureWithDefault() {
        FluxAiSettings.Config config = new FluxAiSettings.Config(
                "https://example.test/v1", "model", "", Float.NaN, 2048);
        assertEquals(0.7f, config.temperature, 0f);
    }

    @Test
    public void clampsModelParametersToSupportedBounds() {
        FluxAiSettings.Config config = new FluxAiSettings.Config(
                "https://example.test/v1", "model", "", 9f, 100000);
        assertEquals(2f, config.temperature, 0f);
        assertEquals(32768, config.maxTokens);
    }
    @Test
    public void parsesFunctionToolCallsFromNonStreamingResponse() {
        String response = "{\"choices\":[{\"message\":{\"role\":\"assistant\","
                + "\"content\":null,\"tool_calls\":[{\"id\":\"call_1\","
                + "\"type\":\"function\",\"function\":{\"name\":\"flux_file_read\","
                + "\"arguments\":\"{\\\"path\\\":\\\"java/MainActivity.java\\\"}\"}}]}}]}";
        FluxAiClient.Completion completion = FluxAiClient.parseCompletion(response);
        assertEquals(1, completion.toolCalls.size());
        assertEquals("flux_file_read", completion.toolCalls.get(0).name);
        assertEquals("java/MainActivity.java",
                completion.toolCalls.get(0).arguments.get("path").getAsString());
    }

    @Test
    public void preservesToolCallAndToolResultMessages() {
        com.google.gson.JsonArray calls = new com.google.gson.JsonArray();
        com.google.gson.JsonObject function = new com.google.gson.JsonObject();
        function.addProperty("name", "flux_project_info");
        function.addProperty("arguments", "{}");
        com.google.gson.JsonObject call = new com.google.gson.JsonObject();
        call.addProperty("id", "call_42");
        call.addProperty("type", "function");
        call.add("function", function);
        calls.add(call);

        FluxAiClient.Message assistant = FluxAiClient.Message.assistantToolCalls("", calls);
        FluxAiClient.Message restored = FluxAiClient.Message.fromJson(assistant.toJson());
        assertEquals("assistant", restored.role);
        assertEquals("call_42",
                restored.toolCalls.get(0).getAsJsonObject().get("id").getAsString());

        FluxAiClient.Message tool = FluxAiClient.Message.toolResult("call_42", "project details");
        FluxAiClient.Message restoredTool = FluxAiClient.Message.fromJson(tool.toJson());
        assertEquals("tool", restoredTool.role);
        assertEquals("call_42", restoredTool.toolCallId);
        assertEquals("project details", restoredTool.content);
    }

    @Test
    public void parsesServerSentEventsAndIncrementalToolCalls() throws Exception {
        String events = "data: {\\\"choices\\\":[{\\\"index\\\":0,\\\"delta\\\":{\\\"content\\\":\\\"Hi\\\"}}]}\\n\\n"
                + "data: {\\\"choices\\\":[{\\\"index\\\":0,\\\"delta\\\":{\\\"tool_calls\\\":[{\\\"index\\\":0,"
                + "\\\"id\\\":\\\"call_stream\\\",\\\"type\\\":\\\"function\\\",\\\"function\\\":{"
                + "\\\"name\\\":\\\"flux_project_info\\\",\\\"arguments\\\":\\\"{}\\\"}}]}}]}\\n\\n"
                + "data: [DONE]\\n";
        StringBuilder streamed = new StringBuilder();
        FluxAiClient.StreamListener listener = new FluxAiClient.StreamListener() {
            @Override public void onRoundStart() { }
            @Override public void onText(String delta) { streamed.append(delta); }
        };
        FluxAiClient.Completion completion = FluxAiClient.readEventStream(
                new java.io.ByteArrayInputStream(events.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                listener);
        assertEquals("Hi", streamed.toString());
        assertEquals(1, completion.toolCalls.size());
        assertEquals("call_stream", completion.toolCalls.get(0).id);
        assertEquals("flux_project_info", completion.toolCalls.get(0).name);
    }

}
