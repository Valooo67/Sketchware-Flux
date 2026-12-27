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
}
