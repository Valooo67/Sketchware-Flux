package pro.sketchware.mcp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.security.SecureRandom;
import java.util.Collections;

import pro.sketchware.R;

public class McpServerActivity extends BaseAppCompatActivity {
    private static final String PREFS = "flux_mcp";
    private static final String PREF_TOKEN = "token";
    private static final String PREF_PORT = "port";
    private static final String PREF_LAN = "allow_lan";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable statePoller = new Runnable() {
        @Override
        public void run() {
            refreshStatus();
            handler.postDelayed(this, 750);
        }
    };

    private String projectId;
    private EditText portInput;
    private MaterialSwitch lanSwitch;
    private TextView statusView;
    private TextView endpointView;
    private TextView tokenView;
    private TextView connectionHelpView;
    private MaterialButton startButton;
    private MaterialButton stopButton;
    private MaterialButton copyEndpointButton;
    private MaterialButton copyTokenButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        projectId = getIntent().getStringExtra(FluxMcpServerService.EXTRA_PROJECT_ID);
        if (projectId == null) projectId = getIntent().getStringExtra("sc_id");
        if (projectId == null || !projectId.matches("[A-Za-z0-9_-]{1,64}")) {
            finish();
            return;
        }

        setContentView(createContent());
        String token = getPreferences().getString(PREF_TOKEN, null);
        if (token == null || token.length() < 32) {
            token = createToken();
            getPreferences().edit().putString(PREF_TOKEN, token).apply();
        }
        portInput.setText(String.valueOf(getPreferences().getInt(PREF_PORT, 8765)));
        lanSwitch.setChecked(getPreferences().getBoolean(PREF_LAN, false));
        updateConnectionDetails();
        refreshStatus();
    }

    private View createContent() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setTitle(R.string.mcp_title);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());
        root.addView(toolbar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(14), dp(18), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView projectTitle = text(R.string.mcp_project_scope, 16, true);
        content.addView(projectTitle);
        TextView projectValue = text(projectId + "  ·  .sketchware/data/" + projectId + "/files", 12, false);
        projectValue.setTextIsSelectable(true);
        content.addView(projectValue, marginTop(5));

        content.addView(text(R.string.mcp_status_title, 15, true), marginTop(22));
        statusView = text(R.string.mcp_stopped, 14, false);
        content.addView(statusView, marginTop(5));

        content.addView(text(R.string.mcp_port, 14, true), marginTop(20));
        portInput = new EditText(this);
        portInput.setSingleLine(true);
        portInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        portInput.setText("8765");
        portInput.setSelectAllOnFocus(true);
        content.addView(portInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
        portInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateConnectionDetails();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        lanSwitch = new MaterialSwitch(this);
        lanSwitch.setText(R.string.mcp_lan_enable);
        lanSwitch.setOnCheckedChangeListener((button, checked) -> {
            persistOptions();
            updateConnectionDetails();
        });
        content.addView(lanSwitch, marginTop(16));
        TextView lanWarning = text(R.string.mcp_lan_warning, 12, false);
        content.addView(lanWarning, marginTop(4));

        content.addView(text(R.string.mcp_endpoint_title, 14, true), marginTop(20));
        endpointView = text("", 13, false);
        endpointView.setTextIsSelectable(true);
        content.addView(endpointView, marginTop(4));

        copyEndpointButton = button(R.string.mcp_copy_endpoint);
        copyEndpointButton.setOnClickListener(v -> copyToClipboard("Flux MCP endpoint", currentEndpoint()));
        content.addView(copyEndpointButton, fullWidthTop(8));

        content.addView(text(R.string.mcp_token_title, 14, true), marginTop(20));
        tokenView = text("", 12, false);
        tokenView.setTextIsSelectable(true);
        tokenView.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        content.addView(tokenView, marginTop(4));

        copyTokenButton = button(R.string.mcp_copy_token);
        copyTokenButton.setOnClickListener(v ->
                copyToClipboard("Flux MCP bearer token", getPreferences().getString(PREF_TOKEN, "")));
        content.addView(copyTokenButton, fullWidthTop(8));

        MaterialButton regenerate = button(R.string.mcp_regenerate_token);
        regenerate.setOnClickListener(v -> confirmRegenerateToken());
        content.addView(regenerate, fullWidthTop(6));

        connectionHelpView = text(R.string.mcp_connection_help, 12, false);
        content.addView(connectionHelpView, marginTop(14));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(0, dp(20), 0, 0);
        startButton = button(R.string.mcp_start);
        stopButton = button(R.string.mcp_stop);
        actions.addView(startButton, new LinearLayout.LayoutParams(0, dp(48), 1f));
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
        stopParams.leftMargin = dp(10);
        actions.addView(stopButton, stopParams);
        content.addView(actions);

        startButton.setOnClickListener(v -> startServer());
        stopButton.setOnClickListener(v -> stopServer());
        return root;
    }

    private void startServer() {
        int port;
        try {
            port = Integer.parseInt(portInput.getText().toString().trim());
        } catch (Exception e) {
            statusView.setText(R.string.mcp_invalid_port);
            return;
        }
        if (port < 1024 || port > 65535) {
            statusView.setText(R.string.mcp_invalid_port);
            return;
        }
        if (FluxMcpServerService.activeProjectId != null
                && !projectId.equals(FluxMcpServerService.activeProjectId)) {
            statusView.setText(R.string.mcp_another_project_running);
            return;
        }

        boolean allowLan = lanSwitch.isChecked();
        if (allowLan && getString(R.string.mcp_lan_ip_unavailable).equals(getLocalIpv4())) {
            statusView.setText(R.string.mcp_lan_ip_unavailable);
            return;
        }
        getPreferences().edit()
                .putInt(PREF_PORT, port)
                .putBoolean(PREF_LAN, allowLan)
                .apply();

        Intent service = new Intent(this, FluxMcpServerService.class);
        service.setAction(FluxMcpServerService.ACTION_START);
        service.putExtra(FluxMcpServerService.EXTRA_PROJECT_ID, projectId);
        service.putExtra(FluxMcpServerService.EXTRA_PORT, port);
        service.putExtra(FluxMcpServerService.EXTRA_ALLOW_LAN, allowLan);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(this, service);
            } else {
                startService(service);
            }
            statusView.setText(R.string.mcp_starting);
        } catch (Exception e) {
            statusView.setText(getString(R.string.mcp_start_failed, e.getMessage()));
        }
        updateConnectionDetails();
        refreshStatus();
    }

    private void stopServer() {
        if (!projectId.equals(FluxMcpServerService.activeProjectId)) {
            statusView.setText(R.string.mcp_stopped);
            return;
        }
        stopService(new Intent(this, FluxMcpServerService.class));
        statusView.setText(R.string.mcp_stopping);
        handler.postDelayed(this::refreshStatus, 250);
    }

    private void refreshStatus() {
        if (isFinishing() || statusView == null) return;
        boolean activeForProject = projectId.equals(FluxMcpServerService.activeProjectId);
        if (activeForProject && FluxMcpServerService.isRunning) {
            statusView.setText(getString(R.string.mcp_running, currentEndpoint()));
        } else if (activeForProject && FluxMcpServerService.isStopping) {
            statusView.setText(R.string.mcp_stopping);
        } else if (activeForProject) {
            statusView.setText(R.string.mcp_starting);
        } else if (FluxMcpServerService.lastError != null
                && (FluxMcpServerService.lastErrorProjectId == null
                || projectId.equals(FluxMcpServerService.lastErrorProjectId))) {
            statusView.setText(getString(R.string.mcp_start_failed, FluxMcpServerService.lastError));
        } else if (FluxMcpServerService.isRunning || FluxMcpServerService.activeProjectId != null) {
            statusView.setText(R.string.mcp_another_project_running);
        } else {
            statusView.setText(R.string.mcp_stopped);
        }

        boolean canStop = activeForProject;
        stopButton.setEnabled(canStop);
        startButton.setEnabled(!activeForProject && !FluxMcpServerService.isRunning
                && FluxMcpServerService.activeProjectId == null);
        portInput.setEnabled(FluxMcpServerService.activeProjectId == null);
        lanSwitch.setEnabled(FluxMcpServerService.activeProjectId == null);
        copyEndpointButton.setEnabled(true);
        copyTokenButton.setEnabled(true);
    }

    private void persistOptions() {
        int port = 8765;
        try {
            port = Integer.parseInt(portInput.getText().toString().trim());
        } catch (Exception ignored) {
        }
        getPreferences().edit().putInt(PREF_PORT, port)
                .putBoolean(PREF_LAN, lanSwitch.isChecked()).apply();
    }

    private void updateConnectionDetails() {
        if (endpointView == null) return;
        String endpoint = currentEndpoint();
        endpointView.setText(endpoint);
        tokenView.setText(getPreferences().getString(PREF_TOKEN, ""));
        connectionHelpView.setText(getString(R.string.mcp_connection_help,
                "Bearer " + getPreferences().getString(PREF_TOKEN, "")));
    }

    private String currentEndpoint() {
        int port = 8765;
        try {
            port = Integer.parseInt(portInput.getText().toString().trim());
        } catch (Exception ignored) {
        }
        String host = lanSwitch != null && lanSwitch.isChecked() ? getLocalIpv4() : "127.0.0.1";
        return "http://" + host + ":" + port + "/mcp";
    }

    private String getLocalIpv4() {
        try {
            for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!network.isUp() || network.isLoopback()) continue;
                for (InetAddress address : Collections.list(network.getInetAddresses())) {
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()
                            && !address.isLinkLocalAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return getString(R.string.mcp_lan_ip_unavailable);
    }

    private void confirmRegenerateToken() {
        if (FluxMcpServerService.isRunning) {
            statusView.setText(R.string.mcp_stop_before_token_change);
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.mcp_regenerate_token)
                .setMessage(R.string.mcp_regenerate_confirm)
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.mcp_regenerate_token, (dialog, which) -> {
                    getPreferences().edit().putString(PREF_TOKEN, createToken()).apply();
                    updateConnectionDetails();
                    statusView.setText(R.string.mcp_token_regenerated);
                })
                .show();
    }

    private String createToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return android.util.Base64.encodeToString(bytes,
                android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP
                        | android.util.Base64.NO_PADDING);
    }

    private void copyToClipboard(String label, String value) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) return;
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value));
        statusView.setText(R.string.mcp_copied_to_clipboard);
    }

    private android.content.SharedPreferences getPreferences() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private TextView text(int resource, int sizeSp, boolean strong) {
        TextView view = new TextView(this);
        view.setText(resource);
        view.setTextSize(sizeSp);
        if (strong) view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        return view;
    }

    private TextView text(String value, int sizeSp, boolean strong) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        if (strong) view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        return view;
    }

    private MaterialButton button(int label) {
        MaterialButton button = new MaterialButton(this);
        button.setText(label);
        return button;
    }

    private LinearLayout.LayoutParams marginTop(int dp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(dp);
        return params;
    }

    private LinearLayout.LayoutParams fullWidthTop(int topDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        params.topMargin = dp(topDp);
        return params;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(statePoller);
        handler.post(statePoller);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(statePoller);
        super.onPause();
    }
}
