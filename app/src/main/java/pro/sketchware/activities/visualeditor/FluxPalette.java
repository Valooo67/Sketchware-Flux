package pro.sketchware.activities.visualeditor;

import android.content.Context;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.CompoundButton;
import android.widget.TextView;
import com.google.android.material.tabs.TabLayout;
import androidx.cardview.widget.CardView;
import androidx.appcompat.widget.SwitchCompat;

import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.view.ViewEditor;
import com.besome.sketch.editor.manage.library.designsystems.DesignSystemProjectConfig;
import com.besome.sketch.editor.manage.library.designsystems.DesignSystemResources;
import com.besome.sketch.editor.view.item.ItemFluxDesignView;

import java.util.HashMap;
import java.util.List;

/**
 * Adds non-Material design-system widgets directly to Sketchware's existing
 * View palette. There is deliberately no second editor or picker screen.
 */
public final class FluxPalette {
    private FluxPalette() {}

    public static void populatePalette(ViewEditor editor, Context context) {
        populatePalette(editor, context, null);
    }

    /**
     * Adds only the design systems enabled for this project. A component from
     * one library must never leak into another project merely because the app
     * itself has that library available.
     */
    public static void populatePalette(ViewEditor editor, Context context, String projectId) {
        java.util.ArrayList<String> sources = new java.util.ArrayList<>();
        // Ant Design has no official Android widget SDK. Generate its documented
        // component-token preset into this project before exposing its controls.
        if (projectId != null && !projectId.trim().isEmpty()
                && DesignSystemResources.installAntDesign(projectId)) {
            sources.add("Ant Design");
        }

        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.MATERIAL3_EXPRESSIVE)) {
            sources.add("Material 3 Expressive");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.COMPOSE_MATERIAL3)) {
            sources.add("Compose Material 3");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.CUPERTINO)) {
            sources.add("Apple HIG · iOS 18");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.LIQUID_GLASS)) {
            sources.add("Apple Liquid Glass · iOS 27");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.FLUENT_UI)) {
            sources.add("Microsoft Fluent 2");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.IBM_CARBON)) {
            sources.add("IBM Carbon");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.NEUMORPHISM)) {
            sources.add("Neumorphism");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.NEO_BRUTALISM)) {
            sources.add("Neo-Brutalism");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.RETRO_SYNTHWAVE)) {
            sources.add("Retro / Synthwave");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.GLASSMORPHISM)) {
            sources.add("Glassmorphism");
        }
        if (DesignSystemProjectConfig.isEnabled(projectId, DesignSystemProjectConfig.FROSTED_GLASS)) {
            sources.add("Frosted Glass");
        }
        sources.add("Layout primitives");

        int position = 0;
        for (String source : sources) {
            int categoryTarget = "Layout primitives".equals(source) ? 0 : 1;
            editor.paletteWidget.extraTitle(localSource(context, source), categoryTarget, source);
            List<ComponentCatalog.Entry> entries = ComponentCatalog.getEntries(source, "");
            for (ComponentCatalog.Entry entry : entries) {
                if (!isCanvasComponent(source, entry.type)) continue;
                List<String> variants = ComponentCatalog.getVariants(source, entry.type);
                String variant = variants.isEmpty() ? "Default" : variants.get(0);
                editor.createCustomWidget(createWidget(context, entry, variant, position++));
            }
        }
        editor.paletteWidget.finishExtraTitleGroups();
    }

    static boolean isCanvasComponent(String source, String type) {
        // These are not standalone Android Views in most systems. Fluent
        // has original Compose implementations for the explicitly supported
        // dialog, tooltip, pager and breadcrumb components below.
        if ("Bottom Sheet".equals(type) || "Toast".equals(type)
                || "Menu".equals(type) || "Table".equals(type)
                || "Tree".equals(type) || "File Upload".equals(type)
                || "Carousel".equals(type) || "Bottom App Bar".equals(type)
                || "Stepper".equals(type)) return false;
        if (("Dialog".equals(type) || "Tooltip".equals(type)
                || "Pagination".equals(type) || "Breadcrumb".equals(type))
                && !"Microsoft Fluent 2".equals(source)) return false;
        if (("Top App Bar".equals(type) || "Navigation Rail".equals(type)
                || "Alert".equals(type) || "Accordion".equals(type))
                && !"Microsoft Fluent 2".equals(source)) return false;

        // Only expose controls for which this source has a real runtime
        // implementation. A generic TextView is not a Carbon/Expressive widget.
        if ("Material 3 Expressive".equals(source)) {
            return isOneOf(type, "Button", "Icon Button", "Floating Action Button",
                    "Bottom Navigation");
        }
        if ("Ant Design".equals(source)) {
            return isOneOf(type, "Text", "Heading", "Button", "Icon Button", "Card",
                    "Text Field", "Text Area", "Password Field", "Search Field",
                    "Switch", "Checkbox", "Radio Button", "Slider", "Tabs",
                    "Segmented Control", "Bottom Navigation", "Progress",
                    "Circular Progress", "Spinner", "Badge", "Divider", "List Item");
        }
        if ("IBM Carbon".equals(source)) {
            return isOneOf(type, "Text", "Heading", "Button", "Icon Button", "Card",
                    "Text Field", "Text Area", "Password Field", "Search Field",
                    "Switch", "Checkbox", "Radio Button", "Slider", "Tabs",
                    "Segmented Control", "Bottom Navigation", "Progress",
                    "Circular Progress", "Spinner", "Badge", "Divider", "List Item");
        }
        if ("Ant Design".equals(source)) {
            return isOneOf(type, "Text", "Heading", "Button", "Icon Button", "Card",
                    "Text Field", "Text Area", "Password Field", "Search Field",
                    "Switch", "Checkbox", "Radio Button", "Slider", "Tabs",
                    "Segmented Control", "Bottom Navigation", "Progress",
                    "Circular Progress", "Spinner", "Badge", "Divider", "List Item");
        }
        if (isGeneratedResourceStyle(source)) {
            return isOneOf(type, "Text", "Heading", "Button", "Icon Button",
                    "Floating Action Button", "Card", "Text Field", "Text Area",
                    "Password Field", "Number Input", "Search Field", "Switch",
                    "Checkbox", "Radio Button", "Slider", "Tabs", "Segmented Control",
                    "Bottom Navigation", "Progress", "Circular Progress", "Spinner",
                    "List Item", "Badge", "Divider");
        }

        // Compose libraries expose their real control families through their
        // original component APIs. Keep this palette restricted to controls
        // that are rendered by the generated Compose host.
        if ("Compose Material 3".equals(source)) {
            return isOneOf(type, "Text", "Heading", "Button", "Icon Button", "Floating Action Button",
                    "Text Field", "Text Area", "Password Field", "Search Field", "Dropdown",
                    "Select", "Combobox", "Switch", "Checkbox", "Radio Button", "Slider",
                    "Card", "Chip", "Progress", "Circular Progress", "Spinner", "Divider",
                    "Tabs", "Segmented Control", "Bottom Navigation", "Date Picker",
                    "Time Picker", "List Item");
        }
        if ("Microsoft Fluent 2".equals(source)) {
            return isOneOf(type, "Text", "Heading", "Button", "Icon Button", "Text Field",
                    "Search Field", "Dropdown", "Select", "Switch", "Checkbox", "Radio Button",
                    "Slider", "Progress", "Circular Progress", "Spinner", "Accordion", "List Item",
                    "Segmented Control", "Tabs", "Top App Bar", "Navigation Rail",
                    "Date Picker", "Calendar", "Badge", "Alert", "Dialog", "Tooltip",
                    "Pagination", "Breadcrumb");
        }
        if ("Apple HIG · iOS 18".equals(source)) {
            return isOneOf(type, "Text", "Heading", "Button", "Icon Button", "Text Field",
                    "Search Field", "Switch", "Checkbox", "Slider", "Segmented Control",
                    "Date Picker", "Time Picker", "Bottom Navigation",
                    "Progress", "Circular Progress", "Spinner");
        }
        if ("Apple Liquid Glass · iOS 27".equals(source)) {
            return isOneOf(type, "Button", "Icon Button", "Floating Action Button", "Card",
                    "Text Field", "Search Field", "Switch", "Slider", "Tabs",
                    "Segmented Control", "Bottom Navigation");
        }
        return true;
    }

    private static boolean isOneOf(String value, String... candidates) {
        for (String candidate : candidates) if (candidate.equals(value)) return true;
        return false;
    }

    private static HashMap<String, Object> createWidget(Context context,
            ComponentCatalog.Entry entry, String variant, int position) {
        String className = viewClassFor(entry.source, entry.type);
        HashMap<String, Object> map = new HashMap<>();
        map.put("Class", "Layout primitives".equals(entry.source) ? "Layouts" : "Flux Design Systems");
        map.put("title", localComponent(context, entry.type) + " · "
                + localSource(context, entry.source));
        map.put("name", className);
        map.put("componentText", defaultText(context, entry.type));
        if ("Row".equals(entry.type)) map.put("fluxOrientation", "horizontal");
        else if ("Column".equals(entry.type)) map.put("fluxOrientation", "vertical");
        map.put("type", ViewBean.getViewTypeByTypeName(className));
        map.put("position", -position - 1);
        map.put("inject", buildInject(entry.source, entry.type, variant, className, defaultText(context, entry.type)));
        return map;
    }

    private static String viewClassFor(String source, String component) {
        if (isComposeSource(source)) return "com.flux.design.FluxDesignComposeView";
        boolean material = "Material 2".equals(source) || "Material 3".equals(source)
                || "Material 3 Expressive".equals(source);
        switch (component) {
            case "Text": case "Heading": case "List Item": case "Badge":
            case "Alert": case "Skeleton": case "Divider":
                return "TextView";
            case "Icon": case "Image": case "Avatar":
                return "ImageView";
            case "Button": case "Icon Button": case "Chip":
                return material ? "MaterialButton" : "Button";
            case "Floating Action Button":
                return "FloatingActionButton";
            case "Text Field": case "Text Area": case "Password Field":
            case "Number Input": case "Search Field":
                return "EditText";
            case "Dropdown": case "Select": case "Combobox":
                return "Spinner";
            case "Switch": return "Switch";
            case "Checkbox": return "CheckBox";
            case "Radio Button": return "RadioButton";
            case "Slider": return "SeekBar";
            case "Card": return "CardView";
            case "Tabs": case "Segmented Control":
                return "TabLayout";
            case "Bottom Navigation":
                return "BottomNavigationView";
            case "Date Picker": return "DatePicker";
            case "Time Picker": return "TimePicker";
            case "Calendar": return "CalendarView";
            case "Progress": case "Circular Progress": case "Spinner":
                return "ProgressBar";
            case "Row": case "Column": case "Container": case "Spacer":
                return "LinearLayout";
            default:
                return "TextView";
        }
    }

    private static boolean isComposeSource(String source) {
        return "Compose Material 3".equals(source)
                || "Apple HIG · iOS 18".equals(source)
                || "Apple Liquid Glass · iOS 27".equals(source)
                || "Microsoft Fluent 2".equals(source);
    }

    private static String buildInject(String source, String type, String variant, String className, String initialText) {
        StringBuilder out = new StringBuilder();
        append(out, "android:tag", "flux|" + source + "|" + type + "|" + variant);
        if (isComposeSource(source)) {
            append(out, "android:importantForAccessibility", "yes");
            append(out, "android:contentDescription", type);
            // AbstractComposeView is not a TextView, so its label must be
            // serialized as an explicit Android attribute and read by the host.
            append(out, "android:text", initialText);
            return out.toString();
        }

        String style = styleResourceFor(source, type, variant);
        if (!style.isEmpty()) append(out, "style", style);
        if ("Material 3 Expressive".equals(source)) {
            append(out, "android:theme", "@style/Theme.Flux.Material3Expressive");
        }

        // These packs own complete XML component styles. Appending generic
        // Android tint attributes afterwards would override their drawables.
        if (isGeneratedResourceStyle(source) || "IBM Carbon".equals(source)) {
            return out.toString();
        }

        boolean ios = source.startsWith("Apple");
        boolean liquid = "Apple Liquid Glass · iOS 27".equals(source);
        boolean fluent = "Microsoft Fluent 2".equals(source);
        boolean carbon = "IBM Carbon".equals(source);
        boolean ant = "Ant Design".equals(source);
        String accent = liquid ? "#4C91E8" : ios ? "#007AFF"
                : fluent ? "#0F6CBD" : carbon ? "#0F62FE"
                : ant ? "#1677FF" : "#6750A4";

        if ("Button".equals(className) || "MaterialButton".equals(className)) {
            int height = liquid ? 48 : ios ? 44 : carbon ? 48 : fluent || ant ? 32 : 40;
            append(out, "android:minHeight", height + "dp");
            append(out, "android:textAllCaps", "false");
            if ("MaterialButton".equals(className)) {
                append(out, "android:insetTop", "0dp");
                append(out, "android:insetBottom", "0dp");
            }
            append(out, "android:backgroundTint", liquid ? "#DDEAF7FF"
                    : ios ? "#FF007AFF" : accent);
            if ("MaterialButton".equals(className)) {
                append(out, "app:cornerRadius", (liquid ? "26" : ios ? "12" : carbon ? "0" : fluent ? "4" : "6") + "dp");
            }
        } else if ("EditText".equals(className)) {
            int height = liquid ? 50 : ios ? 44 : fluent || ant ? 32 : carbon ? 40 : 56;
            append(out, "android:minHeight", height + "dp");
            append(out, "android:paddingLeft", "12dp");
            append(out, "android:paddingRight", "12dp");
            append(out, "android:backgroundTint", liquid ? "#B7D7F5" : accent);
        } else if ("Switch".equals(className) || "CheckBox".equals(className)
                || "RadioButton".equals(className)) {
            append(out, "android:minHeight", ios ? "44dp" : "48dp");
            append(out, "android:buttonTint", accent);
            if (liquid && "Switch".equals(className)) {
                append(out, "android:thumbTint", "#F2FFFFFF");
                append(out, "android:trackTint", "#8FAED0");
            }
        } else if ("SeekBar".equals(className)) {
            append(out, "android:minHeight", liquid ? "48dp" : ios ? "44dp" : "48dp");
            append(out, "android:progressTint", liquid ? "#4C91E8" : accent);
            append(out, "android:secondaryProgressTint", liquid ? "#80B8ED" : accent);
            append(out, "android:thumbTint", liquid ? "#F7FFFFFF" : ios ? "#FFFFFFFF" : accent);
        } else if ("CardView".equals(className)) {
            int radius = liquid ? 24 : ios ? 14 : carbon ? 0 : 8;
            append(out, "app:cardCornerRadius", radius + "dp");
            append(out, "app:cardElevation", liquid ? "1dp" : ios ? "0dp" : "2dp");
        } else if ("TextView".equals(className)) {
            append(out, "android:textSize", ios ? "17sp" : "14sp");
        } else if ("ImageView".equals(className)) {
            append(out, "android:contentDescription", type);
            append(out, "android:scaleType", "centerInside");
        } else if ("ProgressBar".equals(className)) {
            append(out, "android:indeterminateTint", accent);
            append(out, "android:progressTint", accent);
        }
        return out.toString();
    }

    private static boolean isGeneratedResourceStyle(String source) {
        return "Neumorphism".equals(source) || "Neo-Brutalism".equals(source)
                || "Retro / Synthwave".equals(source) || "Glassmorphism".equals(source)
                || "Frosted Glass".equals(source);
    }

    public static String getStyleResourceFor(String source, String type, String variant) {
        return styleResourceFor(source, type, variant);
    }

    private static String styleResourceFor(String source, String type, String variant) {
        String component = "Button".equals(type) ? "Button"
                : "Icon Button".equals(type) ? "IconButton"
                : "Floating Action Button".equals(type) ? "FloatingActionButton"
                : "Card".equals(type) ? "Card"
                : "Text Field".equals(type) || "Text Area".equals(type)
                || "Password Field".equals(type) || "Number Input".equals(type)
                || "Search Field".equals(type) || "Dropdown".equals(type)
                || "Select".equals(type) || "Combobox".equals(type) ? "TextField"
                : "Chip".equals(type) ? "Button"
                : "Switch".equals(type) ? "Switch"
                : "Checkbox".equals(type) ? "CheckBox"
                : "Radio Button".equals(type) ? "RadioButton"
                : "Slider".equals(type) ? "Slider"
                : "Tabs".equals(type) || "Segmented Control".equals(type) ? "Tabs"
                : "Bottom Navigation".equals(type) ? "NavigationBar"
                : "Progress".equals(type) || "Circular Progress".equals(type)
                || "Spinner".equals(type) ? "Progress"
                : "Text".equals(type) || "Heading".equals(type)
                || "List Item".equals(type) ? "Text"
                : "Badge".equals(type) ? "Badge"
                : "Divider".equals(type) ? "Divider" : "";
        if (component.isEmpty()) return "";
        if ("Material 3 Expressive".equals(source)) {
            if ("Button".equals(component)) {
                String suffix = "Tonal".equals(variant) ? ".Tonal"
                        : "Outlined".equals(variant) ? ".Outlined"
                        : "Elevated".equals(variant) ? ".Elevated"
                        : "Text".equals(variant) ? ".Text" : "";
                return "@style/Widget.Flux.Material3Expressive.Button" + suffix;
            }
            if ("IconButton".equals(component)) {
                String suffix = "Tonal".equals(variant) ? ".Tonal"
                        : "Outlined".equals(variant) ? ".Outlined"
                        : "Standard".equals(variant) ? ".Standard" : ".Filled";
                return "@style/Widget.Flux.Material3Expressive.IconButton" + suffix;
            }
            if ("FloatingActionButton".equals(component)) {
                String suffix = "Large".equals(variant) ? ".Large"
                        : "Medium".equals(variant) ? ".Medium" : "";
                return "@style/Widget.Flux.Material3Expressive.FloatingActionButton" + suffix;
            }
            if ("NavigationBar".equals(component)) {
                return "@style/Widget.Flux.Material3Expressive.BottomNavigationView";
            }
        }
        if ("Ant Design".equals(source)) {
            String suffix = variant == null || variant.isEmpty()
                    ? "" : "." + styleVariantSuffix(variant);
            if ("Chip".equals(type)) return suffix.isEmpty()
                    ? "@style/Widget.FluxAnt.Chip.Default" : "@style/Widget.FluxAnt.Chip" + suffix;
            if ("List Item".equals(type)) return suffix.isEmpty()
                    ? "@style/Widget.FluxAnt.ListItem.Default" : "@style/Widget.FluxAnt.ListItem" + suffix;
            if ("Button".equals(component) || "IconButton".equals(component)
                    || "FloatingActionButton".equals(component)) {
                return suffix.isEmpty() || ".Primary".equals(suffix)
                        ? "@style/Widget.FluxAnt.Button"
                        : "@style/Widget.FluxAnt.Button" + suffix;
            }
            if ("Card".equals(component)) return suffix.isEmpty()
                    ? "@style/Widget.FluxAnt.Card" : "@style/Widget.FluxAnt.Card" + suffix;
            if ("TextField".equals(component)) return suffix.isEmpty()
                    ? "@style/Widget.FluxAnt.TextField" : "@style/Widget.FluxAnt.TextField" + suffix;
            if ("Switch".equals(component)) return "@style/Widget.FluxAnt.Switch";
            if ("CheckBox".equals(component)) return "@style/Widget.FluxAnt.CheckBox";
            if ("RadioButton".equals(component)) return "@style/Widget.FluxAnt.RadioButton";
            if ("Slider".equals(component)) return "@style/Widget.FluxAnt.Slider";
            if ("Tabs".equals(component)) return "@style/Widget.FluxAnt.Tabs";
            if ("NavigationBar".equals(component)) return "@style/Widget.FluxAnt.NavigationBar";
            if ("Progress".equals(component)) return "@style/Widget.FluxAnt.Progress";
            if ("Text".equals(component)) return "@style/Widget.FluxAnt.Text";
            if ("Badge".equals(component)) return "@style/Widget.FluxAnt.Badge";
            if ("Divider".equals(component)) return "@style/Widget.FluxAnt.Divider";
            return "";
        }
        if ("IBM Carbon".equals(source)) {
            String suffix = variant == null || variant.isEmpty()
                    ? "" : "." + styleVariantSuffix(variant);
            if ("Chip".equals(type) && !suffix.isEmpty()) {
                return "@style/Widget.FluxCarbon.Chip" + suffix;
            }
            if ("List Item".equals(type) && !suffix.isEmpty()) {
                return "@style/Widget.FluxCarbon.ListItem" + suffix;
            }
            if ("Button".equals(component) || "IconButton".equals(component)
                    || "FloatingActionButton".equals(component)) {
                return "Primary".equals(variant) || "Default".equals(variant) || suffix.isEmpty()
                        ? "@style/Widget.FluxCarbon.Button"
                        : "@style/Widget.FluxCarbon.Button" + suffix;
            }
            if ("Card".equals(component)) {
                return suffix.isEmpty() ? "@style/Widget.FluxCarbon.Surface"
                        : "@style/Widget.FluxCarbon.Card" + suffix;
            }
            if ("TextField".equals(component)) {
                return "Default".equals(variant) || suffix.isEmpty()
                        ? "@style/Widget.FluxCarbon.TextField"
                        : "@style/Widget.FluxCarbon.TextField" + suffix;
            }
            if ("Switch".equals(component)) return "@style/Widget.FluxCarbon.Switch";
            if ("CheckBox".equals(component)) return "@style/Widget.FluxCarbon.CheckBox";
            if ("RadioButton".equals(component)) return "@style/Widget.FluxCarbon.RadioButton";
            if ("Slider".equals(component)) return "@style/Widget.FluxCarbon.Slider";
            if ("Tabs".equals(component)) {
                return suffix.isEmpty() ? "@style/Widget.FluxCarbon.Tabs"
                        : "@style/Widget.FluxCarbon.Tabs" + suffix;
            }
            if ("NavigationBar".equals(component)) return "@style/Widget.FluxCarbon.NavigationBar";
            if ("Progress".equals(component)) return "@style/Widget.FluxCarbon.Progress";
            if ("Text".equals(component)) return "@style/Widget.FluxCarbon.Text";
            if ("Badge".equals(component)) return "@style/Widget.FluxCarbon.Badge";
            if ("Divider".equals(component)) return "@style/Widget.FluxCarbon.Divider";
            return "";
        }
        String family = "Neumorphism".equals(source) ? "Neumorphism"
                : "Neo-Brutalism".equals(source) ? "NeoBrutalism"
                : "Retro / Synthwave".equals(source) ? "Synthwave"
                : "Glassmorphism".equals(source) ? "Glassmorphism"
                : "Frosted Glass".equals(source) ? "FrostedGlass" : "";
        if (!family.isEmpty()) {
            if ("IconButton".equals(component) || "FloatingActionButton".equals(component)) {
                component = "Button";
            }
            if (("Button".equals(component) || "Card".equals(component)
                    || "TextField".equals(component))
                    && variant != null && !variant.isEmpty() && !"Default".equals(variant)) {
                return "@style/Widget.Flux." + family + "." + component + "."
                        + styleVariantSuffix(variant);
            }
            return "@style/Widget.Flux." + family + "." + component;
        }
        return "";
    }

    private static String styleVariantSuffix(String variant) {
        StringBuilder suffix = new StringBuilder();
        boolean upper = true;
        for (int i = 0; i < variant.length(); i++) {
            char c = variant.charAt(i);
            if (!Character.isLetterOrDigit(c)) {
                upper = true;
                continue;
            }
            suffix.append(upper ? Character.toUpperCase(c) : c);
            upper = false;
        }
        return suffix.toString();
    }

    private static void applyComposeEditorPreview(ItemFluxDesignView view,
            String source, String component, String variant, Context context) {
        int density = Math.max(1, Math.round(context.getResources().getDisplayMetrics().density));
        int background;
        int foreground = Color.rgb(32, 32, 32);
        int radius = 12;
        int stroke = Color.TRANSPARENT;
        int accent = Color.rgb(103, 80, 164);
        if ("Apple HIG · iOS 18".equals(source)) {
            background = Color.rgb(242, 242, 247);
            foreground = Color.rgb(28, 28, 30);
            accent = Color.rgb(0, 122, 255);
            radius = 12;
            stroke = Color.rgb(224, 224, 229);
        } else if ("Microsoft Fluent 2".equals(source)) {
            background = Color.rgb(243, 243, 243);
            foreground = Color.rgb(36, 36, 36);
            accent = Color.rgb(15, 108, 189);
            radius = 4;
            stroke = Color.rgb(210, 210, 210);
        } else if ("Apple Liquid Glass · iOS 27".equals(source)) {
            background = 0xDDEAF5FF;
            foreground = Color.rgb(23, 67, 111);
            accent = Color.rgb(76, 145, 232);
            radius = 24;
            stroke = 0xE6FFFFFF;
            view.setElevation(5 * density);
        } else {
            // Material 3 Compose components keep the authentic rounded,
            // tonal preview rather than receiving a foreign system's style.
            background = Color.rgb(232, 224, 247);
            foreground = Color.rgb(35, 25, 55);
            accent = Color.rgb(103, 80, 164);
            radius = 20;
        }

        boolean button = "Button".equals(component) || "Icon Button".equals(component);
        boolean card = "Card".equals(component);
        boolean field = "Text Field".equals(component) || "Search Field".equals(component);
        boolean control = "Switch".equals(component) || "Checkbox".equals(component)
                || "Radio Button".equals(component);
        if (button) {
            background = accent;
            foreground = Color.WHITE;
            view.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
            view.setGravity(Gravity.CENTER);
        } else if (card) {
            background = source.startsWith("Apple") ? 0xFFF2F2F7 : 0xFFF8F7FC;
            view.setGravity(Gravity.TOP | Gravity.START);
            view.setMinHeight(88 * density);
        } else if (field) {
            view.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            view.setMinHeight(48 * density);
        } else if (control) {
            view.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            view.setMinHeight(44 * density);
        } else {
            view.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        }

        GradientDrawable surface = new GradientDrawable();
        surface.setColor(background);
        surface.setCornerRadius(radius * density);
        if (stroke != Color.TRANSPARENT) surface.setStroke(density, stroke);
        view.setBackground(surface);
        view.setTextColor(foreground);
        view.setTextSize(14);
        view.setPadding(button ? 18 : 12, 8, button ? 18 : 12, 8);
        if (!"Apple HIG · iOS 18".equals(source)) {
            view.setElevation(Math.max(view.getElevation(), density));
        }
    }

    /**
     * Gives the existing editor canvas a source-specific native preview.
     * The component remains a regular Android ViewBean in the project XML.
     */
    public static void applyEditorPreview(View view, ViewBean bean, Context context) {
        String marker = "android:tag=\"flux|";
        int start = bean.inject == null ? -1 : bean.inject.indexOf(marker);
        if (start < 0) return;
        start += marker.length();
        int end = bean.inject.indexOf('"', start);
        if (end < 0) return;
        String[] parts = bean.inject.substring(start, end).split("\\|", 3);
        if (parts.length < 3) return;

        if (view instanceof ItemFluxDesignView composePreview) {
            String label = bean.text == null ? "" : bean.text.text;
            composePreview.setText(label == null || label.isEmpty() ? parts[1] : label);
            applyComposeEditorPreview(composePreview, parts[0], parts[1], parts[2], context);
            return;
        }

        String source = parts[0];
        String component = parts[1];
        String variant = parts[2];
        boolean liquid = "Apple Liquid Glass · iOS 27".equals(source);
        boolean neumorphism = "Neumorphism".equals(source);
        boolean neoBrutalism = "Neo-Brutalism".equals(source);
        boolean synthwave = "Retro / Synthwave".equals(source);
        boolean glassmorphism = "Glassmorphism".equals(source);
        boolean frostedGlass = "Frosted Glass".equals(source);
        boolean ios = source.startsWith("Apple");
        boolean fluent = "Microsoft Fluent 2".equals(source);
        boolean carbon = "IBM Carbon".equals(source);
        boolean ant = "Ant Design".equals(source);
        int density = Math.max(1, Math.round(context.getResources().getDisplayMetrics().density));
        int accent = liquid || ios ? Color.rgb(0, 122, 255)
                : fluent ? Color.rgb(15, 108, 189)
                : carbon ? Color.rgb(15, 98, 254)
                : ant ? Color.rgb(22, 119, 255)
                : neoBrutalism ? Color.rgb(255, 230, 109)
                : synthwave ? Color.rgb(38, 247, 253)
                : glassmorphism ? Color.rgb(100, 125, 255)
                : frostedGlass ? Color.rgb(125, 151, 185)
                : neumorphism ? Color.rgb(83, 109, 254) : Color.rgb(98, 0, 238);

        if (view instanceof SeekBar seekBar) {
            int trackHeight = carbon || fluent ? 2 : 4;
            int thumbSize = liquid ? 30 : ios ? 28 : carbon ? 12 : fluent ? 16 : ant ? 14 : 16;
            int trackColor = liquid ? 0x66D9EAFE : ios ? 0x553C91FF
                    : carbon ? 0xFFB8B8B8 : fluent ? 0xFFBDBDBD : ant ? 0xFFBFBFBF
                    : neoBrutalism ? 0xFF171717 : synthwave ? 0xFF6D28D9
                    : glassmorphism ? 0x66FFFFFF : frostedGlass ? 0x99FFFFFF
                    : neumorphism ? 0xFFB8C0CC : 0xFFCAC4D0;
            GradientDrawable background = new GradientDrawable();
            background.setColor(trackColor);
            background.setCornerRadius((carbon ? 0 : trackHeight) * density);
            GradientDrawable active = new GradientDrawable();
            active.setColor(accent);
            active.setCornerRadius((carbon ? 0 : trackHeight) * density);
            ClipDrawable clipped = new ClipDrawable(active, Gravity.LEFT, ClipDrawable.HORIZONTAL);
            LayerDrawable layers = new LayerDrawable(new Drawable[]{background, clipped});
            layers.setId(0, android.R.id.background);
            layers.setId(1, android.R.id.progress);
            layers.setLayerHeight(0, trackHeight * density);
            layers.setLayerHeight(1, trackHeight * density);
            layers.setLayerGravity(0, Gravity.CENTER_VERTICAL);
            layers.setLayerGravity(1, Gravity.CENTER_VERTICAL);
            seekBar.setProgressDrawable(layers);
            GradientDrawable thumb = new GradientDrawable();
            thumb.setShape(carbon || neoBrutalism ? GradientDrawable.RECTANGLE : GradientDrawable.OVAL);
            thumb.setColor(liquid ? 0xF5FFFFFF : carbon || neoBrutalism ? accent
                    : synthwave ? 0xFF26F7FD : Color.WHITE);
            thumb.setStroke(density, liquid ? 0xD9FFFFFF : accent);
            thumb.setSize(thumbSize * density, thumbSize * density);
            seekBar.setThumb(thumb);
            seekBar.setSplitTrack(false);
            seekBar.setElevation(liquid ? 5 * density : 1 * density);
            seekBar.setMinimumHeight((ios ? 44 : 40) * density);
            seekBar.setPadding((ios ? 14 : 8) * density, 0,
                    (ios ? 14 : 8) * density, 0);
            return;
        }

        if (view instanceof Button button) {
            int radius = liquid ? 26 : ios ? 12 : carbon ? 0 : fluent ? 4
                    : ant ? 6 : neoBrutalism ? 0 : 20;
            int height = liquid ? 48 : ios ? 44 : carbon ? 48 : fluent || ant ? 32 : 48;
            int fill = carbon ? 0xFF0F62FE : fluent ? 0xFF0F6CBD
                    : ant ? 0xFF1677FF : accent;
            GradientDrawable face = new GradientDrawable();
            if (neoBrutalism) {
                fill = "Secondary".equals(variant) ? 0xFFFF6B9D
                        : "Outline".equals(variant) || "Text".equals(variant) ? 0xFFFFFDF5 : 0xFFFFE66D;
                face.setColor(fill);
                face.setStroke(3 * density, 0xFF171717);
            } else if (synthwave) {
                if ("Outline".equals(variant) || "Ghost".equals(variant)) {
                    face.setColor(0xFF160B2B);
                } else {
                    face.setColor(0xFF6D28D9);
                    face.setGradientType(GradientDrawable.LINEAR_GRADIENT);
                    face.setOrientation(GradientDrawable.Orientation.BL_TR);
                    face.setColors(new int[]{0xFF6D28D9, 0xFFFF3CAC, 0xFF160B2B});
                }
                if (!"Ghost".equals(variant)) face.setStroke(2 * density, 0xFF26F7FD);
            } else if (glassmorphism) {
                face.setColor("Clear".equals(variant) ? 0x22FFFFFF
                        : "Tinted".equals(variant) ? 0x668A9CFF : 0x88FFFFFF);
                if (!"Borderless".equals(variant)) face.setStroke(density, 0x99FFFFFF);
            } else if (frostedGlass) {
                face.setColor("Clear Frost".equals(variant) ? 0x66F4F8FF
                        : "Tinted".equals(variant) ? 0x99C8D9F0 : 0xB3F4F8FF);
                face.setStroke(density, 0xAAFFFFFF);
            } else if (neumorphism) {
                face.setColor("Inset".equals(variant) ? 0xFFD8DEE8
                        : "Flat".equals(variant) ? 0xFFE7EBF2 : 0xFFE7EBF2);
                face.setStroke(density, "Flat".equals(variant) ? 0xFFE7EBF2
                        : "Inset".equals(variant) ? 0xFFB8C0CC : 0xFFF9FBFF);
            } else {
                face.setColor(liquid ? 0xDDEAF5FF : fill);
                if (liquid) face.setStroke(density, 0xE6FFFFFF);
                else if (fluent || ant) face.setStroke(density, fill);
            }
            face.setCornerRadius(radius * density);
            Drawable buttonBackground = face;
            if (neoBrutalism && !"Text".equals(variant)) {
                GradientDrawable shadow = new GradientDrawable();
                shadow.setColor(0xFF171717);
                LayerDrawable layered = new LayerDrawable(new Drawable[]{shadow, face});
                layered.setLayerInset(0, 6 * density, 6 * density, 0, 0);
                buttonBackground = layered;
            }
            button.setBackground(new RippleDrawable(
                    ColorStateList.valueOf(liquid ? 0x66FFFFFF : 0x33000000), buttonBackground, null));
            int textColor = liquid ? 0xFF17436F
                    : (neoBrutalism || neumorphism || glassmorphism || frostedGlass || synthwave && ("Outline".equals(variant) || "Ghost".equals(variant)))
                    ? (synthwave ? 0xFFFFF4FF : neoBrutalism ? 0xFF171717 : neumorphism ? 0xFF303846 : glassmorphism ? 0xFF18243A : 0xFF243247)
                    : Color.WHITE;
            button.setTextColor(textColor);
            button.setAllCaps(false);
            button.setMinHeight(height * density);
            button.setPadding((carbon ? 16 : 12) * density, 0,
                    (carbon ? 16 : 12) * density, 0);
            button.setGravity(carbon ? Gravity.CENTER_VERTICAL | Gravity.START : Gravity.CENTER);
            button.setElevation(liquid || neumorphism ? 5 * density : ios ? 0 : 1 * density);
            return;
        }

        if (view instanceof SwitchCompat switchView) {
            int trackColor = ios ? 0xFFE5E5EA : fluent ? 0xFFF0F0F0
                    : carbon ? 0xFF8D8D8D : ant ? 0xFFBFBFBF
                    : neoBrutalism ? 0xFF171717 : synthwave ? 0xFF6D28D9
                    : glassmorphism ? 0x66DDEBFF : frostedGlass ? 0x99E8F0FA
                    : neumorphism ? 0xFFB8C0CC : 0xFFCAC4D0;
            GradientDrawable track = new GradientDrawable();
            track.setShape(GradientDrawable.RECTANGLE);
            track.setCornerRadius(20 * density);
            track.setColor(trackColor);
            GradientDrawable thumb = new GradientDrawable();
            thumb.setShape(neoBrutalism ? GradientDrawable.RECTANGLE : GradientDrawable.OVAL);
            thumb.setColor(synthwave ? 0xFF26F7FD : Color.WHITE);
            thumb.setStroke(density, liquid ? 0xCCFFFFFF : neoBrutalism ? 0xFF171717 : 0xFFE0E0E0);
            int size = ios ? 26 : carbon ? 18 : fluent ? 12 : ant ? 18 : neoBrutalism ? 16 : 20;
            thumb.setSize(size * density, size * density);
            switchView.setTrackDrawable(track);
            switchView.setThumbDrawable(thumb);
            switchView.setShowText(false);
            switchView.setMinHeight((ios ? 44 : 40) * density);
            switchView.setThumbTintList(null);
            switchView.setTrackTintList(null);
            return;
        }

        if (view instanceof CompoundButton compound) {
            compound.setButtonTintList(ColorStateList.valueOf(accent));
        }

        if (view instanceof TabLayout tabs) {
            if (liquid) {
                tabs.setBackground(new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{0xEFFFFFFF, 0xBFE7F2FF}));
                tabs.setSelectedTabIndicatorColor(0xFF4C91E8);
                tabs.setTabIndicatorFullWidth(false);
            } else if (ios) {
                tabs.setBackgroundColor(0xFFF2F2F7);
                tabs.setSelectedTabIndicatorColor(0xFF007AFF);
                tabs.setTabIndicatorFullWidth(false);
            } else if (carbon) {
                tabs.setBackgroundColor(Color.WHITE);
                tabs.setSelectedTabIndicatorColor(0xFF0F62FE);
                tabs.setTabIndicatorFullWidth(true);
            } else if (fluent) {
                tabs.setBackgroundColor(0xFFF5F5F5);
                tabs.setSelectedTabIndicatorColor(0xFF0F6CBD);
                tabs.setTabIndicatorFullWidth(false);
            } else if (ant) {
                tabs.setBackgroundColor(Color.WHITE);
                tabs.setSelectedTabIndicatorColor(0xFF1677FF);
                tabs.setTabIndicatorFullWidth(false);
            } else if (neoBrutalism) {
                tabs.setBackgroundColor(0xFFFFFDF5);
                tabs.setSelectedTabIndicatorColor(0xFF171717);
                tabs.setTabIndicatorFullWidth(true);
            } else if (synthwave) {
                tabs.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{0xFF160B2B, 0xFF35105B}));
                tabs.setSelectedTabIndicatorColor(0xFF26F7FD);
                tabs.setTabIndicatorFullWidth(false);
            } else if (glassmorphism || frostedGlass) {
                tabs.setBackground(new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{glassmorphism ? 0x88FFFFFF : 0xCCF4F8FF,
                                glassmorphism ? 0x44FFFFFF : 0x99E8F0FA}));
                tabs.setSelectedTabIndicatorColor(accent);
                tabs.setTabIndicatorFullWidth(false);
            } else if (neumorphism) {
                tabs.setBackgroundColor(0xFFE7EBF2);
                tabs.setSelectedTabIndicatorColor(0xFF536DFE);
                tabs.setTabIndicatorFullWidth(false);
            }
        }

        if (view instanceof EditText editText) {
            GradientDrawable field = new GradientDrawable();
            int radius = liquid ? 18 : ios ? 10 : carbon ? 0 : fluent ? 4
                    : ant ? 6 : neoBrutalism ? 0 : synthwave ? 12 : 14;
            int fieldColor = liquid ? 0xBFFFFFFF : ios ? 0xFFF2F2F7
                    : carbon ? 0xFFF4F4F4 : fluent ? 0xFFFFFFFF
                    : ant ? 0xFFFFFFFF
                    : neoBrutalism ? ("Outlined".equals(variant) ? 0x00FFFFF5 : 0xFFFFE66D)
                    : synthwave ? ("Holographic".equals(variant) ? 0xFF35105B : 0xFF160B2B)
                    : glassmorphism ? ("Borderless".equals(variant) ? 0x22FFFFFF
                            : "Tinted".equals(variant) ? 0x668A9CFF : 0x66FFFFFF)
                    : frostedGlass ? ("Clear Frost".equals(variant) ? 0x66F4F8FF
                            : "Tinted".equals(variant) ? 0x99C8D9F0 : 0xB3F4F8FF)
                    : neumorphism ? ("Raised".equals(variant) ? 0xFFF2F5FA : 0xFFE7EBF2)
                    : 0xFFF5F5F5;
            field.setColor(fieldColor);
            field.setCornerRadius(radius * density);
            int fieldStroke = liquid ? 0xBFFFFFFF : ios ? 0xFFE0E0E5
                    : fluent ? 0xFF8A8886 : carbon ? 0xFF8D8D8D
                    : ant ? 0xFFD9D9D9 : neoBrutalism ? 0xFF171717
                    : synthwave ? 0xFF26F7FD : glassmorphism || frostedGlass ? 0xCCFFFFFF
                    : neumorphism ? 0xFFB8C0CC : 0xFFCAC4D0;
            int fieldStrokeWidth = neoBrutalism ? 3 * density
                    : synthwave ? 2 * density
                    : "Underline".equals(variant) || "Borderless".equals(variant) ? 0 : density;
            if (fieldStrokeWidth > 0) field.setStroke(fieldStrokeWidth, fieldStroke);
            editText.setBackground(field);
            editText.setPadding(14 * density, 0, 14 * density, 0);
            editText.setTextColor(0xFF1C1C1E);
            editText.setHintTextColor(0xFF8E8E93);
            editText.setMinHeight((liquid ? 50 : ios ? 44 : carbon ? 40 : fluent || ant ? 32 : 56) * density);
        }

        if (view instanceof CardView card) {
            int radius = liquid || ios ? 14 : carbon ? 0 : fluent || ant ? 8
                    : neoBrutalism ? 0 : synthwave ? 14 : glassmorphism ? 20
                    : frostedGlass ? 18 : 14;
            card.setRadius(radius * density);
            card.setCardElevation(ios || carbon ? 0 : neumorphism ? 6 * density : 2 * density);
            int cardColor = liquid || ios ? 0xFFF2F2F7
                    : carbon ? 0xFFF4F4F4 : fluent ? 0xFFFFFFFF
                    : ant ? 0xFFFFFFFF
                    : neoBrutalism ? ("Hard Shadow".equals(variant) ? 0xFFFFE66D
                            : "Outline".equals(variant) ? 0x00FFFFF5 : 0xFFFFFDF5)
                    : synthwave ? ("Holo".equals(variant) ? 0xFF35105B : 0xFF160B2B)
                    : glassmorphism ? ("Tinted Glass".equals(variant) ? 0x668A9CFF
                            : "Clear".equals(variant) ? 0x22FFFFFF : 0x66FFFFFF)
                    : frostedGlass ? ("Clear Frost".equals(variant) ? 0x66F4F8FF
                            : 0xB3F4F8FF)
                    : neumorphism ? ("Inset".equals(variant) ? 0xFFD8DEE8 : 0xFFE7EBF2)
                    : 0xFFF5F5F5;
            card.setCardBackgroundColor(cardColor);
        }

        if (view instanceof TextView text) {
            if (ios) {
                text.setTextSize(liquid ? 16 : 17);
                text.setTextColor(0xFF1C1C1E);
            } else if (carbon) {
                text.setTextSize(14);
                text.setTextColor(0xFF161616);
            } else if (fluent) {
                text.setTextSize(14);
                text.setTextColor(0xFF242424);
            } else if (ant) {
                text.setTextSize(14);
                text.setTextColor(0xFF262626);
            } else if (neoBrutalism) {
                text.setTextSize(14);
                text.setTextColor(0xFF171717);
                text.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            } else if (synthwave) {
                text.setTextSize(15);
                text.setTextColor(0xFF26F7FD);
                text.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            } else if (neumorphism) {
                text.setTextSize(14);
                text.setTextColor(0xFF303846);
            } else if (glassmorphism || frostedGlass) {
                text.setTextSize(14);
                text.setTextColor(0xFF243247);
            }
        }
    }

    private static void append(StringBuilder out, String name, String value) {
        if (out.length() > 0) out.append(' ');
        out.append(name).append("=\"")
                .append(value.replace("&", "&amp;").replace("\"", "&quot;"))
                .append("\"");
    }

    private static String localSource(Context c, String source) {
        if ("Apple Liquid Glass · iOS 27".equals(source)) return "iOS 27 · Liquid Glass";
        if ("Apple HIG · iOS 18".equals(source)) return "iOS 18";
        if ("Microsoft Fluent 2".equals(source)) return "Fluent 2";
        if ("Compose Material 3".equals(source)) return "Compose Material 3";
        if ("Material 3 Expressive".equals(source)) return "Material 3 Expressive";
        if ("Retro / Synthwave".equals(source)) return "Synthwave";
        if ("Layout primitives".equals(source)) return "Макет";
        return source;
    }

    private static String defaultText(Context c, String type) {
        if (!"ru".equals(c.getResources().getConfiguration().getLocales().get(0).getLanguage()))
            return ComponentCatalog.defaultText(type);
        switch (type) {
            case "Text": return "Ваш текст";
            case "Heading": return "Заголовок";
            case "Button": return "Продолжить";
            case "Text Field": return "Введите текст";
            case "Text Area": return "Напишите сообщение";
            case "Password Field": return "Пароль";
            case "Number Input": return "0";
            case "Search Field": return "Поиск";
            case "Switch": return "Переключатель";
            case "Checkbox": return "Флажок";
            case "Radio Button": return "Вариант";
            case "Slider": return "Ползунок";
            case "Stepper": return "1";
            case "Tabs": return "Главная";
            case "Card": return "Карточка";
            case "Image": return "Изображение";
            default: return ComponentCatalog.defaultText(type);
        }
    }

    private static String localComponent(Context c, String type) {
        if (!"ru".equals(c.getResources().getConfiguration().getLocales().get(0).getLanguage()))
            return type;
        switch (type) {
            case "Text": return "Текст";
            case "Heading": return "Заголовок";
            case "Icon": return "Значок";
            case "Button": return "Кнопка";
            case "Icon Button": return "Кнопка со значком";
            case "Floating Action Button": return "Плавающая кнопка";
            case "Text Field": return "Текстовое поле";
            case "Text Area": return "Многострочное поле";
            case "Password Field": return "Поле пароля";
            case "Number Input": return "Числовое поле";
            case "Search Field": return "Поиск";
            case "Dropdown": return "Выпадающий список";
            case "Select": return "Выбор";
            case "Combobox": return "Комбинированный список";
            case "Switch": return "Переключатель";
            case "Checkbox": return "Флажок";
            case "Radio Button": return "Радиокнопка";
            case "Slider": return "Ползунок";
            case "Stepper": return "Счётчик";
            case "Segmented Control": return "Сегментированный переключатель";
            case "Tabs": return "Вкладки";
            case "Card": return "Карточка";
            case "List Item": return "Элемент списка";
            case "Accordion": return "Аккордеон";
            case "Chip": return "Чип";
            case "Badge": return "Метка";
            case "Avatar": return "Аватар";
            case "Progress": return "Прогресс";
            case "Circular Progress": return "Круговой индикатор";
            case "Spinner": return "Загрузка";
            case "Skeleton": return "Скелетон";
            case "Divider": return "Разделитель";
            case "Top App Bar": return "Верхняя панель";
            case "Bottom App Bar": return "Нижняя панель";
            case "Bottom Navigation": return "Нижняя навигация";
            case "Navigation Rail": return "Боковая навигация";
            case "Dialog": return "Диалог";
            case "Bottom Sheet": return "Нижняя панель";
            case "Alert": return "Уведомление";
            case "Toast": return "Сообщение";
            case "Tooltip": return "Подсказка";
            case "Menu": return "Меню";
            case "Breadcrumb": return "Навигационная цепочка";
            case "Pagination": return "Пагинация";
            case "Table": return "Таблица";
            case "Date Picker": return "Выбор даты";
            case "Time Picker": return "Выбор времени";
            case "Calendar": return "Календарь";
            case "Image": return "Изображение";
            case "Carousel": return "Карусель";
            case "File Upload": return "Загрузка файла";
            case "Tree": return "Дерево";
            case "Row": return "Строка";
            case "Column": return "Столбец";
            case "Container": return "Контейнер";
            case "Spacer": return "Пустое пространство";
            default: return type;
        }
    }
}
