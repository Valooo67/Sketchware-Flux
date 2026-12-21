package pro.sketchware.activities.visualeditor;

import android.content.Intent;
import android.content.ClipData;
import android.os.Build;
import android.graphics.Color;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.util.Log;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.io.File;
import java.util.HashMap;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.besome.sketch.beans.EventBean;
import com.besome.sketch.beans.HistoryViewBean;
import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.beans.ProjectResourceBean;
import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.PropertyActivity;
import com.besome.sketch.editor.manage.ViewSelectorActivity;
import com.besome.sketch.editor.view.ViewPane;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import pro.sketchware.managers.inject.InjectRootLayoutManager;
import pro.sketchware.R;

import mod.bobur.VectorDrawableLoader;

import a.a.a.cC;
import a.a.a.jC;
import a.a.a.wq;

/**
 * Project-backed hierarchy editor.
 *
 * The hierarchy is read from Sketchware's ViewBean model and mutations are
 * persisted through the active project data manager. A DialogFragment is an
 * ordinary project layout file and can be selected with the existing screen
 * selector, so its children are edited in their actual XML layout.
 */
public class FluxHierarchyActivity extends AppCompatActivity {
    private static final String ROOT_ID = "root";
    private static final String[] ADDABLE_TYPES = {
            "LinearLayout", "RelativeLayout", "ScrollView", "HorizontalScrollView", "RadioGroup",
            "TextView", "Button", "EditText", "ImageView", "WebView", "ProgressBar",
            "ListView", "Spinner", "CheckBox", "Switch", "SeekBar", "CalendarView",
            "AdView", "MapView", "RadioButton", "RatingBar", "VideoView", "SearchView",
            "AutoCompleteTextView", "MultiAutoCompleteTextView", "GridView", "AnalogClock",
            "DatePicker", "TimePicker", "DigitalClock", "TabLayout", "ViewPager",
            "BottomNavigationView", "BadgeView", "PatternLockView", "WaveSideBar",
            "CardView", "CollapsingToolbarLayout", "TextInputLayout", "SwipeRefreshLayout",
            "MaterialButton", "SignInButton", "CircleImageView", "LottieAnimationView",
            "YoutubePlayerView", "OTPView", "CodeView", "RecyclerView"
    };

    private String projectId;
    private ProjectFileBean projectFile;
    private ViewBean selected;
    private LinearLayout treeContent;
    private LinearLayout inspectorContent;
    private LinearLayout previewContent;
    private TextView fileTitle;
    private TextView selectionSummary;
    private final Set<String> collapsed = new HashSet<>();
    private boolean dirty;
    private MaterialButton undoButton;
    private MaterialButton redoButton;
    private final HashMap<String, Integer> previewIds = new HashMap<>();

    private final ActivityResultLauncher<Intent> fileSelector =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    ProjectFileBean chosen = result.getData().getParcelableExtra("project_file");
                    if (chosen != null) {
                        boolean fileChanged = projectFile == null
                                || !projectFile.getXmlName().equals(chosen.getXmlName());
                        projectFile = chosen;
                        selected = null;
                        collapsed.clear();
                        dirty |= fileChanged;
                        refreshAll();
                    }
                }
            });

    private final ActivityResultLauncher<Intent> propertiesLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    String updatedId = result.getData() == null
                            ? null : result.getData().getStringExtra("view_id");
                    if (updatedId != null) {
                        selected = find(updatedId);
                    } else if (selected != null) {
                        selected = find(selected.id);
                    }
                    dirty = true;
                    refreshAll();
                }
            });

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        String selectedId = null;
        if (state == null) {
            projectId = getIntent().getStringExtra("sc_id");
            projectFile = getIntent().getParcelableExtra("project_file");
        } else {
            projectId = state.getString("sc_id");
            projectFile = state.getParcelable("project_file");
            selectedId = state.getString("selected_id");
            dirty = state.getBoolean("dirty", false);
            ArrayList<String> savedCollapsed = state.getStringArrayList("collapsed_ids");
            if (savedCollapsed != null) collapsed.addAll(savedCollapsed);
        }
        if (projectId == null || projectId.isEmpty() || projectFile == null) {
            finish();
            return;
        }
        buildScreen();
        selected = find(selectedId);
        refreshAll();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private TextView label(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private MaterialButton action(String value) {
        MaterialButton button = new MaterialButton(this);
        button.setText(value);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setMinHeight(dp(40));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        return button;
    }

    private void buildScreen() {
        LinearLayout root = column();
        root.setBackgroundColor(0xfff3f5f9);
        setContentView(root);

        LinearLayout toolbar = row();
        toolbar.setPadding(dp(10), dp(4), dp(10), dp(4));
        TextView back = label("‹", 32, 0xff202936);
        toolbar.addView(back, new LinearLayout.LayoutParams(dp(36), dp(48)));
        back.setOnClickListener(v -> finishEditor());

        fileTitle = label("", 15, 0xff202936);
        toolbar.addView(fileTitle, new LinearLayout.LayoutParams(0, dp(48), 1));
        MaterialButton chooseFile = action("Layout ▾");
        toolbar.addView(chooseFile, new LinearLayout.LayoutParams(-2, dp(40)));
        chooseFile.setOnClickListener(v -> openFileSelector());
        root.addView(toolbar, new LinearLayout.LayoutParams(-1, dp(56)));

        LinearLayout commands = row();
        commands.setPadding(dp(8), dp(3), dp(8), dp(7));
        MaterialButton add = action("+ Add");
        MaterialButton properties = action("Properties");
        MaterialButton logic = action("Logic");
        commands.addView(add, new LinearLayout.LayoutParams(0, dp(42), 1));
        commands.addView(properties, new LinearLayout.LayoutParams(0, dp(42), 1));
        commands.addView(logic, new LinearLayout.LayoutParams(0, dp(42), 1));
        add.setOnClickListener(v -> showAddTypes());
        properties.setOnClickListener(v -> openProperties());
        logic.setOnClickListener(v -> openLogic());
        root.addView(commands, new LinearLayout.LayoutParams(-1, dp(50)));

        LinearLayout historyCommands = row();
        historyCommands.setPadding(dp(8), 0, dp(8), dp(5));
        undoButton = action("Undo");
        redoButton = action("Redo");
        historyCommands.addView(undoButton, new LinearLayout.LayoutParams(0, dp(36), 1));
        historyCommands.addView(redoButton, new LinearLayout.LayoutParams(0, dp(36), 1));
        root.addView(historyCommands, new LinearLayout.LayoutParams(-1, dp(40)));
        undoButton.setOnClickListener(v -> applyHistory(false));
        redoButton.setOnClickListener(v -> applyHistory(true));

        LinearLayout workspace = row();
        root.addView(workspace, new LinearLayout.LayoutParams(-1, 0, 1));

        MaterialCardView treeCard = new MaterialCardView(this);
        treeCard.setRadius(dp(14));
        treeCard.setCardElevation(dp(1));
        treeCard.setCardBackgroundColor(Color.WHITE);
        LinearLayout treePanel = column();
        treePanel.setPadding(dp(7), dp(5), dp(7), dp(8));
        treePanel.addView(label("Hierarchy", 13, 0xff202936), new LinearLayout.LayoutParams(-1, dp(34)));
        ScrollView treeScroll = new ScrollView(this);
        treeScroll.setFillViewport(true);
        treeContent = column();
        treeScroll.addView(treeContent);
        treePanel.addView(treeScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        treeCard.addView(treePanel);
        LinearLayout.LayoutParams treeParams = new LinearLayout.LayoutParams(dp(142), -1);
        treeParams.setMargins(dp(7), dp(3), dp(4), dp(7));
        workspace.addView(treeCard, treeParams);

        LinearLayout right = column();
        workspace.addView(right, new LinearLayout.LayoutParams(0, -1, 1));

        MaterialCardView previewCard = new MaterialCardView(this);
        previewCard.setRadius(dp(14));
        previewCard.setCardElevation(dp(1));
        previewCard.setCardBackgroundColor(Color.WHITE);
        LinearLayout previewPanel = column();
        previewPanel.setPadding(dp(9), dp(5), dp(9), dp(8));
        LinearLayout previewHeader = row();
        previewHeader.addView(label("Interactive preview", 13, 0xff202936),
                new LinearLayout.LayoutParams(0, dp(34), 1));
        TextView refreshPreview = label("↻", 20, 0xff202936);
        refreshPreview.setGravity(Gravity.CENTER);
        previewHeader.addView(refreshPreview, new LinearLayout.LayoutParams(dp(32), dp(34)));
        refreshPreview.setOnClickListener(v -> renderPreview());
        previewPanel.addView(previewHeader);
        ScrollView previewScroll = new ScrollView(this);
        previewScroll.setFillViewport(true);
        previewContent = column();
        previewContent.setPadding(dp(7), dp(7), dp(7), dp(7));
        previewScroll.addView(previewContent);
        previewPanel.addView(previewScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        previewCard.addView(previewPanel);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1, 0, 1);
        previewParams.setMargins(dp(4), dp(3), dp(7), dp(4));
        right.addView(previewCard, previewParams);

        MaterialCardView inspectorCard = new MaterialCardView(this);
        inspectorCard.setRadius(dp(14));
        inspectorCard.setCardElevation(dp(1));
        inspectorCard.setCardBackgroundColor(Color.WHITE);
        LinearLayout inspector = column();
        inspector.setPadding(dp(9), dp(5), dp(9), dp(7));
        selectionSummary = label("Nothing selected", 12, 0xff202936);
        inspector.addView(selectionSummary, new LinearLayout.LayoutParams(-1, dp(32)));
        inspectorContent = column();
        inspector.addView(inspectorContent);
        inspectorCard.addView(inspector);
        LinearLayout.LayoutParams inspectorParams = new LinearLayout.LayoutParams(-1, -2);
        inspectorParams.setMargins(dp(4), dp(4), dp(7), dp(7));
        right.addView(inspectorCard, inspectorParams);
    }

    private ArrayList<ViewBean> views() {
        ArrayList<ViewBean> result = jC.a(projectId).d(projectFile.getXmlName());
        return result == null ? new ArrayList<>() : result;
    }

    private ViewBean find(String id) {
        if (id == null || ROOT_ID.equals(id)) return null;
        for (ViewBean bean : views()) if (id.equals(bean.id)) return bean;
        return null;
    }

    private List<ViewBean> childrenOf(String parentId) {
        ArrayList<ViewBean> result = new ArrayList<>();
        for (ViewBean bean : views()) {
            if (parentId.equals(bean.parent)) result.add(bean);
        }
        Collections.sort(result, Comparator.comparingInt(a -> a.index));
        return result;
    }

    private boolean isContainer(ViewBean bean) {
        return bean != null && bean.getClassInfo() != null && bean.getClassInfo().a("ViewGroup");
    }

    private void refreshAll() {
        fileTitle.setText(projectFile.getXmlName() +
                (projectFile.fileName.endsWith("_dialog_fragment") ? "  •  Dialog" : ""));
        refreshTree();
        refreshInspector();
        renderPreview();
        refreshHistoryButtons();
    }

    private void refreshTree() {
        treeContent.removeAllViews();
        treeContent.setOnDragListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.DragEvent.ACTION_DRAG_STARTED:
                    return true;
                case android.view.DragEvent.ACTION_DRAG_ENTERED:
                    treeContent.setBackgroundColor(0xffe2edff);
                    return true;
                case android.view.DragEvent.ACTION_DRAG_EXITED:
                case android.view.DragEvent.ACTION_DRAG_ENDED:
                    treeContent.setBackgroundColor(Color.TRANSPARENT);
                    return true;
                case android.view.DragEvent.ACTION_DROP:
                    treeContent.setBackgroundColor(Color.TRANSPARENT);
                    Object payload = event.getLocalState();
                    if (payload instanceof String) moveBeanToRoot(find((String) payload));
                    return true;
                default:
                    return true;
            }
        });
        List<ViewBean> roots = childrenOf(ROOT_ID);
        if (roots.isEmpty()) {
            TextView empty = label("No elements yet\nTap + Add", 12, 0xff667085);
            empty.setPadding(dp(5), dp(8), dp(5), dp(8));
            treeContent.addView(empty);
            return;
        }
        for (ViewBean bean : roots) addTreeRows(bean, 0);
    }

    private void addTreeRows(ViewBean bean, int depth) {
        LinearLayout item = row();
        item.setPadding(dp(3 + depth * 11), 0, dp(2), 0);
        item.setBackgroundColor(bean == selected ? 0xffe6f0ff : Color.TRANSPARENT);

        TextView name = label(displayName(bean), 11,
                bean == selected ? 0xff145ca8 : 0xff303b49);
        name.setMaxLines(2);
        item.addView(name, new LinearLayout.LayoutParams(0, dp(38), 1));

        TextView expand = label(isContainer(bean)
                ? (collapsed.contains(bean.id) ? "▸" : "▾") : "·", 15, 0xff667085);
        expand.setGravity(Gravity.CENTER);
        item.addView(expand, new LinearLayout.LayoutParams(dp(25), dp(38)));
        TextView drag = label("⠿", 18, 0xff667085);
        drag.setGravity(Gravity.CENTER);
        item.addView(drag, new LinearLayout.LayoutParams(dp(28), dp(38)));

        treeContent.addView(item, new LinearLayout.LayoutParams(-1, -2));
        item.setOnClickListener(v -> {
            selected = bean;
            refreshTree();
            refreshInspector();
        });
        expand.setOnClickListener(v -> {
            if (isContainer(bean)) {
                if (!collapsed.add(bean.id)) collapsed.remove(bean.id);
                refreshTree();
            }
        });
        drag.setOnLongClickListener(v -> startTreeDrag(item, bean));
        item.setOnDragListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.DragEvent.ACTION_DRAG_STARTED:
                    return isContainer(bean);
                case android.view.DragEvent.ACTION_DRAG_ENTERED:
                    item.setBackgroundColor(0xffd8e9ff);
                    return true;
                case android.view.DragEvent.ACTION_DRAG_EXITED:
                    item.setBackgroundColor(bean == selected ? 0xffe6f0ff : Color.TRANSPARENT);
                    return true;
                case android.view.DragEvent.ACTION_DROP:
                    item.setBackgroundColor(bean == selected ? 0xffe6f0ff : Color.TRANSPARENT);
                    Object payload = event.getLocalState();
                    if (payload instanceof String) {
                        moveBeanToParent(find((String) payload), bean);
                    }
                    return true;
                case android.view.DragEvent.ACTION_DRAG_ENDED:
                    item.setBackgroundColor(bean == selected ? 0xffe6f0ff : Color.TRANSPARENT);
                    return true;
                default:
                    return true;
            }
        });

        if (isContainer(bean) && !collapsed.contains(bean.id)) {
            for (ViewBean child : childrenOf(bean.id)) addTreeRows(child, depth + 1);
        }
    }

    private boolean startTreeDrag(View sourceView, ViewBean bean) {
        ClipData data = ClipData.newPlainText("flux-view-id", bean.id);
        View.DragShadowBuilder shadow = new View.DragShadowBuilder(sourceView);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return sourceView.startDragAndDrop(data, shadow, bean.id, 0);
        }
        //noinspection deprecation
        return sourceView.startDrag(data, shadow, bean.id, 0);
    }

    private void moveBeanToParent(ViewBean moving, ViewBean parent) {
        if (moving == null || parent == null || !isContainer(parent)) return;
        if (moving.id.equals(parent.id) || descendantIds(moving.id).contains(parent.id)) return;
        String oldParent = moving.parent == null ? ROOT_ID : moving.parent;
        if (oldParent.equals(parent.id)) {
            selected = moving;
            return;
        }
        moving.preParent = moving.parent;
        moving.preParentType = moving.parentType;
        moving.preIndex = moving.index;
        moving.parent = parent.id;
        moving.parentType = parent.type;
        moving.index = childrenOf(parent.id).size();
        moving.clearClassInfo();
        normalizeIndexes(oldParent);
        cC.c(projectId).b(projectFile.getXmlName(), moving);
        selected = moving;
        saveModel();
        refreshAll();
    }

    private void moveBeanToRoot(ViewBean moving) {
        if (moving == null) return;
        String oldParent = moving.parent == null ? ROOT_ID : moving.parent;
        if (ROOT_ID.equals(oldParent)) return;
        moving.preParent = moving.parent;
        moving.preParentType = moving.parentType;
        moving.preIndex = moving.index;
        moving.parent = ROOT_ID;
        moving.parentType = rootParentType();
        moving.index = childrenOf(ROOT_ID).size();
        moving.clearClassInfo();
        normalizeIndexes(oldParent);
        cC.c(projectId).b(projectFile.getXmlName(), moving);
        selected = moving;
        saveModel();
        refreshAll();
    }

    private String displayName(ViewBean bean) {
        String type = bean.convert == null || bean.convert.isEmpty()
                ? ViewBean.getViewTypeName(bean.type) : simpleName(bean.convert);
        return type + "  ·  " + bean.id;
    }

    private String simpleName(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot + 1) : name;
    }

    private void refreshInspector() {
        inspectorContent.removeAllViews();
        if (selected == null) {
            selectionSummary.setText("Nothing selected");
            TextView hint = label("Select a container to add children inside it. Use Layout ▾ to open a Dialog Fragment layout.", 11, 0xff667085);
            inspectorContent.addView(hint);
            return;
        }
        selectionSummary.setText(displayName(selected));
        String value = selected.text == null ? "" : selected.text.text;
        if (value == null || value.isEmpty()) value = selected.text == null ? "" : selected.text.hint;

        TextView details = label("ID: " + selected.id + "    Parent: " +
                (selected.parent == null ? ROOT_ID : selected.parent), 10, 0xff667085);
        inspectorContent.addView(details, new LinearLayout.LayoutParams(-1, dp(25)));

        LinearLayout actions = row();
        MaterialButton up = action("↑");
        MaterialButton down = action("↓");
        MaterialButton nest = action("Nest");
        MaterialButton outdent = action("Outdent");
        MaterialButton delete = action("Delete");
        actions.addView(up, new LinearLayout.LayoutParams(0, dp(38), 1));
        actions.addView(down, new LinearLayout.LayoutParams(0, dp(38), 1));
        actions.addView(nest, new LinearLayout.LayoutParams(0, dp(38), 1));
        actions.addView(outdent, new LinearLayout.LayoutParams(0, dp(38), 1));
        actions.addView(delete, new LinearLayout.LayoutParams(0, dp(38), 1));
        inspectorContent.addView(actions);
        up.setOnClickListener(v -> moveSibling(-1));
        down.setOnClickListener(v -> moveSibling(1));
        nest.setOnClickListener(v -> chooseParent());
        outdent.setOnClickListener(v -> outdentSelected());
        delete.setOnClickListener(v -> confirmDelete());

        if (value != null && !value.isEmpty()) {
            TextView content = label("Content: " + value, 11, 0xff475467);
            content.setMaxLines(2);
            inspectorContent.addView(content, new LinearLayout.LayoutParams(-1, dp(26)));
        }
        TextView tip = label(isContainer(selected)
                ? "Container: + Add inserts new elements inside it."
                : "Leaf element: select a container before adding nested content.", 10, 0xff667085);
        tip.setMaxLines(2);
        inspectorContent.addView(tip);
    }

    private void showAddTypes() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(isContainer(selected) ? "Add child element" : "Add element")
                .setItems(ADDABLE_TYPES, (dialog, which) -> addElement(ADDABLE_TYPES[which]))
                .show();
    }

    private void addElement(String className) {
        // ViewBean stores HorizontalScrollView as HScrollView (type 2).
        int type = "HorizontalScrollView".equals(className)
                ? ViewBean.VIEW_TYPE_LAYOUT_HSCROLLVIEW
                : ViewBean.getViewTypeByTypeName(className);
        if (type < 0 || (type == ViewBean.VIEW_TYPE_LAYOUT_LINEAR
                && !"LinearLayout".equals(className))) {
            new MaterialAlertDialogBuilder(this)
                    .setMessage("This component type is not supported by the current Android layout renderer: " + className)
                    .setPositiveButton("OK", null).show();
            return;
        }
        String prefix = wq.b(type);
        if (prefix == null || prefix.isEmpty()) prefix = className.toLowerCase();
        Set<String> used = new HashSet<>();
        for (ViewBean bean : views()) used.add(bean.id);
        int suffix = 1;
        String id = prefix + suffix;
        while (used.contains(id)) id = prefix + (++suffix);

        String parentId = ROOT_ID;
        int parentType = rootParentType();
        if (isContainer(selected)) {
            parentId = selected.id;
            parentType = selected.type;
        }

        ViewBean bean = new ViewBean(id, type);
        bean.name = id;
        bean.convert = className;
        bean.parent = parentId;
        bean.parentType = parentType;
        bean.index = childrenOf(parentId).size();
        bean.layout.width = isContainer(bean) ? -1 : -2;
        bean.layout.height = -2;
        if ("LinearLayout".equals(className) || "RadioGroup".equals(className)) {
            bean.layout.orientation = 1;
        }
        if ("TextView".equals(className)) bean.text.text = "Text";
        if ("Button".equals(className) || "MaterialButton".equals(className)) bean.text.text = "Button";
        if ("EditText".equals(className) || "AutoCompleteTextView".equals(className)
                || "MultiAutoCompleteTextView".equals(className)) bean.text.hint = "Enter text";
        if ("ImageView".equals(className) || "CircleImageView".equals(className)) {
            bean.image.resName = "default_image";
        }
        if ("CheckBox".equals(className) || "RadioButton".equals(className)
                || "Switch".equals(className)) bean.text.text = className;

        cC.c(projectId).a(projectFile.getXmlName(), bean);
        jC.a(projectId).a(projectFile.getXmlName(), bean);
        if (("Button".equals(className) || "MaterialButton".equals(className))
                && projectFile.fileType == ProjectFileBean.PROJECT_FILE_TYPE_ACTIVITY) {
            jC.a(projectId).a(projectFile.getJavaName(), EventBean.EVENT_TYPE_VIEW, bean.type, bean.id, "onClick");
        }
        jC.a(projectId).k();
        selected = bean;
        dirty = true;
        refreshAll();
    }

    private int rootParentType() {
        return new InjectRootLayoutManager(projectId).toBean(projectFile.getXmlName()).type;
    }

    private void moveSibling(int direction) {
        if (selected == null) return;
        String parent = selected.parent == null ? ROOT_ID : selected.parent;
        List<ViewBean> siblings = childrenOf(parent);
        int index = siblings.indexOf(selected);
        int target = index + direction;
        if (index < 0 || target < 0 || target >= siblings.size()) return;
        ViewBean other = siblings.get(target);

        selected.preParent = selected.parent;
        selected.preParentType = selected.parentType;
        selected.preIndex = selected.index;

        int old = selected.index;
        selected.index = other.index;
        other.index = old;
        normalizeIndexes(parent);
        cC.c(projectId).b(projectFile.getXmlName(), selected);
        saveModel();
        refreshAll();
    }

    private void chooseParent() {
        if (selected == null) return;
        ArrayList<ViewBean> candidates = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();
        Set<String> descendants = descendantIds(selected.id);
        for (ViewBean bean : views()) {
            if (bean != selected && isContainer(bean) && !descendants.contains(bean.id)) {
                candidates.add(bean);
                names.add(displayName(bean));
            }
        }
        if (candidates.isEmpty()) {
            new MaterialAlertDialogBuilder(this)
                    .setMessage("There are no other containers in this layout. Add a LinearLayout first.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        new MaterialAlertDialogBuilder(this).setTitle("Move into container")
                .setItems(names.toArray(new String[0]), (dialog, which) -> moveInto(candidates.get(which)))
                .show();
    }

    private Set<String> descendantIds(String parentId) {
        Set<String> result = new HashSet<>();
        collectDescendants(parentId, result);
        return result;
    }

    private void collectDescendants(String parentId, Set<String> output) {
        for (ViewBean child : childrenOf(parentId)) {
            if (output.add(child.id)) collectDescendants(child.id, output);
        }
    }

    private void moveInto(ViewBean parent) {
        moveBeanToParent(selected, parent);
    }

    private void outdentSelected() {
        if (selected == null || selected.parent == null || ROOT_ID.equals(selected.parent)) return;
        ViewBean oldParent = find(selected.parent);
        if (oldParent == null) return;
        String newParentId = oldParent.parent == null ? ROOT_ID : oldParent.parent;
        ViewBean newParent = find(newParentId);
        int newParentType = ROOT_ID.equals(newParentId) || newParent == null
                ? rootParentType() : newParent.type;
        selected.preParent = selected.parent;
        selected.preParentType = selected.parentType;
        selected.preIndex = selected.index;
        selected.parent = newParentId;
        selected.parentType = newParentType;
        selected.index = childrenOf(newParentId).size();
        normalizeIndexes(oldParent.id);
        selected.clearClassInfo();
        cC.c(projectId).b(projectFile.getXmlName(), selected);
        saveModel();
        refreshAll();
    }

    private void normalizeIndexes(String parentId) {
        List<ViewBean> siblings = childrenOf(parentId);
        for (int i = 0; i < siblings.size(); i++) siblings.get(i).index = i;
    }

    private void insertBeanAtSavedPosition(ViewBean bean, String parentId,
                                           int parentType, int savedIndex) {
        if (bean == null) return;
        String oldParentId = bean.parent == null ? ROOT_ID : bean.parent;
        ArrayList<ViewBean> siblings = new ArrayList<>(childrenOf(parentId));
        siblings.remove(bean);
        int targetIndex = Math.max(0, Math.min(savedIndex, siblings.size()));
        siblings.add(targetIndex, bean);
        bean.parent = parentId;
        bean.parentType = parentType;
        for (int i = 0; i < siblings.size(); i++) {
            siblings.get(i).index = i;
        }
        if (!oldParentId.equals(parentId)) {
            normalizeIndexes(oldParentId);
        }
        bean.clearClassInfo();
    }

    private void addBeanAtSavedPosition(ViewBean snapshot) {
        if (snapshot == null) return;
        jC.a(projectId).a(projectFile.getXmlName(), snapshot);
        ViewBean stored = find(snapshot.id);
        String parentId = snapshot.parent == null ? ROOT_ID : snapshot.parent;
        int parentType = snapshot.parentType < 0
                ? rootParentType() : snapshot.parentType;
        insertBeanAtSavedPosition(stored, parentId, parentType, snapshot.index);
    }

    private void removeBeanSnapshots(ArrayList<ViewBean> snapshots) {
        if (snapshots == null) return;
        Set<String> parentsToNormalize = new HashSet<>();
        for (ViewBean snapshot : snapshots) {
            parentsToNormalize.add(snapshot.parent == null ? ROOT_ID : snapshot.parent);
        }
        for (int i = snapshots.size() - 1; i >= 0; i--) {
            jC.a(projectId).a(projectFile, snapshots.get(i));
        }
        for (String parentId : parentsToNormalize) {
            normalizeIndexes(parentId);
        }
    }

    private void confirmDelete() {
        if (selected == null) return;
        String id = selected.id;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete " + displayName(selected) + "?")
                .setMessage("All nested children will also be removed from this layout.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> deleteSubtree(id))
                .show();
    }

    private void deleteSubtree(String id) {
        ViewBean target = find(id);
        if (target == null) return;
        String oldParent = target.parent == null ? ROOT_ID : target.parent;
        List<ViewBean> remove = new ArrayList<>();
        collectForRemoval(id, remove);

        // Record the same native remove action as the original visual editor.
        cC.c(projectId).b(projectFile.getXmlName(), new ArrayList<>(remove));
        for (int i = remove.size() - 1; i >= 0; i--) {
            jC.a(projectId).a(projectFile, remove.get(i));
        }
        normalizeIndexes(oldParent);
        selected = null;
        jC.a(projectId).k();
        dirty = true;
        refreshAll();
    }

    private void collectForRemoval(String id, List<ViewBean> output) {
        ViewBean bean = find(id);
        if (bean == null) return;
        output.add(bean);
        for (ViewBean child : childrenOf(id)) collectForRemoval(child.id, output);
    }

    private void openProperties() {
        if (selected == null) return;
        ViewBean propertyBean = selected.clone();
        propertyBean.preId = selected.id;
        propertyBean.preParent = selected.parent;
        propertyBean.preParentType = selected.parentType;
        propertyBean.preIndex = selected.index;
        Intent intent = new Intent(this, PropertyActivity.class);
        intent.putExtra("sc_id", projectId);
        intent.putExtra("project_file", projectFile);
        intent.putExtra("bean", propertyBean);
        propertiesLauncher.launch(intent);
    }

    private void openLogic() {
        if (selected == null) return;
        if (projectFile.getJavaName() == null || projectFile.getJavaName().isEmpty()) {
            new MaterialAlertDialogBuilder(this).setMessage("This layout is not linked to an Activity logic file.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        Intent intent = new Intent(this, FluxNodeGraphActivity.class);
        intent.putExtra("sc_id", projectId);
        intent.putExtra("view_id", selected.id);
        intent.putExtra("project_file", projectFile);
        startActivity(intent);
    }

    private void openFileSelector() {
        Intent intent = new Intent(this, ViewSelectorActivity.class);
        intent.putExtra("sc_id", projectId);
        intent.putExtra("current_xml", projectFile.getXmlName());
        intent.putExtra("is_custom_view", projectFile.fileType == ProjectFileBean.PROJECT_FILE_TYPE_CUSTOM_VIEW
                || projectFile.fileType == ProjectFileBean.PROJECT_FILE_TYPE_DRAWER);
        fileSelector.launch(intent);
    }

    private void saveModel() {
        jC.a(projectId).k();
        dirty = true;
        refreshHistoryButtons();
    }

    private void refreshHistoryButtons() {
        if (undoButton == null || redoButton == null || projectId == null || projectFile == null) return;
        cC history = cC.c(projectId);
        String key = projectFile.getXmlName();
        undoButton.setEnabled(history.g(key));
        redoButton.setEnabled(history.f(key));
    }

    private void applyHistory(boolean redo) {
        String selectedId = selected == null ? null : selected.id;
        String key = projectFile.getXmlName();
        HistoryViewBean history = redo
                ? cC.c(projectId).h(key)
                : cC.c(projectId).i(key);
        if (history == null) {
            refreshHistoryButtons();
            return;
        }

        int actionType = history.getActionType();
        if (actionType == HistoryViewBean.ACTION_TYPE_ADD) {
            if (redo) {
                for (ViewBean bean : history.getAddedData()) {
                    addBeanAtSavedPosition(bean);
                }
            } else {
                removeBeanSnapshots(history.getAddedData());
            }
        } else if (actionType == HistoryViewBean.ACTION_TYPE_UPDATE) {
            ViewBean previous = history.getPrevUpdateData();
            ViewBean current = history.getCurrentUpdateData();
            if (redo) {
                if (!previous.id.equals(current.id)) current.preId = previous.id;
                if ("_fab".equals(current.id)) {
                    jC.a(projectId).h(key).copy(current);
                } else {
                    ViewBean stored = jC.a(projectId).c(key, previous.id);
                    if (stored != null) stored.copy(current);
                }
            } else {
                if (!previous.id.equals(current.id)) previous.preId = current.id;
                if ("_fab".equals(current.id)) {
                    jC.a(projectId).h(key).copy(previous);
                } else {
                    ViewBean stored = jC.a(projectId).c(key, current.id);
                    if (stored != null) stored.copy(previous);
                }
            }
        } else if (actionType == HistoryViewBean.ACTION_TYPE_REMOVE) {
            if (redo) {
                removeBeanSnapshots(history.getRemovedData());
            } else {
                for (ViewBean bean : history.getRemovedData()) {
                    addBeanAtSavedPosition(bean);
                }
            }
        } else if (actionType == HistoryViewBean.ACTION_TYPE_MOVE) {
            ViewBean snapshot = history.getMovedData();
            ViewBean stored = jC.a(projectId).c(key, snapshot.id);
            if (stored != null) {
                if (redo) {
                    String destination = snapshot.parent == null ? ROOT_ID : snapshot.parent;
                    int destinationType = snapshot.parentType < 0
                            ? rootParentType() : snapshot.parentType;
                    insertBeanAtSavedPosition(stored, destination, destinationType, snapshot.index);
                } else {
                    String destination = snapshot.preParent == null ? ROOT_ID : snapshot.preParent;
                    int destinationType = snapshot.preParentType < 0
                            ? rootParentType() : snapshot.preParentType;
                    insertBeanAtSavedPosition(stored, destination, destinationType, snapshot.preIndex);
                }
            }
        } else if (actionType == HistoryViewBean.ACTION_TYPE_OVERRIDE) {
            if (redo) {
                jC.a(projectId).c.put(key, history.getAddedData());
            } else {
                jC.a(projectId).c.put(key, history.getRemovedData());
            }
        }

        jC.a(projectId).k();
        dirty = true;
        selected = selectedId == null ? null : find(selectedId);
        refreshAll();
    }

    private void finishEditor() {
        Intent data = new Intent();
        data.putExtra("project_file", projectFile);
        setResult(dirty ? RESULT_OK : RESULT_CANCELED, data);
        finish();
    }

    @Override
    public void onBackPressed() {
        finishEditor();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        outState.putString("sc_id", projectId);
        outState.putParcelable("project_file", projectFile);
        outState.putString("selected_id", selected == null ? null : selected.id);
        outState.putBoolean("dirty", dirty);
        outState.putStringArrayList("collapsed_ids", new ArrayList<>(collapsed));
        super.onSaveInstanceState(outState);
    }

    private void renderPreview() {
        previewContent.removeAllViews();
        try {
            renderNativePreview();
            return;
        } catch (RuntimeException previewError) {
            Log.w("FluxHierarchy", "Native ViewPane preview failed; using safe fallback", previewError);
        }
        renderFallbackPreview();
    }

    /**
     * Uses Sketchware's own ItemView renderer for an accurate project-backed preview:
     * themes, actual widget classes, resource images, custom widgets and layout rules.
     */
    private void renderNativePreview() {
        ViewPane pane = new ViewPane(this);
        pane.initialize(projectId, true);
        pane.setResourceManager(jC.d(projectId));
        com.besome.sketch.design.DesignActivity.sc_id = projectId;
        pane.updateRootLayout(projectId, projectFile.getXmlName());

        ArrayList<ViewBean> projectBeans = new ArrayList<>();
        HashMap<String, ViewBean> byId = new HashMap<>();
        for (ViewBean original : views()) {
            ViewBean copy = original.clone();
            if (copy.parent == null || copy.parent.isEmpty()) copy.parent = ROOT_ID;
            projectBeans.add(copy);
            byId.put(copy.id, copy);
        }

        final int actualRootType =
                new InjectRootLayoutManager(projectId).toBean(projectFile.getXmlName()).type;
        for (ViewBean bean : projectBeans) {
            if (!ROOT_ID.equals(bean.parent) && !byId.containsKey(bean.parent)) {
                bean.parent = ROOT_ID;
                bean.parentType = actualRootType;
            }
        }

        projectBeans.sort((left, right) -> {
            int depthCompare = Integer.compare(previewDepth(left, byId), previewDepth(right, byId));
            if (depthCompare != 0) return depthCompare;
            String leftParent = left.parent == null ? ROOT_ID : left.parent;
            String rightParent = right.parent == null ? ROOT_ID : right.parent;
            int parentCompare = leftParent.compareTo(rightParent);
            if (parentCompare != 0) return parentCompare;
            return Integer.compare(left.index, right.index);
        });

        HashMap<String, Integer> nextIndex = new HashMap<>();
        HashSet<String> added = new HashSet<>();
        for (ViewBean bean : projectBeans) {
            String parent = bean.parent == null ? ROOT_ID : bean.parent;
            if (!ROOT_ID.equals(parent) && !added.contains(parent)) {
                bean.parent = ROOT_ID;
                bean.parentType = actualRootType;
                parent = ROOT_ID;
            }
            bean.index = nextIndex.getOrDefault(parent, 0);
            nextIndex.put(parent, bean.index + 1);
            View item = pane.createItemView(bean);
            pane.addViewAndUpdateIndex(item);
            added.add(bean.id);
        }

        boolean dialogLayout = projectFile.fileName.endsWith("_dialog_fragment");
        boolean bottomDialog = projectFile.fileName.endsWith("_bottomdialog_fragment");
        if (projectBeans.isEmpty()) {
            TextView empty = label("This layout is empty. Add components from the hierarchy editor.", 12, 0xff667085);
            empty.setPadding(dp(10), dp(12), dp(10), dp(12));
            previewContent.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        }

        if (dialogLayout || bottomDialog) {
            FrameLayout stage = new FrameLayout(this);
            stage.setBackgroundColor(0xffbcc4d0);
            TextView underlying = label("Underlying Activity", 12, 0xff657184);
            underlying.setGravity(Gravity.CENTER);
            stage.addView(underlying, new FrameLayout.LayoutParams(-1, -1));
            View scrim = new View(this);
            scrim.setBackgroundColor(0x66000000);
            stage.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

            MaterialCardView dialogSurface = new MaterialCardView(this);
            dialogSurface.setRadius(dp(22));
            dialogSurface.setCardElevation(dp(18));
            dialogSurface.setCardBackgroundColor(Color.WHITE);
            LinearLayout content = column();
            content.setPadding(dp(12), dp(12), dp(12), dp(12));
            if (bottomDialog) {
                View handle = new View(this);
                android.graphics.drawable.GradientDrawable pill =
                        new android.graphics.drawable.GradientDrawable();
                pill.setColor(0xffc7cbd3);
                pill.setCornerRadius(dp(8));
                handle.setBackground(pill);
                LinearLayout.LayoutParams handleParams =
                        new LinearLayout.LayoutParams(dp(34), dp(5));
                handleParams.gravity = Gravity.CENTER_HORIZONTAL;
                handleParams.bottomMargin = dp(10);
                content.addView(handle, handleParams);
            }
            content.addView(pane, new LinearLayout.LayoutParams(-1, dp(330)));
            dialogSurface.addView(content, new FrameLayout.LayoutParams(-1, -2));
            FrameLayout.LayoutParams dialogParams =
                    new FrameLayout.LayoutParams(-1, -2,
                            bottomDialog ? Gravity.BOTTOM : Gravity.CENTER);
            dialogParams.setMargins(dp(18), dp(18), dp(18), dp(18));
            stage.addView(dialogSurface, dialogParams);
            previewContent.addView(stage, new LinearLayout.LayoutParams(-1, dp(410)));
        } else {
            previewContent.addView(pane, new LinearLayout.LayoutParams(-1, dp(520)));
        }
    }

    private int previewDepth(ViewBean bean, HashMap<String, ViewBean> byId) {
        int depth = 0;
        String parent = bean.parent;
        HashSet<String> visited = new HashSet<>();
        while (parent != null && !ROOT_ID.equals(parent) && visited.add(parent)) {
            ViewBean parentBean = byId.get(parent);
            if (parentBean == null) break;
            depth++;
            parent = parentBean.parent;
        }
        return depth;
    }

    private void renderFallbackPreview() {
        previewContent.removeAllViews();
        previewIds.clear();
        previewIds.put(ROOT_ID, View.generateViewId());
        for (ViewBean bean : views()) {
            previewIds.put(bean.id, View.generateViewId());
        }

        ViewBean rootBean = new InjectRootLayoutManager(projectId).toBean(projectFile.getXmlName());
        View renderedRoot = createPreviewNode(rootBean);
        if (childrenOf(ROOT_ID).isEmpty() && renderedRoot instanceof ViewGroup) {
            TextView empty = label("Your layout is empty. Add a component to start.", 12, 0xff667085);
            empty.setPadding(dp(10), dp(12), dp(10), dp(12));
            ((ViewGroup) renderedRoot).addView(empty, new ViewGroup.LayoutParams(-1, -2));
        }

        boolean dialogLayout = projectFile.fileName.endsWith("_dialog_fragment");
        boolean bottomDialog = projectFile.fileName.endsWith("_bottomdialog_fragment");
        if (dialogLayout || bottomDialog) {
            FrameLayout stage = new FrameLayout(this);
            stage.setBackgroundColor(0xffbcc4d0);
            TextView underlying = label("Underlying Activity", 12, 0xff657184);
            underlying.setGravity(Gravity.CENTER);
            stage.addView(underlying, new FrameLayout.LayoutParams(-1, -1));
            View scrim = new View(this);
            scrim.setBackgroundColor(0x66000000);
            stage.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

            MaterialCardView dialogSurface = new MaterialCardView(this);
            dialogSurface.setRadius(dp(22));
            dialogSurface.setCardElevation(dp(18));
            dialogSurface.setCardBackgroundColor(Color.WHITE);
            LinearLayout dialogContent = column();
            dialogContent.setPadding(dp(15), dp(12), dp(15), dp(15));
            if (bottomDialog) {
                View handle = new View(this);
                android.graphics.drawable.GradientDrawable pill =
                        new android.graphics.drawable.GradientDrawable();
                pill.setColor(0xffc7cbd3);
                pill.setCornerRadius(dp(8));
                handle.setBackground(pill);
                LinearLayout.LayoutParams handleParams =
                        new LinearLayout.LayoutParams(dp(34), dp(5));
                handleParams.gravity = Gravity.CENTER_HORIZONTAL;
                handleParams.bottomMargin = dp(10);
                dialogContent.addView(handle, handleParams);
            }
            dialogContent.addView(renderedRoot, new LinearLayout.LayoutParams(-1, -2));
            dialogSurface.addView(dialogContent,
                    new FrameLayout.LayoutParams(-1, -2));
            FrameLayout.LayoutParams dialogParams =
                    new FrameLayout.LayoutParams(-1, -2,
                            bottomDialog ? Gravity.BOTTOM : Gravity.CENTER);
            dialogParams.setMargins(dp(18), dp(18), dp(18), dp(18));
            stage.addView(dialogSurface, dialogParams);
            previewContent.addView(stage,
                    new LinearLayout.LayoutParams(-1, dp(410)));
        } else {
            previewContent.addView(renderedRoot,
                    new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private View createPreviewNode(ViewBean bean) {
        String type = bean.convert == null || bean.convert.isEmpty()
                ? ViewBean.getViewTypeName(bean.type) : simpleName(bean.convert);
        View view;
        switch (type) {
            case "LinearLayout":
            case "RadioGroup": {
                LinearLayout layout = type.equals("RadioGroup")
                        ? new android.widget.RadioGroup(this) : column();
                layout.setOrientation(bean.layout.orientation == 0
                        ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
                layout.setPadding(dp(8), dp(6), dp(8), dp(6));
                layout.setBackgroundColor(0xfff0f3f8);
                view = layout;
                break;
            }
            case "FrameLayout":
                view = new FrameLayout(this);
                break;
            case "CardView":
            case "MaterialCardView":
            case "CollapsingToolbarLayout":
            case "TextInputLayout":
            case "SwipeRefreshLayout":
            case "BottomNavigationView": {
                LinearLayout wrapper = column();
                wrapper.setPadding(dp(8), dp(6), dp(8), dp(6));
                wrapper.setBackgroundColor(0xfff0f3f8);
                view = wrapper;
                break;
            }
            case "RelativeLayout": {
                RelativeLayout layout = new RelativeLayout(this);
                layout.setPadding(dp(8), dp(6), dp(8), dp(6));
                layout.setBackgroundColor(0xfff0f3f8);
                view = layout;
                break;
            }
            case "ScrollView":
                view = new ScrollView(this);
                break;
            case "HorizontalScrollView":
                view = new HorizontalScrollView(this);
                break;
            case "Button":
            case "MaterialButton": {
                MaterialButton button = new MaterialButton(this);
                button.setText(textValue(bean, "Button"));
                button.setAllCaps(false);
                view = button;
                break;
            }
            case "EditText":
            case "TextInputEditText": {
                TextInputEditText editText = new TextInputEditText(this);
                editText.setHint(bean.text.hint);
                editText.setText(bean.text.text);
                view = editText;
                break;
            }
            case "RadioButton": {
                android.widget.RadioButton radio = new android.widget.RadioButton(this);
                radio.setText(textValue(bean, "Option"));
                radio.setChecked(bean.checked != 0);
                view = radio;
                break;
            }
            case "RatingBar":
                view = new android.widget.RatingBar(this);
                break;
            case "Spinner":
                view = new android.widget.Spinner(this);
                break;
            case "ListView":
                view = new android.widget.ListView(this);
                break;
            case "GridView":
                view = new android.widget.GridView(this);
                break;
            case "RecyclerView":
                view = new androidx.recyclerview.widget.RecyclerView(this);
                break;
            case "ViewPager":
                view = new androidx.viewpager.widget.ViewPager(this);
                break;
            case "SearchView":
                view = new android.widget.SearchView(this);
                break;
            case "VideoView":
                view = new android.widget.VideoView(this);
                break;
            case "WebView":
                view = new android.webkit.WebView(this);
                break;
            case "DatePicker":
                view = new android.widget.DatePicker(this);
                break;
            case "TimePicker":
                view = new android.widget.TimePicker(this);
                break;
            case "CalendarView":
                view = new android.widget.CalendarView(this);
                break;
            case "AnalogClock":
                view = new android.widget.AnalogClock(this);
                break;
            case "DigitalClock":
                view = new android.widget.DigitalClock(this);
                break;
            case "AdView":
            case "MapView":
            case "SignInButton":
            case "YoutubePlayerView":
            case "WaveSideBar":
            case "PatternLockView":
            case "CodeView":
            case "LottieAnimationView":
            case "OTPView":
            case "MaterialSwitch":
            case "AutoCompleteTextView":
            case "MultiAutoCompleteTextView": {
                TextView fallback = label(type, 12, 0xff283344);
                fallback.setPadding(dp(8), dp(6), dp(8), dp(6));
                view = fallback;
                break;
            }
            case "ImageView":
            case "CircleImageView": {
                ImageView image = new ImageView(this);
                image.setAdjustViewBounds(true);
                image.setMinimumHeight(dp(42));
                loadProjectImage(bean, image);
                try {
                    image.setScaleType(ImageView.ScaleType.valueOf(bean.image.scaleType));
                } catch (Exception ignored) {
                    image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                }
                view = image;
                break;
            }
            case "Switch": {
                Switch toggle = new Switch(this);
                toggle.setText(textValue(bean, "Switch"));
                toggle.setChecked(bean.checked != 0);
                view = toggle;
                break;
            }
            case "CheckBox": {
                CheckBox check = new CheckBox(this);
                check.setText(textValue(bean, "Checkbox"));
                check.setChecked(bean.checked != 0);
                view = check;
                break;
            }
            case "SeekBar":
                view = new SeekBar(this);
                break;
            case "ProgressBar":
                view = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                break;
            case "TabLayout": {
                TabLayout tabs = new TabLayout(this);
                tabs.addTab(tabs.newTab().setText("Tab 1"));
                tabs.addTab(tabs.newTab().setText("Tab 2"));
                view = tabs;
                break;
            }
            default:
                if (isContainer(bean)) {
                    LinearLayout fallback = column();
                    fallback.setPadding(dp(8), dp(6), dp(8), dp(6));
                    fallback.setBackgroundColor(0xfff0f3f8);
                    view = fallback;
                } else {
                    TextView fallback = label(textValue(bean, type), 13, 0xff283344);
                    fallback.setPadding(dp(8), dp(6), dp(8), dp(6));
                    view = fallback;
                }
                break;
        }

        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            String value = textValue(bean, type);
            if (!value.isEmpty() && !(view instanceof MaterialButton)) textView.setText(value);
            textView.setTextSize(bean.text.textSize > 0 ? bean.text.textSize : 13);
            textView.setTextColor(bean.text.textColor == 0xffffff ? 0xff283344 : bean.text.textColor);
        }
        if (view instanceof ViewGroup) {
            List<ViewBean> children = childrenOf(bean.id);
            ViewGroup group = (ViewGroup) view;
            if (view instanceof ScrollView || view instanceof HorizontalScrollView) {
                LinearLayout inner = column();
                group.addView(inner, new ViewGroup.LayoutParams(-1, -2));
                for (ViewBean child : children) addPreviewChild(inner, child);
            } else {
                for (ViewBean child : children) addPreviewChild(group, child);
            }
        }
        applyPreviewAttributes(bean, view);
        if (!ROOT_ID.equals(bean.id)) {
            view.setOnLongClickListener(v -> {
                selected = bean;
                refreshTree();
                refreshInspector();
                return true;
            });
        }
        return view;
    }

    private void applyPreviewAttributes(ViewBean bean, View view) {
        view.setAlpha(bean.alpha < 0f || bean.alpha > 1f ? 1f : bean.alpha);
        view.setEnabled(bean.enabled != 0);
        view.setClickable(bean.clickable != 0);
        if (bean.image != null) view.setRotation(bean.image.rotate);
        view.setTranslationX(bean.translationX);
        view.setTranslationY(bean.translationY);
        view.setScaleX(bean.scaleX <= 0f ? 1f : bean.scaleX);
        view.setScaleY(bean.scaleY <= 0f ? 1f : bean.scaleY);
        view.setPadding(dp(bean.layout.paddingLeft), dp(bean.layout.paddingTop),
                dp(bean.layout.paddingRight), dp(bean.layout.paddingBottom));
        if (bean.layout.backgroundColor != 0 && bean.layout.backgroundColor != 0xffffff) {
            view.setBackgroundColor(bean.layout.backgroundColor);
        }
        Integer generatedId = previewIds.get(bean.id);
        if (generatedId == null) {
            generatedId = View.generateViewId();
            previewIds.put(bean.id, generatedId);
        }
        view.setId(generatedId);
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            if (bean.text.textType == 1) textView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            else if (bean.text.textType == 2) textView.setTypeface(Typeface.DEFAULT, Typeface.ITALIC);
            else if (bean.text.textType == 3) textView.setTypeface(Typeface.DEFAULT, Typeface.BOLD_ITALIC);
            if (bean.type == ViewBean.VIEW_TYPE_WIDGET_EDITTEXT) {
                textView.setHint(bean.text.hint);
            }
        }
        view.setOnLongClickListener(v -> {
            selected = bean;
            refreshTree();
            refreshInspector();
            return true;
        });
    }

    private void loadProjectImage(ViewBean bean, ImageView image) {
        if (bean.image == null || bean.image.resName == null
                || bean.image.resName.isEmpty()
                || "default_image".equals(bean.image.resName)) {
            image.setImageResource(R.drawable.default_image);
            return;
        }
        String name = bean.image.resName;
        try {
            var resourceManager = jC.d(projectId);
            if (resourceManager.h(name) == ProjectResourceBean.PROJECT_RES_TYPE_RESOURCE) {
                int resourceId = getResources().getIdentifier(name, "drawable", getPackageName());
                if (resourceId != 0) {
                    image.setImageResource(resourceId);
                    return;
                }
            }

            String path = resourceManager.f(name);
            File file = path == null ? null : new File(path);
            if (file != null && file.exists() && file.length() > 0) {
                if (path.endsWith(".xml")) {
                    VectorDrawableLoader loader = new VectorDrawableLoader();
                    if (loader.setImageVectorFromFile(image, loader.getVectorFullPath(projectId, name))) {
                        return;
                    }
                } else {
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(path, bounds);
                    int target = Math.max(1, dp(180));
                    int sample = 1;
                    while (bounds.outWidth / sample > target * 2
                            || bounds.outHeight / sample > target * 2) sample *= 2;
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = sample;
                    android.graphics.Bitmap bitmap = BitmapFactory.decodeFile(path, options);
                    if (bitmap != null) {
                        image.setImageBitmap(bitmap);
                        return;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        image.setImageResource(R.drawable.default_image);
    }

    private String textValue(ViewBean bean, String fallback) {
        if (bean.text != null && bean.text.text != null && !bean.text.text.isEmpty()) return bean.text.text;
        return fallback;
    }

    private void addPreviewChild(ViewGroup parent, ViewBean child) {
        View rendered = createPreviewNode(child);
        int width = previewDimension(child.layout.width);
        int height = previewDimension(child.layout.height);
        ViewGroup.LayoutParams params;
        if (parent instanceof LinearLayout) {
            params = new LinearLayout.LayoutParams(width, height, child.layout.weight > 0
                    ? child.layout.weight : 0f);
        } else if (parent instanceof RelativeLayout) {
            RelativeLayout.LayoutParams relative = new RelativeLayout.LayoutParams(width, height);
            applyRelativeRules(relative, child);
            params = relative;
        } else {
            params = new FrameLayout.LayoutParams(width, height, child.layout.layoutGravity);
        }
        if (params instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
            margins.leftMargin = dp(child.layout.marginLeft);
            margins.topMargin = dp(child.layout.marginTop);
            margins.rightMargin = dp(child.layout.marginRight);
            margins.bottomMargin = dp(child.layout.marginBottom);
        }
        try {
            if (parent instanceof LinearLayout && child.layout.layoutGravity != 0) {
                ((LinearLayout.LayoutParams) params).gravity = child.layout.layoutGravity;
            }
            parent.addView(rendered, params);
        } catch (RuntimeException ignored) {
            parent.addView(label(displayName(child), 11, 0xff283344),
                    new ViewGroup.LayoutParams(-1, -2));
        }
    }

    private void applyRelativeRules(RelativeLayout.LayoutParams params, ViewBean child) {
        if (child.parentAttributes == null) return;
        addRelativeRule(params, child, "android:layout_below", RelativeLayout.BELOW);
        addRelativeRule(params, child, "android:layout_above", RelativeLayout.ABOVE);
        addRelativeRule(params, child, "android:layout_toLeftOf", RelativeLayout.LEFT_OF);
        addRelativeRule(params, child, "android:layout_toRightOf", RelativeLayout.RIGHT_OF);
        addRelativeRule(params, child, "android:layout_toStartOf", RelativeLayout.START_OF);
        addRelativeRule(params, child, "android:layout_toEndOf", RelativeLayout.END_OF);
        addRelativeRule(params, child, "android:layout_alignStart", RelativeLayout.ALIGN_START);
        addRelativeRule(params, child, "android:layout_alignEnd", RelativeLayout.ALIGN_END);
        addRelativeRule(params, child, "android:layout_alignTop", RelativeLayout.ALIGN_TOP);
        addRelativeRule(params, child, "android:layout_alignBottom", RelativeLayout.ALIGN_BOTTOM);
        if ("true".equals(child.parentAttributes.get("android:layout_alignParentTop"))) {
            params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        }
        if ("true".equals(child.parentAttributes.get("android:layout_alignParentBottom"))) {
            params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        }
        if ("true".equals(child.parentAttributes.get("android:layout_alignParentStart"))) {
            params.addRule(RelativeLayout.ALIGN_PARENT_START);
        }
        if ("true".equals(child.parentAttributes.get("android:layout_alignParentEnd"))) {
            params.addRule(RelativeLayout.ALIGN_PARENT_END);
        }
    }

    private void addRelativeRule(RelativeLayout.LayoutParams params, ViewBean child,
                                 String attribute, int rule) {
        String reference = child.parentAttributes.get(attribute);
        if (reference == null) return;
        String id = reference.substring(reference.lastIndexOf('/') + 1).replace("@+", "").replace("@", "");
        Integer targetId = previewIds.get(id);
        if (targetId != null) params.addRule(rule, targetId);
    }

    private int previewDimension(int dimension) {
        if (dimension == -1 || dimension == -2) return dimension;
        if (dimension <= 0) return -2;
        return dp(dimension);
    }
}
