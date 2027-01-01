package mod.hey.studios.activity.managers.nativelib;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import pro.sketchware.R;

public final class TermuxNativeBuild {
    private static final String TERMUX_PACKAGE = "com.termux";
    private static final String TERMUX_SERVICE = "com.termux.app.RunCommandService";
    private static final String ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND";
    private static final String PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND";

    private TermuxNativeBuild() {
    }

    public static boolean start(Activity activity, File moduleDirectory) {
        if (moduleDirectory == null || !moduleDirectory.isDirectory()
                || !new File(moduleDirectory, "CMakeLists.txt").isFile()) {
            Toast.makeText(activity, R.string.project_explorer_not_native_module, Toast.LENGTH_LONG).show();
            return false;
        }

        try {
            activity.getPackageManager().getPackageInfo(TERMUX_PACKAGE, 0);
        } catch (PackageManager.NameNotFoundException e) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.project_explorer_termux_missing_title)
                    .setMessage(R.string.project_explorer_termux_missing_message)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return false;
        }

        if (activity.checkSelfPermission(PERMISSION_RUN_COMMAND) != PackageManager.PERMISSION_GRANTED) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.project_explorer_termux_permission_title)
                    .setMessage(R.string.project_explorer_termux_permission_message)
                    .setNegativeButton(R.string.common_word_cancel, null)
                    .setPositiveButton(R.string.project_explorer_open_app_settings, (dialog, which) -> {
                        Intent settings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        settings.setData(Uri.parse("package:" + activity.getPackageName()));
                        activity.startActivity(settings);
                    })
                    .show();
            return false;
        }

        try {
            File module = moduleDirectory.getCanonicalFile();
            String moduleName = module.getName();
            if (!moduleName.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                Toast.makeText(activity, R.string.project_explorer_native_project_invalid, Toast.LENGTH_LONG).show();
                return false;
            }

            File script = new File(module, "build-flux.sh");
            writeScript(script, createBuildScript(moduleName));

            int requestCode = (int) (System.nanoTime() & 0x7fffffff);
            Intent resultIntent = new Intent(activity, NativeBuildResultReceiver.class);
            resultIntent.putExtra(NativeBuildResultReceiver.EXTRA_MODULE_PATH, module.getAbsolutePath());
            int pendingFlags = PendingIntent.FLAG_ONE_SHOT;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                pendingFlags |= PendingIntent.FLAG_MUTABLE;
            }
            PendingIntent resultPendingIntent = PendingIntent.getBroadcast(
                    activity, requestCode, resultIntent, pendingFlags);

            Intent command = new Intent(ACTION_RUN_COMMAND);
            command.setClassName(TERMUX_PACKAGE, TERMUX_SERVICE);
            command.putExtra("com.termux.RUN_COMMAND_PATH", "$PREFIX/bin/bash");
            command.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", new String[]{script.getAbsolutePath()});
            command.putExtra("com.termux.RUN_COMMAND_WORKDIR", "$HOME");
            command.putExtra("com.termux.RUN_COMMAND_BACKGROUND", true);
            command.putExtra("com.termux.RUN_COMMAND_COMMAND_LABEL",
                    activity.getString(R.string.project_explorer_build_native_module));
            command.putExtra("com.termux.RUN_COMMAND_COMMAND_DESCRIPTION",
                    activity.getString(R.string.project_explorer_termux_build_description));
            command.putExtra("com.termux.RUN_COMMAND_PENDING_INTENT", resultPendingIntent);
            activity.startService(command);

            Toast.makeText(activity, R.string.project_explorer_native_build_started, Toast.LENGTH_LONG).show();
            return true;
        } catch (Exception e) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.project_explorer_native_build_failed)
                    .setMessage(e.getMessage() == null ? e.toString() : e.getMessage())
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return false;
        }
    }

    private static void writeScript(File file, String source) throws IOException {
        File temporary = new File(file.getParentFile(), file.getName() + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temporary, false)) {
            output.write(source.getBytes(StandardCharsets.UTF_8));
            output.flush();
            output.getFD().sync();
        }
        if (file.exists() && !file.delete()) {
            temporary.delete();
            throw new IOException("Could not replace the previous native build script.");
        }
        if (!temporary.renameTo(file)) {
            temporary.delete();
            throw new IOException("Could not save the native build script.");
        }
    }

    private static String createBuildScript(String moduleName) {
        String template = """
                #!/data/data/com.termux/files/usr/bin/bash
                set -euo pipefail

                MODULE_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
                MODULE_NAME='__MODULE_NAME__'
                PROJECT_FILES="$(CDPATH= cd -- "$MODULE_DIR/../.." && pwd)"
                BUILD_DIR="$MODULE_DIR/build"
                TARGET="$(clang++ -dumpmachine 2>/dev/null || uname -m)"

                case "$TARGET" in
                    aarch64*|arm64*) ABI="arm64-v8a" ;;
                    armv7*|armv6*) ABI="armeabi-v7a" ;;
                    x86_64*) ABI="x86_64" ;;
                    i686*|i386*) ABI="x86" ;;
                    *)
                        echo "Unsupported local compiler target: $TARGET"
                        exit 2
                        ;;
                esac

                if ! command -v clang >/dev/null 2>&1 || ! command -v clang++ >/dev/null 2>&1; then
                    echo "clang and clang++ must already be installed in Termux."
                    exit 127
                fi

                OUT_DIR="$PROJECT_FILES/native_libs/$ABI"
                OUT_FILE="$OUT_DIR/lib$MODULE_NAME.so"
                mkdir -p "$OUT_DIR" "$BUILD_DIR"
                echo "Target: $TARGET"
                echo "ABI: $ABI"
                echo "Output: $OUT_FILE"

                BUILT=0
                if command -v cmake >/dev/null 2>&1 && [ -f "$MODULE_DIR/CMakeLists.txt" ]; then
                    if cmake -S "$MODULE_DIR" -B "$BUILD_DIR/cmake" \\
                        -DCMAKE_BUILD_TYPE=Release \\
                        -DCMAKE_POSITION_INDEPENDENT_CODE=ON \\
                        -DCMAKE_LIBRARY_OUTPUT_DIRECTORY="$OUT_DIR" \\
                        -DCMAKE_CXX_STANDARD=20 \\
                        -DCMAKE_TRY_COMPILE_TARGET_TYPE=STATIC_LIBRARY; then
                        if cmake --build "$BUILD_DIR/cmake" --parallel 2; then
                            BUILT=1
                        else
                            echo "CMake build failed; trying the direct clang build."
                        fi
                    else
                        echo "CMake configuration failed; trying the direct clang build."
                    fi
                fi

                if [ "$BUILT" -eq 0 ] || [ ! -s "$OUT_FILE" ]; then
                    mapfile -d '' SOURCES < <(find "$MODULE_DIR/src" -type f \\( \\
                        -name '*.c' -o -name '*.cc' -o -name '*.cpp' -o -name '*.cxx' \\) -print0)
                    if [ "${#SOURCES[@]}" -eq 0 ]; then
                        echo "No C or C++ source files were found in src/."
                        exit 3
                    fi

                    OBJECT_DIR="$BUILD_DIR/objects"
                    mkdir -p "$OBJECT_DIR"
                    rm -f "$OBJECT_DIR"/*.o
                    OBJECTS=()
                    INDEX=0
                    for SOURCE in "${SOURCES[@]}"; do
                        OBJECT="$OBJECT_DIR/$INDEX.o"
                        case "$SOURCE" in
                            *.c)
                                clang -std=c17 -O2 -fPIC -I "$MODULE_DIR/include" -I "$PREFIX/include" -c "$SOURCE" -o "$OBJECT"
                                ;;
                            *)
                                clang++ -std=c++20 -O2 -fPIC -I "$MODULE_DIR/include" -I "$PREFIX/include" -c "$SOURCE" -o "$OBJECT"
                                ;;
                        esac
                        OBJECTS+=("$OBJECT")
                        INDEX=$((INDEX + 1))
                    done
                    clang++ -shared -o "$OUT_FILE" "${OBJECTS[@]}"
                fi

                if [ -f "$PREFIX/lib/libc++_shared.so" ]; then
                    cp -f "$PREFIX/lib/libc++_shared.so" "$OUT_DIR/libc++_shared.so"
                fi

                test -s "$OUT_FILE"
                echo "BUILD_SUCCESS"
                echo "$OUT_FILE"
                """;
        return template.replace("__MODULE_NAME__", moduleName);
    }
}
