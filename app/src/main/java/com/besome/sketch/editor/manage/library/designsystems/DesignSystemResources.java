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
                    <style name="Widget.Flux.Material3Expressive.Button.Tonal" parent="Widget.Material3Expressive.Button.TonalButton" />
                    <style name="Widget.Flux.Material3Expressive.Button.Outlined" parent="Widget.Material3Expressive.Button.OutlinedButton" />
                    <style name="Widget.Flux.Material3Expressive.Button.Elevated" parent="Widget.Material3Expressive.Button.ElevatedButton" />
                    <style name="Widget.Flux.Material3Expressive.Button.Text" parent="Widget.Material3Expressive.Button.TextButton" />
                    <style name="Widget.Flux.Material3Expressive.IconButton" parent="Widget.Material3Expressive.Button.IconButton" />
                    <style name="Widget.Flux.Material3Expressive.IconButton.Filled" parent="Widget.Material3Expressive.Button.IconButton.Filled" />
                    <style name="Widget.Flux.Material3Expressive.IconButton.Tonal" parent="Widget.Material3Expressive.Button.IconButton.Tonal" />
                    <style name="Widget.Flux.Material3Expressive.IconButton.Outlined" parent="Widget.Material3Expressive.Button.IconButton.Outlined" />
                    <style name="Widget.Flux.Material3Expressive.IconButton.Standard" parent="Widget.Material3Expressive.Button.IconButton.Standard" />
                    <style name="Widget.Flux.Material3Expressive.FloatingActionButton" parent="Widget.Material3Expressive.FloatingActionButton" />
                    <style name="Widget.Flux.Material3Expressive.FloatingActionButton.Medium" parent="Widget.Material3Expressive.FloatingActionButton.Medium" />
                    <style name="Widget.Flux.Material3Expressive.FloatingActionButton.Large" parent="Widget.Material3Expressive.FloatingActionButton.Large" />
                    <style name="Widget.Flux.Material3Expressive.BottomNavigationView" parent="Widget.Material3Expressive.BottomNavigationView" />
                </resources>
                """;
        return writeValues(projectId, M3_FILE, xml);
    }

    public static void removeMaterial3Expressive(String projectId) {
        remove(new File(valuesDir(projectId, "values"), M3_FILE));
    }

    /**
     * Ant Design has no official Android widget SDK. This project-scoped
     * resource pack applies Ant Design's documented component tokens and
     * variant geometry to the existing native Android controls.
     */
    public static boolean installAntDesign(String projectId) {
        String light = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_ant_primary">#1677ff</color>
                    <color name="flux_ant_primary_hover">#4096ff</color>
                    <color name="flux_ant_surface">#ffffff</color>
                    <color name="flux_ant_fill">#f5f5f5</color>
                    <color name="flux_ant_text">#000000e0</color>
                    <color name="flux_ant_secondary">#00000073</color>
                    <color name="flux_ant_border">#d9d9d9</color>
                    <color name="flux_ant_danger">#ff4d4f</color>
                </resources>
                """;
        String dark = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <color name="flux_ant_primary">#1668dc</color>
                    <color name="flux_ant_primary_hover">#3c89e8</color>
                    <color name="flux_ant_surface">#141414</color>
                    <color name="flux_ant_fill">#1f1f1f</color>
                    <color name="flux_ant_text">#ffffffd9</color>
                    <color name="flux_ant_secondary">#ffffff73</color>
                    <color name="flux_ant_border">#424242</color>
                    <color name="flux_ant_danger">#ff7875</color>
                </resources>
                """;
        String primaryButton = """
                <?xml version="1.0" encoding="utf-8"?>
                <ripple xmlns:android="http://schemas.android.com/apk/res/android" android:color="@color/flux_ant_primary_hover">
                    <item><shape android:shape="rectangle"><solid android:color="@color/flux_ant_primary"/><corners android:radius="6dp"/></shape></item>
                </ripple>
                """;
        String defaultButton = """
                <?xml version="1.0" encoding="utf-8"?>
                <ripple xmlns:android="http://schemas.android.com/apk/res/android" android:color="@color/flux_ant_fill">
                    <item><shape android:shape="rectangle"><solid android:color="@color/flux_ant_surface"/><corners android:radius="6dp"/><stroke android:width="1dp" android:color="@color/flux_ant_border"/></shape></item>
                </ripple>
                """;
        String dashedButton = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <solid android:color="@color/flux_ant_surface"/><corners android:radius="6dp"/>
                    <stroke android:width="1dp" android:color="@color/flux_ant_border" android:dashWidth="4dp" android:dashGap="3dp"/>
                </shape>
                """;
        String field = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <solid android:color="@color/flux_ant_surface"/><corners android:radius="6dp"/>
                    <stroke android:width="1dp" android:color="@color/flux_ant_border"/>
                </shape>
                """;
        String card = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <solid android:color="@color/flux_ant_surface"/><corners android:radius="8dp"/>
                    <stroke android:width="1dp" android:color="@color/flux_ant_border"/>
                </shape>
                """;
        String styles = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <style name="Widget.FluxAnt.Button" parent="@android:style/Widget.Material.Button">
                        <item name="android:background">@drawable/flux_ant_button_primary</item>
                        <item name="android:textColor">@color/flux_ant_surface</item>
                        <item name="android:textAllCaps">false</item>
                        <item name="android:minHeight">32dp</item>
                        <item name="android:elevation">0dp</item>
                    </style>
                    <style name="Widget.FluxAnt.Button.Primary" parent="Widget.FluxAnt.Button"/>
                    <style name="Widget.FluxAnt.Button.Default" parent="Widget.FluxAnt.Button">
                        <item name="android:background">@drawable/flux_ant_button_default</item>
                        <item name="android:textColor">@color/flux_ant_text</item>
                    </style>
                    <style name="Widget.FluxAnt.Button.Dashed" parent="Widget.FluxAnt.Button.Default">
                        <item name="android:background">@drawable/flux_ant_button_dashed</item>
                    </style>
                    <style name="Widget.FluxAnt.Button.Text" parent="Widget.FluxAnt.Button">
                        <item name="android:background">@android:color/transparent</item>
                        <item name="android:textColor">@color/flux_ant_text</item>
                    </style>
                    <style name="Widget.FluxAnt.Button.Link" parent="Widget.FluxAnt.Button">
                        <item name="android:background">@android:color/transparent</item>
                        <item name="android:textColor">@color/flux_ant_primary</item>
                    </style>
                    <style name="Widget.FluxAnt.Card">
                        <item name="android:background">@drawable/flux_ant_card</item>
                        <item name="cardBackgroundColor">@color/flux_ant_surface</item>
                        <item name="cardCornerRadius">8dp</item>
                        <item name="cardElevation">0dp</item>
                        <item name="android:padding">16dp</item>
                    </style>
                    <style name="Widget.FluxAnt.Card.Default" parent="Widget.FluxAnt.Card"/>
                    <style name="Widget.FluxAnt.Card.Bordered" parent="Widget.FluxAnt.Card"/>
                    <style name="Widget.FluxAnt.Card.Hoverable" parent="Widget.FluxAnt.Card">
                        <item name="cardElevation">4dp</item>
                    </style>
                    <style name="Widget.FluxAnt.TextField" parent="@android:style/Widget.Material.EditText">
                        <item name="android:background">@drawable/flux_ant_field</item>
                        <item name="android:textColor">@color/flux_ant_text</item>
                        <item name="android:hintTextColor">@color/flux_ant_secondary</item>
                        <item name="android:minHeight">32dp</item>
                        <item name="android:paddingStart">11dp</item>
                        <item name="android:paddingEnd">11dp</item>
                    </style>
                    <style name="Widget.FluxAnt.TextField.Outlined" parent="Widget.FluxAnt.TextField"/>
                    <style name="Widget.FluxAnt.TextField.Filled" parent="Widget.FluxAnt.TextField">
                        <item name="android:background">@color/flux_ant_fill</item>
                    </style>
                    <style name="Widget.FluxAnt.TextField.Borderless" parent="Widget.FluxAnt.TextField">
                        <item name="android:background">@android:color/transparent</item>
                    </style>
                    <style name="Widget.FluxAnt.Switch" parent="@android:style/Widget.Material.CompoundButton.Switch">
                        <item name="android:thumbTint">@color/flux_ant_surface</item>
                        <item name="android:trackTint">@color/flux_ant_primary</item>
                    </style>
                    <style name="Widget.FluxAnt.CheckBox"><item name="android:buttonTint">@color/flux_ant_primary</item><item name="android:textColor">@color/flux_ant_text</item></style>
                    <style name="Widget.FluxAnt.RadioButton"><item name="android:buttonTint">@color/flux_ant_primary</item><item name="android:textColor">@color/flux_ant_text</item></style>
                    <style name="Widget.FluxAnt.Slider"><item name="android:progressTint">@color/flux_ant_primary</item><item name="android:thumbTint">@color/flux_ant_primary</item><item name="android:progressBackgroundTint">@color/flux_ant_border</item></style>
                    <style name="Widget.FluxAnt.Tabs"><item name="tabIndicatorColor">@color/flux_ant_primary</item><item name="tabIndicatorHeight">2dp</item><item name="tabTextColor">@color/flux_ant_secondary</item><item name="tabSelectedTextColor">@color/flux_ant_text</item></style>
                    <style name="Widget.FluxAnt.Tabs.Card" parent="Widget.FluxAnt.Tabs"><item name="tabIndicatorHeight">0dp</item></style>
                    <style name="Widget.FluxAnt.Tabs.Line" parent="Widget.FluxAnt.Tabs"/>
                    <style name="Widget.FluxAnt.Tabs.Pill" parent="Widget.FluxAnt.Tabs"><item name="tabIndicatorHeight">0dp</item></style>
                    <style name="Widget.FluxAnt.NavigationBar"><item name="android:background">@color/flux_ant_surface</item><item name="itemIconTint">@color/flux_ant_primary</item><item name="itemTextColor">@color/flux_ant_text</item></style>
                    <style name="Widget.FluxAnt.Progress"><item name="android:indeterminateTint">@color/flux_ant_primary</item><item name="android:progressTint">@color/flux_ant_primary</item></style>
                    <style name="Widget.FluxAnt.Text"><item name="android:textColor">@color/flux_ant_text</item><item name="android:textSize">14sp</item></style>
                    <style name="Widget.FluxAnt.Badge"><item name="android:background">@color/flux_ant_primary</item><item name="android:textColor">@color/flux_ant_surface</item><item name="android:textSize">12sp</item><item name="android:paddingLeft">6dp</item><item name="android:paddingRight">6dp</item></style>
                    <style name="Widget.FluxAnt.Divider"><item name="android:background">@color/flux_ant_border</item><item name="android:minHeight">1dp</item></style>
                    <style name="Widget.FluxAnt.Chip.Default"><item name="android:background">@color/flux_ant_fill</item><item name="android:textColor">@color/flux_ant_text</item></style>
                    <style name="Widget.FluxAnt.Chip.Checkable"><item name="android:background">@color/flux_ant_primary</item><item name="android:textColor">@color/flux_ant_surface</item></style>
                    <style name="Widget.FluxAnt.Chip.Closable"><item name="android:background">@color/flux_ant_fill</item><item name="android:textColor">@color/flux_ant_primary</item></style>
                    <style name="Widget.FluxAnt.ListItem.Default" parent="Widget.FluxAnt.Text"><item name="android:minHeight">48dp</item></style>
                    <style name="Widget.FluxAnt.ListItem.Meta" parent="Widget.FluxAnt.Text"><item name="android:minHeight">64dp</item></style>
                    <style name="Widget.FluxAnt.ListItem.Actions" parent="Widget.FluxAnt.Text"><item name="android:minHeight">56dp</item></style>
                </resources>
                """;
        boolean ready = writeValues(projectId, "flux_ant_design.xml", light)
                && writeNightValues(projectId, "flux_ant_design.xml", dark)
                && writeDrawable(projectId, "flux_ant_button_primary.xml", primaryButton)
                && writeDrawable(projectId, "flux_ant_button_default.xml", defaultButton)
                && writeDrawable(projectId, "flux_ant_button_dashed.xml", dashedButton)
                && writeDrawable(projectId, "flux_ant_field.xml", field)
                && writeDrawable(projectId, "flux_ant_card.xml", card)
                && writeValues(projectId, "flux_ant_styles.xml", styles);
        return ready;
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
                    <color name="flux_carbon_button_secondary">#393939</color>
                    <color name="flux_carbon_danger">#da1e28</color>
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
                    <color name="flux_carbon_button_secondary">#6f6f6f</color>
                    <color name="flux_carbon_danger">#ff8389</color>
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
                        <item name="cardBackgroundColor">@color/flux_carbon_layer_01</item>
                        <item name="cardCornerRadius">0dp</item>
                        <item name="cardElevation">0dp</item>
                        <item name="android:padding">16dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.TextField" parent="@android:style/Widget.Material.EditText">
                        <item name="android:background">@drawable/flux_carbon_field</item>
                        <item name="android:textColor">@color/flux_carbon_text_primary</item>
                        <item name="android:hintTextColor">@color/flux_carbon_text_secondary</item>
                        <item name="android:minHeight">40dp</item>
                        <item name="android:paddingStart">16dp</item>
                        <item name="android:paddingEnd">16dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.Switch" parent="@android:style/Widget.Material.CompoundButton.Switch">
                        <item name="android:thumbTint">@color/flux_carbon_button_primary</item>
                        <item name="android:trackTint">@color/flux_carbon_border_subtle</item>
                    </style>
                    <style name="Widget.FluxCarbon.CheckBox">
                        <item name="android:buttonTint">@color/flux_carbon_button_primary</item>
                        <item name="android:textColor">@color/flux_carbon_text_primary</item>
                        <item name="android:minHeight">48dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.RadioButton">
                        <item name="android:buttonTint">@color/flux_carbon_button_primary</item>
                        <item name="android:textColor">@color/flux_carbon_text_primary</item>
                        <item name="android:minHeight">48dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.Slider">
                        <item name="android:progressTint">@color/flux_carbon_button_primary</item>
                        <item name="android:secondaryProgressTint">@color/flux_carbon_button_primary</item>
                        <item name="android:progressBackgroundTint">@color/flux_carbon_border_subtle</item>
                        <item name="android:thumbTint">@color/flux_carbon_button_primary</item>
                    </style>
                    <style name="Widget.FluxCarbon.Tabs">
                        <item name="tabIndicatorColor">@color/flux_carbon_button_primary</item>
                        <item name="tabIndicatorHeight">2dp</item>
                        <item name="tabSelectedTextColor">@color/flux_carbon_text_primary</item>
                        <item name="tabTextColor">@color/flux_carbon_text_secondary</item>
                    </style>
                    <style name="Widget.FluxCarbon.NavigationBar">
                        <item name="android:background">@color/flux_carbon_background</item>
                        <item name="itemIconTint">@color/flux_carbon_link_primary</item>
                        <item name="itemTextColor">@color/flux_carbon_text_primary</item>
                    </style>
                    <style name="Widget.FluxCarbon.Progress">
                        <item name="android:indeterminateTint">@color/flux_carbon_button_primary</item>
                        <item name="android:progressTint">@color/flux_carbon_button_primary</item>
                    </style>
                    <style name="Widget.FluxCarbon.Text">
                        <item name="android:textColor">@color/flux_carbon_text_primary</item>
                        <item name="android:textSize">14sp</item>
                    </style>
                    <style name="Widget.FluxCarbon.Badge">
                        <item name="android:background">@color/flux_carbon_layer_01</item>
                        <item name="android:textColor">@color/flux_carbon_text_primary</item>
                        <item name="android:textSize">12sp</item>
                        <item name="android:paddingLeft">8dp</item>
                        <item name="android:paddingRight">8dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.Divider">
                        <item name="android:background">@color/flux_carbon_border_subtle</item>
                        <item name="android:minHeight">1dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.Button.Secondary" parent="Widget.FluxCarbon.Button">
                        <item name="android:background">@color/flux_carbon_button_secondary</item>
                    </style>
                    <style name="Widget.FluxCarbon.Button.Tertiary" parent="Widget.FluxCarbon.Button">
                        <item name="android:background">@android:color/transparent</item>
                        <item name="android:textColor">@color/flux_carbon_link_primary</item>
                    </style>
                    <style name="Widget.FluxCarbon.Button.Ghost" parent="Widget.FluxCarbon.Button">
                        <item name="android:background">@android:color/transparent</item>
                        <item name="android:textColor">@color/flux_carbon_link_primary</item>
                    </style>
                    <style name="Widget.FluxCarbon.Button.Danger" parent="Widget.FluxCarbon.Button">
                        <item name="android:background">@color/flux_carbon_danger</item>
                    </style>
                    <style name="Widget.FluxCarbon.Card.Default" parent="Widget.FluxCarbon.Surface" />
                    <style name="Widget.FluxCarbon.Card.Clickable" parent="Widget.FluxCarbon.Surface">
                        <item name="cardElevation">2dp</item>
                        <item name="android:foreground">?android:attr/selectableItemBackground</item>
                    </style>
                    <style name="Widget.FluxCarbon.Card.Filled" parent="Widget.FluxCarbon.Surface">
                        <item name="cardBackgroundColor">@color/flux_carbon_layer_02</item>
                    </style>
                    <style name="Widget.FluxCarbon.TextField.Fluid" parent="Widget.FluxCarbon.TextField">
                        <item name="android:background">@color/flux_carbon_background</item>
                        <item name="android:minHeight">48dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.TextField.Underlined" parent="Widget.FluxCarbon.TextField">
                        <item name="android:background">@android:color/transparent</item>
                        <item name="android:paddingStart">0dp</item>
                        <item name="android:paddingEnd">0dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.Tabs.Contained" parent="Widget.FluxCarbon.Tabs">
                        <item name="tabIndicatorHeight">0dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.Tabs.Line" parent="Widget.FluxCarbon.Tabs">
                        <item name="tabIndicatorHeight">2dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.Tabs.Plain" parent="Widget.FluxCarbon.Tabs">
                        <item name="tabIndicatorHeight">0dp</item>
                        <item name="tabTextColor">@color/flux_carbon_text_primary</item>
                    </style>
                    <style name="Widget.FluxCarbon.Chip.Filter">
                        <item name="android:background">@color/flux_carbon_layer_01</item>
                        <item name="android:textColor">@color/flux_carbon_text_primary</item>
                    </style>
                    <style name="Widget.FluxCarbon.Chip.Selection">
                        <item name="android:background">@color/flux_carbon_link_primary</item>
                        <item name="android:textColor">@color/flux_carbon_text_on_button</item>
                    </style>
                    <style name="Widget.FluxCarbon.Chip.Tag">
                        <item name="android:background">@color/flux_carbon_layer_02</item>
                        <item name="android:textColor">@color/flux_carbon_text_secondary</item>
                    </style>
                    <style name="Widget.FluxCarbon.ListItem.OneLine" parent="Widget.FluxCarbon.Text">
                        <item name="android:minHeight">48dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.ListItem.TwoLines" parent="Widget.FluxCarbon.Text">
                        <item name="android:minHeight">64dp</item>
                    </style>
                    <style name="Widget.FluxCarbon.ListItem.Selectable" parent="Widget.FluxCarbon.Text">
                        <item name="android:background">@color/flux_carbon_layer_01</item>
                        <item name="android:minHeight">56dp</item>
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
        String field = """
                <?xml version="1.0" encoding="utf-8"?>
                <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                    <solid android:color="@color/flux_carbon_layer_01" />
                    <corners android:radius="0dp" />
                    <stroke android:width="1dp" android:color="@color/flux_carbon_border_subtle" />
                </shape>
                """;

        boolean ready = writeValues(projectId, CARBON_COLORS, light)
                && writeNightValues(projectId, CARBON_COLORS, dark)
                && writeValues(projectId, CARBON_STYLES, styles)
                && writeDrawable(projectId, CARBON_DRAWABLE, drawable)
                && writeDrawable(projectId, "flux_carbon_field.xml", field);
        if (!ready) removeCarbon(projectId);
        return ready;
    }

    public static void removeCarbon(String projectId) {
        remove(new File(valuesDir(projectId, "values"), CARBON_COLORS));
        remove(new File(valuesDir(projectId, "values-night"), CARBON_COLORS));
        remove(new File(valuesDir(projectId, "values"), CARBON_STYLES));
        remove(new File(valuesDir(projectId, "drawable"), CARBON_DRAWABLE));
        remove(new File(valuesDir(projectId, "drawable"), "flux_carbon_field.xml"));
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
                        <item name="cardBackgroundColor">@color/flux_neu_surface</item>
                        <item name="cardCornerRadius">14dp</item>
                        <item name="cardElevation">6dp</item>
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
                        <item name="cardBackgroundColor">@color/flux_neo_paper</item>
                        <item name="cardCornerRadius">0dp</item>
                        <item name="cardElevation">0dp</item>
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
                        <item name="cardBackgroundColor">@color/flux_synthwave_ink</item>
                        <item name="cardCornerRadius">14dp</item>
                        <item name="cardElevation">0dp</item>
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
                        <item name="cardBackgroundColor">@color/flux_glass_surface</item>
                        <item name="cardCornerRadius">20dp</item>
                        <item name="cardElevation">2dp</item>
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
                        <item name="cardBackgroundColor">@color/flux_frosted_surface</item>
                        <item name="cardCornerRadius">18dp</item>
                        <item name="cardElevation">2dp</item>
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

    private static File composeComponentHostSourceFile(String projectId) {
        return new File(new File(new FilePathUtil().getPathJava(projectId),
                "flux-generated"), "FluxDesignComposeView.kt");
    }

    /**
     * Generates the project-side Android View bridge for the original Compose
     * widget libraries. The imports are generated only for enabled libraries,
     * so disabling one never leaves unresolved references in another project.
     */
    public static boolean updateComposeComponentHost(String projectId) {
        boolean material = DesignSystemProjectConfig.isEnabled(projectId,
                DesignSystemProjectConfig.COMPOSE_MATERIAL3);
        boolean fluent = DesignSystemProjectConfig.isEnabled(projectId,
                DesignSystemProjectConfig.FLUENT_UI);
        boolean cupertino = DesignSystemProjectConfig.isEnabled(projectId,
                DesignSystemProjectConfig.CUPERTINO);
        boolean liquid = DesignSystemProjectConfig.isEnabled(projectId,
                DesignSystemProjectConfig.LIQUID_GLASS);

        File target = composeComponentHostSourceFile(projectId);
        if (!material && !fluent && !cupertino && !liquid) {
            return !target.exists() || target.delete();
        }

        StringBuilder imports = new StringBuilder();
        StringBuilder branches = new StringBuilder();
        StringBuilder helpers = new StringBuilder();

        if (material) {
            imports.append("""
                    import androidx.compose.material3.*
                    import androidx.compose.ui.text.input.PasswordVisualTransformation
                    """);
            branches.append("""
                            "Compose Material 3" -> MaterialTheme {
                                MaterialDesignContent(componentName, label, componentVariant)
                            }
                    """);
            helpers.append("""
                    @OptIn(ExperimentalMaterial3Api::class)
                    @Composable
                    private fun MaterialDesignContent(type: String, title: String, variant: String) {
                        var checked by remember { mutableStateOf(false) }
                        var text by remember { mutableStateOf("") }
                        var progress by remember { mutableFloatStateOf(0.58f) }
                        var expanded by remember { mutableStateOf(false) }
                        var selectedTab by remember { mutableIntStateOf(0) }
                        when (type) {
                            "Button" -> when (variant) {
                                "Tonal" -> FilledTonalButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(title) }
                                "Outlined" -> OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(title) }
                                "Elevated" -> ElevatedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(title) }
                                "Text" -> TextButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(title) }
                                else -> Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(title) }
                            }
                            "Icon Button" -> when (variant) {
                                "Filled" -> FilledIconButton(onClick = {}) { Text("+") }
                                "Tonal" -> FilledTonalIconButton(onClick = {}) { Text("+") }
                                "Outlined" -> OutlinedIconButton(onClick = {}) { Text("+") }
                                else -> IconButton(onClick = {}) { Text("+") }
                            }
                            "Floating Action Button" -> if (variant == "Large") {
                                LargeFloatingActionButton(onClick = {}) { Text("+") }
                            } else {
                                FloatingActionButton(onClick = {}) { Text("+") }
                            }
                            "Text Field", "Search Field", "Number Input" ->
                                OutlinedTextField(text, { text = it }, label = { Text(title) }, modifier = Modifier.fillMaxWidth())
                            "Text Area" ->
                                OutlinedTextField(text, { text = it }, label = { Text(title) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                            "Password Field" ->
                                OutlinedTextField(text, { text = it }, label = { Text(title) },
                                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                            "Switch" -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(title, modifier = Modifier.weight(1f))
                                Switch(checked, { checked = it })
                            }
                            "Checkbox" -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked, { checked = it })
                                Text(title)
                            }
                            "Radio Button" -> Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(checked, { checked = it })
                                Text(title)
                            }
                            "Slider" -> Slider(progress, { progress = it }, modifier = Modifier.fillMaxWidth())
                            "Card" -> Card(modifier = Modifier.fillMaxWidth()) {
                                Text(title, modifier = Modifier.padding(16.dp))
                            }
                            "Chip" -> AssistChip(onClick = {}, label = { Text(title) })
                            "Progress" -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            "Circular Progress", "Spinner" -> CircularProgressIndicator()
                            "List Item" -> ListItem(headlineContent = { Text(title) })
                            "Dropdown", "Select", "Combobox" -> Box {
                                Button(onClick = { expanded = true }) { Text(title) }
                                DropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false }
                                ) {
                                    listOf("Option 1", "Option 2", "Option 3").forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = { text = option; expanded = false }
                                        )
                                    }
                                }
                            }
                            "Tabs" -> TabRow(selectedTabIndex = selectedTab) {
                                listOf("Home", "Search", "Profile").forEachIndexed { index, item ->
                                    Tab(
                                        selected = selectedTab == index,
                                        onClick = { selectedTab = index },
                                        text = { Text(item) }
                                    )
                                }
                            }
                            "Segmented Control" -> SingleChoiceSegmentedButtonRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf("Day", "Week", "Month").forEachIndexed { index, item ->
                                    SegmentedButton(
                                        selected = selectedTab == index,
                                        onClick = { selectedTab = index },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                                        label = { Text(item) }
                                    )
                                }
                            }
                            "Bottom Navigation" -> NavigationBar {
                                listOf("Home", "Search", "Profile").forEachIndexed { index, item ->
                                    NavigationBarItem(
                                        selected = selectedTab == index,
                                        onClick = { selectedTab = index },
                                        icon = { Text(listOf("⌂", "⌕", "○")[index]) },
                                        label = { Text(item) }
                                    )
                                }
                            }
                            "Date Picker" -> DatePicker(
                                state = rememberDatePickerState(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            "Time Picker" -> TimePicker(
                                state = rememberTimePickerState()
                            )
                            "Divider" -> HorizontalDivider()
                            else -> Text(title)
                        }
                    }
                    """);
        }

        if (fluent) {
            imports.append("""
                    import io.github.composefluent.ExperimentalFluentApi
                    import io.github.composefluent.FluentTheme
                    import io.github.composefluent.component.Button as FluentButton
                    import io.github.composefluent.component.Text as FluentText
                    import io.github.composefluent.component.AccentButton as FluentAccentButton
                    import io.github.composefluent.component.SubtleButton as FluentSubtleButton
                    import io.github.composefluent.component.HyperlinkButton as FluentHyperlinkButton
                    import io.github.composefluent.component.Switcher as FluentSwitcher
                    import io.github.composefluent.component.CheckBox as FluentCheckBox
                    import io.github.composefluent.component.RadioButton as FluentRadioButton
                    import io.github.composefluent.component.Slider as FluentSlider
                    import io.github.composefluent.component.TextField as FluentTextField
                    import io.github.composefluent.component.ProgressBar as FluentProgressBar
                    import io.github.composefluent.component.ProgressRing as FluentProgressRing
                    import io.github.composefluent.component.ComboBox as FluentComboBox
                    import io.github.composefluent.component.Expander as FluentExpander
                    import io.github.composefluent.component.ListItem as FluentListItem
                    import io.github.composefluent.component.SegmentedControl as FluentSegmentedControl
                    import io.github.composefluent.component.SegmentedButton as FluentSegmentedButton
                    import io.github.composefluent.component.SegmentedItemPosition
                    import io.github.composefluent.component.TabRow as FluentTabRow
                    import io.github.composefluent.component.TabItem as FluentTabItem
                    import io.github.composefluent.component.NavigationView as FluentNavigationView
                    import io.github.composefluent.component.NavigationDisplayMode
                    import io.github.composefluent.component.menuItem
                    import io.github.composefluent.component.CalendarDatePicker as FluentCalendarDatePicker
                    import io.github.composefluent.component.Badge as FluentBadge
                    import io.github.composefluent.component.InfoBar as FluentInfoBar
                    import io.github.composefluent.component.InfoBarSeverity
                    import io.github.composefluent.component.BreadcrumbBar
                    import io.github.composefluent.component.BreadcrumbBarItem
                    import io.github.composefluent.component.TooltipBox
                    import io.github.composefluent.component.HorizontalPipsPager
                    import io.github.composefluent.component.CalendarView
                    import io.github.composefluent.component.FluentDialog
                    import androidx.compose.ui.text.input.TextFieldValue
                    """);
            branches.append("""
                            "Microsoft Fluent 2" -> FluentDesignRoot(componentName, label, componentVariant)
                    """);
            helpers.append("""
                    @OptIn(ExperimentalFluentApi::class)
                    @Composable
                    private fun FluentDesignRoot(type: String, title: String, variant: String) {
                        FluentTheme {
                            FluentDesignContent(type, title, variant)
                        }
                    }

                    @OptIn(ExperimentalFluentApi::class)
                    @Composable
                    private fun FluentDesignContent(type: String, title: String, variant: String) {
                        var checked by remember { mutableStateOf(false) }
                        var text by remember { mutableStateOf("") }
                        var progress by remember { mutableFloatStateOf(0.58f) }
                        var selected by remember { mutableIntStateOf(0) }
                        var selectedKey by remember { mutableStateOf("home") }
                        var expanded by remember { mutableStateOf(false) }
                        when (type) {
                            "Button" -> when (variant) {
                                "Secondary" -> FluentButton(
                                    onClick = {}, modifier = Modifier.fillMaxWidth()
                                ) { FluentText(title) }
                                "Subtle" -> FluentSubtleButton(
                                    onClick = {}, modifier = Modifier.fillMaxWidth()
                                ) { FluentText(title) }
                                "Transparent" -> FluentHyperlinkButton(
                                    onClick = {}, modifier = Modifier.fillMaxWidth()
                                ) { FluentText(title) }
                                else -> FluentAccentButton(
                                    onClick = {}, modifier = Modifier.fillMaxWidth()
                                ) { FluentText(title) }
                            }
                            "Icon Button" -> if (variant == "Subtle" || variant == "Transparent") {
                                FluentSubtleButton(onClick = {}, iconOnly = true) { FluentText("+") }
                            } else {
                                FluentButton(onClick = {}, iconOnly = true) { FluentText("+") }
                            }
                            "Text Field", "Search Field" -> FluentTextField(
                                value = TextFieldValue(text),
                                onValueChange = { text = it.text },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { FluentText(title) },
                                singleLine = true
                            )
                            "Switch" -> FluentSwitcher(
                                checked = checked,
                                onCheckStateChange = { checked = it },
                                text = title
                            )
                            "Checkbox" -> FluentCheckBox(
                                checked = checked,
                                label = title,
                                onCheckStateChange = { checked = it }
                            )
                            "Radio Button" -> FluentRadioButton(
                                selected = checked,
                                onClick = { checked = !checked },
                                label = title
                            )
                            "Slider" -> FluentSlider(
                                value = progress,
                                onValueChange = { progress = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                            "Progress" -> FluentProgressBar(progress, Modifier.fillMaxWidth())
                            "Circular Progress", "Spinner" -> FluentProgressRing(progress)
                            "Dropdown", "Select" -> {
                                var selected by remember { mutableIntStateOf(0) }
                                FluentComboBox(
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = title,
                                    items = listOf("Option 1", "Option 2", "Option 3"),
                                    selected = selected,
                                    onSelectionChange = { index, _ -> selected = index }
                                )
                            }
                            "Accordion" -> {
                                var expanded by remember { mutableStateOf(false) }
                                FluentExpander(
                                    expanded = expanded,
                                    onExpandedChanged = { expanded = it },
                                    heading = { FluentText(title) },
                                    expandContent = { FluentText("Details") }
                                )
                            }
                            "List Item" -> FluentListItem(
                                onClick = {},
                                text = { FluentText(title) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            "Segmented Control" -> FluentSegmentedControl(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FluentSegmentedButton(
                                    checked = selected == 0,
                                    onCheckedChanged = { selected = if (it) 0 else selected },
                                    position = SegmentedItemPosition.Start,
                                    text = { FluentText("Day") }
                                )
                                FluentSegmentedButton(
                                    checked = selected == 1,
                                    onCheckedChanged = { selected = if (it) 1 else selected },
                                    position = SegmentedItemPosition.Center,
                                    text = { FluentText("Week") }
                                )
                                FluentSegmentedButton(
                                    checked = selected == 2,
                                    onCheckedChanged = { selected = if (it) 2 else selected },
                                    position = SegmentedItemPosition.End,
                                    text = { FluentText("Month") }
                                )
                            }
                            "Tabs" -> FluentTabRow(
                                selectedKey = { selectedKey },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item(key = "home") {
                                    FluentTabItem(
                                        selected = selectedKey == "home",
                                        onSelectedChanged = { if (it) selectedKey = "home" },
                                        text = { FluentText("Home") }
                                    )
                                }
                                item(key = "search") {
                                    FluentTabItem(
                                        selected = selectedKey == "search",
                                        onSelectedChanged = { if (it) selectedKey = "search" },
                                        text = { FluentText("Search") }
                                    )
                                }
                                item(key = "profile") {
                                    FluentTabItem(
                                        selected = selectedKey == "profile",
                                        onSelectedChanged = { if (it) selectedKey = "profile" },
                                        text = { FluentText("Profile") }
                                    )
                                }
                            }
                            "Top App Bar" -> FluentNavigationView(
                                modifier = Modifier.fillMaxWidth().height(170.dp),
                                displayMode = NavigationDisplayMode.Top,
                                title = { FluentText(title) },
                                menuItems = {
                                    menuItem(
                                        selected = selected == 0,
                                        onClick = { selected = 0 },
                                        text = { FluentText("Home") },
                                        icon = { FluentText("⌂") }
                                    )
                                    menuItem(
                                        selected = selected == 1,
                                        onClick = { selected = 1 },
                                        text = { FluentText("Search") },
                                        icon = { FluentText("⌕") }
                                    )
                                },
                                pane = { FluentText("Navigation content") }
                            )
                            "Navigation Rail" -> FluentNavigationView(
                                modifier = Modifier.fillMaxWidth().height(220.dp),
                                displayMode = NavigationDisplayMode.LeftCompact,
                                title = { FluentText(title) },
                                menuItems = {
                                    menuItem(
                                        selected = selected == 0,
                                        onClick = { selected = 0 },
                                        text = { FluentText("Home") },
                                        icon = { FluentText("⌂") }
                                    )
                                    menuItem(
                                        selected = selected == 1,
                                        onClick = { selected = 1 },
                                        text = { FluentText("Search") },
                                        icon = { FluentText("⌕") }
                                    )
                                    menuItem(
                                        selected = selected == 2,
                                        onClick = { selected = 2 },
                                        text = { FluentText("Profile") },
                                        icon = { FluentText("○") }
                                    )
                                },
                                pane = { FluentText("Navigation content") }
                            )
                            "Date Picker" -> FluentCalendarDatePicker(onChoose = {})
                            "Badge" -> FluentBadge(
                                backgroundColor = FluentTheme.colors.fillAccent.default
                            ) { FluentText("1") }
                            "Breadcrumb" -> BreadcrumbBar {
                                BreadcrumbBarItem(onClick = {}, content = { FluentText("Home") })
                                BreadcrumbBarItem(onClick = {}, content = { FluentText("Library") })
                                BreadcrumbBarItem(onClick = {}, content = { FluentText(title) })
                            }
                            "Tooltip" -> TooltipBox(
                                tooltip = { FluentText("More information") }
                            ) {
                                FluentAccentButton(onClick = {}) { FluentText(title) }
                            }
                            "Pagination" -> HorizontalPipsPager(
                                selectedIndex = selected,
                                onSelectedIndexChange = { selected = it },
                                count = 5,
                                modifier = Modifier.fillMaxWidth()
                            )
                            "Calendar" -> CalendarView(onChoose = {})
                            "Dialog" -> Box {
                                FluentAccentButton(onClick = { expanded = true }) {
                                    FluentText(title)
                                }
                                FluentDialog(visible = expanded) {
                                    Column {
                                        FluentText(title)
                                        FluentButton(onClick = { expanded = false }) {
                                            FluentText("Close")
                                        }
                                    }
                                }
                            }
                            "Alert" -> FluentInfoBar(
                                title = { FluentText(title) },
                                message = { FluentText("Details") },
                                severity = InfoBarSeverity.Informational,
                                modifier = Modifier.fillMaxWidth()
                            )
                            else -> FluentText(title)
                        }
                    }
                    """);
        }

        if (cupertino) {
            imports.append("""
                    import io.github.alexzhirkevich.cupertino.ExperimentalCupertinoApi
                    import io.github.alexzhirkevich.cupertino.theme.CupertinoTheme
                    import io.github.alexzhirkevich.cupertino.CupertinoText
                    import io.github.alexzhirkevich.cupertino.CupertinoButton
                    import io.github.alexzhirkevich.cupertino.CupertinoIconButton
                    import io.github.alexzhirkevich.cupertino.CupertinoButtonDefaults
                    import io.github.alexzhirkevich.cupertino.CupertinoSwitch
                    import io.github.alexzhirkevich.cupertino.CupertinoCheckBox
                    import io.github.alexzhirkevich.cupertino.CupertinoSlider
                    import io.github.alexzhirkevich.cupertino.CupertinoTextField
                    import io.github.alexzhirkevich.cupertino.CupertinoBorderedTextField
                    import io.github.alexzhirkevich.cupertino.CupertinoActivityIndicator
                    import io.github.alexzhirkevich.cupertino.CupertinoSearchTextField
                    import io.github.alexzhirkevich.cupertino.CupertinoSegmentedControl
                    import io.github.alexzhirkevich.cupertino.CupertinoSegmentedControlTab
                    import io.github.alexzhirkevich.cupertino.CupertinoDatePicker
                    import io.github.alexzhirkevich.cupertino.rememberCupertinoDatePickerState
                    import io.github.alexzhirkevich.cupertino.CupertinoTimePicker
                    import io.github.alexzhirkevich.cupertino.rememberCupertinoTimePickerState
                    import io.github.alexzhirkevich.cupertino.CupertinoNavigationBar
                    import io.github.alexzhirkevich.cupertino.CupertinoNavigationBarItem
                    """);
            branches.append("""
                            "Apple HIG · iOS 18" -> CupertinoDesignRoot(componentName, label, componentVariant)
                    """);
            helpers.append("""
                    @OptIn(ExperimentalCupertinoApi::class)
                    @Composable
                    private fun CupertinoDesignRoot(type: String, title: String, variant: String) {
                        CupertinoTheme {
                            CupertinoDesignContent(type, title, variant)
                        }
                    }

                    @OptIn(ExperimentalCupertinoApi::class)
                    @Composable
                    private fun CupertinoDesignContent(type: String, title: String, variant: String) {
                        var checked by remember { mutableStateOf(false) }
                        var text by remember { mutableStateOf("") }
                        var progress by remember { mutableFloatStateOf(0.58f) }
                        val buttonColors = when (variant) {
                            "Gray" -> CupertinoButtonDefaults.grayButtonColors()
                            "Tinted" -> CupertinoButtonDefaults.tintedButtonColors()
                            "Plain" -> CupertinoButtonDefaults.plainButtonColors()
                            else -> CupertinoButtonDefaults.filledButtonColors()
                        }
                        when (type) {
                            "Button" -> CupertinoButton(
                                onClick = {},
                                modifier = Modifier.fillMaxWidth(),
                                colors = buttonColors
                            ) {
                                CupertinoText(title)
                            }
                            "Icon Button" -> CupertinoIconButton(
                                onClick = {},
                                colors = buttonColors
                            ) {
                                CupertinoText("+")
                            }
                            "Text Field" -> if (variant == "Filled") {
                                CupertinoBorderedTextField(
                                    value = text,
                                    onValueChange = { text = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { CupertinoText(title) },
                                    singleLine = true
                                )
                            } else {
                                CupertinoTextField(
                                    value = text,
                                    onValueChange = { text = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { CupertinoText(title) },
                                    singleLine = true
                                )
                            }
                            "Search Field" -> CupertinoSearchTextField(
                                value = text,
                                onValueChange = { text = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { CupertinoText(title) },
                                cancelButton = null
                            )
                            "Switch" -> Row(verticalAlignment = Alignment.CenterVertically) {
                                BasicText(title, modifier = Modifier.weight(1f))
                                CupertinoSwitch(checked = checked, onCheckedChange = { checked = it })
                            }
                            "Checkbox" -> Row(verticalAlignment = Alignment.CenterVertically) {
                                CupertinoCheckBox(checked = checked, onCheckedChange = { checked = it })
                                CupertinoText(title)
                            }
                            "Slider" -> CupertinoSlider(
                                value = progress,
                                onValueChange = { progress = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                            "Segmented Control" -> {
                                var selected by remember { mutableIntStateOf(0) }
                                CupertinoSegmentedControl(selectedTabIndex = selected, modifier = Modifier.fillMaxWidth()) {
                                    CupertinoSegmentedControlTab(onClick = { selected = 0 }, isSelected = selected == 0) { CupertinoText("One") }
                                    CupertinoSegmentedControlTab(onClick = { selected = 1 }, isSelected = selected == 1) { CupertinoText("Two") }
                                    CupertinoSegmentedControlTab(onClick = { selected = 2 }, isSelected = selected == 2) { CupertinoText("Three") }
                                }
                            }
                            "Date Picker" -> CupertinoDatePicker(
                                state = rememberCupertinoDatePickerState(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            "Time Picker" -> CupertinoTimePicker(
                                state = rememberCupertinoTimePickerState(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            "Bottom Navigation" -> CupertinoNavigationBar(modifier = Modifier.fillMaxWidth()) {
                                CupertinoNavigationBarItem(selected = true, onClick = {}, icon = { BasicText("⌂") }, label = { CupertinoText("Home") })
                                CupertinoNavigationBarItem(selected = false, onClick = {}, icon = { BasicText("⌕") }, label = { CupertinoText("Search") })
                                CupertinoNavigationBarItem(selected = false, onClick = {}, icon = { BasicText("○") }, label = { CupertinoText("Profile") })
                            }
                            "Progress", "Circular Progress", "Spinner" -> CupertinoActivityIndicator()
                            else -> CupertinoText(title)
                        }
                    }
                    """);
        }

        if (liquid) {
            imports.append("""
                    import androidx.compose.ui.graphics.Brush
                    import androidx.compose.ui.graphics.Color
                    import com.flux.design.liquidglass.FluxLiquidGlassHost
                    import com.flux.design.liquidglass.FluxLiquidGlassSurface
                    import com.flux.design.liquidglass.FluxLiquidGlassButton
                    import com.flux.design.liquidglass.FluxLiquidGlassCard
                    import com.flux.design.liquidglass.FluxLiquidGlassSwitch
                    import com.flux.design.liquidglass.FluxLiquidGlassSlider
                    import com.flux.design.liquidglass.FluxLiquidGlassNavigationBar
                    """);
            branches.append("""
                            "Apple Liquid Glass · iOS 27" -> LiquidGlassDesignContent(componentName, label, componentVariant)
                    """);
            helpers.append("""
                    @Composable
                    private fun LiquidGlassDesignContent(type: String, title: String, variant: String) {
                        var checked by remember { mutableStateOf(false) }
                        var text by remember { mutableStateOf("") }
                        var selected by remember { mutableIntStateOf(0) }
                        var progress by remember { mutableFloatStateOf(0.58f) }
                        FluxLiquidGlassHost(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            background = {
                                Box(
                                    Modifier.fillMaxSize().background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF1E4F83), Color(0xFF8A65B5), Color(0xFF3A9DAD))
                                        )
                                    )
                                )
                            }
                        ) { backdrop ->
                            when (type) {
                                "Button", "Icon Button" -> FluxLiquidGlassButton(backdrop, onClick = {}, variant = variant) {
                                    BasicText(title)
                                }
                                "Floating Action Button" -> FluxLiquidGlassButton(
                                    backdrop,
                                    onClick = {},
                                    modifier = Modifier.size(56.dp),
                                    variant = variant
                                ) { BasicText("+") }
                                "Card" -> FluxLiquidGlassCard(backdrop, variant = variant) { BasicText(title) }
                                "Text Field", "Search Field" -> FluxLiquidGlassSurface(
                                    backdrop, modifier = Modifier.fillMaxWidth(), variant = variant
                                ) {
                                    BasicTextField(
                                        value = text,
                                        onValueChange = { text = it },
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                        decorationBox = { innerTextField ->
                                            Box {
                                                if (text.isEmpty()) {
                                                    BasicText(
                                                        title,
                                                        style = androidx.compose.ui.text.TextStyle(
                                                            color = Color.White.copy(alpha = 0.68f)
                                                        )
                                                    )
                                                }
                                                innerTextField()
                                            }
                                        }
                                    )
                                }
                                "Tabs", "Segmented Control" -> FluxLiquidGlassNavigationBar(
                                    backdrop, listOf("One", "Two", "Three"), selected,
                                    { selected = it }, variant = variant
                                )
                                "Switch" -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    BasicText(title, modifier = Modifier.weight(1f))
                                    FluxLiquidGlassSwitch(backdrop, checked, { checked = it })
                                }
                                "Slider" -> FluxLiquidGlassSlider(backdrop, progress, { progress = it })
                                "Bottom Navigation" -> FluxLiquidGlassNavigationBar(
                                    backdrop, listOf("Home", "Search", "Profile"), selected,
                                    { selected = it }, variant = variant
                                )
                                else -> FluxLiquidGlassSurface(backdrop, variant = variant) { BasicText(title) }
                            }
                        }
                    }
                    """);
        }

        String kotlin = """
                package com.flux.design

                import android.content.Context
                import android.util.AttributeSet
                import androidx.compose.foundation.background
                import androidx.compose.foundation.layout.*
                import androidx.compose.foundation.text.BasicText
                import androidx.compose.foundation.text.BasicTextField
                import androidx.compose.runtime.*
                import androidx.compose.ui.Alignment
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.platform.AbstractComposeView
                import androidx.compose.ui.unit.dp
                /* FLUX_OPTIONAL_IMPORTS */

                class FluxDesignComposeView @JvmOverloads constructor(
                    context: Context,
                    attrs: AttributeSet? = null,
                    defStyleAttr: Int = 0
                ) : AbstractComposeView(context, attrs, defStyleAttr) {
                    private val sourceMarker = attrs?.getAttributeValue(
                        "http://schemas.android.com/apk/res/android", "tag"
                    ).orEmpty()
                    private val markerParts = sourceMarker.split('|')
                    private val designSource = markerParts.getOrNull(1).orEmpty()
                    private val componentName = markerParts.getOrNull(2).orEmpty()
                    private val componentVariant = markerParts.getOrNull(3).orEmpty()
                    private val label = attrs?.getAttributeValue(
                        "http://schemas.android.com/apk/res/android", "text"
                    )?.takeIf { it.isNotBlank() } ?: componentName

                    @Composable
                    override fun Content() {
                        when (designSource) {
                /* FLUX_SOURCE_BRANCHES */
                            else -> BasicText(label)
                        }
                    }
                }

                /* FLUX_OPTIONAL_HELPERS */
                """
                .replace("/* FLUX_OPTIONAL_IMPORTS */", imports.toString())
                .replace("/* FLUX_SOURCE_BRANCHES */", branches.toString())
                .replace("/* FLUX_OPTIONAL_HELPERS */", helpers.toString());

        return write(composeComponentHostSourceFile(projectId), kotlin);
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
                    variant: String = "Glass",
                    content: @Composable BoxScope.() -> Unit
                ) {
                    val tint = when (variant) {
                        "Clear Glass" -> Color.White.copy(alpha = 0.06f)
                        "Tinted" -> Color(0x664C91E8)
                        else -> Color.White.copy(alpha = 0.13f)
                    }
                    val edge = if (variant == "Clear Glass") 0x66FFFFFF else 0x99FFFFFF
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
                                drawRect(tint)
                            },
                            onDrawFront = {
                                drawRoundRect(
                                    color = Color(edge),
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
                    variant: String = "Glass",
                    content: @Composable ColumnScope.() -> Unit
                ) {
                    val tint = when (variant) {
                        "Clear Glass" -> Color.White.copy(alpha = 0.06f)
                        "Inset" -> Color(0x44304B70)
                        else -> Color.White.copy(alpha = 0.15f)
                    }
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
                                drawRect(tint)
                            },
                            onDrawFront = {
                                drawRoundRect(
                                    color = if (variant == "Clear Glass") Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.42f),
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
                    variant: String = "Glass",
                    content: @Composable RowScope.() -> Unit
                ) {
                    val surfaceTint = when (variant) {
                        "Prominent Glass" -> Color(0x664C91E8)
                        "Clear Glass" -> Color.White.copy(alpha = 0.06f)
                        "Tinted" -> Color(0x664C91E8)
                        else -> Color.White.copy(alpha = 0.20f)
                    }
                    val edgeTint = if (variant == "Clear Glass") Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.56f)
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
                                    drawRect(surfaceTint)
                                },
                                onDrawFront = {
                                    drawRoundRect(
                                        color = edgeTint,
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
                    modifier: Modifier = Modifier,
                    variant: String = "Glass"
                ) {
                    val corner = if (variant == "Compact") 18.dp else 28.dp
                    val tint = when (variant) {
                        "Floating" -> Color.White.copy(alpha = 0.24f)
                        "Compact" -> Color.White.copy(alpha = 0.10f)
                        else -> Color.White.copy(alpha = 0.16f)
                    }
                    Row(
                        modifier
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { RoundedCornerShape(corner) },
                                effects = {
                                    vibrancy()
                                    blur(12.dp.toPx())
                                    lens(8.dp.toPx(), 22.dp.toPx(), depthEffect = true, chromaticAberration = true)
                                },
                                onDrawSurface = {
                                    drawRect(tint)
                                }
                            )
                            .padding(if (variant == "Compact") 3.dp else 5.dp),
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
        boolean installed = switch (id) {
            case DesignSystemProjectConfig.NEUMORPHISM -> installNeumorphism(projectId);
            case DesignSystemProjectConfig.NEO_BRUTALISM -> installNeoBrutalism(projectId);
            case DesignSystemProjectConfig.RETRO_SYNTHWAVE -> installRetroSynthwave(projectId);
            case DesignSystemProjectConfig.GLASSMORPHISM -> installGlassmorphism(projectId);
            case DesignSystemProjectConfig.FROSTED_GLASS -> installFrostedGlass(projectId);
            default -> false;
        };
        return installed && installExtendedControlStyles(projectId, id);
    }

    private static String extendedStyleFileName(String id) {
        return "flux_" + id.replace('-', '_') + "_component_styles.xml";
    }

    private static boolean installExtendedControlStyles(String projectId, String id) {
        String family;
        String accent;
        String surface;
        String text;
        String border;
        String radius;
        switch (id) {
            case DesignSystemProjectConfig.NEUMORPHISM -> {
                family = "Neumorphism"; accent = "@color/flux_neu_accent";
                surface = "@color/flux_neu_surface"; text = "@color/flux_neu_text";
                border = "@color/flux_neu_shadow_dark"; radius = "14dp";
            }
            case DesignSystemProjectConfig.NEO_BRUTALISM -> {
                family = "NeoBrutalism"; accent = "@color/flux_neo_yellow";
                surface = "@color/flux_neo_paper"; text = "@color/flux_neo_ink";
                border = "@color/flux_neo_ink"; radius = "0dp";
            }
            case DesignSystemProjectConfig.RETRO_SYNTHWAVE -> {
                family = "Synthwave"; accent = "@color/flux_synthwave_cyan";
                surface = "@color/flux_synthwave_ink"; text = "@color/flux_synthwave_text";
                border = "@color/flux_synthwave_pink"; radius = "14dp";
            }
            case DesignSystemProjectConfig.GLASSMORPHISM -> {
                family = "Glassmorphism"; accent = "@color/flux_glass_accent";
                surface = "@color/flux_glass_surface"; text = "@color/flux_glass_text";
                border = "@color/flux_glass_stroke"; radius = "20dp";
            }
            case DesignSystemProjectConfig.FROSTED_GLASS -> {
                family = "FrostedGlass"; accent = "@color/flux_frosted_text";
                surface = "@color/flux_frosted_surface"; text = "@color/flux_frosted_text";
                border = "@color/flux_frosted_stroke"; radius = "18dp";
            }
            default -> { return false; }
        }

        String xml = """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <!-- Component-level styles: these are attached to individual
                         generated Views, never to the application's global theme. -->
                    <style name="Widget.Flux.%s.CheckBox">
                        <item name="android:buttonTint">%s</item>
                        <item name="android:textColor">%s</item>
                        <item name="android:minHeight">44dp</item>
                    </style>
                    <style name="Widget.Flux.%s.RadioButton">
                        <item name="android:buttonTint">%s</item>
                        <item name="android:textColor">%s</item>
                        <item name="android:minHeight">44dp</item>
                    </style>
                    <style name="Widget.Flux.%s.Slider">
                        <item name="android:progressTint">%s</item>
                        <item name="android:secondaryProgressTint">%s</item>
                        <item name="android:progressBackgroundTint">%s</item>
                        <item name="android:thumbTint">%s</item>
                        <item name="android:minHeight">40dp</item>
                    </style>
                    <style name="Widget.Flux.%s.Tabs">
                        <item name="tabIndicatorColor">%s</item>
                        <item name="tabIndicatorHeight">2dp</item>
                        <item name="tabSelectedTextColor">%s</item>
                        <item name="tabTextColor">%s</item>
                    </style>
                    <style name="Widget.Flux.%s.NavigationBar">
                        <item name="android:background">%s</item>
                        <item name="itemIconTint">%s</item>
                        <item name="itemTextColor">%s</item>
                    </style>
                    <style name="Widget.Flux.%s.Progress">
                        <item name="android:indeterminateTint">%s</item>
                        <item name="android:progressTint">%s</item>
                    </style>
                    <style name="Widget.Flux.%s.Text">
                        <item name="android:textColor">%s</item>
                        <item name="android:textSize">14sp</item>
                    </style>
                    <style name="Widget.Flux.%s.Badge">
                        <item name="android:background">%s</item>
                        <item name="android:textColor">%s</item>
                        <item name="android:textSize">12sp</item>
                        <item name="android:textStyle">bold</item>
                        <item name="android:paddingLeft">8dp</item>
                        <item name="android:paddingRight">8dp</item>
                    </style>
                    <style name="Widget.Flux.%s.Divider">
                        <item name="android:background">%s</item>
                        <item name="android:minHeight">1dp</item>
                    </style>
                </resources>
                """;
        xml = String.format(java.util.Locale.ROOT, xml,
                family, accent, text,
                family, accent, text,
                family, accent, accent, border, accent,
                family, accent, accent, text,
                family, surface, accent, text,
                family, accent, accent,
                family, text,
                family, surface, text,
                family, border);

        StringBuilder variantStyles = new StringBuilder();
        boolean drawablesReady = true;
        for (String component : new String[]{"Button", "Card", "TextField"}) {
            for (String variant : nativeStyleVariants(id, component)) {
                String drawableFile = nativeVariantDrawableFile(id, component, variant);
                String drawableXml = nativeVariantDrawableXml(
                        id, component, variant, surface, accent, border, radius);
                drawablesReady &= writeDrawable(projectId, drawableFile, drawableXml);
                String suffix = styleVariantSuffix(variant);
                variantStyles.append("<style name=\"Widget.Flux.")
                        .append(family).append('.').append(component).append('.').append(suffix)
                        .append("\" parent=\"Widget.Flux.").append(family).append('.')
                        .append(component).append("\">");
                if ("Card".equals(component)) {
                    variantStyles.append("<item name=\"cardBackgroundColor\">")
                            .append(nativeVariantCardColor(id, variant, surface, accent))
                            .append("</item>")
                            .append("<item name=\"cardCornerRadius\">")
                            .append(radius).append("</item>")
                            .append("<item name=\"cardElevation\">")
                            .append(("Hard Shadow".equals(variant) || "Raised".equals(variant)
                                    || "Neon Panel".equals(variant)) ? "8dp" : "1dp")
                            .append("</item>");
                } else {
                    variantStyles.append("<item name=\"android:background\">@drawable/")
                            .append(drawableFile.substring(0, drawableFile.length() - 4))
                            .append("</item>");
                }
                if ("Button".equals(component)) {
                    variantStyles.append("<item name=\"android:textColor\">")
                            .append(nativeVariantTextColor(id, variant, text))
                            .append("</item>")
                            .append("<item name=\"android:minHeight\">48dp</item>")
                            .append("<item name=\"android:textAllCaps\">false</item>");
                } else if ("TextField".equals(component)) {
                    variantStyles.append("<item name=\"android:textColor\">")
                            .append(text).append("</item>")
                            .append("<item name=\"android:hintTextColor\">")
                            .append(text).append("</item>")
                            .append("<item name=\"android:minHeight\">48dp</item>");
                }
                variantStyles.append("</style>");
            }
        }
        xml = xml.replace("</resources>", variantStyles + "</resources>");
        return drawablesReady && writeValues(projectId, extendedStyleFileName(id), xml);
    }

    private static String[] nativeStyleVariants(String id, String component) {
        if ("Button".equals(component)) {
            return switch (id) {
                case DesignSystemProjectConfig.NEUMORPHISM -> new String[]{"Raised", "Inset", "Flat"};
                case DesignSystemProjectConfig.NEO_BRUTALISM -> new String[]{"Primary", "Secondary", "Outline", "Text"};
                case DesignSystemProjectConfig.RETRO_SYNTHWAVE -> new String[]{"Neon", "Outline", "Ghost"};
                case DesignSystemProjectConfig.GLASSMORPHISM -> new String[]{"Glass", "Tinted", "Clear"};
                case DesignSystemProjectConfig.FROSTED_GLASS -> new String[]{"Frosted", "Clear Frost", "Tinted"};
                default -> new String[0];
            };
        }
        if ("Card".equals(component)) {
            return switch (id) {
                case DesignSystemProjectConfig.NEUMORPHISM -> new String[]{"Raised", "Inset", "Flat"};
                case DesignSystemProjectConfig.NEO_BRUTALISM -> new String[]{"Hard Shadow", "Outline", "Flat"};
                case DesignSystemProjectConfig.RETRO_SYNTHWAVE -> new String[]{"Neon Panel", "Dark Panel", "Holo"};
                case DesignSystemProjectConfig.GLASSMORPHISM -> new String[]{"Glass", "Tinted Glass", "Clear"};
                case DesignSystemProjectConfig.FROSTED_GLASS -> new String[]{"Frosted", "Dense Frost", "Clear Frost"};
                default -> new String[0];
            };
        }
        if ("TextField".equals(component)) {
            return switch (id) {
                case DesignSystemProjectConfig.NEUMORPHISM -> new String[]{"Inset", "Raised", "Underline"};
                case DesignSystemProjectConfig.NEO_BRUTALISM -> new String[]{"Outlined", "Filled", "Offset"};
                case DesignSystemProjectConfig.RETRO_SYNTHWAVE -> new String[]{"Neon Border", "Dark", "Holographic"};
                case DesignSystemProjectConfig.GLASSMORPHISM -> new String[]{"Glass", "Tinted", "Borderless"};
                case DesignSystemProjectConfig.FROSTED_GLASS -> new String[]{"Frosted", "Dense Frost", "Borderless"};
                default -> new String[0];
            };
        }
        return new String[0];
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

    private static String nativeVariantDrawableFile(String id, String component, String variant) {
        return "flux_" + id.replace('-', '_') + "_"
                + component.toLowerCase(java.util.Locale.ROOT) + "_"
                + styleVariantSuffix(variant).toLowerCase(java.util.Locale.ROOT) + ".xml";
    }

    private static String nativeVariantCardColor(
            String id, String variant, String surface, String accent) {
        if (DesignSystemProjectConfig.NEO_BRUTALISM.equals(id)) {
            return "Hard Shadow".equals(variant) ? "@color/flux_neo_yellow"
                    : "@color/flux_neo_paper";
        }
        if (DesignSystemProjectConfig.RETRO_SYNTHWAVE.equals(id)) {
            return "Holo".equals(variant) ? "@color/flux_synthwave_pink"
                    : "@color/flux_synthwave_ink";
        }
        if (DesignSystemProjectConfig.GLASSMORPHISM.equals(id)) {
            return "Tinted Glass".equals(variant) ? accent : surface;
        }
        if (DesignSystemProjectConfig.FROSTED_GLASS.equals(id)) {
            return "Clear Frost".equals(variant) ? "#66FFFFFF"
                    : "Dense Frost".equals(variant) ? "#D9F4F8FF" : surface;
        }
        return surface;
    }

    private static String nativeVariantTextColor(String id, String variant, String fallback) {
        if (DesignSystemProjectConfig.NEO_BRUTALISM.equals(id)) return "@color/flux_neo_ink";
        if (DesignSystemProjectConfig.RETRO_SYNTHWAVE.equals(id)) {
            return "Outline".equals(variant) || "Ghost".equals(variant)
                    ? "@color/flux_synthwave_text" : "@android:color/white";
        }
        if (DesignSystemProjectConfig.GLASSMORPHISM.equals(id)) return "@color/flux_glass_text";
        if (DesignSystemProjectConfig.FROSTED_GLASS.equals(id)) return "@color/flux_frosted_text";
        return fallback;
    }

    private static String nativeVariantDrawableXml(String id, String component,
            String variant, String surface, String accent, String border, String radius) {
        String fill = surface;
        String stroke = border;
        String corner = radius;
        String strokeWidth = "1dp";
        String start = null;
        String end = null;
        boolean hardShadow = false;

        if (DesignSystemProjectConfig.NEUMORPHISM.equals(id)) {
            if ("Raised".equals(variant)) stroke = "#FFF9FCFF";
            else if ("Flat".equals(variant)) strokeWidth = "0dp";
            if ("TextField".equals(component) && "Underline".equals(variant)) {
                return "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
                        + "<layer-list xmlns:android=\"http://schemas.android.com/apk/res/android\">"
                        + "<item><shape android:shape=\"rectangle\"><solid android:color=\"" + surface
                        + "\"/><corners android:radius=\"8dp\"/></shape></item>"
                        + "<item android:gravity=\"bottom\"><shape android:shape=\"rectangle\">"
                        + "<size android:height=\"2dp\"/><solid android:color=\"" + border
                        + "\"/></shape></item></layer-list>";
            }
        } else if (DesignSystemProjectConfig.NEO_BRUTALISM.equals(id)) {
            corner = "0dp";
            stroke = "@color/flux_neo_ink";
            strokeWidth = "3dp";
            if ("Primary".equals(variant) || "Hard Shadow".equals(variant)
                    || "Offset".equals(variant)) {
                fill = "@color/flux_neo_yellow";
                hardShadow = true;
            } else if ("Secondary".equals(variant) || "Filled".equals(variant)) {
                fill = "@color/flux_neo_paper";
                hardShadow = true;
            } else if ("Outline".equals(variant) || "Outlined".equals(variant)) {
                fill = "#00FFFFFF";
            } else if ("Text".equals(variant) || "Flat".equals(variant)) {
                fill = "#00FFFFFF";
                strokeWidth = "0dp";
            }
        } else if (DesignSystemProjectConfig.RETRO_SYNTHWAVE.equals(id)) {
            stroke = "@color/flux_synthwave_cyan";
            strokeWidth = "2dp";
            if ("Ghost".equals(variant) || "Dark".equals(variant)
                    || "Dark Panel".equals(variant)) {
                fill = "@color/flux_synthwave_ink";
                strokeWidth = "0dp";
            } else if ("Outline".equals(variant) || "Neon Border".equals(variant)
                    || "Neon Panel".equals(variant)) {
                fill = "@color/flux_synthwave_ink";
            } else {
                start = "@color/flux_synthwave_cyan";
                end = "@color/flux_synthwave_pink";
            }
        } else if (DesignSystemProjectConfig.GLASSMORPHISM.equals(id)) {
            corner = "20dp";
            stroke = "@color/flux_glass_stroke";
            fill = "Clear".equals(variant) || "Borderless".equals(variant)
                    ? "#22FFFFFF" : surface;
            if ("Tinted".equals(variant) || "Tinted Glass".equals(variant)) fill = accent;
            if ("Borderless".equals(variant)) strokeWidth = "0dp";
        } else if (DesignSystemProjectConfig.FROSTED_GLASS.equals(id)) {
            corner = "18dp";
            stroke = "@color/flux_frosted_stroke";
            fill = "Clear Frost".equals(variant) || "Clear".equals(variant)
                    || "Borderless".equals(variant) ? "#66FFFFFF"
                    : "Dense Frost".equals(variant) ? "#D9F4F8FF" : surface;
            if ("Tinted".equals(variant)) fill = accent;
        }

        String shape;
        if (start != null && end != null) {
            shape = "<shape xmlns:android=\"http://schemas.android.com/apk/res/android\" android:shape=\"rectangle\">"
                    + "<gradient android:startColor=\"" + start + "\" android:endColor=\""
                    + end + "\" android:angle=\"45\"/>"
                    + "<corners android:radius=\"" + corner + "\"/>"
                    + "<stroke android:width=\"" + strokeWidth + "\" android:color=\"" + stroke + "\"/>"
                    + "</shape>";
        } else {
            shape = "<shape xmlns:android=\"http://schemas.android.com/apk/res/android\" android:shape=\"rectangle\">"
                    + "<solid android:color=\"" + fill + "\"/>"
                    + "<corners android:radius=\"" + corner + "\"/>"
                    + ("0dp".equals(strokeWidth) ? "" : "<stroke android:width=\"" + strokeWidth
                            + "\" android:color=\"" + stroke + "\"/>")
                    + "</shape>";
        }
        if (hardShadow && ("Button".equals(component) || "Card".equals(component))) {
            return "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
                    + "<layer-list xmlns:android=\"http://schemas.android.com/apk/res/android\">"
                    + "<item android:left=\"5dp\" android:top=\"5dp\">"
                    + "<shape android:shape=\"rectangle\"><solid android:color=\"@color/flux_neo_ink\"/>"
                    + "<corners android:radius=\"" + corner + "\"/></shape></item>"
                    + "<item>" + shape + "</item></layer-list>";
        }
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>" + shape;
    }

    private static void removeNativeVariantDrawables(String projectId, String id) {
        for (String component : new String[]{"Button", "Card", "TextField"}) {
            for (String variant : nativeStyleVariants(id, component)) {
                remove(new File(valuesDir(projectId, "drawable"),
                        nativeVariantDrawableFile(id, component, variant)));
            }
        }
    }

    public static void removeStylePack(String projectId, String id) {
        remove(new File(valuesDir(projectId, "values"), extendedStyleFileName(id)));
        removeNativeVariantDrawables(projectId, id);
        switch (id) {
            case DesignSystemProjectConfig.NEUMORPHISM -> removeNeumorphism(projectId);
            case DesignSystemProjectConfig.NEO_BRUTALISM -> removeNeoBrutalism(projectId);
            case DesignSystemProjectConfig.RETRO_SYNTHWAVE -> removeRetroSynthwave(projectId);
            case DesignSystemProjectConfig.GLASSMORPHISM -> removeGlassmorphism(projectId);
            case DesignSystemProjectConfig.FROSTED_GLASS -> removeFrostedGlass(projectId);
        }
    }
}
