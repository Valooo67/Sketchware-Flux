package pro.sketchware.activities.visualeditor;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.CheckBox;
import android.widget.Switch;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.card.MaterialCardView;
import com.matrix.prismal.PrismalSwitch;
import com.matrix.prismal.PrismalSlider;
import com.matrix.prismal.PrismalTabBar;
import kotlin.Unit;

import java.util.ArrayList;
import java.util.List;

/**
 * Flux Visual Editor: first working editor shell.
 * Keeps a live in-memory component tree and renders it without building an APK.
 */
public class VisualEditorActivity extends AppCompatActivity {
    private static final String[] TECHNOLOGIES = {
            "Material 2", "AndroidX", "Jetpack Compose", "Material 3", "Liquid Glass", "Frosted Glass"
    };
    private static final String[] COMPONENTS = {
            "Text", "Button", "Text field", "Image", "Card", "Switch", "Slider", "Tabs", "Checkbox", "Row", "Column", "Spacer"
    };
    private final List<Node> nodes = new ArrayList<>();
    private LinearLayout previewContent;
    private LinearLayout palette;
    private LinearLayout inspector;
    private LinearLayout tree;
    private TextView selectionTitle;
    private TextView previewMode;
    private String technology = "Material 3";
    private Node selected;
    private boolean testMode = false;
    private int nextId = 1;
    private boolean showElementPreviews;

    private static class Node {
        int id;
        String type;
        String text;
        Node(int id, String type) {
            this.id = id;
            this.type = type;
            this.text = type.equals("Text") ? "Text" : type.equals("Button") ? "Button" : type;
        }
    }

    @Override public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(242,245,251));
        getWindow().setNavigationBarColor(Color.rgb(242,245,251));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        showElementPreviews = getSharedPreferences("flux_visual_editor", MODE_PRIVATE).getBoolean("show_element_previews", true);
        buildScreen();
        addNode("Text");
        addNode("Button");
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private TextView label(String value, int size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }
    private void buildScreen() {
        LinearLayout root = column(); root.setBackgroundColor(Color.rgb(242,245,251)); setContentView(root);
        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(dp(12),0,dp(12),0);
        TextView back = label("‹",32,0xff273746); top.addView(back,lp(40,52)); back.setOnClickListener(v->finish());
        TextView title = label("Flux Visual Editor",19,0xff17212b); title.setTypeface(null,Typeface.BOLD); top.addView(title,new LinearLayout.LayoutParams(0,dp(52),1));
        Button settings = new Button(this); settings.setText("⚙"); settings.setAllCaps(false); top.addView(settings,lp(44,44));
        settings.setOnClickListener(v -> showEditorSettings());
        Button test = new Button(this); test.setText("▷ Test"); top.addView(test,lp(-2,44));
        test.setOnClickListener(v->{ testMode=!testMode; test.setText(testMode?"■ Edit":"▷ Test"); previewMode.setText(testMode?"Interactive preview • no APK build":"Live preview • changes apply instantly"); renderPreview(); });
        root.addView(top,lp(-1,56));

        HorizontalScrollView techScroll = new HorizontalScrollView(this); techScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout techRow = new LinearLayout(this); techRow.setPadding(dp(8),dp(4),dp(8),dp(8));
        for(String tech:TECHNOLOGIES) {
            Button b=new Button(this); b.setText(tech); b.setAllCaps(false); b.setTextSize(12); techRow.addView(b,lp(-2,42));
            b.setOnClickListener(v->{technology=tech; refreshPalette();});
        }
        techScroll.addView(techRow); root.addView(techScroll,lp(-1,52));

        previewMode=label("Live preview • changes apply instantly",12,0xff526575); previewMode.setPadding(dp(14),0,dp(8),0); root.addView(previewMode,lp(-1,26));

        LinearLayout workspace=new LinearLayout(this); workspace.setGravity(Gravity.TOP); root.addView(workspace,new LinearLayout.LayoutParams(-1,0,1));
        ScrollView paletteScroll=new ScrollView(this); paletteScroll.setBackground(shape(0xffe7edf7,18,0xffd1dce9));
        palette=column(); palette.setPadding(dp(7),dp(8),dp(7),dp(8)); paletteScroll.addView(palette);
        workspace.addView(paletteScroll,new LinearLayout.LayoutParams(dp(104),-1));

        ScrollView previewScroll=new ScrollView(this); previewScroll.setFillViewport(true); workspace.addView(previewScroll,new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout previewWrap=column(); previewWrap.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL); previewWrap.setPadding(dp(8),dp(14),dp(8),dp(18)); previewScroll.addView(previewWrap);
        LinearLayout device=column(); device.setBackground(shape(Color.WHITE,28,0xffb8c5d5)); device.setElevation(dp(4)); device.setPadding(dp(10),dp(14),dp(10),dp(14));
        previewWrap.addView(device,new LinearLayout.LayoutParams(-1,-2));
        TextView deviceHeader=label("Preview screen  •  360 × 800",11,0xff657789); deviceHeader.setGravity(Gravity.CENTER); device.addView(deviceHeader,lp(-1,30));
        previewContent=column(); previewContent.setPadding(dp(10),dp(12),dp(10),dp(12)); device.addView(previewContent,lp(-1,-2));

        ScrollView sideScroll=new ScrollView(this); sideScroll.setBackground(shape(0xffe7edf7,18,0xffd1dce9));
        LinearLayout side=column(); side.setPadding(dp(7),dp(8),dp(7),dp(8)); sideScroll.addView(side);
        workspace.addView(sideScroll,new LinearLayout.LayoutParams(dp(112),-1));
        side.addView(label("Hierarchy",13,0xff243746),lp(-1,32)); tree=column(); side.addView(tree,lp(-1,-2));
        side.addView(label("Properties",13,0xff243746),lp(-1,36));
        selectionTitle=label("Nothing selected",11,0xff526575); side.addView(selectionTitle,lp(-1,30));
        inspector=column(); side.addView(inspector,lp(-1,-2));
        refreshPalette(); refreshTree(); refreshInspector(); renderPreview();
    }

    private boolean hasVisualPreview(String component) {
        return !(component.equals("Row") || component.equals("Column") || component.equals("Spacer"));
    }

    private void showEditorSettings() {
        android.widget.LinearLayout content = column();
        content.setPadding(dp(20), dp(8), dp(20), dp(8));
        android.widget.Switch toggle = new android.widget.Switch(this);
        toggle.setText("Show component previews");
        toggle.setTextSize(15);
        toggle.setChecked(showElementPreviews);
        content.addView(toggle, lp(-1, 54));
        TextView hint = label("Show a real Android widget sample below each visible component in the palette.", 12, 0xff64748b);
        content.addView(hint, lp(-1, 54));
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Editor settings")
                .setView(content)
                .setPositiveButton("Done", (dialog, which) -> {
                    showElementPreviews = toggle.isChecked();
                    getSharedPreferences("flux_visual_editor", MODE_PRIVATE).edit()
                            .putBoolean("show_element_previews", showElementPreviews).apply();
                    refreshPalette();
                }).show();
    }

    private View createPaletteSample(String component) {
        View sample;
        if (component.equals("Text")) {
            TextView t = label("Sample text", 12, 0xff243746);
            t.setPadding(dp(7), dp(5), dp(7), dp(5)); sample = t;
        } else if (component.equals("Button")) {
            com.google.android.material.button.MaterialButton b = new com.google.android.material.button.MaterialButton(this);
            b.setText("Button"); b.setTextSize(10); b.setMinHeight(dp(34)); b.setInsetTop(0); b.setInsetBottom(0); sample = b;
        } else if (component.equals("Text field")) {
            com.google.android.material.textfield.TextInputLayout box = new com.google.android.material.textfield.TextInputLayout(this);
            box.setHint("Name");
            EditText input = new EditText(this); input.setTextSize(10); input.setSingleLine(true);
            box.addView(input, new android.view.ViewGroup.LayoutParams(-1, dp(42))); sample = box;
        } else if (component.equals("Image")) {
            ImageView image = new ImageView(this);
            image.setImageResource(android.R.drawable.ic_menu_gallery);
            image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            image.setBackground(shape(0xffe2e8f0, 8, 0xffcbd5e1)); sample = image;
        } else if (component.equals("Card")) {
            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(dp(10)); card.setCardElevation(dp(1)); card.setStrokeWidth(dp(1)); card.setStrokeColor(0xffcbd5e1);
            TextView text = label("Card content", 11, 0xff334155); text.setPadding(dp(9), dp(5), dp(9), dp(5));
            card.addView(text); sample = card;
        } else if (component.equals("Switch")) {
            PrismalSwitch toggle = new PrismalSwitch(this); toggle.setOn(true, false); sample = toggle;
        } else if (component.equals("Slider")) {
            PrismalSlider slider = new PrismalSlider(this); slider.setMaxValue(100f); slider.setValue(62f); sample = slider;
        } else if (component.equals("Tabs")) {
            PrismalTabBar tabs = new PrismalTabBar(this);
            tabs.addTab(null, "Home"); tabs.addTab(null, "Design"); tabs.addTab(null, "Code");
            tabs.setSelectedTab(1, false); sample = tabs;
        } else if (component.equals("Checkbox")) {
            CheckBox check = new CheckBox(this); check.setText("Checkbox"); check.setTextSize(11); check.setChecked(true); sample = check;
        } else {
            return null;
        }
        sample.setFocusable(false);
        sample.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (!(sample instanceof PrismalSwitch) && !(sample instanceof PrismalSlider)
                && !(sample instanceof PrismalTabBar)) {
            sample.setOnTouchListener((v, event) -> {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.97f).scaleY(0.97f).alpha(0.82f).setDuration(90).start();
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(150).start();
                }
                return true;
            });
        }
        return sample;
    }

    private void refreshPalette() {
        palette.removeAllViews();
        TextView heading = label(technology, 12, 0xff075985);
        heading.setTypeface(null, Typeface.BOLD);
        palette.addView(heading, lp(-1, 42));
        for (String component : COMPONENTS) {
            LinearLayout item = column();
            item.setPadding(dp(5), dp(5), dp(5), dp(7));
            item.setBackground(shape(Color.WHITE, 13, 0xffd5deea));
            TextView name = label(component, 12, 0xff263746);
            name.setGravity(Gravity.CENTER);
            name.setTypeface(null, Typeface.BOLD);
            item.addView(name, lp(-1, 38));
            if (showElementPreviews && hasVisualPreview(component)) {
                View sample = createPaletteSample(component);
                if (sample != null) {
                    LinearLayout sampleWrap = new LinearLayout(this);
                    sampleWrap.setGravity(Gravity.CENTER);
                    sampleWrap.setPadding(dp(3), dp(2), dp(3), dp(3));
                    sampleWrap.addView(sample, new LinearLayout.LayoutParams(-1, dp(component.equals("Image") ? 48 : 42)));
                    item.addView(sampleWrap, lp(-1, 48));
                }
            }
            palette.addView(item, lp(-1, -2));
            LinearLayout.LayoutParams margin = (LinearLayout.LayoutParams) item.getLayoutParams();
            margin.bottomMargin = dp(7);
            item.setLayoutParams(margin);
            item.setOnClickListener(v -> addNode(component));
            item.setOnTouchListener((v, event) -> {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
                }
                return false;
            });
        }
    }

    private void addNode(String type) {
        Node n=new Node(nextId++,type); nodes.add(n); selected=n; refreshTree(); refreshInspector(); renderPreview();
    }
    private void refreshTree() {
        tree.removeAllViews();
        for(Node n:nodes) {
            TextView item=label("• "+n.type+"  #"+n.id,10,selected==n?0xff075985:0xff334155);
            item.setPadding(dp(3),0,dp(2),0); item.setBackground(selected==n?shape(0xffd5eaff,8,0xff91bde5):null);
            tree.addView(item,lp(-1,34)); item.setOnClickListener(v->{selected=n;refreshTree();refreshInspector();renderPreview();});
        }
    }
    private void refreshInspector() {
        inspector.removeAllViews(); selectionTitle.setText(selected==null?"Nothing selected":"#"+selected.id+" • "+selected.type);
        if(selected==null)return;
        TextView text=label("Text / label",10,0xff526575); inspector.addView(text,lp(-1,28));
        android.widget.EditText edit=new android.widget.EditText(this); edit.setSingleLine(true); edit.setText(selected.text); edit.setTextSize(11);
        edit.setPadding(dp(5),0,dp(5),0); edit.setBackground(shape(Color.WHITE,8,0xffbdcbd9)); inspector.addView(edit,lp(-1,42));
        edit.setOnFocusChangeListener((v,focus)->{if(!focus){selected.text=edit.getText().toString();renderPreview();}});
        edit.setOnEditorActionListener((v,a,e)->{selected.text=edit.getText().toString();renderPreview();return false;});
        Button remove=new Button(this); remove.setText("Delete"); remove.setAllCaps(false); inspector.addView(remove,lp(-1,40));
        remove.setOnClickListener(v->{nodes.remove(selected);selected=nodes.isEmpty()?null:nodes.get(nodes.size()-1);refreshTree();refreshInspector();renderPreview();});
    }
    private void renderPreview() {
        previewContent.removeAllViews();
        for(Node n:nodes) {
            View element;
            if(n.type.equals("Button")) {
                Button b=new Button(this); b.setText(n.text); b.setAllCaps(false); element=b;
                b.setOnClickListener(v->Toast.makeText(this,"Preview button clicked",Toast.LENGTH_SHORT).show());
            } else if(n.type.equals("Text field")) {
                android.widget.EditText e=new android.widget.EditText(this); e.setHint(n.text); e.setSingleLine(true); element=e;
            } else if(n.type.equals("Switch")) {
                PrismalSwitch s = new PrismalSwitch(this); s.setOn(false, false); element=s;
            } else if(n.type.equals("Slider")) {
                PrismalSlider slider = new PrismalSlider(this); slider.setMaxValue(100f); slider.setValue(35f); element=slider;
            } else if(n.type.equals("Tabs")) {
                PrismalTabBar tabs = new PrismalTabBar(this);
                tabs.addTab(null, "Home"); tabs.addTab(null, "Design"); tabs.addTab(null, "Profile");
                element=tabs;
            } else if(n.type.equals("Checkbox")) {
                android.widget.CheckBox c=new android.widget.CheckBox(this); c.setText(n.text); element=c;
            } else {
                TextView t=label(n.text, n.type.equals("Text")?16:13,0xff243746); t.setPadding(dp(8),dp(8),dp(8),dp(8)); element=t;
            }
            element.setOnLongClickListener(v->{selected=n;refreshTree();refreshInspector();return true;});
            element.setBackground(selected==n?shape(0xffedf6ff,10,0xff2583c5):null);
            LinearLayout.LayoutParams p=lp(-1,-2); p.bottomMargin=dp(8); previewContent.addView(element,p);
        }
        if(nodes.isEmpty()) { TextView empty=label("Add components from the left palette",13,0xff718096); previewContent.addView(empty); }
    }
}
