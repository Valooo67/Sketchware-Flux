package pro.sketchware.project;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.besome.sketch.beans.ProjectFileBean;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import mod.hey.studios.code.SrcCodeEditor;
import mod.hilal.saif.activities.android_manifest.AndroidManifestInjection;
import pro.sketchware.R;
import pro.sketchware.utility.FileUtil;

/**
 * Project-scoped file explorer.
 *
 * The Project view exposes Sketchware's editable source-of-truth under .sketchware/data.
 * Android view exposes the generated Android project tree and is refreshed by the normal build.
 */
public class ProjectExplorerActivity extends BaseAppCompatActivity {
    private static final int MENU_PROJECT_VIEW = 1;
    private static final int MENU_ANDROID_VIEW = 2;
    private static final int MENU_NEW_FILE = 3;
    private static final int MENU_NEW_FOLDER = 4;
    private static final int MENU_SEARCH = 5;
    private static final int MENU_PASTE = 6;
    private static final int MENU_MANIFEST = 7;
    private static final int MENU_SELECT_ALL = 8;
    private static final int MENU_COPY_SELECTED = 9;
    private static final int MENU_MOVE_SELECTED = 10;
    private static final int MENU_DELETE_SELECTED = 11;
    private static final int MENU_CLEAR_SELECTION = 12;
    private static final int MENU_BUILD_OVERRIDES = 13;

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final List<File> entries = new ArrayList<>();

    private String projectId;
    private File projectRoot;
    private File androidRoot;
    private File activeRoot;
    private File currentDirectory;
    private boolean androidView;
    private boolean selectionMode;
    private final LinkedHashMap<String, File> selectedEntries = new LinkedHashMap<>();
    private final List<PendingFile> pendingFiles = new ArrayList<>();

    private MaterialToolbar toolbar;
    private RecyclerView recyclerView;
    private TextView emptyView;
    private TextView pathView;
    private FileAdapter adapter;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        projectId = getIntent().getStringExtra("sc_id");
        if (projectId == null || !projectId.matches("[A-Za-z0-9_-]+")) {
            finish();
            return;
        }

        projectRoot = new File(FileUtil.getExternalStorageDir(),
                ".sketchware/data/" + projectId);
        androidRoot = new File(FileUtil.getExternalStorageDir(),
                ".sketchware/mysc/" + projectId);
        activeRoot = projectRoot;
        currentDirectory = projectRoot;

        setContentView(createContentView());
        updateToolbar();
        refreshDirectory();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (selectionMode) clearSelection();
                else navigateBack();
            }
        });
    }

    private View createContentView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));

        toolbar = new MaterialToolbar(this);
        toolbar.setTitle(R.string.project_explorer_title);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> {
            if (selectionMode) clearSelection();
            else navigateBack();
        });
        root.addView(toolbar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56)));
        createToolbarMenu();

        recyclerView = new RecyclerView(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setClipToPadding(false);
        recyclerView.setPadding(0, dp(4), 0, dp(8));
        adapter = new FileAdapter();
        recyclerView.setAdapter(adapter);
        root.addView(recyclerView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        emptyView = new TextView(this);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setText(R.string.project_explorer_empty);
        emptyView.setVisibility(View.GONE);
        root.addView(emptyView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));

        pathView = new TextView(this);
        pathView.setTextSize(11);
        pathView.setSingleLine(true);
        pathView.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        pathView.setPadding(dp(16), dp(8), dp(16), dp(8));
        root.addView(pathView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(36)));
        return root;
    }

    private void createToolbarMenu() {
        Menu menu = toolbar.getMenu();
        menu.clear();

        menu.add(Menu.NONE, MENU_PROJECT_VIEW, Menu.NONE, R.string.project_explorer_view_project);
        menu.add(Menu.NONE, MENU_ANDROID_VIEW, Menu.NONE, R.string.project_explorer_view_android);
        menu.add(Menu.NONE, MENU_NEW_FILE, Menu.NONE, R.string.project_explorer_new_file);
        menu.add(Menu.NONE, MENU_NEW_FOLDER, Menu.NONE, R.string.project_explorer_new_folder);
        menu.add(Menu.NONE, MENU_SEARCH, Menu.NONE, R.string.project_explorer_search);
        menu.add(Menu.NONE, MENU_PASTE, Menu.NONE, R.string.project_explorer_paste)
                .setEnabled(!pendingFiles.isEmpty());
        menu.add(Menu.NONE, MENU_MANIFEST, Menu.NONE, R.string.project_explorer_manifest);
        menu.add(Menu.NONE, MENU_BUILD_OVERRIDES, Menu.NONE, R.string.project_explorer_build_overrides);
        if (selectionMode) {
            menu.add(Menu.NONE, MENU_SELECT_ALL, Menu.NONE, R.string.project_explorer_select_all);
            menu.add(Menu.NONE, MENU_COPY_SELECTED, Menu.NONE, R.string.project_explorer_copy_selected);
            menu.add(Menu.NONE, MENU_MOVE_SELECTED, Menu.NONE, R.string.project_explorer_move_selected);
            menu.add(Menu.NONE, MENU_DELETE_SELECTED, Menu.NONE, R.string.project_explorer_delete_selected);
            menu.add(Menu.NONE, MENU_CLEAR_SELECTION, Menu.NONE, R.string.project_explorer_clear_selection);
        }

        for (int i = 0; i < menu.size(); i++) {
            menu.getItem(i).setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        }

        toolbar.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case MENU_PROJECT_VIEW:
                    switchRoot(false);
                    return true;
                case MENU_ANDROID_VIEW:
                    switchRoot(true);
                    return true;
                case MENU_NEW_FILE:
                    showCreateDialog(false);
                    return true;
                case MENU_NEW_FOLDER:
                    showCreateDialog(true);
                    return true;
                case MENU_SEARCH:
                    showSearchDialog();
                    return true;
                case MENU_PASTE:
                    pastePendingFile();
                    return true;
                case MENU_MANIFEST:
                    openManifestManager();
                    return true;
                case MENU_BUILD_OVERRIDES:
                    openBuildOverrides();
                    return true;
                case MENU_SELECT_ALL:
                    selectAllVisible();
                    return true;
                case MENU_COPY_SELECTED:
                    queueSelectedOperation(false);
                    return true;
                case MENU_MOVE_SELECTED:
                    queueSelectedOperation(true);
                    return true;
                case MENU_DELETE_SELECTED:
                    confirmDeleteSelected();
                    return true;
                case MENU_CLEAR_SELECTION:
                    clearSelection();
                    return true;
                default:
                    return false;
            }
        });
    }

    private void switchRoot(boolean useAndroidView) {
        File nextRoot = useAndroidView ? androidRoot : projectRoot;
        if (useAndroidView && !nextRoot.isDirectory()) {
            new MaterialAlertDialogBuilder(this)
                    .setMessage(R.string.project_explorer_android_unavailable)
                    .setPositiveButton(R.string.common_word_ok, null)
                    .show();
            return;
        }
        clearSelection();
        androidView = useAndroidView;
        activeRoot = nextRoot;
        currentDirectory = nextRoot;
        updateToolbar();
        refreshDirectory();
    }

    private void updateToolbar() {
        toolbar.setTitle(R.string.project_explorer_title);
        String mode = androidView
                ? getString(R.string.project_explorer_view_android)
                : getString(R.string.project_explorer_view_project);
        String relative = relativePath(currentDirectory, activeRoot);
        String subtitle = relative.isEmpty() ? mode : mode + " / " + relative;
        if (!selectedEntries.isEmpty()) {
            subtitle += " · " + getString(R.string.project_explorer_selected_count, selectedEntries.size());
        }
        toolbar.setSubtitle(subtitle);
        if (pathView != null) pathView.setText(currentDirectory.getAbsolutePath());
        MenuItem paste = toolbar.getMenu().findItem(MENU_PASTE);
        if (paste != null) paste.setEnabled(!pendingFiles.isEmpty());
    }

    private void refreshDirectory() {
        final File target = currentDirectory;
        ioExecutor.execute(() -> {
            File[] listed = target.listFiles();
            List<File> result = new ArrayList<>();
            if (listed != null) {
                Collections.addAll(result, listed);
                result.sort(Comparator
                        .comparing((File file) -> !file.isDirectory())
                        .thenComparing(file -> file.getName().toLowerCase(Locale.ROOT)));
            }
            runOnUiThread(() -> {
                if (isFinishing() || !target.equals(currentDirectory)) return;
                entries.clear();
                entries.addAll(result);
                adapter.notifyDataSetChanged();
                emptyView.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
                recyclerView.setVisibility(entries.isEmpty() ? View.GONE : View.VISIBLE);
                updateToolbar();
            });
        });
    }

    private void navigateBack() {
        if (currentDirectory != null && !currentDirectory.equals(activeRoot)) {
            File parent = currentDirectory.getParentFile();
            if (parent != null && isInsideRoot(parent, activeRoot)) {
                currentDirectory = parent;
                updateToolbar();
                refreshDirectory();
                return;
            }
        }
        finish();
    }

    private void openEntry(File file) {
        if (!isSafeTreeEntry(file, activeRoot)) {
            showMessage(getString(R.string.project_explorer_path_invalid));
            return;
        }
        if (file.isDirectory()) {
            currentDirectory = file;
            updateToolbar();
            refreshDirectory();
            return;
        }
        if (!file.isFile()) return;

        if (isBinaryFile(file)) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(file.getName())
                    .setMessage(getString(R.string.project_explorer_binary_info,
                            Formatter.formatFileSize(ProjectExplorerActivity.this, file.length()), file.getAbsolutePath()))
                    .setPositiveButton(R.string.common_word_ok, null)
                    .setNeutralButton(R.string.common_word_copy, (dialog, which) -> {
                        android.content.ClipData clip = android.content.ClipData.newPlainText(
                                "File path", file.getAbsolutePath());
                        android.content.ClipboardManager clipboard =
                                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        if (clipboard != null) clipboard.setPrimaryClip(clip);
                    })
                    .show();
            return;
        }

        if (androidView && "AndroidManifest.xml".equals(file.getName())) {
            new MaterialAlertDialogBuilder(this)
                    .setMessage(R.string.project_explorer_manifest_use_manager)
                    .setNegativeButton(R.string.common_word_cancel, null)
                    .setPositiveButton(R.string.project_explorer_open, (dialog, which) -> openManifestManager())
                    .show();
            return;
        }
        if (androidView) {
            new MaterialAlertDialogBuilder(this)
                    .setMessage(R.string.project_explorer_generated_warning)
                    .setNegativeButton(R.string.common_word_cancel, null)
                    .setPositiveButton(R.string.project_explorer_open_anyway,
                            (dialog, which) -> openTextFile(file))
                    .show();
            return;
        }
        openTextFile(file);
    }

    private void openTextFile(File file) {
        Intent intent = new Intent(this, SrcCodeEditor.class);
        intent.putExtra("sc_id", projectId);
        intent.putExtra("title", file.getName());
        intent.putExtra("content", file.getAbsolutePath());
        String lower = file.getName().toLowerCase(Locale.ROOT);
        if (lower.endsWith(".xml")) intent.putExtra("xml", true);
        if (lower.endsWith(".java")) intent.putExtra("java", true);
        if (file.equals(ManifestOverrideManager.getOverrideFile(projectId))) {
            intent.putExtra("raw_manifest_override", true);
        }
        startActivity(intent);
    }

    private boolean isBinaryFile(File file) {
        String name = file.getName().toLowerCase(Locale.ROOT);
        String[] binaryExtensions = {
                ".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp", ".ico",
                ".zip", ".jar", ".aar", ".so", ".a", ".apk", ".dex", ".ttf",
                ".otf", ".woff", ".woff2", ".mp3", ".wav", ".ogg", ".mp4",
                ".webm", ".pdf", ".bin", ".class"
        };
        for (String extension : binaryExtensions) {
            if (name.endsWith(extension)) return true;
        }
        return false;
    }

    private void showCreateDialog(boolean directory) {
        TextInputEditText input = new TextInputEditText(this);
        input.setSingleLine(true);
        input.setHint(R.string.project_explorer_name_hint);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);

        new MaterialAlertDialogBuilder(this)
                .setTitle(directory ? R.string.project_explorer_new_folder : R.string.project_explorer_new_file)
                .setView(input)
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.common_word_create, (dialog, which) -> {
                    String name = input.getText() == null ? "" : input.getText().toString().trim();
                    if (!isSafeName(name)) {
                        showMessage(getString(R.string.project_explorer_invalid_name));
                        return;
                    }
                    File target = new File(currentDirectory, name);
                    if (!isSafeTreeEntry(currentDirectory, activeRoot)
                            || !isInsideRoot(target, activeRoot) || target.exists()) {
                        showMessage(getString(R.string.project_explorer_file_create_failed));
                        return;
                    }
                    boolean created;
                    try {
                        created = directory ? target.mkdirs() : target.createNewFile();
                    } catch (Exception e) {
                        created = false;
                    }
                    if (!created) {
                        showMessage(getString(R.string.project_explorer_file_create_failed));
                    } else {
                        refreshDirectory();
                        if (!directory) openEntry(target);
                    }
                })
                .show();
    }

    private void showRenameDialog(File source) {
        TextInputEditText input = new TextInputEditText(this);
        input.setSingleLine(true);
        input.setText(source.getName());
        input.setSelectAllOnFocus(true);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_explorer_rename)
                .setView(input)
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.common_word_save, (dialog, which) -> {
                    if (!isSafeTreeEntry(source, activeRoot)) {
                        showMessage(getString(R.string.project_explorer_path_invalid));
                        return;
                    }
                    String name = input.getText() == null ? "" : input.getText().toString().trim();
                    if (!isSafeName(name)) {
                        showMessage(getString(R.string.project_explorer_invalid_name));
                        return;
                    }
                    File destination = new File(source.getParentFile(), name);
                    if (destination.exists() || !isInsideRoot(destination, activeRoot)) {
                        showMessage(getString(R.string.project_explorer_file_create_failed));
                        return;
                    }
                    if (!source.renameTo(destination)) {
                        showMessage(getString(R.string.project_explorer_file_create_failed));
                    } else {
                        clearSelection();
                        refreshDirectory();
                    }
                })
                .show();
    }

    private void confirmDelete(File source) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_explorer_delete)
                .setMessage(getString(R.string.project_explorer_delete_confirm, source.getName()))
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.common_word_delete, (dialog, which) -> {
                    if (!deleteRecursively(source, activeRoot)) {
                        showMessage(getString(R.string.project_explorer_file_create_failed));
                    }
                    clearSelection();
                    refreshDirectory();
                })
                .show();
    }

    private void toggleSelection(File file) {
        if (!isSafeTreeEntry(file, activeRoot)) return;
        String key = file.getAbsolutePath();
        if (selectedEntries.containsKey(key)) selectedEntries.remove(key);
        else selectedEntries.put(key, file);
        selectionMode = !selectedEntries.isEmpty();
        adapter.notifyDataSetChanged();
        createToolbarMenu();
        updateToolbar();
    }

    private void selectAllVisible() {
        for (File file : entries) {
            if (isSafeTreeEntry(file, activeRoot)) {
                selectedEntries.put(file.getAbsolutePath(), file);
            }
        }
        selectionMode = !selectedEntries.isEmpty();
        adapter.notifyDataSetChanged();
        createToolbarMenu();
        updateToolbar();
    }

    private void clearSelection() {
        selectedEntries.clear();
        selectionMode = false;
        if (adapter != null) adapter.notifyDataSetChanged();
        if (toolbar != null) {
            createToolbarMenu();
            updateToolbar();
        }
    }

    private void confirmDeleteSelected() {
        if (selectedEntries.isEmpty()) return;
        int count = selectedEntries.size();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_explorer_delete_selected)
                .setMessage(getString(R.string.project_explorer_delete_selected_confirm, count))
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.common_word_delete, (dialog, which) -> {
                    List<File> selected = new ArrayList<>(selectedEntries.values());
                    boolean success = true;
                    for (File file : selected) {
                        if (file.exists() && !deleteRecursively(file, activeRoot)) {
                            success = false;
                            break;
                        }
                    }
                    clearSelection();
                    refreshDirectory();
                    if (!success) showMessage(getString(R.string.project_explorer_file_operation_failed,
                            "One or more selected items could not be deleted."));
                })
                .show();
    }

    private void queueFileOperation(File source, boolean move) {
        if (!isSafeTreeEntry(source, activeRoot)) {
            showMessage(getString(R.string.project_explorer_path_invalid));
            return;
        }
        pendingFiles.add(new PendingFile(source, move, activeRoot));
        createToolbarMenu();
        updateToolbar();
        showMessage(getString(move
                ? R.string.project_explorer_move_queued
                : R.string.project_explorer_copy_queued, source.getName()));
    }

    private void queueSelectedOperation(boolean move) {
        if (selectedEntries.isEmpty()) return;
        List<File> selected = new ArrayList<>(selectedEntries.values());
        selected.sort(Comparator.comparingInt(file -> file.getAbsolutePath().length()));
        List<File> queued = new ArrayList<>();
        int queuedCount = 0;
        for (File file : selected) {
            if (!isSafeTreeEntry(file, activeRoot)) continue;
            boolean coveredByParent = false;
            for (File parent : queued) {
                if (parent.isDirectory() && isInsideRoot(file, parent)) {
                    coveredByParent = true;
                    break;
                }
            }
            if (!coveredByParent) {
                pendingFiles.add(new PendingFile(file, move, activeRoot));
                queued.add(file);
                queuedCount++;
            }
        }
        clearSelection();
        if (queuedCount > 0) {
            showMessage(getString(R.string.project_explorer_queue_count, queuedCount,
                    getString(move ? R.string.project_explorer_move : R.string.project_explorer_copy)));
        }
        createToolbarMenu();
        updateToolbar();
    }

    private void pastePendingFile() {
        if (pendingFiles.isEmpty()) return;
        PendingFile pending = pendingFiles.get(0);
        File source = pending.source;
        if (!source.exists() || !isSafeTreeEntry(source, pending.sourceRoot)) {
            pendingFiles.remove(0);
            createToolbarMenu();
            updateToolbar();
            showMessage(getString(R.string.project_explorer_source_missing));
            if (!pendingFiles.isEmpty()) pastePendingFile();
            return;
        }
        File destination = new File(currentDirectory, source.getName());
        if (destination.equals(source)) {
            pendingFiles.remove(0);
            createToolbarMenu();
            updateToolbar();
            showMessage(getString(R.string.project_explorer_same_folder));
            if (!pendingFiles.isEmpty()) pastePendingFile();
            return;
        }
        if (source.isDirectory() && isInsideRoot(currentDirectory, source)) {
            pendingFiles.remove(0);
            createToolbarMenu();
            updateToolbar();
            showMessage(getString(R.string.project_explorer_move_into_child));
            if (!pendingFiles.isEmpty()) pastePendingFile();
            return;
        }
        if (destination.exists()) {
            new MaterialAlertDialogBuilder(this)
                    .setMessage(getString(R.string.project_explorer_replace_confirm, destination.getName()))
                    .setNegativeButton(R.string.common_word_cancel, null)
                    .setPositiveButton(R.string.common_word_overwrite, (dialog, which) ->
                            performPaste(source, destination, pending))
                    .show();
        } else {
            performPaste(source, destination, pending);
        }
    }

    private void performPaste(File source, File destination, PendingFile pending) {
        File destinationParent = destination.getParentFile();
        String token = Long.toHexString(System.nanoTime());
        File staging = destinationParent == null ? null
                : new File(destinationParent, ".flux-staging-" + token);
        File destinationBackup = destinationParent == null ? null
                : new File(destinationParent, ".flux-backup-" + token);
        File sourceBackup = source.getParentFile() == null ? null
                : new File(source.getParentFile(), ".flux-moving-" + token);

        boolean destinationBackedUp = false;
        boolean destinationInstalled = false;
        boolean sourceBackedUp = false;

        // Phase 1: stage and atomically install. Until the source is moved, all originals
        // remain available and rollback can restore both sides without data loss.
        try {
            if (staging == null || destinationBackup == null || sourceBackup == null) {
                throw new IllegalStateException("Could not resolve a file operation path.");
            }

            copyRecursively(source, staging, pending.sourceRoot, activeRoot);

            if (destination.exists()) {
                if (!destination.renameTo(destinationBackup)) {
                    throw new IllegalStateException("Could not preserve the existing destination.");
                }
                destinationBackedUp = true;
            }

            if (!staging.renameTo(destination)) {
                throw new IllegalStateException("Could not install the copied file.");
            }
            destinationInstalled = true;

            if (pending.move) {
                if (!source.renameTo(sourceBackup)) {
                    throw new IllegalStateException("Could not move the source file.");
                }
                sourceBackedUp = true;
            }
        } catch (Exception e) {
            if (sourceBackedUp && sourceBackup.exists() && !sourceBackup.renameTo(source)) {
                showMessage(getString(R.string.project_explorer_recovery_failed, sourceBackup.getAbsolutePath()));
                return;
            }
            if (destinationInstalled && destination.exists()) {
                deleteRecursively(destination, activeRoot);
            }
            if (destinationBackedUp && destinationBackup.exists()
                    && !destinationBackup.renameTo(destination)) {
                showMessage(getString(R.string.project_explorer_recovery_failed, destinationBackup.getAbsolutePath()));
                return;
            }
            if (staging != null && staging.exists()) deleteRecursively(staging, activeRoot);
            showMessage(getString(R.string.project_explorer_file_operation_failed, e.getMessage()));
            return;
        }

        // Phase 2: the operation is committed. Backup cleanup is best effort; never roll
        // back after one of the backups has already been deleted.
        boolean cleanupSucceeded = true;
        if (destinationBackedUp && destinationBackup.exists()) {
            cleanupSucceeded &= deleteRecursively(destinationBackup, activeRoot);
        }
        if (sourceBackedUp && sourceBackup.exists()) {
            cleanupSucceeded &= deleteRecursively(sourceBackup, pending.sourceRoot);
        }
        if (staging != null && staging.exists()) {
            cleanupSucceeded &= deleteRecursively(staging, activeRoot);
        }

        if (!pendingFiles.isEmpty() && pendingFiles.get(0) == pending) pendingFiles.remove(0);
        createToolbarMenu();
        updateToolbar();
        refreshDirectory();
        if (!cleanupSucceeded) {
            showMessage(getString(R.string.project_explorer_cleanup_warning,
                    destinationBackup.getAbsolutePath(), sourceBackup.getAbsolutePath()));
        }
        if (!pendingFiles.isEmpty()) pastePendingFile();
    }

    private void showSearchDialog() {
        TextInputEditText input = new TextInputEditText(this);
        input.setSingleLine(true);
        input.setHint(R.string.project_explorer_search_hint);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_explorer_search_title)
                .setView(input)
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.project_explorer_search, (dialog, which) -> {
                    String query = input.getText() == null ? "" : input.getText().toString().trim();
                    if (query.isEmpty()) return;
                    searchProject(query);
                })
                .show();
    }

    private void searchProject(String query) {
        final File searchRoot = activeRoot;
        ioExecutor.execute(() -> {
            List<File> matches = new ArrayList<>();
            findMatches(searchRoot, query.toLowerCase(Locale.ROOT), matches, 150, searchRoot);
            runOnUiThread(() -> {
                if (isFinishing()) return;
                if (matches.isEmpty()) {
                    showMessage(getString(R.string.project_explorer_no_results));
                    return;
                }
                String[] labels = new String[matches.size()];
                for (int i = 0; i < matches.size(); i++) {
                    labels[i] = relativePath(matches.get(i), searchRoot);
                }
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.project_explorer_search_results)
                        .setItems(labels, (dialog, which) -> {
                            File selected = matches.get(which);
                            File parent = selected.getParentFile();
                            if (parent != null) {
                                currentDirectory = parent;
                                updateToolbar();
                                refreshDirectory();
                                openEntry(selected);
                            }
                        })
                        .setPositiveButton(R.string.common_word_close, null)
                        .show();
            });
        });
    }

    private void findMatches(File directory, String query, List<File> matches, int limit, File searchRoot) {
        if (directory == null || matches.size() >= limit || !isSafeTreeEntry(directory, searchRoot)) return;
        File[] children = directory.listFiles();
        if (children == null) return;
        for (File child : children) {
            if (matches.size() >= limit) return;
            if (!isSafeTreeEntry(child, searchRoot)) continue;
            if (child.getName().toLowerCase(Locale.ROOT).contains(query)) {
                matches.add(child);
            } else if (child.isFile() && isSearchableText(child) && containsText(child, query)) {
                matches.add(child);
            }
            if (child.isDirectory()) findMatches(child, query, matches, limit, searchRoot);
        }
    }

    private boolean isSearchableText(File file) {
        return file.isFile() && file.length() <= 1024L * 1024L && !isBinaryFile(file);
    }

    private boolean containsText(File file, String query) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            int lines = 0;
            while ((line = reader.readLine()) != null && lines++ < 20000) {
                if (line.toLowerCase(Locale.ROOT).contains(query)) return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private void openManifestManager() {
        Intent intent = new Intent(this, AndroidManifestInjection.class);
        intent.putExtra("sc_id", projectId);
        intent.putExtra("file_name", ProjectFileBean.DEFAULT_JAVA_NAME);
        startActivity(intent);
    }

    private void openBuildOverrides() {
        File overrideRoot = ProjectBuildOverrides.getOverrideRoot(projectId);
        if (!overrideRoot.isDirectory() && !overrideRoot.mkdirs()) {
            showMessage(getString(R.string.project_explorer_file_create_failed));
            return;
        }

        File readme = new File(overrideRoot, "README.md");
        if (!readme.exists()) {
            String guide = getString(R.string.project_explorer_build_overrides_readme);
            try {
                FileUtil.writeFile(readme.getAbsolutePath(), guide);
            } catch (Exception e) {
                showMessage(getString(R.string.project_explorer_file_operation_failed, e.getMessage()));
                return;
            }
        }

        clearSelection();
        androidView = false;
        activeRoot = projectRoot;
        currentDirectory = overrideRoot;
        updateToolbar();
        refreshDirectory();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_explorer_build_overrides)
                .setMessage(R.string.project_explorer_build_overrides_info)
                .setPositiveButton(R.string.common_word_ok, null)
                .show();
    }

    private boolean isSafeName(String name) {
        return name != null && !name.isEmpty() && !name.equals(".") && !name.equals("..")
                && name.indexOf('/') < 0 && name.indexOf('\\') < 0
                && name.indexOf('\n') < 0 && name.indexOf('\r') < 0;
    }

    private boolean isInsideRoot(File file, File root) {
        try {
            String base = root.getCanonicalPath();
            String path = file.getCanonicalPath();
            return path.equals(base) || path.startsWith(base + File.separator);
        } catch (Exception e) {
            return false;
        }
    }

    private String relativePath(File file, File root) {
        try {
            String base = root.getCanonicalPath();
            String path = file.getCanonicalPath();
            if (path.equals(base)) return "";
            if (path.startsWith(base + File.separator)) {
                return path.substring(base.length() + 1);
            }
        } catch (Exception ignored) {
        }
        return file.getAbsolutePath();
    }

    private void showMessage(String message) {
        if (isFinishing()) return;
        new MaterialAlertDialogBuilder(this)
                .setMessage(message)
                .setPositiveButton(R.string.common_word_ok, null)
                .show();
    }

    private boolean deleteRecursively(File file, File allowedRoot) {
        if (file == null || !file.exists()) return true;
        if (!isSafeTreeEntry(file, allowedRoot)) return false;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (!deleteRecursively(child, allowedRoot)) return false;
                }
            }
        }
        return file.delete();
    }

    private void copyRecursively(File source, File destination, File sourceRoot, File destinationRoot) throws Exception {
        if (!isSafeTreeEntry(source, sourceRoot) || !isInsideRoot(destination, destinationRoot)) {
            throw new SecurityException("A file operation attempted to leave the project directory.");
        }
        if (source.isDirectory()) {
            if (!destination.exists() && !destination.mkdirs()) {
                throw new IllegalStateException("Could not create " + destination.getName());
            }
            File[] children = source.listFiles();
            if (children != null) {
                for (File child : children) {
                    copyRecursively(child, new File(destination, child.getName()), sourceRoot, destinationRoot);
                }
            }
            return;
        }
        File parent = destination.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("Could not create destination folder");
        }
        try (FileInputStream input = new FileInputStream(source);
             FileOutputStream output = new FileOutputStream(destination)) {
            byte[] buffer = new byte[16 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            output.flush();
        }
    }

    /**
     * Canonical-path equality rejects symlinked entries as well as paths that escape the
     * selected project root. Every recursive operation re-checks its children.
     */
    private boolean isSafeTreeEntry(File file, File allowedRoot) {
        try {
            String canonical = file.getCanonicalPath();
            String absolute = file.getAbsolutePath();
            String root = allowedRoot.getCanonicalPath();
            return canonical.equals(absolute)
                    && (canonical.equals(root) || canonical.startsWith(root + File.separator));
        } catch (Exception e) {
            return false;
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        ioExecutor.shutdownNow();
        super.onDestroy();
    }

    private final class FileAdapter extends RecyclerView.Adapter<FileAdapter.EntryHolder> {
        @NonNull
        @Override
        public EntryHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
            LinearLayout row = new LinearLayout(ProjectExplorerActivity.this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), dp(10), dp(16), dp(10));
            row.setMinimumHeight(dp(58));
            row.setBackgroundResource(android.R.drawable.list_selector_background);

            TextView title = new TextView(ProjectExplorerActivity.this);
            title.setTextSize(15);
            title.setSingleLine(true);
            row.addView(title, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            TextView detail = new TextView(ProjectExplorerActivity.this);
            detail.setTextSize(11);
            detail.setAlpha(0.7f);
            row.addView(detail, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            return new EntryHolder(row, title, detail);
        }

        @Override
        public void onBindViewHolder(@NonNull EntryHolder holder, int position) {
            File file = entries.get(position);
            boolean selected = selectedEntries.containsKey(file.getAbsolutePath());
            holder.title.setText((selected ? "☑  " : (file.isDirectory() ? "📁  " : "📄  ")) + file.getName());
            holder.detail.setText(file.isDirectory()
                    ? getString(R.string.project_explorer_folder)
                    : Formatter.formatFileSize(ProjectExplorerActivity.this, file.length()));
            holder.itemView.setOnClickListener(v -> {
                if (selectionMode) toggleSelection(file);
                else openEntry(file);
            });
            holder.itemView.setOnLongClickListener(v -> {
                showContextMenu(holder.itemView, file);
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return entries.size();
        }

        final class EntryHolder extends RecyclerView.ViewHolder {
            final TextView title;
            final TextView detail;

            EntryHolder(@NonNull View itemView, TextView title, TextView detail) {
                super(itemView);
                this.title = title;
                this.detail = detail;
            }
        }
    }

    private void showContextMenu(View anchor, File file) {
        if (!isSafeTreeEntry(file, activeRoot)) {
            showMessage(getString(R.string.project_explorer_path_invalid));
            return;
        }
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(Menu.NONE, 1, Menu.NONE, R.string.project_explorer_rename);
        popup.getMenu().add(Menu.NONE, 2, Menu.NONE, R.string.project_explorer_copy);
        popup.getMenu().add(Menu.NONE, 3, Menu.NONE, R.string.project_explorer_move);
        popup.getMenu().add(Menu.NONE, 4, Menu.NONE, R.string.project_explorer_delete);
        popup.getMenu().add(Menu.NONE, 5, Menu.NONE,
                selectedEntries.containsKey(file.getAbsolutePath())
                        ? R.string.project_explorer_deselect
                        : R.string.project_explorer_select);
        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    showRenameDialog(file);
                    return true;
                case 2:
                    queueFileOperation(file, false);
                    return true;
                case 3:
                    queueFileOperation(file, true);
                    return true;
                case 4:
                    confirmDelete(file);
                    return true;
                case 5:
                    toggleSelection(file);
                    return true;
                default:
                    return false;
            }
        });
        popup.show();
    }

    private static final class PendingFile {
        final File source;
        final boolean move;
        final File sourceRoot;

        PendingFile(File source, boolean move, File sourceRoot) {
            this.source = source;
            this.move = move;
            this.sourceRoot = sourceRoot;
        }
    }
}