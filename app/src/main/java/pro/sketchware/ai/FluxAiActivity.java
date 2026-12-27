package pro.sketchware.ai;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import pro.sketchware.R;
import pro.sketchware.mcp.FluxMcpWorkspace;

/** Project-scoped chat and manual MCP tool client for Flux AI Core. */
public class FluxAiActivity extends BaseAppCompatActivity {
    public static final String EXTRA_PROJECT_ID = "sc_id";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<FluxAiClient.Message> history = new ArrayList<>();
    private final List<FluxMcpClient.Tool> mcpTools = new ArrayList<>();

    private String projectId;
    private LinearLayout transcript;
    private ScrollView transcriptScroll;
    private EditText promptInput;
    private MaterialButton sendButton;
    private TextView statusView;
    private boolean sending;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        projectId = getIntent().getStringExtra(EXTRA_PROJECT_ID);
        if (projectId == null || !projectId.matches("[A-Za-z0-9_-]{1,64}")) {
            projectId = "";
        }
        setContentView(createContent());
        addMessage("Flux AI", "AI Core готов. Настрой API, чтобы начать диалог. Проект: "
                + (projectId.isEmpty() ? "не выбран" : projectId));
        history.add(new FluxAiClient.Message("system", systemPrompt()));
    }

    private View createContent() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new LinearLayout.LayoutParams(-1, -1));

        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setTitle(R.string.flux_ai_title);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.getMenu().add(R.string.flux_ai_settings)
                .setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_NEVER);
        toolbar.getMenu().add(R.string.flux_ai_mcp)
                .setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_NEVER);
        toolbar.setOnMenuItemClickListener(item -> {
            if (getString(R.string.flux_ai_settings).contentEquals(item.getTitle())) {
                showAiSettings();
                return true;
            }
            if (getString(R.string.flux_ai_mcp).contentEquals(item.getTitle())) {
                showMcpSettings();
                return true;
            }
            return false;
        });
        root.addView(toolbar, new LinearLayout.LayoutParams(-1, dp(56)));

        statusView = new TextView(this);
        statusView.setText(R.string.flux_ai_ready);
        statusView.setTextSize(12);
        statusView.setPadding(dp(16), dp(6), dp(16), dp(6));
        root.addView(statusView);
        if (!projectId.isEmpty()) {
            TextView privacyNotice = new TextView(this);
            privacyNotice.setText(R.string.flux_ai_privacy_notice);
            privacyNotice.setTextSize(11);
            privacyNotice.setPadding(dp(16), dp(2), dp(16), dp(6));
            root.addView(privacyNotice);
        }

        transcriptScroll = new ScrollView(this);
        transcriptScroll.setFillViewport(false);
        transcript = new LinearLayout(this);
        transcript.setOrientation(LinearLayout.VERTICAL);
        transcript.setPadding(dp(14), dp(8), dp(14), dp(12));
        transcriptScroll.addView(transcript);
        root.addView(transcriptScroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.HORIZONTAL);
        composer.setGravity(Gravity.BOTTOM);
        composer.setPadding(dp(10), dp(8), dp(10), dp(10));
        promptInput = new EditText(this);
        promptInput.setHint(R.string.flux_ai_prompt_hint);
        promptInput.setMinLines(1);
        promptInput.setMaxLines(5);
        promptInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        composer.addView(promptInput, new LinearLayout.LayoutParams(0, dp(52), 1f));
        sendButton = new MaterialButton(this);
        sendButton.setText(R.string.flux_ai_send);
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(dp(88), dp(52));
        sendParams.leftMargin = dp(8);
        composer.addView(sendButton, sendParams);
        root.addView(composer);
        sendButton.setOnClickListener(v -> sendPrompt());
        promptInput.setOnEditorActionListener((view, actionId, event) -> {
            if (event != null && event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER
                    && !event.isShiftPressed()) {
                sendPrompt();
                return true;
            }
            return false;
        });
        return root;
    }

    private String systemPrompt() {
        StringBuilder prompt = new StringBuilder(
                "You are Flux AI, the coding assistant built into Sketchware Flux. "
                + "The active project ID is " + (projectId.isEmpty() ? "none" : projectId) + ". "
                + "Sketchware projects use their native .sketchware/data/<project-id>/files structure; "
                + "they are not Gradle projects. Do not invent files or claim that you changed a project. "
                + "The user can inspect and run available MCP tools from the MCP panel.");
        if (!projectId.isEmpty()) {
            try {
                FluxMcpWorkspace workspace = new FluxMcpWorkspace(projectId);
                prompt.append("\nProject metadata: ").append(workspace.projectInfo());
                prompt.append("\nProject file tree snapshot: ")
                        .append(workspace.tree("", true, 80));
            } catch (Exception ignored) {
                prompt.append("\nProject file tree is currently unavailable.");
            }
        }
        return prompt.toString();
    }

    private void sendPrompt() {
        if (sending) return;
        String prompt = promptInput.getText().toString().trim();
        if (prompt.isEmpty()) return;
        FluxAiSettings.Config config = FluxAiSettings.load(this);
        if (config.endpoint.isEmpty() || config.model.isEmpty()) {
            showAiSettings();
            statusView.setText(R.string.flux_ai_config_required);
            return;
        }

        promptInput.setText("");
        addMessage(getString(R.string.flux_ai_you), prompt);
        history.add(new FluxAiClient.Message("user", prompt));
        while (history.size() > 25) history.remove(1);
        sending = true;
        sendButton.setEnabled(false);
        statusView.setText(R.string.flux_ai_sending);

        List<FluxAiClient.Message> requestHistory = new ArrayList<>(history);
        executor.execute(() -> {
            try {
                String answer = FluxAiClient.complete(config, requestHistory);
                main.post(() -> {
                    if (isFinishing()) return;
                    history.add(new FluxAiClient.Message("assistant", answer));
                    addMessage(getString(R.string.flux_ai_name), answer);
                    statusView.setText(R.string.flux_ai_ready);
                    finishSending();
                });
            } catch (Exception error) {
                String message = safeError(error);
                main.post(() -> {
                    if (isFinishing()) return;
                    addMessage(getString(R.string.flux_ai_error), message);
                    statusView.setText(R.string.flux_ai_request_failed);
                    finishSending();
                });
            }
        });
    }

    private void finishSending() {
        sending = false;
        sendButton.setEnabled(true);
        scrollToBottom();
    }

    private void showAiSettings() {
        FluxAiSettings.Config saved = FluxAiSettings.load(this);
        LinearLayout form = formLayout();
        EditText endpoint = field(form, R.string.flux_ai_endpoint, saved.endpoint, false);
        EditText model = field(form, R.string.flux_ai_model, saved.model, false);
        EditText apiKey = field(form, R.string.flux_ai_api_key, saved.apiKey, true);
        EditText temperature = field(form, R.string.flux_ai_temperature,
                String.valueOf(saved.temperature), false);
        temperature.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText maxTokens = field(form, R.string.flux_ai_max_tokens,
                String.valueOf(saved.maxTokens), false);
        maxTokens.setInputType(InputType.TYPE_CLASS_NUMBER);

        MaterialButton cloudflare = new MaterialButton(this);
        cloudflare.setText(R.string.flux_ai_cloudflare_preset);
        form.addView(cloudflare, fullWidthTop(8));
        cloudflare.setOnClickListener(v -> {
            endpoint.setText("https://api.cloudflare.com/client/v4/accounts/YOUR_ACCOUNT_ID/ai/v1");
            model.setText("@cf/meta/llama-3.1-8b-instruct");
        });
        TextView hint = new TextView(this);
        hint.setText(R.string.flux_ai_endpoint_hint);
        hint.setTextSize(12);
        form.addView(hint, fullWidthTop(6));

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.flux_ai_settings)
                .setView(wrapForm(form))
                .setNegativeButton(R.string.flux_ai_cancel, null)
                .setPositiveButton(R.string.flux_ai_save, (dialog, which) -> {
                    String endpointValue = endpoint.getText().toString().trim();
                    String modelValue = model.getText().toString().trim();
                    float temp;
                    int tokens;
                    try {
                        temp = Float.parseFloat(temperature.getText().toString().trim());
                        tokens = Integer.parseInt(maxTokens.getText().toString().trim());
                    } catch (Exception e) {
                        statusView.setText(R.string.flux_ai_invalid_parameters);
                        return;
                    }
                    if (endpointValue.isEmpty() || modelValue.isEmpty()
                            || endpointValue.contains("YOUR_ACCOUNT_ID")) {
                        statusView.setText(R.string.flux_ai_config_required);
                        return;
                    }
                    try {
                        FluxAiSettings.save(this, new FluxAiSettings.Config(endpointValue,
                                modelValue, apiKey.getText().toString(), temp, tokens));
                        statusView.setText(R.string.flux_ai_settings_saved);
                    } catch (Exception e) {
                        statusView.setText(getString(R.string.flux_ai_save_failed, safeError(e)));
                    }
                })
                .show();
    }

    private void showMcpSettings() {
        FluxAiSettings.McpConfig saved = FluxAiSettings.loadMcp(this);
        LinearLayout form = formLayout();
        EditText endpoint = field(form, R.string.flux_ai_mcp_endpoint, saved.endpoint, false);
        EditText token = field(form, R.string.flux_ai_mcp_token, saved.token, true);
        TextView note = new TextView(this);
        note.setText(R.string.flux_ai_mcp_hint);
        note.setTextSize(12);
        form.addView(note, fullWidthTop(8));

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.flux_ai_mcp)
                .setView(wrapForm(form))
                .setNegativeButton(R.string.flux_ai_cancel, null)
                .setNeutralButton(R.string.flux_ai_discover_tools, (dialog, which) -> {
                    saveMcp(endpoint, token);
                    discoverTools(endpoint.getText().toString().trim(), token.getText().toString());
                })
                .setPositiveButton(R.string.flux_ai_save, (dialog, which) -> saveMcp(endpoint, token))
                .show();
    }

    private void saveMcp(EditText endpoint, EditText token) {
        try {
            FluxAiSettings.saveMcp(this, new FluxAiSettings.McpConfig(
                    endpoint.getText().toString(), token.getText().toString()));
            statusView.setText(R.string.flux_ai_mcp_saved);
        } catch (Exception e) {
            statusView.setText(getString(R.string.flux_ai_save_failed, safeError(e)));
        }
    }

    private void discoverTools(String endpoint, String token) {
        statusView.setText(R.string.flux_ai_mcp_connecting);
        executor.execute(() -> {
            try {
                List<FluxMcpClient.Tool> tools = FluxMcpClient.listTools(endpoint, token);
                main.post(() -> {
                    if (isFinishing()) return;
                    mcpTools.clear();
                    mcpTools.addAll(tools);
                    statusView.setText(getString(R.string.flux_ai_mcp_tools_found, tools.size()));
                    showToolList();
                });
            } catch (Exception error) {
                String message = safeError(error);
                main.post(() -> {
                    if (!isFinishing()) statusView.setText(getString(
                            R.string.flux_ai_mcp_connect_failed, message));
                });
            }
        });
    }

    private void showToolList() {
        if (mcpTools.isEmpty()) {
            new MaterialAlertDialogBuilder(this).setTitle(R.string.flux_ai_mcp)
                    .setMessage(R.string.flux_ai_no_tools)
                    .setPositiveButton(R.string.flux_ai_ok, null).show();
            return;
        }
        ScrollView scroll = new ScrollView(this);
        LinearLayout list = formLayout();
        scroll.addView(list);
        for (FluxMcpClient.Tool tool : mcpTools) {
            TextView title = new TextView(this);
            title.setText(tool.name + (tool.destructive ? "  ·  " + getString(R.string.flux_ai_destructive) : ""));
            title.setTextSize(14);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            list.addView(title, fullWidthTop(10));
            TextView description = new TextView(this);
            description.setText(tool.description);
            description.setTextSize(12);
            list.addView(description, fullWidthTop(3));
            MaterialButton run = new MaterialButton(this);
            run.setText(R.string.flux_ai_run_tool);
            list.addView(run, fullWidthTop(4));
            run.setOnClickListener(v -> showToolArguments(tool));
        }
        new MaterialAlertDialogBuilder(this).setTitle(R.string.flux_ai_available_tools)
                .setView(scroll).setPositiveButton(R.string.flux_ai_ok, null).show();
    }

    private void showToolArguments(FluxMcpClient.Tool tool) {
        EditText arguments = new EditText(this);
        arguments.setGravity(Gravity.TOP | Gravity.START);
        arguments.setMinLines(4);
        arguments.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        arguments.setText("{}");
        new MaterialAlertDialogBuilder(this)
                .setTitle(tool.name)
                .setMessage(R.string.flux_ai_tool_arguments_hint)
                .setView(wrapForm(arguments))
                .setNegativeButton(R.string.flux_ai_cancel, null)
                .setPositiveButton(R.string.flux_ai_run_tool, (dialog, which) -> {
                    JsonObject parsed;
                    try {
                        parsed = JsonParser.parseString(arguments.getText().toString()).getAsJsonObject();
                    } catch (Exception e) {
                        statusView.setText(R.string.flux_ai_invalid_tool_arguments);
                        return;
                    }
                    if (tool.destructive) {
                        new MaterialAlertDialogBuilder(this)
                                .setTitle(R.string.flux_ai_confirm_tool)
                                .setMessage(getString(R.string.flux_ai_confirm_tool_message, tool.name))
                                .setNegativeButton(R.string.flux_ai_cancel, null)
                                .setPositiveButton(R.string.flux_ai_confirm_run,
                                        (confirmDialog, confirmWhich) -> runTool(tool, parsed, true))
                                .show();
                    } else {
                        runTool(tool, parsed, false);
                    }
                }).show();
    }

    private void runTool(FluxMcpClient.Tool tool, JsonObject arguments, boolean confirmed) {
        if (tool.name.equals("flux_file_delete") && confirmed && !arguments.has("confirm")) {
            arguments.addProperty("confirm", true);
        }
        FluxAiSettings.McpConfig config = FluxAiSettings.loadMcp(this);
        statusView.setText(getString(R.string.flux_ai_tool_running, tool.name));
        executor.execute(() -> {
            try {
                String result = FluxMcpClient.callTool(config.endpoint, config.token, tool.name, arguments);
                main.post(() -> {
                    if (isFinishing()) return;
                    addMessage(getString(R.string.flux_ai_mcp_result, tool.name), result);
                    statusView.setText(R.string.flux_ai_ready);
                });
            } catch (Exception error) {
                String message = safeError(error);
                main.post(() -> {
                    if (!isFinishing()) addMessage(getString(R.string.flux_ai_error), message);
                });
            }
        });
    }

    private LinearLayout formLayout() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(18), dp(8), dp(18), dp(8));
        return layout;
    }

    private EditText field(LinearLayout parent, int label, String value, boolean secret) {
        TextView title = new TextView(this);
        title.setText(label);
        title.setTextSize(13);
        parent.addView(title, fullWidthTop(8));
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(value);
        if (secret) {
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            input.setTransformationMethod(PasswordTransformationMethod.getInstance());
        } else {
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        }
        parent.addView(input, new LinearLayout.LayoutParams(-1, dp(50)));
        return input;
    }

    private View wrapForm(View view) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.addView(view);
        return scroll;
    }

    private LinearLayout.LayoutParams fullWidthTop(int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(margin);
        return params;
    }

    private void addMessage(String author, String message) {
        TextView bubble = new TextView(this);
        bubble.setText(author + "\n" + message);
        bubble.setTextSize(14);
        bubble.setTextIsSelectable(true);
        bubble.setPadding(dp(12), dp(10), dp(12), dp(10));
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor(0x14222222);
        background.setCornerRadius(dp(14));
        bubble.setBackground(background);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(9);
        transcript.addView(bubble, params);
        scrollToBottom();
    }

    private void scrollToBottom() {
        transcriptScroll.post(() -> transcriptScroll.fullScroll(View.FOCUS_DOWN));
    }

    private String safeError(Throwable error) {
        String message = error.getMessage();
        if (message == null || message.trim().isEmpty()) return error.getClass().getSimpleName();
        return message.length() > 500 ? message.substring(0, 500) : message;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
