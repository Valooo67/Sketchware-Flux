package pro.sketchware.activities.visualeditor;

import android.content.Intent;
import android.content.ClipData;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.besome.sketch.beans.BlockBean;
import com.besome.sketch.beans.EventBean;
import com.besome.sketch.beans.HistoryBlockBean;
import com.besome.sketch.beans.ProjectFileBean;
import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.LogicEditorActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import a.a.a.Gx;
import a.a.a.bC;
import a.a.a.jC;
import a.a.a.oq;

/**
 * Graph view over Sketchware's actual BlockBean event model.
 * Execution and branch edges are stored in the project's nextBlock/subStack
 * fields; the built-in block editor remains the source of block definitions.
 */
public class FluxNodeGraphActivity extends AppCompatActivity {
    private static final int LINK_NEXT = 0;
    private static final int LINK_THEN = 1;
    private static final int LINK_ELSE = 2;
    private static final int LINK_INPUT_BASE = 100;
    private static final int LINK_VALUE = 200;

    private String projectId;
    private ProjectFileBean projectFile;
    private String viewId;
    private String eventName = "onClick";
    private ArrayList<BlockBean> blocks = new ArrayList<>();
    private LinearLayout root;
    private LinearLayout inspector;
    private FrameLayout canvas;
    private LinkLayer linkLayer;
    private TextView title;
    private TextView eventLabel;
    private View selectedCard;
    private BlockBean selected;
    private final Map<Integer, View> nodeViews = new HashMap<>();
    private final Map<Integer, Point> positions = new HashMap<>();
    private SharedPreferences graphPrefs;
    private boolean changed;
    private MaterialButton undoButton;
    private MaterialButton redoButton;
    private String pendingSelectedBlockId;

    private final ActivityResultLauncher<Intent> nativeEditorLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> reloadGraph());

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (state == null) {
            projectId = getIntent().getStringExtra("sc_id");
            projectFile = getIntent().getParcelableExtra("project_file");
            viewId = getIntent().getStringExtra("view_id");
        } else {
            projectId = state.getString("sc_id");
            projectFile = state.getParcelable("project_file");
            viewId = state.getString("view_id");
            eventName = state.getString("event_name", "onClick");
            pendingSelectedBlockId = state.getString("selected_block_id");
        }
        if (projectId == null || projectFile == null || viewId == null) {
            finish();
            return;
        }
        if (state == null) {
            String requestedEvent = getIntent().getStringExtra("event_name");
            eventName = requestedEvent == null || requestedEvent.isEmpty()
                    ? firstEventForSelectedView() : requestedEvent;
        }
        graphPrefs = getSharedPreferences("flux_node_graph_positions", MODE_PRIVATE);
        buildScreen();
        ensureEvent();
        reloadGraph();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private LinearLayout row() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.HORIZONTAL);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private TextView label(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private MaterialButton button(String value) {
        MaterialButton view = new MaterialButton(this);
        view.setText(value);
        view.setTextSize(12);
        view.setAllCaps(false);
        view.setMinHeight(dp(40));
        view.setInsetTop(0);
        view.setInsetBottom(0);
        return view;
    }

    private void buildScreen() {
        root = column();
        root.setBackgroundColor(0xfff2f4f8);
        setContentView(root);

        LinearLayout toolbar = row();
        toolbar.setPadding(dp(9), dp(4), dp(9), dp(4));
        TextView back = label("‹", 30, 0xff202936);
        toolbar.addView(back, new LinearLayout.LayoutParams(dp(34), dp(48)));
        back.setOnClickListener(v -> finish());
        LinearLayout header = column();
        title = label("Logic Graph", 15, 0xff202936);
        eventLabel = label("", 10, 0xff667085);
        header.addView(title);
        header.addView(eventLabel);
        toolbar.addView(header, new LinearLayout.LayoutParams(0, -2, 1));
        MaterialButton eventButton = button("Event ▾");
        toolbar.addView(eventButton, new LinearLayout.LayoutParams(-2, dp(40)));
        eventButton.setOnClickListener(v -> chooseEvent());
        root.addView(toolbar, new LinearLayout.LayoutParams(-1, dp(58)));

        LinearLayout actions = row();
        actions.setPadding(dp(8), dp(2), dp(8), dp(4));
        MaterialButton add = button("+ Block");
        MaterialButton connect = button("Connect");
        MaterialButton disconnect = button("Disconnect");
        MaterialButton nativeView = button("Block editor");
        actions.addView(add, new LinearLayout.LayoutParams(0, dp(42), 1));
        actions.addView(connect, new LinearLayout.LayoutParams(0, dp(42), 1));
        actions.addView(disconnect, new LinearLayout.LayoutParams(0, dp(42), 1));
        actions.addView(nativeView, new LinearLayout.LayoutParams(0, dp(42), 1));
        root.addView(actions);
        add.setOnClickListener(v -> openNativeEditor());
        nativeView.setOnClickListener(v -> openNativeEditor());
        connect.setOnClickListener(v -> showConnectDialog());
        disconnect.setOnClickListener(v -> showDisconnectDialog());

        LinearLayout historyActions = row();
        historyActions.setPadding(dp(8), 0, dp(8), dp(5));
        undoButton = button("Undo");
        redoButton = button("Redo");
        historyActions.addView(undoButton, new LinearLayout.LayoutParams(0, dp(36), 1));
        historyActions.addView(redoButton, new LinearLayout.LayoutParams(0, dp(36), 1));
        root.addView(historyActions);
        undoButton.setOnClickListener(v -> applyHistory(false));
        redoButton.setOnClickListener(v -> applyHistory(true));

        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.setFillViewport(false);
        horizontal.setHorizontalScrollBarEnabled(true);
        ScrollView vertical = new ScrollView(this);
        vertical.setFillViewport(false);
        canvas = new FrameLayout(this);
        canvas.setBackgroundColor(0xffe9edf4);
        vertical.addView(canvas, new ScrollView.LayoutParams(-2, -2));
        horizontal.addView(vertical, new HorizontalScrollView.LayoutParams(-2, -1));
        root.addView(horizontal, new LinearLayout.LayoutParams(-1, 0, 1));

        MaterialCardView inspectorCard = new MaterialCardView(this);
        inspectorCard.setRadius(dp(14));
        inspectorCard.setCardElevation(dp(1));
        inspectorCard.setCardBackgroundColor(0xffffffff);
        inspector = column();
        inspector.setPadding(dp(11), dp(6), dp(11), dp(9));
        inspector.addView(label("Node inspector", 13, 0xff202936));
        inspectorCard.addView(inspector);
        LinearLayout.LayoutParams inspectorParams = new LinearLayout.LayoutParams(-1, -2);
        inspectorParams.setMargins(dp(7), dp(5), dp(7), dp(7));
        root.addView(inspectorCard, inspectorParams);
    }

    private String javaName() {
        return projectFile.getJavaName();
    }

    private String eventKey() {
        return viewId + "_" + eventName;
    }

    private String historyKey() {
        return bC.a(javaName(), viewId, eventName);
    }

    private ViewBean targetViewBean() {
        for (ViewBean bean : jC.a(projectId).d(projectFile.getXmlName())) {
            if (viewId.equals(bean.id)) return bean;
        }
        return null;
    }

    private String firstEventForSelectedView() {
        ViewBean target = targetViewBean();
        if (target != null) {
            String[] supported = oq.getEventsForClass(target.getClassInfo());
            if (supported != null && supported.length > 0) return supported[0];
        }
        ArrayList<EventBean> events = jC.a(projectId).g(javaName());
        if (events != null) {
            for (EventBean bean : events) {
                if (viewId.equals(bean.targetId) && bean.eventType == EventBean.EVENT_TYPE_VIEW) {
                    return bean.eventName;
                }
            }
        }
        return "onClick";
    }

    private void ensureEvent() {
        ArrayList<EventBean> events = jC.a(projectId).g(javaName());
        if (events != null) {
            for (EventBean bean : events) {
                if (bean.eventType == EventBean.EVENT_TYPE_VIEW
                        && viewId.equals(bean.targetId) && eventName.equals(bean.eventName)) {
                    return;
                }
            }
        }

        ViewBean target = targetViewBean();
        if (target != null) {
            EventBean event = new EventBean(
                    EventBean.EVENT_TYPE_VIEW, target.type, target.id, eventName);
            jC.a(projectId).a(javaName(), event);
            jC.a(projectId).k();
        }
    }

    private void chooseEvent() {
        ViewBean target = targetViewBean();
        ArrayList<String> names = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        Set<String> added = new HashSet<>();

        ArrayList<EventBean> currentEvents = jC.a(projectId).g(javaName());
        if (currentEvents != null) {
            for (EventBean event : currentEvents) {
                if (event.eventType == EventBean.EVENT_TYPE_VIEW
                        && viewId.equals(event.targetId)) {
                    added.add(event.eventName);
                }
            }
        }

        if (target != null) {
            String[] supported = oq.getEventsForClass(target.getClassInfo());
            if (supported != null) {
                for (String name : supported) {
                    if (name != null && !name.isEmpty() && !names.contains(name)) names.add(name);
                }
            }
        }
        // Keep already-added/custom events selectable even if a component extension changed.
        for (String name : added) {
            if (!names.contains(name)) names.add(name);
        }
        if (names.isEmpty()) names.add(eventName);

        for (String name : names) {
            labels.add((added.contains(name) ? "✓  " : "+  ") + name);
        }
        new MaterialAlertDialogBuilder(this).setTitle("Choose component event")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    eventName = names.get(which);
                    ensureEvent();
                    reloadGraph();
                }).show();
    }

    private void reloadGraph() {
        String selectedId = selected != null ? selected.id : pendingSelectedBlockId;
        ArrayList<BlockBean> stored = jC.a(projectId).a(javaName(), eventKey());
        blocks = new ArrayList<>();
        if (stored != null) {
            for (BlockBean bean : stored) blocks.add(bean.clone());
        }
        selected = selectedId == null ? null : findBlock(parseId(selectedId));
        selectedCard = null;
        title.setText("Logic Graph  ·  " + viewId);
        eventLabel.setText(eventName + "  •  " + blocks.size() + " nodes");
        renderNodes();
        if (selected != null) {
            selectedCard = nodeViews.get(parseId(selected.id));
            if (selectedCard != null) {
                selectNode(selected, selectedCard);
            } else {
                selected = null;
                refreshInspector();
            }
        } else {
            refreshInspector();
        }
        pendingSelectedBlockId = null;
        refreshHistoryButtons();
    }

    private String key(int blockId) {
        return projectId + "|" + javaName() + "|" + eventKey() + "|" + blockId;
    }

    private Point positionFor(BlockBean bean, int index) {
        int id = parseId(bean.id);
        int storedX = graphPrefs.getInt(key(id) + "|x", dp(28 + (index % 3) * 275));
        int storedY = graphPrefs.getInt(key(id) + "|y", dp(28 + (index / 3) * 190));
        return new Point(storedX, storedY);
    }

    private int parseId(String value) {
        try {
            return Integer.parseInt(value);
        } catch (Exception ignored) {
            return -1;
        }
    }

    private void renderNodes() {
        nodeViews.clear();
        positions.clear();
        canvas.removeAllViews();
        int columns = Math.max(3, Math.min(4, blocks.size()));
        int rows = Math.max(3, (blocks.size() + 2) / 3);
        int width = Math.max(dp(980), dp(28 + columns * 275));
        int height = Math.max(dp(600), dp(30 + rows * 190));
        ViewGroup.LayoutParams canvasParams = canvas.getLayoutParams();
        canvasParams.width = width;
        canvasParams.height = height;
        canvas.setLayoutParams(canvasParams);

        linkLayer = new LinkLayer();
        canvas.addView(linkLayer, new FrameLayout.LayoutParams(-1, -1));

        if (blocks.isEmpty()) {
            TextView empty = label("No blocks in this event yet.\nUse + Block or Block editor to add real Sketchware blocks.", 14, 0xff667085);
            empty.setPadding(dp(28), dp(30), dp(28), dp(30));
            canvas.addView(empty, new FrameLayout.LayoutParams(-2, -2));
            return;
        }

        for (int i = 0; i < blocks.size(); i++) {
            BlockBean bean = blocks.get(i);
            int id = parseId(bean.id);
            Point point = positionFor(bean, i);
            positions.put(id, point);
            MaterialCardView card = createNodeCard(bean);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(232), -2);
            params.leftMargin = point.x;
            params.topMargin = point.y;
            canvas.addView(card, params);
            nodeViews.put(id, card);
        }
        linkLayer.invalidate();
    }

    private MaterialCardView createNodeCard(BlockBean bean) {
        int id = parseId(bean.id);
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(13));
        card.setCardElevation(dp(3));
        card.setCardBackgroundColor(0xff303c52);
        LinearLayout content = column();
        content.setPadding(dp(10), dp(7), dp(10), dp(9));

        LinearLayout header = row();
        TextView handle = label("⠿", 18, 0xffb5c5e0);
        header.addView(handle, new LinearLayout.LayoutParams(dp(26), dp(28)));
        TextView name = label(nodeTitle(bean), 13, 0xffffffff);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setMaxLines(2);
        header.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        TextView idLabel = label("#" + bean.id, 10, 0xffbac6d8);
        header.addView(idLabel);
        content.addView(header);

        TextView description = label(safe(bean.typeName) + "  ·  " + safe(bean.opCode), 10, 0xffc7d2e2);
        content.addView(description, new LinearLayout.LayoutParams(-1, dp(23)));

        if (bean.parameters != null && !bean.parameters.isEmpty()) {
            TextView inputHeading = label("INPUT PORTS", 9, 0xff9dc8ff);
            inputHeading.setTypeface(Typeface.DEFAULT_BOLD);
            content.addView(inputHeading, new LinearLayout.LayoutParams(-1, dp(20)));
            for (int i = 0; i < bean.parameters.size(); i++) {
                final int inputIndex = i;
                String parameter = bean.parameters.get(i);
                String value = parameter != null && parameter.startsWith("@")
                        ? "← #" + parameter.substring(1)
                        : (parameter == null || parameter.isEmpty() ? "not connected" : parameter);
                TextView inputPort = label("IN " + (i + 1) + "   " + value, 10, 0xffd5deeb);
                inputPort.setPadding(dp(7), dp(3), dp(7), dp(3));
                inputPort.setBackgroundColor(0xff3d4b63);
                content.addView(inputPort, new LinearLayout.LayoutParams(-1, dp(27)));
                inputPort.setOnClickListener(v -> {
                    selectNode(bean, card);
                    chooseConnectionTarget(LINK_INPUT_BASE + inputIndex);
                });
                inputPort.setOnDragListener((v, event) -> {
                    switch (event.getAction()) {
                        case android.view.DragEvent.ACTION_DRAG_STARTED:
                            Object payload = event.getLocalState();
                            return payload instanceof PortDrag
                                    && ((PortDrag) payload).type == LINK_VALUE
                                    && ((PortDrag) payload).sourceId != parseId(bean.id);
                        case android.view.DragEvent.ACTION_DRAG_ENTERED:
                            inputPort.setTextColor(0xffdfc5ff);
                            return true;
                        case android.view.DragEvent.ACTION_DRAG_EXITED:
                        case android.view.DragEvent.ACTION_DRAG_ENDED:
                            inputPort.setTextColor(0xffd5deeb);
                            return true;
                        case android.view.DragEvent.ACTION_DROP:
                            Object dropPayload = event.getLocalState();
                            if (dropPayload instanceof PortDrag) {
                                PortDrag drag = (PortDrag) dropPayload;
                                if (drag.type == LINK_VALUE) {
                                    setConnection(bean, LINK_INPUT_BASE + inputIndex, drag.sourceId);
                                }
                            }
                            inputPort.setTextColor(0xffd5deeb);
                            return true;
                        default:
                            return true;
                    }
                });
            }
        }

        LinearLayout valueRow = row();
        TextView valueOutputPort = label(
                "VALUE OUT  ·  " + safe(bean.getClassInfo() == null
                        ? "" : bean.getClassInfo().getClassName()), 9, 0xffffffff);
        valueOutputPort.setGravity(Gravity.CENTER);
        valueOutputPort.setPadding(dp(6), 0, dp(6), 0);
        valueOutputPort.setBackgroundColor(0xff7655a8);
        valueRow.addView(valueOutputPort, new LinearLayout.LayoutParams(-1, dp(27)));
        valueOutputPort.setOnLongClickListener(v ->
                startPortDrag(v, parseId(bean.id), LINK_VALUE));
        content.addView(valueRow);

        TextView outputHeading = label("EXECUTION PORTS", 9, 0xff94e0c3);
        outputHeading.setTypeface(Typeface.DEFAULT_BOLD);
        content.addView(outputHeading, new LinearLayout.LayoutParams(-1, dp(22)));
        LinearLayout ports = row();
        ports.setPadding(0, dp(2), 0, 0);
        String[] outputNames = {"NEXT", "THEN", "ELSE"};
        int[] outputTypes = {LINK_NEXT, LINK_THEN, LINK_ELSE};
        int[] outputColors = {0xff4285f4, 0xff24a47a, 0xffd18a32};
        for (int i = 0; i < outputNames.length; i++) {
            final int outputType = outputTypes[i];
            TextView outputPort = label(outputNames[i], 9, 0xffffffff);
            outputPort.setGravity(Gravity.CENTER);
            outputPort.setPadding(dp(2), 0, dp(2), 0);
            outputPort.setBackgroundColor(outputColors[i]);
            LinearLayout.LayoutParams portParams =
                    new LinearLayout.LayoutParams(0, dp(29), 1);
            portParams.setMargins(dp(2), 0, dp(2), 0);
            ports.addView(outputPort, portParams);
            outputPort.setOnClickListener(v -> {
                selectNode(bean, card);
                chooseConnectionTarget(outputType);
            });
            outputPort.setOnLongClickListener(v ->
                    startPortDrag(v, parseId(bean.id), outputType));
        }
        content.addView(ports);

        card.addView(content);
        card.setStrokeWidth(selected != null && parseId(selected.id) == id ? dp(2) : 0);
        card.setStrokeColor(0xff80b8ff);
        card.setOnClickListener(v -> selectNode(bean, card));
        card.setOnDragListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.DragEvent.ACTION_DRAG_STARTED:
                    return event.getLocalState() instanceof PortDrag
                            && ((PortDrag) event.getLocalState()).type != LINK_VALUE
                            && ((PortDrag) event.getLocalState()).sourceId != id;
                case android.view.DragEvent.ACTION_DRAG_ENTERED:
                    card.setStrokeWidth(dp(2));
                    return true;
                case android.view.DragEvent.ACTION_DRAG_EXITED:
                case android.view.DragEvent.ACTION_DRAG_ENDED:
                    card.setStrokeWidth(selected != null && parseId(selected.id) == id ? dp(2) : 0);
                    return true;
                case android.view.DragEvent.ACTION_DROP:
                    Object payload = event.getLocalState();
                    if (payload instanceof PortDrag) {
                        PortDrag drag = (PortDrag) payload;
                        if (drag.type != LINK_VALUE) {
                            setConnection(findBlock(drag.sourceId), drag.type, id);
                        }
                    }
                    card.setStrokeWidth(selected != null && parseId(selected.id) == id ? dp(2) : 0);
                    return true;
                default:
                    return true;
            }
        });
        handle.setOnTouchListener((v, event) -> dragNode(card, id, event));
        return card;
    }

    private boolean startPortDrag(View port, int sourceId, int type) {
        PortDrag payload = new PortDrag(sourceId, type);
        ClipData data = ClipData.newPlainText("flux-node-port", sourceId + ":" + type);
        View.DragShadowBuilder shadow = new View.DragShadowBuilder(port);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            return port.startDragAndDrop(data, shadow, payload, 0);
        }
        //noinspection deprecation
        return port.startDrag(data, shadow, payload, 0);
    }

    private static class PortDrag {
        final int sourceId;
        final int type;
        PortDrag(int sourceId, int type) {
            this.sourceId = sourceId;
            this.type = type;
        }
    }

    private boolean dragNode(View card, int id, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                card.setTag(new float[]{event.getRawX(), event.getRawY(),
                        card.getX(), card.getY()});
                return true;
            case MotionEvent.ACTION_MOVE:
                Object tag = card.getTag();
                if (tag instanceof float[]) {
                    float[] start = (float[]) tag;
                    float x = Math.max(0, start[2] + event.getRawX() - start[0]);
                    float y = Math.max(0, start[3] + event.getRawY() - start[1]);
                    FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) card.getLayoutParams();
                    params.leftMargin = (int) x;
                    params.topMargin = (int) y;
                    card.setLayoutParams(params);
                    linkLayer.invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                graphPrefs.edit().putInt(key(id) + "|x", (int) card.getX())
                        .putInt(key(id) + "|y", (int) card.getY()).apply();
                linkLayer.invalidate();
                return true;
            default:
                return true;
        }
    }

    private void selectNode(BlockBean bean, View card) {
        selected = bean;
        selectedCard = card;
        for (Map.Entry<Integer, View> entry : nodeViews.entrySet()) {
            View item = entry.getValue();
            if (item instanceof MaterialCardView) {
                ((MaterialCardView) item).setStrokeWidth(entry.getKey() == parseId(bean.id) ? dp(2) : 0);
            }
        }
        refreshInspector();
    }

    private void refreshInspector() {
        inspector.removeViews(1, Math.max(0, inspector.getChildCount() - 1));
        if (selected == null) {
            inspector.addView(label("Select a node to inspect its inputs and connections.", 11, 0xff667085));
            return;
        }
        inspector.addView(label(nodeTitle(selected) + "  ·  #" + selected.id, 12, 0xff344054));
        if (selected.parameters != null) {
            for (int i = 0; i < selected.parameters.size(); i++) {
                final int parameterIndex = i;
                BlockBean editingBlock = selected;
                BlockBean[] beforeEdit = new BlockBean[1];
                EditText input = new EditText(this);
                input.setSingleLine(true);
                input.setTextSize(12);
                input.setHint("Input " + (i + 1));
                input.setText(editingBlock.parameters.get(i));
                inspector.addView(input, new LinearLayout.LayoutParams(-1, dp(43)));
                input.setOnFocusChangeListener((v, focused) -> {
                    if (focused) {
                        beforeEdit[0] = editingBlock.clone();
                    } else if (beforeEdit[0] != null) {
                        recordBlockUpdate(beforeEdit[0], editingBlock);
                        beforeEdit[0] = null;
                    }
                });
                input.addTextChangedListener(new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                    }

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                    }

                    @Override
                    public void afterTextChanged(Editable value) {
                        if (editingBlock.parameters != null
                                && parameterIndex < editingBlock.parameters.size()) {
                            String nextValue = value.toString();
                            if (!nextValue.equals(editingBlock.parameters.get(parameterIndex))) {
                                editingBlock.parameters.set(parameterIndex, nextValue);
                                saveBlocks();
                            }
                        }
                    }
                });
            }
        }
        inspector.addView(label("NEXT → " + connectionName(selected.nextBlock)
                + "     THEN → " + connectionName(selected.subStack1)
                + "     ELSE → " + connectionName(selected.subStack2), 10, 0xff667085));
        if (selected.parameters != null) {
            for (int i = 0; i < selected.parameters.size(); i++) {
                String parameter = selected.parameters.get(i);
                if (parameter != null && parameter.startsWith("@")) {
                    inspector.addView(label("INPUT " + (i + 1) + "  ←  "
                            + connectionName(parseId(parameter.substring(1))), 10, 0xff7655a8));
                }
            }
        }
    }

    private String connectionName(int id) {
        if (id < 0) return "—";
        for (BlockBean bean : blocks) {
            if (parseId(bean.id) == id) return "#" + id;
        }
        return "missing #" + id;
    }

    private String nodeTitle(BlockBean bean) {
        String spec = safe(bean.spec).trim();
        if (spec.isEmpty()) spec = safe(bean.opCode);
        if (spec.isEmpty()) spec = "Block";
        return spec;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private BlockBean findBlock(int id) {
        for (BlockBean bean : blocks) if (parseId(bean.id) == id) return bean;
        return null;
    }

    private void showConnectDialog() {
        if (selected == null) {
            new MaterialAlertDialogBuilder(this).setMessage("Select a source node first.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        ArrayList<String> types = new ArrayList<>();
        types.add("Next block");
        types.add("Then stack");
        types.add("Else stack");
        if (selected.parameters != null) {
            for (int i = 0; i < selected.parameters.size(); i++) {
                types.add("Input " + (i + 1));
            }
        }
        new MaterialAlertDialogBuilder(this).setTitle("Choose output port")
                .setItems(types.toArray(new String[0]),
                        (dialog, which) -> chooseConnectionTarget(which < 3
                                ? which : LINK_INPUT_BASE + (which - 3)))
                .show();
    }

    private void chooseConnectionTarget(int type) {
        ArrayList<BlockBean> candidates = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        int sourceId = parseId(selected.id);
        for (BlockBean bean : blocks) {
            int targetId = parseId(bean.id);
            boolean inputPort = type >= LINK_INPUT_BASE;
            boolean createsCycle = inputPort
                    ? wouldCreateCycle(targetId, sourceId)
                    : wouldCreateCycle(sourceId, targetId);
            if (targetId != sourceId && !createsCycle
                    && !hasDifferentParent(targetId, selected, type)) {
                candidates.add(bean);
                labels.add("#" + bean.id + "  " + nodeTitle(bean));
            }
        }
        if (candidates.isEmpty()) {
            new MaterialAlertDialogBuilder(this).setMessage("No valid target nodes are available.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        new MaterialAlertDialogBuilder(this).setTitle("Connect to node")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    BlockBean target = candidates.get(which);
                    setConnection(selected, type, parseId(target.id));
                }).show();
    }

    private boolean wouldCreateCycle(int from, int to) {
        Set<Integer> visited = new HashSet<>();
        ArrayList<Integer> pending = new ArrayList<>();
        pending.add(to);
        while (!pending.isEmpty()) {
            int current = pending.remove(pending.size() - 1);
            if (current == from) return true;
            if (!visited.add(current)) continue;

            BlockBean currentBlock = findBlock(current);
            if (currentBlock != null) {
                if (currentBlock.nextBlock >= 0) pending.add(currentBlock.nextBlock);
                if (currentBlock.subStack1 >= 0) pending.add(currentBlock.subStack1);
                if (currentBlock.subStack2 >= 0) pending.add(currentBlock.subStack2);
            }

            // Value connection direction is source child -> owner input.
            for (BlockBean owner : blocks) {
                if (owner.parameters == null) continue;
                for (String parameter : owner.parameters) {
                    if (parameter == null || !parameter.startsWith("@")) continue;
                    try {
                        if (Integer.parseInt(parameter.substring(1)) == current) {
                            int ownerId = parseId(owner.id);
                            if (ownerId >= 0) pending.add(ownerId);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return false;
    }

    private boolean hasDifferentParent(int targetId, BlockBean allowedOwner, int allowedPort) {
        for (BlockBean bean : blocks) {
            if (bean.nextBlock == targetId
                    && !(bean == allowedOwner && allowedPort == LINK_NEXT)) return true;
            if (bean.subStack1 == targetId
                    && !(bean == allowedOwner && allowedPort == LINK_THEN)) return true;
            if (bean.subStack2 == targetId
                    && !(bean == allowedOwner && allowedPort == LINK_ELSE)) return true;
            if (bean.parameters == null) continue;
            for (int i = 0; i < bean.parameters.size(); i++) {
                String parameter = bean.parameters.get(i);
                if (parameter == null || !parameter.startsWith("@")) continue;
                try {
                    if (Integer.parseInt(parameter.substring(1)) == targetId
                            && !(bean == allowedOwner && allowedPort == LINK_INPUT_BASE + i)) {
                        return true;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return false;
    }

    private void setConnection(BlockBean source, int type, int target) {
        BlockBean targetBean = findBlock(target);
        if (source == null || targetBean == null) return;
        BlockBean before = source.clone();
        boolean inputLink = type >= LINK_INPUT_BASE;
        int sourceId = parseId(source.id);
        boolean createsCycle = inputLink
                ? wouldCreateCycle(target, sourceId)
                : wouldCreateCycle(sourceId, target);
        if (createsCycle || hasDifferentParent(target, source, type)) {
            new MaterialAlertDialogBuilder(this)
                    .setMessage("That connection would create a cycle or give the node multiple parents.")
                    .setPositiveButton("OK", null).show();
            return;
        }

        if (inputLink) {
            int index = type - LINK_INPUT_BASE;
            if (source.parameters == null || index < 0 || index >= source.parameters.size()) return;
            ArrayList<Gx> expectedTypes = source.getParamClassInfo();
            Gx expected = expectedTypes != null && index < expectedTypes.size()
                    ? expectedTypes.get(index) : null;
            Gx actual = targetBean.getClassInfo();
            if (expected != null && actual != null && !expected.a(actual)) {
                new MaterialAlertDialogBuilder(this)
                        .setMessage("The selected block's output type does not match this input.")
                        .setPositiveButton("OK", null).show();
                return;
            }
            source.parameters.set(index, "@" + target);
        } else if (type == LINK_NEXT) {
            source.nextBlock = target;
        } else if (type == LINK_THEN) {
            source.subStack1 = target;
        } else if (type == LINK_ELSE) {
            source.subStack2 = target;
        } else {
            return;
        }
        recordBlockUpdate(before, source);
        saveBlocks();
        renderNodes();
        refreshInspector();
    }

    private void showDisconnectDialog() {
        if (selected == null) return;
        ArrayList<String> types = new ArrayList<>();
        types.add("Next block");
        types.add("Then stack");
        types.add("Else stack");
        if (selected.parameters != null) {
            for (int i = 0; i < selected.parameters.size(); i++) {
                types.add("Input " + (i + 1));
            }
        }
        new MaterialAlertDialogBuilder(this).setTitle("Disconnect output")
                .setItems(types.toArray(new String[0]), (dialog, which) -> {
                    BlockBean before = selected.clone();
                    if (which == LINK_NEXT) selected.nextBlock = -1;
                    else if (which == LINK_THEN) selected.subStack1 = -1;
                    else if (which == LINK_ELSE) selected.subStack2 = -1;
                    else {
                        int parameterIndex = which - 3;
                        if (selected.parameters != null && parameterIndex >= 0
                                && parameterIndex < selected.parameters.size()) {
                            selected.parameters.set(parameterIndex, "");
                        }
                    }
                    recordBlockUpdate(before, selected);
                    saveBlocks();
                    renderNodes();
                    refreshInspector();
                }).show();
    }

    private void saveBlocks() {
        jC.a(projectId).a(javaName(), eventKey(), blocks);
        jC.a(projectId).k();
        changed = true;
        eventLabel.setText(eventName + "  •  " + blocks.size() + " nodes  •  saved");
        if (linkLayer != null) linkLayer.invalidate();
        refreshHistoryButtons();
    }

    private void refreshHistoryButtons() {
        if (undoButton == null || redoButton == null || projectId == null) return;
        bC history = bC.d(projectId);
        undoButton.setEnabled(history.h(historyKey()));
        redoButton.setEnabled(history.g(historyKey()));
    }

    private void replaceBlockState(BlockBean replacement) {
        if (replacement == null) return;
        for (int i = 0; i < blocks.size(); i++) {
            if (replacement.id.equals(blocks.get(i).id)) {
                blocks.set(i, replacement.clone());
                return;
            }
        }
        blocks.add(replacement.clone());
    }

    private void applyBlockList(ArrayList<BlockBean> values) {
        if (values == null) return;
        for (BlockBean bean : values) replaceBlockState(bean);
    }

    private void removeBlockList(ArrayList<BlockBean> values) {
        if (values == null) return;
        Set<String> ids = new HashSet<>();
        for (BlockBean bean : values) ids.add(bean.id);
        blocks.removeIf(bean -> ids.contains(bean.id));
    }

    private void applyHistory(boolean redo) {
        String selectedId = selected == null ? null : selected.id;
        bC historyManager = bC.d(projectId);
        HistoryBlockBean history = redo
                ? historyManager.i(historyKey())
                : historyManager.j(historyKey());
        if (history == null) {
            refreshHistoryButtons();
            return;
        }

        switch (history.getActionType()) {
            case HistoryBlockBean.ACTION_TYPE_ADD:
                if (redo) applyBlockList(history.getAddedData());
                else removeBlockList(history.getAddedData());
                break;
            case HistoryBlockBean.ACTION_TYPE_REMOVE:
                if (redo) removeBlockList(history.getRemovedData());
                else applyBlockList(history.getRemovedData());
                break;
            case HistoryBlockBean.ACTION_TYPE_UPDATE:
                replaceBlockState(redo ? history.getCurrentUpdateData() : history.getPrevUpdateData());
                break;
            case HistoryBlockBean.ACTION_TYPE_MOVE:
                applyBlockList(redo ? history.getAfterMoveData() : history.getBeforeMoveData());
                break;
            default:
                new MaterialAlertDialogBuilder(this)
                        .setMessage("This history action must be changed in the standard block editor.")
                        .setPositiveButton("OK", null).show();
                refreshHistoryButtons();
                return;
        }

        saveBlocks();
        selected = selectedId == null ? null : findBlock(parseId(selectedId));
        renderNodes();
        selectedCard = selected == null ? null : nodeViews.get(parseId(selected.id));
        if (selected != null && selectedCard != null) {
            selectNode(selected, selectedCard);
        } else {
            selected = null;
            refreshInspector();
        }
        refreshHistoryButtons();
    }

    private void recordBlockUpdate(BlockBean before, BlockBean after) {
        if (before == null || after == null || before.isEqual(after)) return;
        bC.d(projectId).a(historyKey(), before, after.clone());
        refreshHistoryButtons();
    }

    private void openNativeEditor() {
        Intent intent = new Intent(this, LogicEditorActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("sc_id", projectId);
        intent.putExtra("id", viewId);
        intent.putExtra("event", eventName);
        intent.putExtra("project_file", projectFile);
        intent.putExtra("event_text", eventName);
        nativeEditorLauncher.launch(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (root != null) reloadGraph();
    }

    @Override
    protected void onPause() {
        if (projectId != null && projectFile != null && blocks != null
                && eventLabel != null && !blocks.isEmpty()) {
            saveBlocks();
        }
        super.onPause();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        outState.putString("sc_id", projectId);
        outState.putParcelable("project_file", projectFile);
        outState.putString("view_id", viewId);
        outState.putString("event_name", eventName);
        outState.putString("selected_block_id", selected == null ? null : selected.id);
        super.onSaveInstanceState(outState);
    }

    private static class Point {
        final int x;
        final int y;
        Point(int x, int y) { this.x = x; this.y = y; }
    }

    private class LinkLayer extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        LinkLayer() {
            super(FluxNodeGraphActivity.this);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            for (BlockBean bean : blocks) {
                drawConnection(canvas, bean, bean.nextBlock, 0xff4285f4, false);
                drawConnection(canvas, bean, bean.subStack1, 0xff24a47a, false);
                drawConnection(canvas, bean, bean.subStack2, 0xffd18a32, false);
                if (bean.parameters != null) {
                    for (String parameter : bean.parameters) {
                        if (parameter != null && parameter.startsWith("@")) {
                            try {
                                int inputId = Integer.parseInt(parameter.substring(1));
                                drawInputConnection(canvas, inputId, bean);
                            } catch (NumberFormatException ignored) {
                            }
                        }
                    }
                }
            }
        }

        private void drawConnection(Canvas canvas, BlockBean source, int targetId, int color,
                                    boolean inputDirection) {
            if (targetId < 0) return;
            View from = nodeViews.get(parseId(source.id));
            View to = nodeViews.get(targetId);
            if (from == null || to == null) return;
            float sx = from.getX() + from.getWidth();
            float sy = from.getY() + from.getHeight() / 2f;
            float ex = to.getX();
            float ey = to.getY() + to.getHeight() / 2f;
            float bend = Math.max(dp(48), Math.abs(ex - sx) * 0.45f);
            path.reset();
            path.moveTo(sx, sy);
            path.cubicTo(sx + bend, sy, ex - bend, ey, ex, ey);
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            canvas.drawPath(path, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(ex, ey, dp(4), paint);
        }

        private void drawInputConnection(Canvas canvas, int inputBlockId, BlockBean owner) {
            View input = nodeViews.get(inputBlockId);
            View ownerView = nodeViews.get(parseId(owner.id));
            if (input == null || ownerView == null) return;
            float sx = input.getX() + input.getWidth();
            float sy = input.getY() + input.getHeight() / 2f;
            float ex = ownerView.getX();
            float ey = ownerView.getY() + dp(48);
            float bend = Math.max(dp(42), Math.abs(ex - sx) * 0.4f);
            path.reset();
            path.moveTo(sx, sy);
            path.cubicTo(sx + bend, sy, ex - bend, ey, ex, ey);
            paint.setColor(0xff9873d4);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            canvas.drawPath(path, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(ex, ey, dp(4), paint);
        }
    }
}
