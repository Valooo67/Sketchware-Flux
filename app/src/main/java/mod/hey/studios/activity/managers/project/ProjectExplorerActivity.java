package mod.hey.studios.activity.managers.project;

import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Build;
import android.os.Build;
import android.text.InputType;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.LayoutInflater;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.PopupMenu;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.pranav.filepicker.FilePickerCallback;
import dev.pranav.filepicker.FilePickerDialogFragment;
import dev.pranav.filepicker.FilePickerOptions;
import dev.pranav.filepicker.SelectionMode;
import mod.hey.studios.activity.managers.nativelib.NativeLibraryInspector;
import mod.hey.studios.activity.managers.nativelib.TermuxNativeBuild;
import mod.hey.studios.activity.managers.nativelib.NativeBuildResultReceiver;
import mod.hey.studios.activity.managers.nativelib.TermuxNativeBuild;
import mod.hey.studios.activity.managers.nativelib.NativeBuildResultReceiver;
import mod.hey.studios.code.SrcCodeEditor;
import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.databinding.DialogCreateNewFileLayoutBinding;
import pro.sketchware.databinding.ManageFileBinding;
import pro.sketchware.databinding.ManageJavaItemHsBinding;
import pro.sketchware.utility.FilePathUtil;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class ProjectExplorerActivity extends BaseAppCompatActivity {
    private static final int MENU_NATIVE_PROJECT = 9101;
    private static final int MENU_BUILD_NATIVE_PROJECT = 9102;
    private static final int MENU_MOVE = 4;
    private static final int MENU_BUILD_NATIVE_PROJECT = 9102;
    private static final int MENU_MOVE = 4;
    private static final long MAX_EDITABLE_BYTES = 2L * 1024L * 1024L;

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final ArrayList<File> entries = new ArrayList<>();
    private ManageFileBinding binding;
    private File projectFilesRoot;
    private File currentDirectory;
    private String scId;
    private MenuItem buildNativeMenuItem;
    private boolean resultReceiverRegistered;

    private final BroadcastReceiver nativeBuildReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, Intent intent) {
            consumeNativeBuildResult();
        }
    };
    private MenuItem buildNativeMenuItem;
    private boolean resultReceiverRegistered;

    private final BroadcastReceiver nativeBuildReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, Intent intent) {
            consumeNativeBuildResult();
        }
    };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);

        binding = ManageFileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        scId = getIntent().getStringExtra("sc_id");
        if (scId == null || scId.trim().isEmpty()) {
            finish();
            return;
        }

        try {
            File javaDirectory = new File(new FilePathUtil().getPathJava(scId));
            File parent = javaDirectory.getParentFile();
            if (parent == null) throw new IOException("Project files directory is unavailable");
            projectFilesRoot = parent.getCanonicalFile();
            currentDirectory = projectFilesRoot;
            String requestedPath = getIntent().getStringExtra("path");
            if (requestedPath != null) {
                File requested = new File(requestedPath).getCanonicalFile();
                if (requested.isDirectory() && isInsideProjectRoot(requested)) currentDirectory = requested;
            }
        } catch (IOException e) {
            SketchwareUtil.toastError(getString(R.string.project_explorer_open_failed, e.getMessage()));
            finish();
            return;
        }

        if (!projectFilesRoot.exists() && !projectFilesRoot.mkdirs()) {
            SketchwareUtil.toastError(getString(R.string.project_explorer_open_failed, projectFilesRoot.getAbsolutePath()));
            finish();
            return;
        }

        Helper.fixFileprovider();
        setupUi();
        refresh();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateUpOrClose();
            }
        });
    }

    private void setupUi() {
        binding.topAppBar.setNavigationOnClickListener(v -> navigateUpOrClose());
        binding.topAppBar.setTitle(R.string.project_explorer_title);
        MenuItem nativeProjectItem = binding.topAppBar.getMenu().add(0, MENU_NATIVE_PROJECT, 0,
                R.string.project_explorer_new_native_project);
        nativeProjectItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        nativeProjectItem.setOnMenuItemClickListener(item -> {
            createNativeProject();
            return true;
        });
        buildNativeMenuItem = binding.topAppBar.getMenu().add(0, MENU_BUILD_NATIVE_PROJECT, 1,
                R.string.project_explorer_build_native_module);
        buildNativeMenuItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        buildNativeMenuItem.setVisible(false);
        buildNativeMenuItem.setOnMenuItemClickListener(item -> {
            TermuxNativeBuild.start(this, currentDirectory);
            return true;
        });
        buildNativeMenuItem = binding.topAppBar.getMenu().add(0, MENU_BUILD_NATIVE_PROJECT, 1,
                R.string.project_explorer_build_native_module);
        buildNativeMenuItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        buildNativeMenuItem.setVisible(false);
        buildNativeMenuItem.setOnMenuItemClickListener(item -> {
            TermuxNativeBuild.start(this, currentDirectory);
            return true;
        });

        binding.showOptionsButton.setText(R.string.assets_manager_options);
        binding.showOptionsButton.setOnClickListener(v -> hideOptions(false));
        binding.closeButton.setOnClickListener(v -> hideOptions(true));
        binding.createNewButton.setOnClickListener(v -> {
            showCreateDialog();
            hideOptions(true);
        });
        binding.importNewButton.setOnClickListener(v -> {
            showImportDialog();
            hideOptions(true);
        });
    }

    private void hideOptions(boolean hide) {
        binding.optionsLayout.animate()
                .translationY(hide ? 300 : 0)
                .alpha(hide ? 0 : 1)
                .setInterpolator(new OvershootInterpolator());
        binding.showOptionsButton.animate()
                .translationY(hide ? 0 : 300)
                .alpha(hide ? 1 : 0)
                .setInterpolator(new OvershootInterpolator());
    }

    private void navigateUpOrClose() {
        if (currentDirectory == null || currentDirectory.equals(projectFilesRoot)) {
            finish();
            return;
        }
        File parent = currentDirectory.getParentFile();
        if (parent == null || !isInsideProjectRoot(parent)) currentDirectory = projectFilesRoot;
        else currentDirectory = parent;
        refresh();
    }

    private boolean isInsideProjectRoot(File candidate) {
        try {
            String root = projectFilesRoot.getCanonicalPath();
            String path = candidate.getCanonicalPath();
            return path.equals(root) || path.startsWith(root + File.separator);
        } catch (IOException e) {
            return false;
        }
    }

    private void refresh() {
        if (currentDirectory == null || !isInsideProjectRoot(currentDirectory)) currentDirectory = projectFilesRoot;
        binding.topAppBar.setSubtitle(relativePath(currentDirectory));
        entries.clear();

        File[] children = currentDirectory.listFiles();
        if (children != null) {
            Arrays.sort(children, Comparator
                    .comparing((File file) -> !file.isDirectory())
                    .thenComparing(file -> file.getName().toLowerCase(Locale.ROOT)));
            for (File child : children) {
                if (isInsideProjectRoot(child)) entries.add(child);
            }
        }

        binding.filesListRecyclerView.setAdapter(new ProjectFilesAdapter());
        binding.noContentLayout.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        if (buildNativeMenuItem != null) {
            buildNativeMenuItem.setVisible(isNativeModule(currentDirectory));
        }
    }

    private boolean isNativeModule(File directory) {
        return directory != null && directory.isDirectory()
                && new File(directory, "CMakeLists.txt").isFile()
                && directory.getParentFile() != null
                && "native_src".equals(directory.getParentFile().getName());
    }

    @Override
    public void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(NativeBuildResultReceiver.ACTION_RESULT);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(nativeBuildReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(nativeBuildReceiver, filter);
        }
        resultReceiverRegistered = true;
    }

    @Override
    public void onResume() {
        super.onResume();
        consumeNativeBuildResult();
    }

    @Override
    public void onStop() {
        if (resultReceiverRegistered) {
            unregisterReceiver(nativeBuildReceiver);
            resultReceiverRegistered = false;
        }
        super.onStop();
    }

    private void consumeNativeBuildResult() {
        var preferences = getSharedPreferences("native_build_results", MODE_PRIVATE);
        if (!preferences.getBoolean("pending", false)) return;
        String modulePath = preferences.getString("module_path", "");
        if (modulePath == null || modulePath.isEmpty()) return;
        try {
            File module = new File(modulePath).getCanonicalFile();
            if (!isInsideProjectRoot(module)) return;
            boolean success = preferences.getBoolean("success", false);
            String output = preferences.getString("output", "");
            preferences.edit().putBoolean("pending", false).apply();

            MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this)
                    .setTitle(success ? R.string.project_explorer_native_build_success : R.string.project_explorer_native_build_failed)
                    .setMessage(output == null || output.isEmpty()
                            ? getString(success ? R.string.project_explorer_native_build_success_message
                                                : R.string.project_explorer_native_build_failed_message)
                            : output)
                    .setPositiveButton(android.R.string.ok, null);
            if (success) {
                dialog.setNeutralButton(R.string.project_explorer_open_native_libraries, (d, which) -> {
                    currentDirectory = new File(new FilePathUtil().getPathNativelibs(scId));
                    refresh();
                });
            }
            dialog.show();
            refresh();
        } catch (IOException ignored) {
            preferences.edit().putBoolean("pending", false).apply();
        }
    }

    private String relativePath(File directory) {
        String relative = projectFilesRoot.toURI().relativize(directory.toURI()).getPath();
        if (relative == null || relative.isEmpty()) return getString(R.string.project_explorer_project_root);
        return relative.endsWith("/") ? relative.substring(0, relative.length() - 1) : relative;
    }

    private void showCreateDialog() {
        DialogCreateNewFileLayoutBinding dialogBinding =
                DialogCreateNewFileLayoutBinding.inflate(getLayoutInflater());
        dialogBinding.chipFile.setVisibility(View.VISIBLE);
        dialogBinding.chipFolder.setVisibility(View.VISIBLE);
        dialogBinding.chipGroupTypes.check(R.id.chip_file);

        var dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_explorer_create)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.common_word_create, null)
                .create();

        dialog.setOnShowListener(ignored -> dialog.getButton(android.app.Dialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = Helper.getText(dialogBinding.inputText).trim();
                    if (!isValidEntryName(name)) {
                        dialogBinding.textInputLayout.setError(getString(R.string.project_explorer_invalid_name));
                        return;
                    }
                    File target = new File(currentDirectory, name);
                    try {
                        target = target.getCanonicalFile();
                        if (!currentDirectory.equals(target.getParentFile()) || !isInsideProjectRoot(target)) {
                            dialogBinding.textInputLayout.setError(getString(R.string.project_explorer_invalid_name));
                            return;
                        }
                    } catch (IOException e) {
                        dialogBinding.textInputLayout.setError(getString(R.string.project_explorer_invalid_name));
                        return;
                    }
                    if (target.exists()) {
                        dialogBinding.textInputLayout.setError(getString(R.string.project_explorer_exists));
                        return;
                    }
                    boolean folder = dialogBinding.chipGroupTypes.getCheckedChipId() == R.id.chip_folder;
                    boolean created = folder ? target.mkdirs() : createEmptyFile(target);
                    if (!created) {
                        dialogBinding.textInputLayout.setError(getString(R.string.project_explorer_create_failed));
                        return;
                    }
                    refresh();
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private boolean isValidEntryName(String name) {
        return name != null && !name.isEmpty()
                && !name.equals(".") && !name.equals("..")
                && name.indexOf('/') < 0 && name.indexOf('\\') < 0
                && name.indexOf('\0') < 0;
    }

    private boolean createEmptyFile(File file) {
        try {
            File parent = file.getParentFile();
            return parent != null && parent.isDirectory() && file.createNewFile();
        } catch (IOException e) {
            return false;
        }
    }

    private void showImportDialog() {
        FilePickerOptions options = new FilePickerOptions();
        options.setSelectionMode(SelectionMode.BOTH);
        options.setMultipleSelection(true);
        options.setTitle(getString(R.string.project_explorer_import_title));

        FilePickerCallback callback = new FilePickerCallback() {
            @Override
            public void onFilesSelected(@NotNull List<? extends File> files) {
                ioExecutor.execute(() -> {
                    ArrayList<String> failures = new ArrayList<>();
                    for (File source : files) {
                        if (source == null || !source.exists()) continue;
                        File target = uniqueDestination(new File(currentDirectory, source.getName()));
                        try {
                            FileUtil.copyDirectory(source, target);
                        } catch (Exception e) {
                            failures.add(source.getName() + ": " + e.getMessage());
                        }
                    }
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        refresh();
                        if (!failures.isEmpty()) {
                            new MaterialAlertDialogBuilder(ProjectExplorerActivity.this)
                                    .setTitle(R.string.project_explorer_import_partial)
                                    .setMessage(android.text.TextUtils.join("\n", failures))
                                    .setPositiveButton(android.R.string.ok, null)
                                    .show();
                        }
                    });
                });
            }
        };
        new FilePickerDialogFragment(options, callback)
                .show(getSupportFragmentManager(), "projectFilePicker");
    }

    private File uniqueDestination(File candidate) {
        if (!candidate.exists()) return candidate;
        String name = candidate.getName();
        String extension = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            extension = name.substring(dot);
            name = name.substring(0, dot);
        }
        int suffix = 2;
        File destination;
        do {
            destination = new File(candidate.getParentFile(), name + " (" + suffix++ + ")" + extension);
        } while (destination.exists());
        return destination;
    }

    private void createNativeProject() {
        EditText nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        nameInput.setHint(R.string.project_explorer_native_project_name_hint);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        nameInput.setPadding(padding, padding, padding, padding);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_explorer_new_native_project)
                .setMessage(R.string.project_explorer_native_project_message)
                .setView(nameInput)
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.common_word_create, (d, which) -> {
                    String name = nameInput.getText() == null ? "" : nameInput.getText().toString().trim();
                    if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                        SketchwareUtil.toastError(getString(R.string.project_explorer_native_project_invalid));
                        return;
                    }
                    createNativeProjectFiles(name);
                })
                .show();
    }

    private void createNativeProjectFiles(String name) {
        File module = new File(projectFilesRoot, "native_src/" + name);
        File source = new File(module, "src");
        if (module.exists()) {
            SketchwareUtil.toastError(getString(R.string.project_explorer_exists));
            return;
        }
        if (!source.mkdirs()) {
            SketchwareUtil.toastError(getString(R.string.project_explorer_create_failed));
            return;
        }

        String cmake = "cmake_minimum_required(VERSION 3.22.1)\n"
                + "project(" + name + " LANGUAGES C CXX)\n"
                + "set(CMAKE_C_STANDARD 17)\n"
                + "set(CMAKE_CXX_STANDARD 20)\n"
                + "set(CMAKE_CXX_STANDARD_REQUIRED ON)\n"
                + "file(GLOB_RECURSE NATIVE_SOURCES CONFIGURE_DEPENDS src/*.c src/*.cc src/*.cpp src/*.cxx)\n"
                + "add_library(" + name + " SHARED ${NATIVE_SOURCES})\n"
                + "target_include_directories(" + name + " PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/include)\n";
        String cpp = "extern \"C\" __attribute__((visibility(\"default\")))\n"
                + "int flux_native_add(int left, int right) {\n"
                + "    return left + right;\n"
                + "}\n";
        String readme = "# " + name + "\n\n"
                + "Native C/C++ module for Sketchware Flux.\n\n"
                + "Open this folder in the project explorer and choose Build native module. "
                + "Flux invokes the clang/clang++ toolchain already installed in Termux through its "
                + "RUN_COMMAND API. CMake is used when available; otherwise Flux compiles the source "
                + "files in src/ directly.\n\n"
                + "The output is written to the project native_libs folder for the local device ABI. "
                + "The APK packager already includes libraries from those ABI folders.\n\n"
                + "Flux does not download or bundle an NDK or compiler. Termux must have clang installed, "
                + "permission to run commands from Flux, allow-external-apps=true, and access to shared storage.\n";

        try {
            writeUtf8(new File(module, "CMakeLists.txt"), cmake);
            writeUtf8(new File(source, "main.cpp"), cpp);
            writeUtf8(new File(module, "README.md"), readme);
            currentDirectory = module;
            refresh();
            SketchwareUtil.toast(getString(R.string.project_explorer_native_project_created));
        } catch (IOException e) {
            FileUtil.deleteFile(module.getAbsolutePath());
            SketchwareUtil.toastError(getString(R.string.project_explorer_create_failed) + ": " + e.getMessage());
        }
    }

    private void writeUtf8(File file, String text) throws IOException {
        File parent = file.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) throw new IOException("Cannot create parent directory");
        try (FileOutputStream stream = new FileOutputStream(file)) {
            stream.write(text.getBytes(StandardCharsets.UTF_8));
            stream.flush();
        }
    }

    private void openEntry(File file) {
        if (!isInsideProjectRoot(file)) return;
        if (file.isDirectory()) {
            currentDirectory = file;
            refresh();
            return;
        }

        String name = file.getName();
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".so")) {
            showNativeLibraryInfo(file);
            return;
        }

        if (isEditableTextFile(file)) {
            Intent intent = new Intent(this, SrcCodeEditor.class);
            intent.putExtra("title", name);
            intent.putExtra("content", file.getAbsolutePath());
            intent.putExtra("sc_id", scId);
            startActivity(intent);
        } else {
            showFileInfo(file);
        }
    }

    private boolean isEditableTextFile(File file) {
        if (!file.isFile() || file.length() > MAX_EDITABLE_BYTES) return false;
        String name = file.getName().toLowerCase(Locale.ROOT);
        String[] extensions = {
                ".java", ".kt", ".xml", ".c", ".h", ".cc", ".cpp", ".cxx", ".hpp", ".hh",
                ".txt", ".md", ".json", ".properties", ".gradle", ".pro", ".cmake", ".mk",
                ".sh", ".py", ".js", ".ts", ".html", ".css", ".yaml", ".yml", ".toml",
                ".ini", ".cfg", ".csv", ".sql", ".rs"
        };
        for (String extension : extensions) if (name.endsWith(extension)) return true;
        return name.equals("cmakelists.txt") || name.equals("makefile") || name.equals("application.mk");
    }

    private void showNativeLibraryInfo(File file) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(file.getName())
                .setMessage(NativeLibraryInspector.inspect(file))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void showFileInfo(File file) {
        String message = getString(R.string.project_explorer_file_details,
                file.getAbsolutePath(), android.text.format.Formatter.formatFileSize(this, file.length()));
        new MaterialAlertDialogBuilder(this)
                .setTitle(file.getName())
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void showRenameDialog(File file) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(file.getName());
        input.setSelection(input.length());

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.assets_manager_rename)
                .setView(input)
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.assets_manager_rename, (dialog, which) -> {
                    String name = input.getText() == null ? "" : input.getText().toString().trim();
                    if (!isValidEntryName(name)) {
                        SketchwareUtil.toastError(getString(R.string.project_explorer_invalid_name));
                        return;
                    }
                    File destination = new File(currentDirectory, name);
                    if (destination.exists() || !isInsideProjectRoot(destination)) {
                        SketchwareUtil.toastError(getString(R.string.project_explorer_exists));
                        return;
                    }
                    if (!file.renameTo(destination)) SketchwareUtil.toastError(getString(R.string.project_explorer_rename_failed));
                    else refresh();
                })
                .show();
    }

    private void showDeleteDialog(File file) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.common_word_delete)
                .setMessage(getString(R.string.project_explorer_delete_confirm, file.getName()))
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.common_word_delete, (dialog, which) -> ioExecutor.execute(() -> {
                    FileUtil.deleteFile(file.getAbsolutePath());
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) refresh();
                    });
                }))
                .show();
    }

    private void showMoveDirectoryPicker(File source, File targetDirectory) {
        if (!isInsideProjectRoot(targetDirectory) || !targetDirectory.isDirectory()) return;
        ArrayList<File> directories = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        File parent = targetDirectory.getParentFile();
        if (parent != null && isInsideProjectRoot(parent)) {
            directories.add(parent);
            labels.add("..");
        }
        File[] children = targetDirectory.listFiles();
        if (children != null) {
            Arrays.sort(children, Comparator
                    .comparing(file -> file.getName().toLowerCase(Locale.ROOT)));
            for (File child : children) {
                if (child.isDirectory() && isInsideProjectRoot(child)) {
                    directories.add(child);
                    labels.add(child.getName() + "/");
                }
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.project_explorer_move_to, relativePath(targetDirectory)))
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which >= 0 && which < directories.size()) {
                        showMoveDirectoryPicker(source, directories.get(which));
                    }
                })
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.project_explorer_move_here,
                        (dialog, which) -> moveEntry(source, targetDirectory))
                .show();
    }

    private void moveEntry(File source, File targetDirectory) {
        try {
            File canonicalSource = source.getCanonicalFile();
            File canonicalTarget = targetDirectory.getCanonicalFile();
            if (!isInsideProjectRoot(canonicalSource) || !isInsideProjectRoot(canonicalTarget)) {
                SketchwareUtil.toastError(getString(R.string.project_explorer_move_failed));
                return;
            }
            String sourcePath = canonicalSource.getPath();
            String targetPath = canonicalTarget.getPath();
            if (canonicalSource.isDirectory()
                    && (targetPath.equals(sourcePath) || targetPath.startsWith(sourcePath + File.separator))) {
                SketchwareUtil.toastError(getString(R.string.project_explorer_move_into_self));
                return;
            }
            if (canonicalSource.getParentFile() != null
                    && canonicalSource.getParentFile().equals(canonicalTarget)) {
                SketchwareUtil.toast(getString(R.string.project_explorer_nothing_to_move));
                return;
            }

            File destination = new File(canonicalTarget, canonicalSource.getName());
            if (destination.exists()) {
                SketchwareUtil.toastError(getString(R.string.project_explorer_exists));
                return;
            }

            boolean moved = canonicalSource.renameTo(destination);
            if (!moved) {
                try {
                    Files.move(canonicalSource.toPath(), destination.toPath());
                    moved = true;
                } catch (IOException ignored) {
                }
            }
            if (!moved) {
                SketchwareUtil.toastError(getString(R.string.project_explorer_move_failed));
            } else {
                refresh();
                SketchwareUtil.toast(getString(R.string.project_explorer_move_success));
            }
        } catch (IOException e) {
            SketchwareUtil.toastError(getString(R.string.project_explorer_move_failed) + ": " + e.getMessage());
        }
    }

    private void showContextMenu(View anchor, File file) {
        PopupMenu menu = new PopupMenu(this, anchor);
        if (file.isFile()) {
            menu.getMenu().add(0, 1, 0, file.getName().toLowerCase(Locale.ROOT).endsWith(".so")
                    ? R.string.project_explorer_inspect : R.string.common_word_edit);
        }
        menu.getMenu().add(0, 2, 1, R.string.assets_manager_rename);
        menu.getMenu().add(0, 3, 2, R.string.common_word_delete);
        menu.getMenu().add(0, MENU_MOVE, 3, R.string.project_explorer_move);
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1 -> openEntry(file);
                case 2 -> showRenameDialog(file);
                case 3 -> showDeleteDialog(file);
                case MENU_MOVE -> showMoveDirectoryPicker(file, projectFilesRoot);
                default -> { return false; }
            }
            return true;
        });
        menu.show();
    }

    private final class ProjectFilesAdapter extends RecyclerView.Adapter<ProjectFilesAdapter.FileViewHolder> {
        @NonNull
        @Override
        public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ManageJavaItemHsBinding row = ManageJavaItemHsBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new FileViewHolder(row);
        }

        @Override
        public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
            File file = entries.get(position);
            ManageJavaItemHsBinding row = holder.binding;
            row.title.setText(file.getName());
            if (file.isDirectory()) row.icon.setImageResource(R.drawable.ic_mtrl_folder);
            else if (file.getName().toLowerCase(Locale.ROOT).endsWith(".so")) row.icon.setImageResource(R.drawable.ic_mtrl_deployed_code);
            else if (isNativeSource(file.getName())) row.icon.setImageResource(R.drawable.ic_mtrl_code);
            else row.icon.setImageResource(R.drawable.ic_mtrl_file);

            row.more.setVisibility(View.VISIBLE);
            row.more.setOnClickListener(v -> showContextMenu(v, file));
            row.getRoot().setOnClickListener(v -> openEntry(file));
            row.getRoot().setOnLongClickListener(v -> {
                showContextMenu(v, file);
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return entries.size();
        }

        private boolean isNativeSource(String name) {
            String lower = name.toLowerCase(Locale.ROOT);
            return lower.endsWith(".c") || lower.endsWith(".h") || lower.endsWith(".cc")
                    || lower.endsWith(".cpp") || lower.endsWith(".hpp") || lower.endsWith(".cxx");
        }

        final class FileViewHolder extends RecyclerView.ViewHolder {
            final ManageJavaItemHsBinding binding;
            FileViewHolder(ManageJavaItemHsBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        ioExecutor.shutdown();
    }
}
