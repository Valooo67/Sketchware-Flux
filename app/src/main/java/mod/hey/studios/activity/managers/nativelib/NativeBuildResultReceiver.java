package mod.hey.studios.activity.managers.nativelib;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

public final class NativeBuildResultReceiver extends BroadcastReceiver {
    public static final String ACTION_RESULT = "com.valoplay.sketchwareflux.NATIVE_BUILD_RESULT";
    public static final String EXTRA_MODULE_PATH = "module_path";
    private static final String PREFS = "native_build_results";

    @Override
    public void onReceive(Context context, Intent intent) {
        String modulePath = intent.getStringExtra(EXTRA_MODULE_PATH);
        Bundle result = intent.getBundleExtra("result");

        String stdout = "";
        String stderr = "";
        String errorMessage = "";
        int exitCode = 127;
        int termuxError = Activity.RESULT_CANCELED;

        if (result != null) {
            stdout = result.getString("stdout", "");
            stderr = result.getString("stderr", "");
            errorMessage = result.getString("errmsg", "");
            exitCode = result.getInt("exitCode", 127);
            termuxError = result.getInt("err", Activity.RESULT_CANCELED);
        } else {
            errorMessage = "Termux did not return a build result.";
        }

        StringBuilder output = new StringBuilder();
        if (!stdout.isEmpty()) output.append(stdout.trim());
        if (!stderr.isEmpty()) {
            if (output.length() > 0) output.append('\n');
            output.append(stderr.trim());
        }
        if (!errorMessage.isEmpty()) {
            if (output.length() > 0) output.append('\n');
            output.append(errorMessage.trim());
        }
        if (output.length() == 0) output.append("No output was returned by the local build toolchain.");

        boolean success = result != null && exitCode == 0 && termuxError == Activity.RESULT_OK;
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        preferences.edit()
                .putString("module_path", modulePath == null ? "" : modulePath)
                .putString("output", output.toString())
                .putBoolean("success", success)
                .putBoolean("pending", true)
                .apply();

        Intent notification = new Intent(ACTION_RESULT);
        notification.setPackage(context.getPackageName());
        context.sendBroadcast(notification);
    }
}
