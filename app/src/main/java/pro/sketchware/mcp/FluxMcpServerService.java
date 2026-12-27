package pro.sketchware.mcp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import pro.sketchware.R;

public class FluxMcpServerService extends Service {
    public static final String ACTION_START = "pro.sketchware.mcp.action.START";
    public static final String ACTION_STOP = "pro.sketchware.mcp.action.STOP";
    public static final String EXTRA_PROJECT_ID = "project_id";
    public static final String EXTRA_PORT = "port";
    public static final String EXTRA_ALLOW_LAN = "allow_lan";

    private static final String CHANNEL_ID = "flux_mcp_server";
    private static final int NOTIFICATION_ID = 8703;
    public static volatile boolean isRunning;
    public static volatile boolean isStopping;
    private volatile boolean stopRequested;
    public static volatile String lastError;
    public static volatile String lastErrorProjectId;
    public static volatile String activeProjectId;
    public static volatile int activePort;
    public static volatile boolean activeLanEnabled;

    private volatile FluxMcpHttpServer server;
    private volatile Thread serverThread;
    private String projectId;
    private int port;
    private boolean allowLan;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_STOP : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopServer();
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        if (!ACTION_START.equals(action)) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        String requestedProjectId = intent.getStringExtra(EXTRA_PROJECT_ID);
        if (serverThread != null && serverThread.isAlive()) {
            if (requestedProjectId != null && requestedProjectId.equals(activeProjectId)) {
                return START_NOT_STICKY;
            }
            lastError = "Another Sketchware project already owns the MCP server. Stop it first.";
            lastErrorProjectId = requestedProjectId;
            return START_NOT_STICKY;
        }

        projectId = requestedProjectId;
        port = intent.getIntExtra(EXTRA_PORT, 8765);
        allowLan = intent.getBooleanExtra(EXTRA_ALLOW_LAN, false);
        if (projectId == null || !projectId.matches("[A-Za-z0-9_-]{1,64}")
                || port < 1024 || port > 65535) {
            lastError = "Invalid project ID or port.";
            lastErrorProjectId = requestedProjectId;
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        startForeground(NOTIFICATION_ID, buildNotification());
        lastError = null;
        lastErrorProjectId = null;
        isRunning = false;
        isStopping = false;
        stopRequested = false;
        activeProjectId = projectId;
        activePort = port;
        activeLanEnabled = allowLan;
        serverThread = new Thread(() -> {
            try {
                String token = getSharedPreferences("flux_mcp", MODE_PRIVATE)
                        .getString("token", null);
                if (token == null || token.length() < 32) {
                    throw new IllegalStateException("Generate an MCP token before starting the server.");
                }
                FluxMcpHttpServer instance =
                        new FluxMcpHttpServer(projectId, token, port, allowLan, () -> {
                            if (!isStopping) isRunning = true;
                        });
                server = instance;
                if (stopRequested) {
                    instance.stop();
                    return;
                }
                instance.run();
            } catch (Throwable error) {
                lastErrorProjectId = projectId;
                lastError = error.getCause() != null && error.getMessage() == null
                        ? error.getCause().getMessage() : error.getMessage();
            } finally {
                isRunning = false;
                isStopping = false;
                activeProjectId = null;
                activePort = 0;
                activeLanEnabled = false;
                server = null;
                Thread current = Thread.currentThread();
                if (serverThread == current) serverThread = null;
                stopSelf();
            }
        }, "Flux-MCP-HTTP");
        serverThread.setDaemon(true);
        serverThread.start();
        return START_NOT_STICKY;
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, McpServerActivity.class);
        open.putExtra(EXTRA_PROJECT_ID, projectId);
        PendingIntent openPending = PendingIntent.getActivity(this, 8703, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stop = new Intent(this, FluxMcpServerService.class);
        stop.setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(this, 8704, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String address = allowLan ? "LAN" : "127.0.0.1";
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle(getString(R.string.mcp_notification_title))
                .setContentText(getString(R.string.mcp_notification_text, projectId, address, port))
                .setContentIntent(openPending)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .addAction(0, getString(R.string.mcp_stop), stopPending)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null) return;
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                getString(R.string.mcp_notification_channel),
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.mcp_notification_channel_description));
        manager.createNotificationChannel(channel);
    }

    private void stopServer() {
        stopRequested = true;
        FluxMcpHttpServer current = server;
        if (current != null) current.stop();
        Thread thread = serverThread;
        if (thread != null) thread.interrupt();
        isRunning = false;
        isStopping = true;
    }

    @Override
    public void onDestroy() {
        stopServer();
        stopForeground(true);
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
