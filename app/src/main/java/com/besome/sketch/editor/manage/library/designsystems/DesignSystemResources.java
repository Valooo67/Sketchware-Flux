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
        try {
            File parent = file.getParentFile();
            if (parent == null) return false;
            if (!parent.exists() && !parent.mkdirs()) return false;
            File temporary = new File(parent, file.getName() + ".tmp");
            try (FileOutputStream output = new FileOutputStream(temporary)) {
                output.write(content.getBytes(StandardCharsets.UTF_8));
                output.flush();
                output.getFD().sync();
            }
            if (file.exists() && !file.delete()) {
                temporary.delete();
                return false;
            }
            return temporary.renameTo(file);
        } catch (Exception e) {
            return false;
        }
    }

    private static void remove(File file) {
        if (file.isFile()) file.delete();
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
        return write(new File(valuesDir(projectId, "values"), M3_FILE), xml);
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

        return write(new File(valuesDir(projectId, "values"), CARBON_COLORS), light)
                && write(new File(valuesDir(projectId, "values-night"), CARBON_COLORS), dark)
                && write(new File(valuesDir(projectId, "values"), CARBON_STYLES), styles)
                && write(new File(valuesDir(projectId, "drawable"), CARBON_DRAWABLE), drawable);
    }

    public static void removeCarbon(String projectId) {
        remove(new File(valuesDir(projectId, "values"), CARBON_COLORS));
        remove(new File(valuesDir(projectId, "values-night"), CARBON_COLORS));
        remove(new File(valuesDir(projectId, "values"), CARBON_STYLES));
        remove(new File(valuesDir(projectId, "drawable"), CARBON_DRAWABLE));
    }
}
