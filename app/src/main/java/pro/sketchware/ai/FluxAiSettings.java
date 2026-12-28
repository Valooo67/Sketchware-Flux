package pro.sketchware.ai;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Encrypted, device-local configuration for the Flux AI Core. */
public final class FluxAiSettings {
    private static final String PREFS = "flux_ai_core";
    private static final String KEY_ALIAS = "flux_ai_core_config_v1";
    private static final String KEY_ENDPOINT = "endpoint";
    private static final String KEY_MODEL = "model";
    private static final String KEY_API_KEY = "api_key";
    private static final String KEY_TEMPERATURE = "temperature";
    private static final String KEY_MAX_TOKENS = "max_tokens";
    private static final String KEY_MCP_ENDPOINT = "mcp_endpoint";
    private static final String KEY_MCP_TOKEN = "mcp_token";
    private static final String KEY_HISTORY_PREFIX = "history_";
    private static final int MAX_HISTORY_CHARS = 512 * 1024;

    private FluxAiSettings() {
    }

    public static final class Config {
        public final String endpoint;
        public final String model;
        public final String apiKey;
        public final float temperature;
        public final int maxTokens;

        public Config(String endpoint, String model, String apiKey,
                      float temperature, int maxTokens) {
            this.endpoint = endpoint == null ? "" : endpoint.trim();
            this.model = model == null ? "" : model.trim();
            this.apiKey = apiKey == null ? "" : apiKey;
            this.temperature = Float.isNaN(temperature) || Float.isInfinite(temperature)
                    ? 0.7f : Math.max(0f, Math.min(2f, temperature));
            this.maxTokens = Math.max(1, Math.min(32768, maxTokens));
        }

        public String chatCompletionsUrl() {
            String value = endpoint.replaceAll("/+$", "");
            if (value.endsWith("/chat/completions")) return value;
            return value + "/chat/completions";
        }
    }

    public static void save(Context context, Config config) throws Exception {
        SharedPreferences.Editor editor = prefs(context).edit();
        editor.putString(KEY_ENDPOINT, encrypt(config.endpoint));
        editor.putString(KEY_MODEL, encrypt(config.model));
        editor.putString(KEY_API_KEY, encrypt(config.apiKey));
        editor.putFloat(KEY_TEMPERATURE, config.temperature);
        editor.putInt(KEY_MAX_TOKENS, config.maxTokens);
        editor.apply();
    }

    public static Config load(Context context) {
        SharedPreferences values = prefs(context);
        try {
            return new Config(
                    decrypt(values.getString(KEY_ENDPOINT, null)),
                    decrypt(values.getString(KEY_MODEL, null)),
                    decrypt(values.getString(KEY_API_KEY, null)),
                    values.getFloat(KEY_TEMPERATURE, 0.7f),
                    values.getInt(KEY_MAX_TOKENS, 2048));
        } catch (Exception e) {
            // A missing/invalidated Keystore key must never cause plaintext fallback.
            values.edit().remove(KEY_ENDPOINT).remove(KEY_MODEL).remove(KEY_API_KEY).apply();
            return new Config("", "", "", 0.7f, 2048);
        }
    }

    public static final class McpConfig {
        public final String endpoint;
        public final String token;

        public McpConfig(String endpoint, String token) {
            this.endpoint = endpoint == null ? "" : endpoint.trim();
            this.token = token == null ? "" : token;
        }
    }

    public static void saveMcp(Context context, McpConfig config) throws Exception {
        prefs(context).edit()
                .putString(KEY_MCP_ENDPOINT, encrypt(config.endpoint))
                .putString(KEY_MCP_TOKEN, encrypt(config.token))
                .apply();
    }

    public static McpConfig loadMcp(Context context) {
        SharedPreferences values = prefs(context);
        try {
            return new McpConfig(
                    decrypt(values.getString(KEY_MCP_ENDPOINT, null)),
                    decrypt(values.getString(KEY_MCP_TOKEN, null)));
        } catch (Exception e) {
            values.edit().remove(KEY_MCP_ENDPOINT).remove(KEY_MCP_TOKEN).apply();
            return new McpConfig("", "");
        }
    }

    /** Encrypted, project-scoped chat transcript. The transcript never leaves this device here. */
    public static void saveHistory(Context context, String projectId, String json) throws Exception {
        if (json == null) json = "";
        if (json.length() > MAX_HISTORY_CHARS) {
            throw new IllegalArgumentException("Chat history exceeded the 512 KiB local limit.");
        }
        prefs(context).edit().putString(historyKey(projectId), encrypt(json)).apply();
    }

    public static String loadHistory(Context context, String projectId) {
        SharedPreferences values = prefs(context);
        String key = historyKey(projectId);
        try {
            return decrypt(values.getString(key, null));
        } catch (Exception e) {
            values.edit().remove(key).apply();
            return "";
        }
    }

    public static void clearHistory(Context context, String projectId) {
        prefs(context).edit().remove(historyKey(projectId)).apply();
    }

    private static String historyKey(String projectId) {
        String id = projectId == null || projectId.isEmpty() ? "default" : projectId;
        if (!id.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("Invalid project ID for chat history.");
        }
        return KEY_HISTORY_PREFIX + id;
    }

    public static void clear(Context context) {
        prefs(context).edit().clear().apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String encrypt(String value) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        byte[] iv = cipher.getIV();
        byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        byte[] packed = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, packed, 0, iv.length);
        System.arraycopy(encrypted, 0, packed, iv.length, encrypted.length);
        return Base64.encodeToString(packed, Base64.NO_WRAP);
    }

    private static String decrypt(String value) throws Exception {
        if (value == null || value.isEmpty()) return "";
        byte[] packed = Base64.decode(value, Base64.NO_WRAP);
        if (packed.length <= 12) throw new IllegalArgumentException("Invalid encrypted setting.");
        byte[] iv = new byte[12];
        byte[] encrypted = new byte[packed.length - iv.length];
        System.arraycopy(packed, 0, iv, 0, iv.length);
        System.arraycopy(packed, iv.length, encrypted, 0, encrypted.length);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(128, iv));
        return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        java.security.Key existing = store.getKey(KEY_ALIAS, null);
        if (existing instanceof SecretKey) return (SecretKey) existing;

        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }
}
