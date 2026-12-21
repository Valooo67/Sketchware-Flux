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
import com.matrix.prismal.PrismalButton;
import com.matrix.prismal.PrismalFrameLayout;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import com.matrix.prismal.PrismalSlider;
import com.matrix.prismal.PrismalTabBar;

import java.util.ArrayList;
import java.util.List;

/**
 * Flux Visual Editor: first working editor shell.
 * Keeps a live in-memory component tree and renders it without building an APK.
 */
public class VisualEditorActivity extends AppCompatActivity {
    private static final String[] TECHNOLOGIES = {
            "Android Views", "AndroidX", "Jetpack Compose"
    };
    private static final String[] DESIGN_SYSTEMS = {
            "Material 2", "Material 3", "iOS 18"
    };
    private static final String[] VISUAL_EFFECTS = {
            "None", "Liquid Glass", "Frosted Glass"
    };
    private static final String[] COMPONENTS = {
            "Text", "Button", "Text field", "Image", "Card", "Switch", "Slider", "Tabs", "Checkbox", "Row", "Column", "Spacer"
    };
    private final List<Node> nodes = new ArrayList<>();
    private LinearLayout previewContent;
    private BlurTarget previewBlurTarget;
    private LinearLayout palette;
    private LinearLayout inspector;
    private LinearLayout tree;
    private TextView selectionTitle;
    private TextView previewMode;
    private String technology = "Android Views";
    private String designSystem = "Material 3";
    private String visualEffect = "None";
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
        technology = readEditorChoice("technology", "Android Views", TECHNOLOGIES);
        designSystem = readEditorChoice("design_system", "Material 3", DESIGN_SYSTEMS);
        visualEffect = readEditorChoice("visual_effect", "None", VISUAL_EFFECTS);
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
        LinearLayout root = column();
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xffedf3fb, 0xffdce8f8, 0xfff4e8f4}));
        previewBlurTarget = new BlurTarget(this);
        previewBlurTarget.addView(root, new android.view.ViewGroup.LayoutParams(-1, -1));
        setContentView(previewBlurTarget);
        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(dp(12),0,dp(12),0);
        TextView back = label("‹",32,0xff273746); top.addView(back,lp(40,52)); back.setOnClickListener(v->finish());
        TextView title = label("Flux Visual Editor",19,0xff17212b); title.setTypeface(null,Typeface.BOLD); top.addView(title,new LinearLayout.LayoutParams(0,dp(52),1));
        Button settings = new Button(this); settings.setText("⚙"); settings.setAllCaps(false); top.addView(settings,lp(44,44));
        settings.setOnClickListener(v -> showEditorSettings());
        Button test = new Button(this); test.setText("▷ Test"); top.addView(test,lp(-2,44));
        test.setOnClickListener(v->{ testMode=!testMode; test.setText(testMode?"■ Edit":"▷ Test"); previewMode.setText(testMode?"Interactive preview • no APK build":"Live preview • changes apply instantly"); renderPreview(); });
        root.addView(top,lp(-1,56));

        addChoiceRow(root, "Technology", TECHNOLOGIES, technology, value -> {
            technology = value;
            saveEditorChoice("technology", value);
            refreshPalette();
        });
        addChoiceRow(root, "Design system", DESIGN_SYSTEMS, designSystem, value -> {
            designSystem = value;
            saveEditorChoice("design_system", value);
            refreshPalette();
            renderPreview();
        });
        addChoiceRow(root, "Visual effect", VISUAL_EFFECTS, visualEffect, value -> {
            visualEffect = value;
            saveEditorChoice("visual_effect", value);
            refreshPalette();
            renderPreview();
        });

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

    private String readEditorChoice(String key, String fallback, String[] supported) {
        String value = getSharedPreferences("flux_visual_editor", MODE_PRIVATE).getString(key, fallback);
        for (String option : supported) if (option.equals(value)) return value;
        return fallback;
    }

    private void saveEditorChoice(String key, String value) {
        getSharedPreferences("flux_visual_editor", MODE_PRIVATE).edit().putString(key, value).apply();
    }

    private interface ChoiceListener { void onChoice(String value); }

    private void addChoiceRow(LinearLayout root, String caption, String[] choices,
                              String selectedValue, ChoiceListener listener) {
        TextView heading = label(caption, 10, 0xff687789);
        heading.setPadding(dp(12), dp(2), dp(8), 0);
        root.addView(heading, lp(-1, 18));
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(8), dp(2), dp(8), dp(5));
        for (String choice : choices) {
            TextView chip = label(choice, 11, choice.equals(selectedValue) ? Color.WHITE : 0xff344256);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(11), 0, dp(11), 0);
            chip.setBackground(shape(choice.equals(selectedValue) ? 0xff2878d0 : 0xffe6ebf2, 18,
                    choice.equals(selectedValue) ? 0xff2878d0 : 0xffd5dce6));
            row.addView(chip, lp(-2, 32));
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) chip.getLayoutParams();
            params.rightMargin = dp(6);
            chip.setLayoutParams(params);
            chip.setOnClickListener(v -> {
                listener.onChoice(choice);
                for (int i = 0; i < row.getChildCount(); i++) {
                    TextView item = (TextView) row.getChildAt(i);
                    boolean active = item.getText().toString().equals(choice);
                    item.setTextColor(active ? Color.WHITE : 0xff344256);
                    item.setBackground(shape(active ? 0xff2878d0 : 0xffe6ebf2, 18,
                            active ? 0xff2878d0 : 0xffd5dce6));
                }
            });
        }
        scroll.addView(row);
        root.addView(scroll, lp(-1, 39));
    }

    private boolean isIOS18() {
        return "iOS 18".equals(designSystem);
    }

    private int accentColor() {
        return isIOS18() ? 0xff007aff : 0xff2878d0;
    }

    private GradientDrawable iosSurface(int color, int radius) {
        return shape(color, radius, 0x1f8b96a8);
    }

    private View createFrostedSurface(View content, int radius) {
        android.widget.FrameLayout surface = new android.widget.FrameLayout(this);
        GradientDrawable outline = shape(0x66ffffff, radius, 0x6695a8c4);
        surface.setBackground(outline);
        surface.setClipToOutline(true);
        BlurView blur = new BlurView(this);
        blur.setOverlayColor(0x55f8fbff);
        blur.setBackgroundColor(Color.TRANSPARENT);
        blur.setupWith(previewBlurTarget).setBlurRadius(18f);
        surface.addView(blur, new android.widget.FrameLayout.LayoutParams(-1, -1));
        android.widget.FrameLayout.LayoutParams childParams =
                new android.widget.FrameLayout.LayoutParams(-1, -1);
        surface.addView(content, childParams);
        surface.setElevation(dp(2));
        return surface;
    }

    private View createLiquidGlassSurface(View content, int radius) {
        PrismalFrameLayout glass = new PrismalFrameLayout(this);
        glass.setCornerRadius(dp(radius));
        glass.setBlurRadius(3f);
        glass.addView(content, new android.widget.FrameLayout.LayoutParams(-1, -1));
        return glass;
    }

    private View applyVisualEffect(View sample, int radius) {
        if ("Liquid Glass".equals(visualEffect)
                && !(sample instanceof PrismalFrameLayout) && !(sample instanceof PrismalButton)
                && !(sample instanceof PrismalSwitch) && !(sample instanceof PrismalSlider)
                && !(sample instanceof PrismalTabBar)) {
            return createLiquidGlassSurface(sample, radius);
        }
        if ("Frosted Glass".equals(visualEffect)) {
            return createFrostedSurface(sample, radius);
        }
        return sample;
    }

    private View createLiquidGlassButton(String text) {
        PrismalButton glass = new PrismalButton(this);
        glass.setCornerRadius(dp(14));
        glass.setBlurRadius(3f);
        TextView label = label(text, 14, Color.WHITE);
        label.setGravity(Gravity.CENTER);
        label.setTypeface(null, Typeface.BOLD);
        glass.addView(label, new android.widget.FrameLayout.LayoutParams(-1, -1));
        return glass;
    }

    private View createIOSSwitch(boolean checked) {
        android.widget.FrameLayout track = new android.widget.FrameLayout(this);
        track.setBackground(iosSurface(checked ? 0xff34c759 : 0xffd1d1d6, 20));
        android.view.View thumb = new android.view.View(this);
        thumb.setBackground(shape(Color.WHITE, 20, 0x18000000));
        android.widget.FrameLayout.LayoutParams thumbParams =
                new android.widget.FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER_VERTICAL | Gravity.START);
        thumbParams.leftMargin = dp(2);
        track.addView(thumb, thumbParams);
        thumb.setElevation(dp(2));
        if (checked) thumb.setTranslationX(dp(20));
        track.setTag(checked);
        track.setOnClickListener(v -> {
            boolean next = !Boolean.TRUE.equals(track.getTag());
            track.setTag(next);
            track.animate().scaleX(0.94f).scaleY(0.94f).setDuration(75)
                    .withEndAction(() -> track.animate().scaleX(1f).scaleY(1f).setDuration(130).start()).start();
            track.setBackground(iosSurface(next ? 0xff34c759 : 0xffd1d1d6, 20));
            thumb.animate().translationX(next ? dp(20) : 0).setDuration(180).start();
        });
        return track;
    }

    private View createIOSButton(String text) {
        TextView button = label(text, 14, Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(null, Typeface.BOLD);
        button.setBackground(iosSurface(0xff007aff, 12));
        button.setPadding(dp(14), 0, dp(14), 0);
        button.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.97f).scaleY(0.97f).alpha(0.86f).setDuration(90).start();
            } else if (event.getAction() == android.view.MotionEvent.ACTION_UP
                    || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(160).start();
            }
            return false;
        });
        return button;
    }

    private View createIOSTabs() {
        LinearLayout group = new LinearLayout(this);
        group.setGravity(Gravity.CENTER);
        group.setPadding(dp(3), dp(3), dp(3), dp(3));
        group.setBackground(iosSurface(0xffe5e5ea, 11));
        String[] names = {"Home", "Design", "Code"};
        for (int i = 0; i < names.length; i++) {
            TextView tab = label(names[i], 11, i == 0 ? 0xff1c1c1e : 0xff636366);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(dp(7), 0, dp(7), 0);
            if (i == 0) tab.setBackground(iosSurface(Color.WHITE, 9));
            group.addView(tab, new LinearLayout.LayoutParams(0, dp(30), 1));
            final int index = i;
            tab.setOnClickListener(v -> {
                for (int j = 0; j < group.getChildCount(); j++) {
                    TextView child = (TextView) group.getChildAt(j);
                    child.setBackground(j == index ? iosSurface(Color.WHITE, 9) : null);
                    child.setTextColor(j == index ? 0xff1c1c1e : 0xff636366);
                }
            });
        }
        return group;
    }

    private View createIOSCard(String text) {
        LinearLayout card = column();
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackground(iosSurface(0xfff2f2f7, 16));
        TextView title = label(text, 13, 0xff1c1c1e);
        card.addView(title, lp(-1, 30));
        return card;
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
        if (isIOS18()) {
            if (component.equals("Text")) return applyVisualEffect(label("Sample text", 12, 0xff1c1c1e), 10);
            if (component.equals("Button")) return "Liquid Glass".equals(visualEffect)
                    ? createLiquidGlassButton("Continue")
                    : applyVisualEffect(createIOSButton("Continue"), 12);
            if (component.equals("Text field")) {
                EditText input = new EditText(this);
                input.setSingleLine(true);
                input.setTextSize(11);
                input.setHint("Name");
                input.setPadding(dp(10), 0, dp(10), 0);
                input.setBackground(iosSurface(0xfff2f2f7, 10));
                return applyVisualEffect(input, 12);
            }
            if (component.equals("Image")) {
                ImageView image = new ImageView(this);
                image.setImageResource(android.R.drawable.ic_menu_gallery);
                image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                image.setBackground(iosSurface(0xffe5e5ea, 10));
                return applyVisualEffect(image, 12);
            }
            if (component.equals("Card")) return applyVisualEffect(createIOSCard("Card content"), 16);
            if (component.equals("Switch")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    PrismalSwitch toggle = new PrismalSwitch(this); toggle.setOn(true, false); return toggle;
                }
                return applyVisualEffect(createIOSSwitch(true), 20);
            }
            if (component.equals("Slider")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    PrismalSlider slider = new PrismalSlider(this); slider.setMaxValue(100f); slider.setValue(62f); return slider;
                }
                android.widget.SeekBar seek = new android.widget.SeekBar(this);
                seek.setMax(100);
                seek.setProgress(62);
                seek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff007aff));
                seek.setThumbTintList(android.content.res.ColorStateList.valueOf(0xff007aff));
                return applyVisualEffect(seek, 12);
            }
            if (component.equals("Tabs")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    PrismalTabBar tabs = new PrismalTabBar(this);
                    tabs.addTab(null, "Home"); tabs.addTab(null, "Design"); tabs.addTab(null, "Code");
                    return tabs;
                }
                return applyVisualEffect(createIOSTabs(), 20);
            }
            if (component.equals("Checkbox")) {
                CheckBox check = new CheckBox(this);
                check.setText("Checkbox");
                check.setTextSize(11);
                check.setButtonTintList(android.content.res.ColorStateList.valueOf(0xff007aff));
                check.setChecked(true);
                return applyVisualEffect(check, 10);
            }
            return null;
        }
        View sample;
        if (component.equals("Text")) {
            TextView t = label("Sample text", 12, 0xff243746);
            t.setPadding(dp(7), dp(5), dp(7), dp(5)); sample = t;
        } else if (component.equals("Button")) {
            if ("Liquid Glass".equals(visualEffect)) return createLiquidGlassButton("Button");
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
            if ("Liquid Glass".equals(visualEffect)) {
                PrismalSwitch toggle = new PrismalSwitch(this); toggle.setOn(true, false); sample = toggle;
            } else {
                android.widget.Switch toggle = new android.widget.Switch(this); toggle.setChecked(true); sample = toggle;
            }
        } else if (component.equals("Slider")) {
            if ("Liquid Glass".equals(visualEffect)) {
                PrismalSlider slider = new PrismalSlider(this); slider.setMaxValue(100f); slider.setValue(62f); sample = slider;
            } else {
                android.widget.SeekBar slider = new android.widget.SeekBar(this); slider.setMax(100); slider.setProgress(62); sample = slider;
            }
        } else if (component.equals("Tabs")) {
            if ("Liquid Glass".equals(visualEffect)) {
                PrismalTabBar tabs = new PrismalTabBar(this);
                tabs.addTab(null, "Home"); tabs.addTab(null, "Design"); tabs.addTab(null, "Code");
                tabs.setSelectedTab(1, false); sample = tabs;
            } else {
                LinearLayout tabs = new LinearLayout(this);
                tabs.setOrientation(LinearLayout.HORIZONTAL);
                tabs.setGravity(Gravity.CENTER);
                tabs.setBackground(shape(0xffe6ebf2, 10, 0xffd5dce6));
                for (String name : new String[]{"Home", "Design", "Code"}) {
                    TextView tab = label(name, 10, 0xff334155);
                    tab.setGravity(Gravity.CENTER);
                    tabs.addView(tab, new LinearLayout.LayoutParams(0, dp(32), 1));
                }
                sample = tabs;
            }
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
        if ("Liquid Glass".equals(visualEffect)
                && !(sample instanceof PrismalSwitch) && !(sample instanceof PrismalSlider)
                && !(sample instanceof PrismalTabBar)) {
            return createLiquidGlassSurface(sample, 12);
        }
        if ("Frosted Glass".equals(visualEffect)) {
            return createFrostedSurface(sample, 12);
        }
        return sample;
    }

    private void refreshPalette() {
        palette.removeAllViews();
        TextView heading = label(technology + "  /  " + designSystem + "  /  " + visualEffect, 10, 0xff075985);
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
                    int sampleWidth = component.equals("Switch") ? dp(48) : -1;
                    int sampleHeight = component.equals("Switch") ? dp(28) : dp(component.equals("Image") ? 48 : 42);
                    sampleWrap.addView(sample, new LinearLayout.LayoutParams(sampleWidth, sampleHeight));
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
        if ("Frosted Glass".equals(visualEffect)) {
            previewContent.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0xfff5f8ff, 0xffdce9fb, 0xfff4e5f4}));
        } else {
            previewContent.setBackground(isIOS18() ? iosSurface(0xfff2f2f7, 18) : null);
        }
        for(Node n:nodes) {
            View element;
            if (isIOS18() && n.type.equals("Button")) {
                element = "Liquid Glass".equals(visualEffect)
                        ? createLiquidGlassButton(n.text) : createIOSButton(n.text);
                element.setOnClickListener(v -> {
                    v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80)
                            .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(150).start()).start();
                });
            } else if (isIOS18() && n.type.equals("Text field")) {
                EditText input = new EditText(this);
                input.setSingleLine(true);
                input.setHint(n.text);
                input.setTextSize(14);
                input.setPadding(dp(12), 0, dp(12), 0);
                input.setBackground(iosSurface(0xffe5e5ea, 11));
                element = input;
            } else if (isIOS18() && n.type.equals("Card")) {
                element = createIOSCard(n.text);
            } else if (isIOS18() && n.type.equals("Switch")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    PrismalSwitch toggle = new PrismalSwitch(this); toggle.setOn(false, false); element = toggle;
                } else element = createIOSSwitch(false);
            } else if (isIOS18() && n.type.equals("Slider")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    PrismalSlider slider = new PrismalSlider(this); slider.setMaxValue(100f); slider.setValue(35f); element = slider;
                } else {
                    android.widget.SeekBar seek = new android.widget.SeekBar(this);
                    seek.setMax(100);
                    seek.setProgress(35);
                    seek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff007aff));
                    seek.setThumbTintList(android.content.res.ColorStateList.valueOf(0xff007aff));
                    element = seek;
                }
            } else if (isIOS18() && n.type.equals("Tabs")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    PrismalTabBar tabs = new PrismalTabBar(this);
                    tabs.addTab(null, "Home"); tabs.addTab(null, "Design"); tabs.addTab(null, "Profile");
                    element = tabs;
                } else element = createIOSTabs();
            } else if (isIOS18() && n.type.equals("Checkbox")) {
                CheckBox check = new CheckBox(this);
                check.setText(n.text);
                check.setButtonTintList(android.content.res.ColorStateList.valueOf(0xff007aff));
                element = check;
            } else if (isIOS18() && n.type.equals("Text")) {
                element = label(n.text, 16, 0xff1c1c1e);
            } else if (n.type.equals("Image")) {
                ImageView image = new ImageView(this);
                image.setImageResource(android.R.drawable.ic_menu_gallery);
                image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                image.setBackground(shape(0xffe2e8f0, 10, 0xffcbd5e1));
                element = image;
            } else if(n.type.equals("Button")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    element = createLiquidGlassButton(n.text);
                } else {
                    com.google.android.material.button.MaterialButton b =
                            new com.google.android.material.button.MaterialButton(this);
                    b.setText(n.text);
                    b.setAllCaps(false);
                    element=b;
                }
                element.setOnClickListener(v -> Toast.makeText(this,
                        "Preview button clicked", Toast.LENGTH_SHORT).show());
            } else if(n.type.equals("Text field")) {
                android.widget.EditText e=new android.widget.EditText(this); e.setHint(n.text); e.setSingleLine(true);
                element = "Liquid Glass".equals(visualEffect) ? createLiquidGlassSurface(e, 12) : e;
            } else if(n.type.equals("Switch")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    PrismalSwitch s = new PrismalSwitch(this); s.setOn(false, false); element=s;
                } else {
                    android.widget.Switch s = new android.widget.Switch(this); s.setChecked(false); element=s;
                }
            } else if(n.type.equals("Slider")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    PrismalSlider slider = new PrismalSlider(this); slider.setMaxValue(100f); slider.setValue(35f); element=slider;
                } else {
                    android.widget.SeekBar slider = new android.widget.SeekBar(this); slider.setMax(100); slider.setProgress(35); element=slider;
                }
            } else if(n.type.equals("Tabs")) {
                if ("Liquid Glass".equals(visualEffect)) {
                    PrismalTabBar tabs = new PrismalTabBar(this);
                    tabs.addTab(null, "Home"); tabs.addTab(null, "Design"); tabs.addTab(null, "Profile");
                    element=tabs;
                } else if (isIOS18()) {
                    element = createIOSTabs();
                } else {
                    LinearLayout tabs = new LinearLayout(this);
                    tabs.setOrientation(LinearLayout.HORIZONTAL);
                    tabs.setGravity(Gravity.CENTER);
                    tabs.setBackground(shape(0xffe6ebf2, 12, 0xffd5dce6));
                    String[] tabNames = {"Home", "Design", "Profile"};
                    for (int i = 0; i < tabNames.length; i++) {
                        TextView tab = label(tabNames[i], 11, i == 0 ? accentColor() : 0xff526575);
                        tab.setGravity(Gravity.CENTER);
                        tabs.addView(tab, new LinearLayout.LayoutParams(0, dp(38), 1));
                    }
                    element=tabs;
                }
            } else if(n.type.equals("Checkbox")) {
                android.widget.CheckBox c=new android.widget.CheckBox(this); c.setText(n.text); element=c;
            } else if (n.type.equals("Card")) {
                MaterialCardView card = new MaterialCardView(this);
                card.setRadius(dp(14));
                card.setCardElevation(dp(1));
                TextView content = label(n.text, 13, 0xff334155);
                content.setPadding(dp(12), dp(10), dp(12), dp(10));
                card.addView(content);
                element = card;
            } else {
                TextView t=label(n.text, n.type.equals("Text")?16:13, isIOS18()?0xff1c1c1e:0xff243746);
                t.setPadding(dp(8),dp(8),dp(8),dp(8)); element=t;
            }
            if ("Frosted Glass".equals(visualEffect)
                    && !(element instanceof BlurView) && !(element instanceof PrismalFrameLayout)
                    && !(element instanceof PrismalButton) && !(element instanceof PrismalSwitch)
                    && !(element instanceof PrismalSlider) && !(element instanceof PrismalTabBar)) {
                element = createFrostedSurface(element, 14);
            } else if ("Liquid Glass".equals(visualEffect)
                    && !(element instanceof PrismalFrameLayout) && !(element instanceof PrismalButton)
                    && !(element instanceof PrismalSwitch) && !(element instanceof PrismalSlider)
                    && !(element instanceof PrismalTabBar)) {
                element = createLiquidGlassSurface(element, 14);
            }
            element.setOnLongClickListener(v->{selected=n;refreshTree();refreshInspector();return true;});
            if (!isIOS18() && !"Frosted Glass".equals(visualEffect)
                    && !"Liquid Glass".equals(visualEffect)) {
                element.setBackground(selected==n?shape(0xffedf6ff,10,0xff2583c5):null);
            }
            LinearLayout.LayoutParams p=lp(n.type.equals("Switch") && isIOS18() ? 48 : -1,-2);
            if (n.type.equals("Switch") && isIOS18()) p.gravity = Gravity.END;
            p.bottomMargin=dp(8); previewContent.addView(element,p);
        }
        if(nodes.isEmpty()) { TextView empty=label("Add components from the left palette",13,0xff718096); previewContent.addView(empty); }
    }
}
