package pro.sketchware.nativebuild;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import a.a.a.yq;
import mod.hey.studios.build.BuildSettings;
import mod.hey.studios.code.SrcCodeEditor;
import mod.hey.studios.project.ProjectSettings;
import pro.sketchware.R;
import pro.sketchware.utility.FilePathUtil;

/**
 * Native C/C++ project editor and local Android NDK build screen.
 * It only invokes toolchains already present on the device or configured by the user.
 */
public class NativeBuildActivity extends BaseAppCompatActivity {
    private static final String[] ABI_NAMES = {
            "arm64-v8a", "armeabi-v7a", "x86_64", "x86"
    };
    private static final String[] BUILD_SYSTEM_NAMES = {
            "Auto detect", "CMake", "ndk-build"
    };
    private static final int REQUEST_IMPORT_STATIC_LIBRARY = 4201;

    private String projectId;
    private FilePathUtil paths;
    private BuildSettings settings;
    private TextInputEditText sourcePathInput;
    private TextInputEditText ndkPathInput;
    private TextInputEditText cmakePathInput;
    private Spinner buildSystemSpinner;
    private final List<CheckBox> abiCheckBoxes = new ArrayList<>();
    private LinearLayout sourceFilesContainer;
    private TextView toolchainStatus;
    private TextView console;
    private MaterialButton buildButton;
    private MaterialButton detectButton;
    private boolean building;

    @Override
    protected void onResume() {
        super.onResume();
        if (sourceFilesContainer != null) refreshSourceFiles();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);

        projectId = getIntent().getStringExtra("sc_id");
        if (projectId == null || projectId.trim().isEmpty()) {
            finish();
            return;
        }

        paths = new FilePathUtil();
        settings = new BuildSettings(projectId);
        setContentView(createContentView());
        restoreSettings();
        refreshSourceFiles();
        detectToolchain();
    }

    private View createContentView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setTitle(R.string.native_build_title);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());
        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(24));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addSection(content, R.string.native_build_sources);
        sourcePathInput = addPathField(content, R.string.native_build_source_path);
        MaterialButton createProjectButton = addButton(content, R.string.native_build_create_starter);
        createProjectButton.setOnClickListener(v -> createStarterProject());
        MaterialButton addFileButton = addButton(content, R.string.native_build_add_file);
        addFileButton.setOnClickListener(v -> showCreateFileDialog());
        MaterialButton importStaticButton = addButton(content, R.string.native_build_import_static);
        importStaticButton.setOnClickListener(v -> importStaticLibrary());

        sourceFilesContainer = new LinearLayout(this);
        sourceFilesContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(sourceFilesContainer, matchWrap());

        addSection(content, R.string.native_build_toolchain);
        ndkPathInput = addPathField(content, R.string.native_build_ndk_path);
        cmakePathInput = addPathField(content, R.string.native_build_cmake_path);

        detectButton = addButton(content, R.string.native_build_detect_toolchain);
        detectButton.setOnClickListener(v -> detectToolchain());

        toolchainStatus = new TextView(this);
        toolchainStatus.setTextIsSelectable(true);
        toolchainStatus.setTextSize(13);
        toolchainStatus.setPadding(dp(12), dp(10), dp(12), dp(10));
        content.addView(toolchainStatus, matchWrap());

        addSection(content, R.string.native_build_configuration);
        buildSystemSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, BUILD_SYSTEM_NAMES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        buildSystemSpinner.setAdapter(adapter);
        content.addView(buildSystemSpinner, matchWrap());

        TextView abiTitle = new TextView(this);
        abiTitle.setText(R.string.native_build_target_abis);
        abiTitle.setTextSize(14);
        abiTitle.setPadding(0, dp(14), 0, dp(4));
        content.addView(abiTitle, matchWrap());

        LinearLayout abiGrid = new LinearLayout(this);
        abiGrid.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < ABI_NAMES.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = i; j < Math.min(i + 2, ABI_NAMES.length); j++) {
                CheckBox checkBox = new CheckBox(this);
                checkBox.setText(ABI_NAMES[j]);
                checkBox.setTag(ABI_NAMES[j]);
                checkBox.setTextSize(13);
                checkBox.setLayoutParams(new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                checkBox.setChecked(j == 0);
                abiCheckBoxes.add(checkBox);
                row.addView(checkBox);
            }
            abiGrid.addView(row, matchWrap());
        }
        content.addView(abiGrid, matchWrap());

        buildButton = addButton(content, R.string.native_build_start);
        buildButton.setOnClickListener(v -> startNativeBuild());

        addSection(content, R.string.native_build_console);
        console = new TextView(this);
        console.setTextIsSelectable(true);
        console.setTextSize(12);
        console.setTypeface(Typeface.MONOSPACE);
        console.setPadding(dp(12), dp(12), dp(12), dp(12));
        console.setMinHeight(dp(120));
        console.setBackgroundColor(0xff17191d);
        console.setTextColor(0xffd5dae2);
        content.addView(console, matchWrap());

        return root;
    }

    private void restoreSettings() {
        sourcePathInput.setText(settings.getValue(BuildSettings.SETTING_NATIVE_SOURCE_PATH,
                paths.getPathNativeSources(projectId)));
        ndkPathInput.setText(settings.getValue(BuildSettings.SETTING_NATIVE_NDK_PATH, ""));
        cmakePathInput.setText(settings.getValue(BuildSettings.SETTING_NATIVE_CMAKE_PATH, ""));

        String savedSystem = settings.getValue(BuildSettings.SETTING_NATIVE_BUILD_SYSTEM, "AUTO");
        int selectedSystem = "CMAKE".equals(savedSystem) ? 1
                : "NDK_BUILD".equals(savedSystem) ? 2 : 0;
        buildSystemSpinner.setSelection(selectedSystem);

        String savedAbis = settings.getValue(BuildSettings.SETTING_NATIVE_ABIS, "arm64-v8a");
        for (CheckBox checkBox : abiCheckBoxes) {
            checkBox.setChecked(Arrays.asList(savedAbis.split(",")).contains(checkBox.getTag()));
        }
    }

    private TextInputEditText addPathField(LinearLayout parent, int hintResource) {
        TextInputLayout layout = new TextInputLayout(this);
        layout.setHint(getString(hintResource));
        layout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        TextInputEditText input = new TextInputEditText(layout.getContext());
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        layout.addView(input, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        parent.addView(layout, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return input;
    }

    private void addSection(LinearLayout parent, int titleResource) {
        TextView title = new TextView(this);
        title.setText(titleResource);
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setPadding(0, dp(18), 0, dp(8));
        parent.addView(title, matchWrap());
    }

    private MaterialButton addButton(LinearLayout parent, int textResource) {
        MaterialButton button = new MaterialButton(this);
        button.setText(textResource);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        params.bottomMargin = dp(4);
        parent.addView(button, params);
        return button;
    }

    private void detectToolchain() {
        NativeToolchainLocator.Result result = NativeToolchainLocator.detect(this,
                textOf(ndkPathInput), textOf(cmakePathInput));
        toolchainStatus.setText(result.getSummary());
    }

    private void refreshSourceFiles() {
        sourceFilesContainer.removeAllViews();
        File root = getSourceDirectory();
        if (!root.exists() && !root.mkdirs()) {
            addFileRow(sourceFilesContainer, getString(R.string.native_build_source_missing), null);
            return;
        }
        List<File> files = new ArrayList<>();
        collectSourceFiles(root, files);
        Collections.sort(files, Comparator.comparing(File::getAbsolutePath));
        if (files.isEmpty()) {
            addFileRow(sourceFilesContainer, getString(R.string.native_build_no_source_files), null);
            return;
        }
        for (File file : files) {
            String relative = root.toURI().relativize(file.toURI()).getPath();
            addFileRow(sourceFilesContainer, relative, file);
        }
    }

    private void collectSourceFiles(File directory, List<File> files) {
        File[] children = directory.listFiles();
        if (children == null) return;
        Arrays.sort(children, Comparator.comparing(File::getName));
        for (File child : children) {
            if (child.isDirectory()) {
                collectSourceFiles(child, files);
            } else if (isEditableNativeFile(child.getName())) {
                files.add(child);
            }
        }
    }

    private boolean isEditableNativeFile(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".c") || lower.endsWith(".cc") || lower.endsWith(".cpp")
                || lower.endsWith(".h") || lower.endsWith(".hh") || lower.endsWith(".hpp")
                || lower.equals("cmakelists.txt") || lower.equals("android.mk")
                || lower.equals("application.mk") || lower.endsWith(".cmake")
                || lower.endsWith(".txt");
    }

    private void addFileRow(LinearLayout parent, String label, File file) {
        TextView row = new TextView(this);
        row.setText(label);
        row.setTextSize(14);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackgroundResource(android.R.drawable.list_selector_background);
        if (file != null) {
            row.setOnClickListener(v -> openSourceFile(file));
        }
        parent.addView(row, matchWrap());
    }

    private void openSourceFile(File file) {
        Intent intent = new Intent(this, SrcCodeEditor.class);
        intent.putExtra("title", file.getName());
        intent.putExtra("content", file.getAbsolutePath());
        intent.putExtra("sc_id", projectId);
        startActivity(intent);
    }

    private void importStaticLibrary() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("*/*");
        try {
            startActivityForResult(picker, REQUEST_IMPORT_STATIC_LIBRARY);
        } catch (Exception e) {
            appendConsole("Could not open file picker: " + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_IMPORT_STATIC_LIBRARY || resultCode != RESULT_OK
                || data == null || data.getData() == null) return;

        Uri uri = data.getData();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.native_build_select_static_abi)
                .setItems(ABI_NAMES, (dialog, which) -> copyStaticLibrary(uri, ABI_NAMES[which]))
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    private void copyStaticLibrary(Uri uri, String abi) {
        String displayName = getDisplayName(uri);
        if (displayName == null || !displayName.toLowerCase(Locale.ROOT).endsWith(".a")) {
            appendConsole(getString(R.string.native_build_static_invalid));
            return;
        }
        String safeName = displayName.replaceAll("[^A-Za-z0-9._-]", "_");
        if (!safeName.endsWith(".a")) {
            safeName = safeName.substring(0, safeName.length() - 2) + ".a";
        }
        File destination = new File(new File(getSourceDirectory(), "prebuilt/" + abi), safeName);
        if (destination.exists()) {
            appendConsole(getString(R.string.native_build_static_exists, safeName));
            return;
        }

        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) throw new IOException("Could not read the selected file.");
            byte[] magic = new byte[8];
            int offset = 0;
            while (offset < magic.length) {
                int count = input.read(magic, offset, magic.length - offset);
                if (count < 0) break;
                offset += count;
            }
            byte[] archiveMagic = new byte[] {'!', '<', 'a', 'r', 'c', 'h', '>', '\n'};
            if (offset != magic.length || !Arrays.equals(magic, archiveMagic)) {
                throw new IOException("The selected file is not a valid .a archive.");
            }
            File parent = destination.getParentFile();
            if (parent == null || (!parent.exists() && !parent.mkdirs())) {
                throw new IOException("Cannot create static library folder.");
            }
            try (FileOutputStream output = new FileOutputStream(destination)) {
                output.write(magic);
                byte[] buffer = new byte[16 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            }
            appendConsole(getString(R.string.native_build_static_imported, safeName, abi));
            refreshSourceFiles();
        } catch (IOException e) {
            appendConsole(getString(R.string.native_build_static_failed, e.getMessage()));
        }
    }

    private String getDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return cursor.getString(index);
            }
        } catch (Exception ignored) {
            // Fall back to the last URI path segment.
        }
        return uri.getLastPathSegment();
    }

    private void showCreateFileDialog() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint(R.string.native_build_file_name_hint);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.native_build_add_file)
                .setView(input)
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.common_word_create, (dialog, which) -> {
                    String name = input.getText() == null ? "" : input.getText().toString().trim();
                    if (name.isEmpty() || name.contains("/") || name.contains("\\")
                            || name.equals(".") || name.equals("..")) {
                        appendConsole(getString(R.string.native_build_invalid_file_name));
                        return;
                    }
                    File root = getSourceDirectory();
                    File target = new File(root, name);
                    try {
                        if (!root.exists() && !root.mkdirs()) throw new IOException("Cannot create source folder.");
                        if (target.exists()) throw new IOException("File already exists: " + name);
                        writeFile(target, "");
                        refreshSourceFiles();
                        openSourceFile(target);
                    } catch (IOException e) {
                        appendConsole(e.getMessage());
                    }
                })
                .show();
    }

    private void createStarterProject() {
        File root = getSourceDirectory();
        try {
            File jniDirectory = new File(root, "jni");
            if (!root.exists() && !root.mkdirs()) throw new IOException("Cannot create native source directory.");
            if (!jniDirectory.exists() && !jniDirectory.mkdirs()) throw new IOException("Cannot create jni directory.");

            String packageName = getProjectPackageName();
            if (packageName.isEmpty()) {
                throw new IOException("Could not read the project's Java package name.");
            }

            String binaryClassName = packageName + ".FluxNativeDemo";
            String headerName = JniHeaderGenerator.getMangledClassSymbol(binaryClassName);
            String javaDirectory = paths.getPathJava(projectId);
            File javaPackageDirectory = new File(javaDirectory, packageName.replace('.', File.separatorChar));
            if (!javaPackageDirectory.exists() && !javaPackageDirectory.mkdirs()) {
                throw new IOException("Cannot create Java package directory: " + javaPackageDirectory.getAbsolutePath());
            }

            File bridge = new File(javaPackageDirectory, "FluxNativeDemo.java");
            if (!bridge.exists()) {
                writeFile(bridge,
                        "package " + packageName + ";\n\n"
                        + "public final class FluxNativeDemo {\n"
                        + "    static { System.loadLibrary(\"flux_native\"); }\n"
                        + "    private FluxNativeDemo() {}\n"
                        + "    public static native String nativeVersion();\n"
                        + "}\n");
            }

            writeIfMissing(new File(root, "CMakeLists.txt"),
                    "cmake_minimum_required(VERSION 3.18.1)\n"
                    + "project(flux_native LANGUAGES C CXX)\n"
                    + "add_library(flux_native SHARED native.cpp)\n"
                    + "target_compile_features(flux_native PRIVATE cxx_std_17)\n"
                    + "find_library(log-lib log)\n"
                    + "target_link_libraries(flux_native PRIVATE ${log-lib})\n"
                    + "file(GLOB FLUX_PREBUILT_STATIC_LIBS \"${CMAKE_CURRENT_SOURCE_DIR}/prebuilt/${ANDROID_ABI}/*.a\")\n"
                    + "if(FLUX_PREBUILT_STATIC_LIBS)\n"
                    + "    target_link_libraries(flux_native PRIVATE ${FLUX_PREBUILT_STATIC_LIBS})\n"
                    + "endif()\n");

            writeIfMissing(new File(jniDirectory, "Android.mk"),
                    "LOCAL_PATH := $(call my-dir)\n"
                    + "include $(CLEAR_VARS)\n"
                    + "LOCAL_MODULE := flux_native\n"
                    + "LOCAL_SRC_FILES := ../native.cpp\n"
                    + "LOCAL_CPPFLAGS += -std=c++17\n"
                    + "LOCAL_LDLIBS := -llog\n"
                    + "LOCAL_LDFLAGS += $(wildcard $(LOCAL_PATH)/../prebuilt/$(TARGET_ARCH_ABI)/*.a)\n"
                    + "include $(BUILD_SHARED_LIBRARY)\n");

            writeIfMissing(new File(jniDirectory, "Application.mk"),
                    "APP_ABI := arm64-v8a\n"
                    + "APP_PLATFORM := android-21\n"
                    + "APP_STL := c++_shared\n"
                    + "APP_CPPFLAGS := -std=c++17\n");

            String cpp = "#include <jni.h>\n"
                    + "#include \"" + headerName + ".h\"\n\n"
                    + "JNIEXPORT jstring JNICALL Java_" + headerName + "_nativeVersion("
                    + "JNIEnv* env, jclass clazz) {\n"
                    + "    return env->NewStringUTF(\"Flux native build is working\");\n"
                    + "}\n";
            writeIfMissing(new File(root, "native.cpp"), cpp);

            appendConsole(getString(R.string.native_build_starter_created));
            refreshSourceFiles();
        } catch (Exception e) {
            appendConsole(getString(R.string.native_build_starter_failed, e.getMessage()));
        }
    }

    private void writeIfMissing(File file, String content) throws IOException {
        if (!file.exists()) writeFile(file, content);
    }

    private void writeFile(File file, String content) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create folder: " + parent.getAbsolutePath());
        }
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(content.getBytes(StandardCharsets.UTF_8));
            output.flush();
        }
    }

    private String getProjectPackageName() {
        try {
            String value = new yq(this, projectId).packageName;
            return value == null ? "" : value.trim();
        } catch (Exception e) {
            return "";
        }
    }

    private void startNativeBuild() {
        if (building) return;
        File sourceDirectory = getSourceDirectory();
        if (!sourceDirectory.isDirectory()) {
            appendConsole(getString(R.string.native_build_source_missing));
            return;
        }

        List<String> selectedAbis = new ArrayList<>();
        for (CheckBox checkBox : abiCheckBoxes) {
            if (checkBox.isChecked()) selectedAbis.add(String.valueOf(checkBox.getTag()));
        }
        if (selectedAbis.isEmpty()) {
            appendConsole(getString(R.string.native_build_select_abi));
            return;
        }

        String ndkPath = textOf(ndkPathInput);
        String cmakePath = textOf(cmakePathInput);
        String savedSystem = buildSystemSpinner.getSelectedItemPosition() == 1 ? "CMAKE"
                : buildSystemSpinner.getSelectedItemPosition() == 2 ? "NDK_BUILD" : "AUTO";
        settings.setValue(BuildSettings.SETTING_NATIVE_SOURCE_PATH, sourceDirectory.getAbsolutePath());
        settings.setValue(BuildSettings.SETTING_NATIVE_NDK_PATH, ndkPath);
        settings.setValue(BuildSettings.SETTING_NATIVE_CMAKE_PATH, cmakePath);
        settings.setValue(BuildSettings.SETTING_NATIVE_BUILD_SYSTEM, savedSystem);
        settings.setValue(BuildSettings.SETTING_NATIVE_ABIS, String.join(",", selectedAbis));

        NativeToolchainLocator.Result toolchain = NativeToolchainLocator.detect(this, ndkPath, cmakePath);
        toolchainStatus.setText(toolchain.getSummary());
        appendConsole(toolchain.getSummary());

        NativeBuildRunner.BuildSystem selectedSystem = NativeBuildRunner.BuildSystem.valueOf(savedSystem);
        String projectPackage = getProjectPackageName();
        int minimumSdk = new ProjectSettings(projectId).getMinSdkVersion();
        File javaDirectory = new File(paths.getPathJava(projectId));
        File nativeLibrariesDirectory = new File(paths.getPathNativelibs(projectId));
        File workDirectory = new File(getCacheDir(), "native-build/" + projectId);

        building = true;
        buildButton.setEnabled(false);
        detectButton.setEnabled(false);
        appendConsole(getString(R.string.native_build_started));

        Thread thread = new Thread(() -> {
            try {
                NativeBuildRunner.BuildResult result = NativeBuildRunner.build(
                        sourceDirectory,
                        javaDirectory,
                        projectPackage,
                        nativeLibrariesDirectory,
                        workDirectory,
                        toolchain,
                        selectedSystem,
                        selectedAbis,
                        minimumSdk,
                        this::appendConsole);
                appendConsole(getString(R.string.native_build_completed, result.getLibraryCount()));
            } catch (Exception e) {
                appendConsole(getString(R.string.native_build_failed, e.getMessage()));
            } finally {
                runOnUiThread(() -> {
                    building = false;
                    buildButton.setEnabled(true);
                    detectButton.setEnabled(true);
                });
            }
        }, "Flux-Native-Build");
        thread.start();
    }

    private File getSourceDirectory() {
        String path = textOf(sourcePathInput);
        if (path.isEmpty()) path = paths.getPathNativeSources(projectId);
        return new File(path);
    }

    private String textOf(EditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private void appendConsole(String line) {
        runOnUiThread(() -> {
            if (console == null) return;
            console.append((console.length() == 0 ? "" : "\n") + String.valueOf(line));
        });
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
