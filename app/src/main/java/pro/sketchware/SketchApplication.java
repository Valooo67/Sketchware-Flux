package pro.sketchware;

import android.app.Application;
import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Process;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.besome.sketch.tools.CollectErrorActivity;
import com.google.android.material.color.DynamicColors;

import pro.sketchware.utility.AnalyticsHelper;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.LanguageManager;
import pro.sketchware.utility.SketchwareUtil;
import pro.sketchware.utility.theme.ThemeManager;
import pro.sketchware.utility.theme.FrostedGlassStyler;

public class SketchApplication extends Application {
    private static final String SHRINKER_PREFS = "shrinker_failure";
    private static final String PREF_ENGINE = "engine";
    private static final String PREF_PATH = "path";
    private static Context mApplicationContext;
    private static volatile String runningShrinker;

    public static Context getContext() {
        return mApplicationContext;
    }

    /** Non-null only while R8/ProGuard runs, so an OOM there is reported as a skipped shrinker. */
    public static void setRunningShrinker(String engine) {
        runningShrinker = engine;
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LanguageManager.wrap(base));
        mApplicationContext = this;
    }

    private void installFrostedGlassSafely(Activity activity) {
        try {
            FrostedGlassStyler.install(activity);
        } catch (RuntimeException error) {
            Log.e("FrostedGlassStyler", "Glass decoration failed for "
                    + activity.getClass().getName(), error);
        }
    }

    @Override
    public void onCreate() {
        Context appContext = getApplicationContext();
        mApplicationContext = appContext != null ? appContext : this;
        SharedPreferences prefs = getSharedPreferences(SHRINKER_PREFS, MODE_PRIVATE);
        String engine = prefs.getString(PREF_ENGINE, null);
        String path = prefs.getString(PREF_PATH, null);
        if (engine != null && path != null) {
            prefs.edit().clear().apply();
            SketchwareUtil.toast(getString("R8".equals(engine)
                    ? R.string.shrinker_skipped_r8 : R.string.shrinker_skipped_proguard, path),
                    Toast.LENGTH_LONG);
        }

        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(@NonNull Thread thread, @NonNull Throwable throwable) {
                String activeShrinker = runningShrinker;
                boolean deferred = false;
                if (throwable instanceof OutOfMemoryError && activeShrinker != null) {
                    /* The heap can run out on the main thread while the shrinker is still
                     * working. Save a small log and defer the toast to the next launch
                     * instead of showing the full crash dialog. */
                    try {
                        String path = FileUtil.getExternalStorageDir() + "/.sketchware/shrinker_crash.log";
                        FileUtil.writeFile(path, activeShrinker
                                + " failed on this device (OutOfMemoryError)\n" + throwable.getMessage());
                        deferred = getSharedPreferences(SHRINKER_PREFS, MODE_PRIVATE).edit()
                                .putString(PREF_ENGINE, activeShrinker)
                                .putString(PREF_PATH, path).commit();
                    } catch (Throwable ignored) {
                    }
                }
                if (!deferred) {
                    Intent intent = new Intent(getApplicationContext(), CollectErrorActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    intent.putExtra("error", Log.getStackTraceString(throwable));
                    startActivity(intent);
                }
                Process.killProcess(Process.myPid());
                System.exit(1);
            }
        });
        super.onCreate();
        // Apply Android 12+ Monet wallpaper colors to Material components and themes.
        DynamicColors.applyToActivitiesIfAvailable(this);

        // Apply the shared Frosted Glass surface pass to every activity,
        // including legacy screens that do not extend BaseAppCompatActivity.
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle state) {
                installFrostedGlassSafely(activity);
            }

            @Override
            public void onActivityStarted(Activity activity) {
            }

            @Override
            public void onActivityResumed(Activity activity) {
                // Repeated installs are useful for screens that replace their content
                // after onCreate, but the optional visual effect must never crash them.
                installFrostedGlassSafely(activity);
            }

            @Override
            public void onActivityPaused(Activity activity) {
            }

            @Override
            public void onActivityStopped(Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle state) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
            }
        });

        ThemeManager.applyTheme(this, ThemeManager.getCurrentTheme(this));
        LanguageManager.applyLanguage(this);
        AnalyticsHelper.logDeviceAbi(this);
        new Thread(() -> {
            try {
                FileUtil.cleanOldStorageFiles(getApplicationContext());
            } catch (Throwable t) {
                Log.e("FileUtil", "Startup storage sweep failed", t);
            }
        }).start();
    }
}
