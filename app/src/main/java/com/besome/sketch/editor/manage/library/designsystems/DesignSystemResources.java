package com.besome.sketch.editor.manage.library.designsystems;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.io.FileOutputStream;

import pro.sketchware.utility.FilePathUtil;

/** Generates and removes project resources owned by optional design systems. */
public final class DesignSystemResources {
    private static final String M3_FILE = "flux_material3_expressive.xml";
    private static final String CARBON_COLORS = "flux_carbon_colors.xml";
    private static final String CARBON_STYLES = "flux_carbon_styles.xml";
    private static final String CARBON_DRAWABLE = "flux_carbon_button_background.xml";

    private DesignSystemResources() {
    }

    private static File valuesDir(String projectId, String folder) {
        return new File(new FilePathUtil().getPathResource(projectId), folder);
    }

    private static boolean write(File file, String content) {
        File temporary = null;
        File backup = null;
        try {
            File parent = file.getParentFile();
            if (parent == null) return false;
            if (!parent.exists() && !parent.mkdirs()) return false;
            temporary = new File(parent, file.getName() + ".tmp");
            backup = new File(parent, file.getName() + ".bak");
            if (temporary.exists() && !temporary.delete()) return false;
            if (backup.exists() && !backup.delete()) return false;

            try (FileOutputStream output = new FileOutputStream(temporary)) {
                output.write(content.getBytes(StandardCharsets.UTF_8));
                output.flush();
                output.getFD().sync();
            }

            if (file.exists() && !file.renameTo(backup)) {
                temporary.delete();
                return false;
            }
            if (!temporary.renameTo(file)) {
                if (backup.exists()) backup.renameTo(file);
                temporary.delete();
                return false;
            }
            if (backup.exists()) backup.delete();
            return true;
        } catch (Exception e) {
            if (temporary != null && temporary.exists()) temporary.delete();
            if (backup != null && backup.exists() && !file.exists()) backup.renameTo(file);
            return false;
        }
    }

    private static void remove(File file) {
        if (file.isFile()) file.delete();
    }

    private static boolean writeValues(String projectId, String file, String xml) {
        return write(new File(valuesDir(projectId, "values"), file), xml);
    }

    private static boolean writeNightValues(String projectId, String file, String xml) {
        return write(new File(valuesDir(projectId, "values-night"), file), xml);
    }

    private static boolean writeDrawable(String projectId, String file, String xml) {
        return write(new File(valuesDir(projectId, "drawable"), file), xml);
    }

    private static boolean writeNightDrawable(String projectId, String file, String xml) {
        return write(new File(valuesDir(projectId, "drawable-night"), file), xml);
    }

    public static boolean installMaterial3Expressive(String projectId) {
        String xml = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <!-- Apply this theme to an individual View or container, not globally. -->
                    <style name="Theme.Flux.Material3Expressive" parent="Theme.Material3Expressive.DayNight.NoActionBar" />
                    <style name="Widget.Flux.Material3Expressive.Button" parent="Widget.Material3Expressive.Button" />
                </resources>
                """;
        return writeValues(projectId, M3_FILE, xml);
    }

    public static void removeMaterial3Expressive(String projectId) {
        remove(new File(valuesDir(projectId, "values"), M3_FILE));
    }

    public static boolean installCarbon(String projectId) {
        String light = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <!-- IBM Carbon Design System: White theme token mapping. -->
                    <color name="flux_carbon_background">#ffffff</color>
                    <color name="flux_carbon_layer_01">#f4f4f4</color>
                    <color name="flux_carbon_layer_02">#ffffff</color>
                    <color name="flux_carbon_text_primary">#161616</color>
                    <color name="flux_carbon_text_secondary">#525252</color>
                    <color name="flux_carbon_link_primary">#0f62fe</color>
                    <color name="flux_carbon_border_subtle">#e0e0e0</color>
                    <color name="flux_carbon_button_primary">#0f62fe</color>
                    <color name="flux_carbon_button_hover">#0353e9</color>
                    <color name="flux_carbon_text_on_button">#ffffff</color>
                </resources>
                """;
        String dark = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <!-- IBM Carbon Design System: G90 theme token mapping. -->
                    <color name="flux_carbon_background">#262626</color>
                    <color name="flux_carbon_layer_01">#393939</color>
                    <color name="flux_carbon_layer_02">#525252</color>
                    <color name="flux_carbon_text_primary">#f4f4f4</color>
                    <color name="flux_carbon_text_secondary">#c6c6c6</color>
                    <color name="flux_carbon_link_primary">#78a9ff</color>
                    <color name="flux_carbon_border_subtle">#525252</color>
                    <color name="flux_carbon_button_primary">#0f62fe</color>
                    <color name="flux_carbon_button_hover">#4589ff</color>
                    <color name="flux_carbon_text_on_button">#ffffff</color>
                </resources>
                """;
        String styles = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <!-- Apply styles only to selected controls to keep systems mixable. -->
                    <style name="Widget.FluxCarbon.Button">
                        <item name="android:background">@drawable/flux_carbon_button_background</item>
                        <item name="android:textColor">@color/flux_carbon_text_on_button</item>
                        <item name="android:minHeight">48dp</item>
                        <item name="android:paddingStart">16dp</item>
                        <item name="android:paddingEnd">16dp</item>
                        <item name="android:textAllCaps">false</item>
                    </style>
                    <style name="Widget.FluxCarbon.Surface">
                        <item name="android:background">@color/flux_carbon_layer_01</item>
                        <item name="android:padding">16dp</item>
                    </style>
                    <style name="TextAppearance.FluxCarbon.Body">
                        <item name="android:textColor">@color/flux_carbon_text_primary</item>
                        <item name="android:textSize">14sp</item>
                    </style>
                </resources>
                """;
        String drawable = """
                <?xml version="1.0" encoding="utf-8"?>
                <ripple xmlns:android="http://schemas.android.com/apk/res/android"
                    android:color="@color/flux_carbon_button_hover">
                    <item>
                        <shape android:shape="rectangle">
                            <solid android:color="@color/flux_carbon_button_primary" />
                        </shape>
                    </item>
                </ripple>
                """;

        boolean ready = writeValues(projectId, CARBON_COLORS, light)
                && writeNightValues(projectId, CARBON_COLORS, dark)
                && writeValues(projectId, CARBON_STYLES, styles)
                && writeDrawable(projectId, CARBON_DRAWABLE, drawable);
        if (!ready) removeCarbon(projectId);
        return ready;
    }

    public static void removeCarbon(String projectId) {
        remove(new File(valuesDir(projectId, "values"), CARBON_COLORS));
        remove(new File(valuesDir(projectId, "values-night"), CARBON_COLORS));
        remove(new File(valuesDir(projectId, "values"), CARBON_STYLES));
        remove(new File(valuesDir(projectId, "drawable"), CARBON_DRAWABLE));
    }


    private static boolean writeNeumorphismHelper(String projectId) {
        String source = """
                package com.flux.design;

                import android.graphics.Canvas;
                import android.graphics.ColorFilter;
                import android.graphics.Paint;
                import android.graphics.PixelFormat;
                import android.graphics.Rect;
                import android.graphics.RectF;
                import android.graphics.drawable.Drawable;
                import android.view.View;

                /** Soft dual-shadow background for native Android Views. */
                public final class FluxNeumorphicBackground extends Drawable {
                    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    private final int surfaceColor;
                    private final int darkShadowColor;
                    private final int lightShadowColor;
                    private final float cornerRadius;
                    private final float blurRadius;
                    private final float shadowOffset;
                    private int alpha = 255;
                    private ColorFilter colorFilter;

                    private FluxNeumorphicBackground(int surface, int dark, int light,
                                                      float radius, float blur, float offset) {
                        surfaceColor = surface;
                        darkShadowColor = dark;
                        lightShadowColor = light;
                        cornerRadius = Math.max(0f, radius);
                        blurRadius = Math.max(0f, blur);
                        shadowOffset = Math.max(0f, offset);
                    }

                    public static void apply(View view, int surface, int dark, int light,
                                             float radius, float blur, float offset) {
                        if (view == null) return;
                        view.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
                        view.setBackground(new FluxNeumorphicBackground(
                                surface, dark, light, radius, blur, offset));
                    }

                    private void setPaintColor(int color) {
                        paint.setColor(color);
                        paint.setAlpha(alpha);
                        paint.setColorFilter(colorFilter);
                    }

                    @Override
                    public void draw(Canvas canvas) {
                        Rect bounds = getBounds();
                        float inset = blurRadius + shadowOffset + 1f;
                        RectF shape = new RectF(bounds.left + inset, bounds.top + inset,
                                bounds.right - inset, bounds.bottom - inset);
                        if (shape.width() <= 0f || shape.height() <= 0f) return;

                        setPaintColor(surfaceColor);
                        paint.setShadowLayer(blurRadius, shadowOffset, shadowOffset, darkShadowColor);
                        canvas.drawRoundRect(shape, cornerRadius, cornerRadius, paint);

                        paint.setShadowLayer(blurRadius, -shadowOffset, -shadowOffset, lightShadowColor);
                        canvas.drawRoundRect(shape, cornerRadius, cornerRadius, paint);

                        paint.clearShadowLayer();
                        setPaintColor(surfaceColor);
                        canvas.drawRoundRect(shape, cornerRadius, cornerRadius, paint);
                    }

                    @Override public void setAlpha(int alpha) {
                        this.alpha = Math.max(0, Math.min(255, alpha));
                        invalidateSelf();
                    }
                    @Override public void setColorFilter(ColorFilter filter) {
                        colorFilter = filter;
                        invalidateSelf();
                    }
                    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
                }
                """;
        File target = new File(new FilePathUtil().getPathJava(projectId),
                "com/flux/design/FluxNeumorphicBackground.java");
        return write(target, source);
    }

    private static void removeNeumorphismHelper(String projectId) {
        remove(new File(new FilePathUtil().getPathJava(projectId),
                "com/flux/design/FluxNeumorphicBackground.java"));
    }

    public static boolean installNeumorphism(String projectId) {
        String colors = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_neu_surface">#e7ebf2</color>
                    <color name="flux_neu_shadow_dark">#b8c0cc</color>
                    <color name="flux_neu_shadow_light">#ffffff</color>
                    <color name="flux_neu_text">#303846</color>
                    <color name="flux_neu_accent">#536dfe</color>
                </resources>
                """;
        String night = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_neu_surface">#252b35</color>
                    <color name="flux_neu_shadow_dark">#171c24</color>
                    <color name="flux_neu_shadow_light">#343d4b</color>
                    <color name="flux_neu_text">#e6ebf3</color>
                    <color name="flux_neu_accent">#9aaaff</color>
                </resources>
                """;
        String drawable = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <solid android:color="@color/flux_neu_surface" />
                    <corners android:radius="14dp" />
                </shape>
                """;
        String styles = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <style name="Widget.Flux.Neumorphism.Button" parent="@android:style/Widget.Material.Button">
                        <item name="android:background">@drawable/flux_neumorphism_surface</item>
                        <item name="android:textColor">@color/flux_neu_text</item>
                        <item name="android:minHeight">48dp</item>
                        <item name="android:textAllCaps">false</item>
                        <item name="android:elevation">0dp</item>
                        <item name="android:paddingStart">20dp</item>
                        <item name="android:paddingEnd">20dp</item>
                    </style>
                    <style name="Widget.Flux.Neumorphism.Surface">
                        <item name="android:background">@drawable/flux_neumorphism_surface</item>
                        <item name="android:padding">16dp</item>
                    </style>
                    <style name="Widget.Flux.Neumorphism.Card">
                        <item name="android:background">@drawable/flux_neumorphism_surface</item>
                        <item name="android:padding">18dp</item>
                    </style>
                    <style name="Widget.Flux.Neumorphism.TextField" parent="@android:style/Widget.Material.EditText">
                        <item name="android:background">@drawable/flux_neumorphism_surface</item>
                        <item name="android:textColor">@color/flux_neu_text</item>
                        <item name="android:padding">12dp</item>
                    </style>
                    <style name="Widget.Flux.Neumorphism.Switch" parent="@android:style/Widget.Material.CompoundButton.Switch">
                        <item name="android:thumbTint">@color/flux_neu_accent</item>
                        <item name="android:trackTint">@color/flux_neu_shadow_dark</item>
                    </style>
                    <style name="TextAppearance.Flux.Neumorphism.Body">
                        <item name="android:textColor">@color/flux_neu_text</item>
                        <item name="android:textSize">14sp</item>
                    </style>
                </resources>
                """;
        boolean ready = writeValues(projectId, "flux_neumorphism.xml", colors)
                && writeNightValues(projectId, "flux_neumorphism.xml", night)
                && writeDrawable(projectId, "flux_neumorphism_surface.xml", drawable)
                && writeNightDrawable(projectId, "flux_neumorphism_surface.xml", drawable)
                && writeValues(projectId, "flux_neumorphism_styles.xml", styles)
                && writeNeumorphismHelper(projectId);
        if (!ready) removeNeumorphism(projectId);
        return ready;
    }

    public static void removeNeumorphism(String projectId) {
        remove(new File(valuesDir(projectId, "values"), "flux_neumorphism.xml"));
        remove(new File(valuesDir(projectId, "values-night"), "flux_neumorphism.xml"));
        remove(new File(valuesDir(projectId, "drawable"), "flux_neumorphism_surface.xml"));
        remove(new File(valuesDir(projectId, "drawable-night"), "flux_neumorphism_surface.xml"));
        remove(new File(valuesDir(projectId, "values"), "flux_neumorphism_styles.xml"));
        removeNeumorphismHelper(projectId);
    }

    public static boolean installNeoBrutalism(String projectId) {
        String colors = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_neo_ink">#171717</color>
                    <color name="flux_neo_paper">#fffdf5</color>
                    <color name="flux_neo_yellow">#ffe66d</color>
                    <color name="flux_neo_pink">#ff6b9d</color>
                    <color name="flux_neo_blue">#63d6ff</color>
                </resources>
                """;
        String drawable = """
                <?xml version="1.0" encoding="utf-8"?>
                <layer-list xmlns:android="http://schemas.android.com/apk/res/android">
                    <item android:left="6dp" android:top="6dp">
                        <shape android:shape="rectangle">
                            <solid android:color="@color/flux_neo_ink" />
                        </shape>
                    </item>
                    <item>
                        <shape android:shape="rectangle">
                            <solid android:color="@color/flux_neo_yellow" />
                            <stroke android:width="3dp" android:color="@color/flux_neo_ink" />
                        </shape>
                    </item>
                </layer-list>
                """;
        String surface = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <solid android:color="@color/flux_neo_paper" />
                    <stroke android:width="3dp" android:color="@color/flux_neo_ink" />
                </shape>
                """;
        String styles = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <style name="Widget.Flux.NeoBrutalism.Button" parent="@android:style/Widget.Material.Button">
                        <item name="android:background">@drawable/flux_neo_brutal_button</item>
                        <item name="android:textColor">@color/flux_neo_ink</item>
                        <item name="android:textStyle">bold</item>
                        <item name="android:textAllCaps">false</item>
                        <item name="android:minHeight">52dp</item>
                        <item name="android:paddingStart">20dp</item>
                        <item name="android:paddingEnd">20dp</item>
                        <item name="android:elevation">0dp</item>
                    </style>
                    <style name="Widget.Flux.NeoBrutalism.Surface">
                        <item name="android:background">@drawable/flux_neo_brutal_surface</item>
                        <item name="android:padding">16dp</item>
                    </style>
                    <style name="Widget.Flux.NeoBrutalism.Card">
                        <item name="android:background">@drawable/flux_neo_brutal_surface</item>
                        <item name="android:padding">18dp</item>
                    </style>
                    <style name="Widget.Flux.NeoBrutalism.TextField" parent="@android:style/Widget.Material.EditText">
                        <item name="android:background">@drawable/flux_neo_brutal_surface</item>
                        <item name="android:textColor">@color/flux_neo_ink</item>
                        <item name="android:padding">12dp</item>
                    </style>
                    <style name="Widget.Flux.NeoBrutalism.Switch" parent="@android:style/Widget.Material.CompoundButton.Switch">
                        <item name="android:thumbTint">@color/flux_neo_pink</item>
                        <item name="android:trackTint">@color/flux_neo_blue</item>
                    </style>
                    <style name="TextAppearance.Flux.NeoBrutalism.Headline">
                        <item name="android:textColor">@color/flux_neo_ink</item>
                        <item name="android:textSize">22sp</item>
                        <item name="android:textStyle">bold</item>
                    </style>
                </resources>
                """;
        boolean ready = writeValues(projectId, "flux_neo_brutalism.xml", colors)
                && writeDrawable(projectId, "flux_neo_brutal_button.xml", drawable)
                && writeDrawable(projectId, "flux_neo_brutal_surface.xml", surface)
                && writeValues(projectId, "flux_neo_brutal_styles.xml", styles);
        if (!ready) removeNeoBrutalism(projectId);
        return ready;
    }

    public static void removeNeoBrutalism(String projectId) {
        remove(new File(valuesDir(projectId, "values"), "flux_neo_brutalism.xml"));
        remove(new File(valuesDir(projectId, "drawable"), "flux_neo_brutal_button.xml"));
        remove(new File(valuesDir(projectId, "drawable"), "flux_neo_brutal_surface.xml"));
        remove(new File(valuesDir(projectId, "values"), "flux_neo_brutal_styles.xml"));
    }

    public static boolean installRetroSynthwave(String projectId) {
        String colors = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_synthwave_ink">#160b2b</color>
                    <color name="flux_synthwave_purple">#6d28d9</color>
                    <color name="flux_synthwave_pink">#ff3cac</color>
                    <color name="flux_synthwave_cyan">#26f7fd</color>
                    <color name="flux_synthwave_text">#fff4ff</color>
                </resources>
                """;
        String drawable = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <gradient android:angle="45"
                        android:startColor="@color/flux_synthwave_purple"
                        android:centerColor="@color/flux_synthwave_pink"
                        android:endColor="@color/flux_synthwave_ink"
                        android:type="linear" />
                    <corners android:radius="14dp" />
                    <stroke android:width="2dp" android:color="@color/flux_synthwave_cyan" />
                </shape>
                """;
        String surface = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <solid android:color="@color/flux_synthwave_ink" />
                    <corners android:radius="12dp" />
                    <stroke android:width="1dp" android:color="@color/flux_synthwave_pink" />
                </shape>
                """;
        String styles = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <style name="Widget.Flux.Synthwave.Button" parent="@android:style/Widget.Material.Button">
                        <item name="android:background">@drawable/flux_synthwave_button</item>
                        <item name="android:textColor">@color/flux_synthwave_text</item>
                        <item name="android:textAllCaps">false</item>
                        <item name="android:textStyle">bold</item>
                        <item name="android:minHeight">48dp</item>
                    </style>
                    <style name="Widget.Flux.Synthwave.Surface">
                        <item name="android:background">@drawable/flux_synthwave_surface</item>
                        <item name="android:padding">16dp</item>
                    </style>
                    <style name="Widget.Flux.Synthwave.Card">
                        <item name="android:background">@drawable/flux_synthwave_surface</item>
                        <item name="android:padding">18dp</item>
                    </style>
                    <style name="Widget.Flux.Synthwave.TextField" parent="@android:style/Widget.Material.EditText">
                        <item name="android:background">@drawable/flux_synthwave_surface</item>
                        <item name="android:textColor">@color/flux_synthwave_text</item>
                        <item name="android:padding">12dp</item>
                    </style>
                    <style name="Widget.Flux.Synthwave.Switch" parent="@android:style/Widget.Material.CompoundButton.Switch">
                        <item name="android:thumbTint">@color/flux_synthwave_cyan</item>
                        <item name="android:trackTint">@color/flux_synthwave_pink</item>
                    </style>
                    <style name="TextAppearance.Flux.Synthwave.Neon">
                        <item name="android:textColor">@color/flux_synthwave_cyan</item>
                        <item name="android:textStyle">bold</item>
                        <item name="android:textSize">20sp</item>
                    </style>
                </resources>
                """;
        boolean ready = writeValues(projectId, "flux_synthwave.xml", colors)
                && writeDrawable(projectId, "flux_synthwave_button.xml", drawable)
                && writeDrawable(projectId, "flux_synthwave_surface.xml", surface)
                && writeValues(projectId, "flux_synthwave_styles.xml", styles);
        if (!ready) removeRetroSynthwave(projectId);
        return ready;
    }

    public static void removeRetroSynthwave(String projectId) {
        remove(new File(valuesDir(projectId, "values"), "flux_synthwave.xml"));
        remove(new File(valuesDir(projectId, "drawable"), "flux_synthwave_button.xml"));
        remove(new File(valuesDir(projectId, "drawable"), "flux_synthwave_surface.xml"));
        remove(new File(valuesDir(projectId, "values"), "flux_synthwave_styles.xml"));
    }

    public static boolean installGlassmorphism(String projectId) {
        String colors = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_glass_surface">#66ffffff</color>
                    <color name="flux_glass_stroke">#99ffffff</color>
                    <color name="flux_glass_text">#18243a</color>
                    <color name="flux_glass_accent">#647dff</color>
                </resources>
                """;
        String night = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_glass_surface">#66313f60</color>
                    <color name="flux_glass_stroke">#668da8d8</color>
                    <color name="flux_glass_text">#f4f7ff</color>
                    <color name="flux_glass_accent">#aab8ff</color>
                </resources>
                """;
        String drawable = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <gradient android:angle="90" android:startColor="#88ffffff" android:endColor="@color/flux_glass_surface" />
                    <corners android:radius="20dp" />
                    <stroke android:width="1dp" android:color="@color/flux_glass_stroke" />
                </shape>
                """;
        String styles = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <style name="Widget.Flux.Glassmorphism.Button" parent="@android:style/Widget.Material.Button">
                        <item name="android:background">@drawable/flux_glassmorphism_surface</item>
                        <item name="android:textColor">@color/flux_glass_text</item>
                        <item name="android:textAllCaps">false</item>
                        <item name="android:minHeight">48dp</item>
                        <item name="android:elevation">0dp</item>
                    </style>
                    <style name="Widget.Flux.Glassmorphism.Surface">
                        <item name="android:background">@drawable/flux_glassmorphism_surface</item>
                        <item name="android:padding">18dp</item>
                    </style>
                    <style name="Widget.Flux.Glassmorphism.Card">
                        <item name="android:background">@drawable/flux_glassmorphism_surface</item>
                        <item name="android:padding">18dp</item>
                    </style>
                    <style name="Widget.Flux.Glassmorphism.TextField" parent="@android:style/Widget.Material.EditText">
                        <item name="android:background">@drawable/flux_glassmorphism_surface</item>
                        <item name="android:textColor">@color/flux_glass_text</item>
                        <item name="android:padding">12dp</item>
                    </style>
                    <style name="Widget.Flux.Glassmorphism.Switch" parent="@android:style/Widget.Material.CompoundButton.Switch">
                        <item name="android:thumbTint">@color/flux_glass_accent</item>
                        <item name="android:trackTint">@color/flux_glass_stroke</item>
                    </style>
                    <style name="TextAppearance.Flux.Glassmorphism.Body">
                        <item name="android:textColor">@color/flux_glass_text</item>
                        <item name="android:textSize">14sp</item>
                    </style>
                </resources>
                """;
        boolean ready = writeValues(projectId, "flux_glassmorphism.xml", colors)
                && writeNightValues(projectId, "flux_glassmorphism.xml", night)
                && writeDrawable(projectId, "flux_glassmorphism_surface.xml", drawable)
                && writeNightDrawable(projectId, "flux_glassmorphism_surface.xml", drawable)
                && writeValues(projectId, "flux_glassmorphism_styles.xml", styles);
        if (!ready) removeGlassmorphism(projectId);
        return ready;
    }

    public static void removeGlassmorphism(String projectId) {
        remove(new File(valuesDir(projectId, "values"), "flux_glassmorphism.xml"));
        remove(new File(valuesDir(projectId, "values-night"), "flux_glassmorphism.xml"));
        remove(new File(valuesDir(projectId, "drawable"), "flux_glassmorphism_surface.xml"));
        remove(new File(valuesDir(projectId, "drawable-night"), "flux_glassmorphism_surface.xml"));
        remove(new File(valuesDir(projectId, "values"), "flux_glassmorphism_styles.xml"));
    }

    public static boolean installFrostedGlass(String projectId) {
        String colors = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_frosted_surface">#99f4f8ff</color>
                    <color name="flux_frosted_stroke">#99ffffff</color>
                    <color name="flux_frosted_text">#243247</color>
                </resources>
                """;
        String night = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_frosted_surface">#99313b49</color>
                    <color name="flux_frosted_stroke">#997b8da4</color>
                    <color name="flux_frosted_text">#f4f7fc</color>
                </resources>
                """;
        String drawable = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <solid android:color="@color/flux_frosted_surface" />
                    <corners android:radius="18dp" />
                    <stroke android:width="1dp" android:color="@color/flux_frosted_stroke" />
                </shape>
                """;
        String styles = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <style name="Widget.Flux.FrostedGlass.Button" parent="@android:style/Widget.Material.Button">
                        <item name="android:background">@drawable/flux_frosted_glass_surface</item>
                        <item name="android:textColor">@color/flux_frosted_text</item>
                        <item name="android:textAllCaps">false</item>
                        <item name="android:minHeight">48dp</item>
                        <item name="android:elevation">0dp</item>
                    </style>
                    <style name="Widget.Flux.FrostedGlass.Surface">
                        <item name="android:background">@drawable/flux_frosted_glass_surface</item>
                        <item name="android:padding">18dp</item>
                    </style>
                    <style name="Widget.Flux.FrostedGlass.Card">
                        <item name="android:background">@drawable/flux_frosted_glass_surface</item>
                        <item name="android:padding">18dp</item>
                    </style>
                    <style name="Widget.Flux.FrostedGlass.TextField" parent="@android:style/Widget.Material.EditText">
                        <item name="android:background">@drawable/flux_frosted_glass_surface</item>
                        <item name="android:textColor">@color/flux_frosted_text</item>
                        <item name="android:padding">12dp</item>
                    </style>
                    <style name="Widget.Flux.FrostedGlass.Switch" parent="@android:style/Widget.Material.CompoundButton.Switch">
                        <item name="android:thumbTint">@color/flux_frosted_text</item>
                        <item name="android:trackTint">@color/flux_frosted_stroke</item>
                    </style>
                    <style name="TextAppearance.Flux.FrostedGlass.Body">
                        <item name="android:textColor">@color/flux_frosted_text</item>
                        <item name="android:textSize">14sp</item>
                    </style>
                </resources>
                """;
        boolean ready = writeValues(projectId, "flux_frosted_glass.xml", colors)
                && writeNightValues(projectId, "flux_frosted_glass.xml", night)
                && writeDrawable(projectId, "flux_frosted_glass_surface.xml", drawable)
                && writeNightDrawable(projectId, "flux_frosted_glass_surface.xml", drawable)
                && writeValues(projectId, "flux_frosted_glass_styles.xml", styles);
        if (!ready) removeFrostedGlass(projectId);
        return ready;
    }

    public static void removeFrostedGlass(String projectId) {
        remove(new File(valuesDir(projectId, "values"), "flux_frosted_glass.xml"));
        remove(new File(valuesDir(projectId, "values-night"), "flux_frosted_glass.xml"));
        remove(new File(valuesDir(projectId, "drawable"), "flux_frosted_glass_surface.xml"));
        remove(new File(valuesDir(projectId, "drawable-night"), "flux_frosted_glass_surface.xml"));
        remove(new File(valuesDir(projectId, "values"), "flux_frosted_glass_styles.xml"));
    }

    private static File liquidGlassSourceFile(String projectId) {
        return new File(new File(new FilePathUtil().getPathJava(projectId),
                "flux-generated"), "FluxLiquidGlass.kt");
    }

    /**
     * Generates reusable Compose controls backed by Kyant's real Backdrop renderer.
     * The controls share a backdrop captured by FluxLiquidGlassHost, so blur and
     * lens refraction sample the actual content behind each glass surface.
     */
    public static boolean installLiquidGlass(String projectId) {
        String kotlin = """
                package com.flux.design.liquidglass

                import androidx.compose.animation.core.animateDpAsState
                import androidx.compose.animation.core.animateFloatAsState
                import androidx.compose.foundation.background
                import androidx.compose.foundation.clickable
                import androidx.compose.foundation.gestures.detectDragGestures
                import androidx.compose.foundation.gestures.detectTapGestures
                import androidx.compose.foundation.interaction.MutableInteractionSource
                import androidx.compose.foundation.interaction.collectIsPressedAsState
                import androidx.compose.foundation.layout.Arrangement
                import androidx.compose.foundation.layout.Box
                import androidx.compose.foundation.layout.BoxScope
                import androidx.compose.foundation.layout.BoxWithConstraints
                import androidx.compose.foundation.layout.Column
                import androidx.compose.foundation.layout.ColumnScope
                import androidx.compose.foundation.layout.Row
                import androidx.compose.foundation.layout.RowScope
                import androidx.compose.foundation.layout.fillMaxSize
                import androidx.compose.foundation.layout.fillMaxWidth
                import androidx.compose.foundation.layout.height
                import androidx.compose.foundation.layout.heightIn
                import androidx.compose.foundation.layout.offset
                import androidx.compose.foundation.layout.padding
                import androidx.compose.foundation.layout.size
                import androidx.compose.foundation.layout.width
                import androidx.compose.foundation.shape.RoundedCornerShape
                import androidx.compose.foundation.selection.toggleable
                import androidx.compose.foundation.text.BasicText
                import androidx.compose.runtime.Composable
                import androidx.compose.runtime.getValue
                import androidx.compose.runtime.remember
                import androidx.compose.ui.Alignment
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.draw.clip
                import androidx.compose.ui.graphics.Color
                import androidx.compose.ui.graphics.drawscope.Stroke
                import androidx.compose.ui.graphics.graphicsLayer
                import androidx.compose.ui.input.pointer.pointerInput
                import androidx.compose.ui.semantics.Role
                import androidx.compose.ui.text.TextStyle
                import androidx.compose.ui.unit.dp
                import com.kyant.backdrop.Backdrop
                import com.kyant.backdrop.backdrops.layerBackdrop
                import com.kyant.backdrop.backdrops.rememberLayerBackdrop
                import com.kyant.backdrop.drawBackdrop
                import com.kyant.backdrop.effects.blur
                import com.kyant.backdrop.effects.lens
                import com.kyant.backdrop.effects.vibrancy
                import com.kyant.shapes.Capsule

                /**
                 * Captures the real background once. Place all Liquid Glass controls
                 * inside the content slot and pass them the supplied Backdrop.
                 */
                @Composable
                fun FluxLiquidGlassHost(
                    modifier: Modifier = Modifier,
                    background: @Composable BoxScope.() -> Unit,
                    content: @Composable BoxScope.(Backdrop) -> Unit
                ) {
                    val backdrop = rememberLayerBackdrop()
                    Box(modifier) {
                        Box(
                            Modifier.fillMaxSize().layerBackdrop(backdrop),
                            content = background
                        )
                        content(backdrop)
                    }
                }

                @Composable
                fun FluxLiquidGlassSurface(
                    backdrop: Backdrop,
                    modifier: Modifier = Modifier,
                    content: @Composable BoxScope.() -> Unit
                ) {
                    Box(
                        modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { RoundedCornerShape(24.dp) },
                            effects = {
                                vibrancy()
                                blur(12.dp.toPx())
                                lens(8.dp.toPx(), 22.dp.toPx(), depthEffect = true, chromaticAberration = true)
                            },
                            onDrawSurface = {
                                drawRect(Color.White.copy(alpha = 0.13f))
                            },
                            onDrawFront = {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.36f),
                                    style = Stroke(1.dp.toPx())
                                )
                            }
                        ),
                        content = content
                    )
                }

                @Composable
                fun FluxLiquidGlassCard(
                    backdrop: Backdrop,
                    modifier: Modifier = Modifier,
                    content: @Composable ColumnScope.() -> Unit
                ) {
                    Column(
                        modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { RoundedCornerShape(24.dp) },
                            effects = {
                                vibrancy()
                                blur(14.dp.toPx())
                                lens(9.dp.toPx(), 24.dp.toPx(), depthEffect = true, chromaticAberration = true)
                            },
                            onDrawSurface = {
                                drawRect(Color.White.copy(alpha = 0.15f))
                            },
                            onDrawFront = {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.42f),
                                    style = Stroke(1.dp.toPx())
                                )
                            }
                        ).padding(18.dp),
                        content = content
                    )
                }

                @Composable
                fun FluxLiquidGlassButton(
                    backdrop: Backdrop,
                    onClick: () -> Unit,
                    modifier: Modifier = Modifier,
                    enabled: Boolean = true,
                    content: @Composable RowScope.() -> Unit
                ) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.96f else 1f,
                        label = "Liquid Glass button press"
                    )
                    Row(
                        modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    blur(2.dp.toPx())
                                    lens(12.dp.toPx(), 24.dp.toPx(), depthEffect = true, chromaticAberration = true)
                                },
                                onDrawSurface = {
                                    drawRect(Color.White.copy(alpha = 0.20f))
                                },
                                onDrawFront = {
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.56f),
                                        style = Stroke(1.dp.toPx())
                                    )
                                }
                            )
                            .clickable(
                                enabled = enabled,
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Button,
                                onClick = onClick
                            )
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        content = content
                    )
                }

                @Composable
                fun FluxLiquidGlassSwitch(
                    backdrop: Backdrop,
                    checked: Boolean,
                    onCheckedChange: (Boolean) -> Unit,
                    modifier: Modifier = Modifier,
                    enabled: Boolean = true
                ) {
                    val thumbOffset by animateDpAsState(
                        targetValue = if (checked) 32.dp else 4.dp,
                        label = "Liquid Glass switch thumb"
                    )
                    Box(
                        modifier
                            .width(64.dp)
                            .height(36.dp)
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    blur(5.dp.toPx())
                                    lens(9.dp.toPx(), 18.dp.toPx(), depthEffect = true, chromaticAberration = true)
                                },
                                onDrawSurface = {
                                    drawRect(
                                        if (checked) Color(0x663B91FF)
                                        else Color.White.copy(alpha = 0.16f)
                                    )
                                }
                            )
                            .toggleable(
                                value = checked,
                                enabled = enabled,
                                role = Role.Switch,
                                onValueChange = onCheckedChange
                            )
                    ) {
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = thumbOffset)
                                .size(28.dp)
                                .drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { Capsule() },
                                    effects = {
                                        vibrancy()
                                        blur(3.dp.toPx())
                                        lens(7.dp.toPx(), 16.dp.toPx(), depthEffect = true, chromaticAberration = true)
                                    },
                                    onDrawSurface = {
                                        drawRect(Color.White.copy(alpha = 0.62f))
                                    },
                                    onDrawFront = {
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = 0.76f),
                                            style = Stroke(1.dp.toPx())
                                        )
                                    }
                                )
                        )
                    }
                }

                @Composable
                fun FluxLiquidGlassSlider(
                    backdrop: Backdrop,
                    value: Float,
                    onValueChange: (Float) -> Unit,
                    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
                    modifier: Modifier = Modifier
                ) {
                    val span = valueRange.endInclusive - valueRange.start
                    val fraction = if (span > 0f) {
                        ((value - valueRange.start) / span).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    BoxWithConstraints(
                        modifier = modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .pointerInput(valueRange) {
                                detectTapGestures { point ->
                                    val range = valueRange.endInclusive - valueRange.start
                                    if (range > 0f && size.width > 0) {
                                        val progress = (point.x / size.width).coerceIn(0f, 1f)
                                        onValueChange(valueRange.start + range * progress)
                                    }
                                }
                            }
                            .pointerInput(valueRange) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val range = valueRange.endInclusive - valueRange.start
                                    if (range > 0f && size.width > 0) {
                                        val progress =
                                            (change.position.x / size.width).coerceIn(0f, 1f)
                                        onValueChange(valueRange.start + range * progress)
                                    }
                                }
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { Capsule() },
                                    effects = {
                                        blur(2.dp.toPx())
                                        lens(3.dp.toPx(), 8.dp.toPx(), depthEffect = true, chromaticAberration = true)
                                    },
                                    onDrawSurface = {
                                        drawRect(Color.White.copy(alpha = 0.22f))
                                    }
                                )
                        )
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .height(6.dp)
                                .clip(Capsule())
                                .background(Color(0xCC58A6FF))
                        )
                        Box(
                            Modifier
                                .offset(x = (maxWidth - 28.dp) * fraction)
                                .size(28.dp)
                                .drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { Capsule() },
                                    effects = {
                                        vibrancy()
                                        blur(3.dp.toPx())
                                        lens(8.dp.toPx(), 18.dp.toPx(), depthEffect = true, chromaticAberration = true)
                                    },
                                    onDrawSurface = {
                                        drawRect(Color.White.copy(alpha = 0.68f))
                                    },
                                    onDrawFront = {
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = 0.82f),
                                            style = Stroke(1.dp.toPx())
                                        )
                                    }
                                )
                        )
                    }
                }

                @Composable
                fun FluxLiquidGlassNavigationBar(
                    backdrop: Backdrop,
                    items: List<String>,
                    selectedIndex: Int,
                    onSelectedIndexChange: (Int) -> Unit,
                    modifier: Modifier = Modifier
                ) {
                    Row(
                        modifier
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { RoundedCornerShape(28.dp) },
                                effects = {
                                    vibrancy()
                                    blur(12.dp.toPx())
                                    lens(8.dp.toPx(), 22.dp.toPx(), depthEffect = true, chromaticAberration = true)
                                },
                                onDrawSurface = {
                                    drawRect(Color.White.copy(alpha = 0.16f))
                                }
                            )
                            .padding(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEachIndexed { index, label ->
                            val selected = index == selectedIndex
                            Box(
                                Modifier
                                    .weight(1f)
                                    .then(
                                        if (selected) {
                                            Modifier.drawBackdrop(
                                                backdrop = backdrop,
                                                shape = { Capsule() },
                                                effects = {
                                                    vibrancy()
                                                    blur(3.dp.toPx())
                                                    lens(7.dp.toPx(), 16.dp.toPx(), depthEffect = true, chromaticAberration = true)
                                                },
                                                onDrawSurface = {
                                                    drawRect(Color.White.copy(alpha = 0.30f))
                                                }
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clip(Capsule())
                                    .clickable { onSelectedIndexChange(index) }
                                    .padding(horizontal = 8.dp, vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = label,
                                    style = TextStyle(
                                        color = if (selected) Color(0xFF17436F)
                                        else Color(0xFF475569)
                                    )
                                )
                            }
                        }
                    }
                }
                """;
        return write(liquidGlassSourceFile(projectId), kotlin);
    }

    public static void removeLiquidGlass(String projectId) {
        remove(liquidGlassSourceFile(projectId));
    }

    public static boolean installStylePack(String projectId, String id) {
        return switch (id) {
            case DesignSystemProjectConfig.NEUMORPHISM -> installNeumorphism(projectId);
            case DesignSystemProjectConfig.NEO_BRUTALISM -> installNeoBrutalism(projectId);
            case DesignSystemProjectConfig.RETRO_SYNTHWAVE -> installRetroSynthwave(projectId);
            case DesignSystemProjectConfig.GLASSMORPHISM -> installGlassmorphism(projectId);
            case DesignSystemProjectConfig.FROSTED_GLASS -> installFrostedGlass(projectId);
            default -> false;
        };
    }

    public static void removeStylePack(String projectId, String id) {
        switch (id) {
            case DesignSystemProjectConfig.NEUMORPHISM -> removeNeumorphism(projectId);
            case DesignSystemProjectConfig.NEO_BRUTALISM -> removeNeoBrutalism(projectId);
            case DesignSystemProjectConfig.RETRO_SYNTHWAVE -> removeRetroSynthwave(projectId);
            case DesignSystemProjectConfig.GLASSMORPHISM -> removeGlassmorphism(projectId);
            case DesignSystemProjectConfig.FROSTED_GLASS -> removeFrostedGlass(projectId);
        }
    }
}
