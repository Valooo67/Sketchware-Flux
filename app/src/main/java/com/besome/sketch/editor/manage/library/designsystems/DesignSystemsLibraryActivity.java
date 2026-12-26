package com.besome.sketch.editor.manage.library.designsystems;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.HashMap;

import dev.aldi.sayuti.editor.manage.LibraryDownloaderDialogFragment;
import dev.aldi.sayuti.editor.manage.LocalLibrariesUtil;
import mod.hey.studios.build.BuildSettings;
import mod.hey.studios.project.ProjectSettings;
import pro.sketchware.R;
import pro.sketchware.utility.ThemeUtils;

/**
 * Project-scoped design systems. Each toggle installs the real runtime/compiler
 * dependencies or generated Android resources required by that system.
 */
public class DesignSystemsLibraryActivity extends BaseAppCompatActivity {
    private static final String FRAGMENT_TAG = "design_system_library_downloader";
    private static final int GROUP_ANDROID_VIEWS = 0;
    private static final int GROUP_COMPOSE = 1;
    private static final int GROUP_NATIVE_TOKENS = 2;
    private static final int GROUP_NATIVE_STYLES = 3;

    private static final DesignSystemDefinition[] LIBRARIES = {
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.MATERIAL3_EXPRESSIVE,
                    "com.google.android.material:material:1.14.0",
                    R.string.design_systems_m3_expressive_title,
                    R.string.design_systems_m3_expressive_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_ANDROID_VIEWS,
                    false,
                    "https://github.com/material-components/material-components-android",
                    "XML — use the style on only the component you want to change:\n"
                            + "<com.google.android.material.button.MaterialButton\n"
                            + "    android:layout_width=\"wrap_content\"\n"
                            + "    android:layout_height=\"wrap_content\"\n"
                            + "    android:theme=\"@style/Theme.Flux.Material3Expressive\"\n"
                            + "    style=\"@style/Widget.Flux.Material3Expressive.Button\"\n"
                            + "    android:text=\"Continue\" />\n\n"
                            + "The theme overlay and button style are generated in this project. "
                            + "The project-wide theme is not replaced."
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.COMPOSE_MATERIAL3,
                    "androidx.compose.material3:material3-android:1.4.0",
                    R.string.design_systems_compose_m3_title,
                    R.string.design_systems_compose_m3_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_COMPOSE,
                    true,
                    "https://developer.android.com/jetpack/androidx/releases/compose-material3",
                    "Kotlin — set Compose content in the ComposeView from the existing View editor:\n\n"
                            + "composeView.setContent {\n"
                            + "    MaterialTheme {\n"
                            + "        Button(onClick = {}) { Text(\"Material 3\") }\n"
                            + "    }\n"
                            + "}\n\n"
                            + "Imports: androidx.compose.ui.platform.ComposeView and "
                            + "androidx.compose.material3.*"
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.IBM_CARBON,
                    null,
                    R.string.design_systems_carbon_title,
                    R.string.design_systems_carbon_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_NATIVE_TOKENS,
                    false,
                    "https://carbondesignsystem.com/",
                    "XML — styles and light/dark Carbon tokens are generated in this project:\n\n"
                            + "<com.google.android.material.button.MaterialButton\n"
                            + "    style=\"@style/Widget.FluxCarbon.Button\"\n"
                            + "    android:layout_width=\"wrap_content\"\n"
                            + "    android:layout_height=\"wrap_content\"\n"
                            + "    android:text=\"Continue\" />\n\n"
                            + "Surface: @style/Widget.FluxCarbon.Surface\n"
                            + "Primary text: @style/TextAppearance.FluxCarbon.Body\n"
                            + "Token resources use the flux_carbon_ prefix and do not replace your app theme."
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.FLUENT_UI,
                    "io.github.compose-fluent:fluent-android:v0.1.0",
                    R.string.design_systems_fluent_title,
                    R.string.design_systems_fluent_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_COMPOSE,
                    true,
                    "https://github.com/compose-fluent/compose-fluent-ui",
                    "Kotlin — official Compose Fluent API:\n\n"
                            + "FluentTheme {\n"
                            + "    Mica(Modifier.fillMaxSize()) {\n"
                            + "        Column(Modifier.padding(24.dp)) {\n"
                            + "            Button(onClick = {}) {\n"
                            + "                Text(\"Hello Fluent Design\")\n"
                            + "            }\n"
                            + "        }\n"
                            + "    }\n"
                            + "}\n\n"
                            + "Imports: io.github.composefluent.component.* and "
                            + "io.github.composefluent.background.Mica. This project is experimental."
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.CUPERTINO,
                    "io.github.alexzhirkevich:cupertino-android:0.1.0-alpha04",
                    R.string.design_systems_cupertino_title,
                    R.string.design_systems_cupertino_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_COMPOSE,
                    true,
                    "https://github.com/alexzhirkevich/compose-cupertino",
                    "Kotlin — use CupertinoTheme as a local style scope:\n\n"
                            + "CupertinoTheme {\n"
                            + "    Column {\n"
                            + "        CupertinoButton(onClick = {}) {\n"
                            + "            Text(\"Continue\")\n"
                            + "        }\n"
                            + "        CupertinoSwitch(checked = enabled, onCheckedChange = { enabled = it })\n"
                            + "    }\n"
                            + "}\n\n"
                            + "The library also provides CupertinoDatePicker, CupertinoDialog, "
                            + "CupertinoNavigationBar and CupertinoSlider. See the linked component guide for imports."
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.LIQUID_GLASS,
                    "io.github.kyant0:backdrop-android:2.0.0",
                    R.string.design_systems_liquid_glass_title,
                    R.string.design_systems_liquid_glass_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_COMPOSE,
                    true,
                    "https://github.com/Kyant0/AndroidLiquidGlass",
                    "This dependency is the Liquid Glass effect engine, not a prebuilt widget pack. "
                            + "It supplies backdrop rendering, blur, vibrancy, lens refraction and interactive transforms.\n\n"
                            + "Enabling this system generates flux-generated/FluxLiquidGlass.kt with reusable Compose controls. "
                            + "Use it from the existing ComposeView palette item; no second editor or global theme is created. "
                            + "FluxLiquidGlassHost captures the real background. Its Button, Card, Surface, Switch, Slider and NavigationBar "
                            + "use Backdrop blur, vibrancy and lens refraction rather than a translucent color alone.\n\n"
                            + "Example (paste into a Kotlin source file):\\n"
                            + "import androidx.compose.foundation.background\\n"
                            + "import androidx.compose.foundation.layout.Box\\n"
                            + "import androidx.compose.foundation.layout.fillMaxSize\\n"
                            + "import androidx.compose.foundation.text.BasicText\\n"
                            + "import androidx.compose.ui.Modifier\\n"
                            + "import androidx.compose.ui.graphics.Brush\\n"
                            + "import androidx.compose.ui.graphics.Color\\n"
                            + "import androidx.compose.ui.platform.setContent\\n"
                            + "import com.flux.design.liquidglass.FluxLiquidGlassButton\\n"
                            + "import com.flux.design.liquidglass.FluxLiquidGlassHost\\n\\n"
                            + "composeView.setContent {\\n"
                            + "    FluxLiquidGlassHost(Modifier.fillMaxSize(), background = {\\n"
                            + "        Box(Modifier.fillMaxSize().background(Brush.linearGradient(\\n"
                            + "            listOf(Color(0xFF173B75), Color(0xFF8F5CC4), Color(0xFFF0A3B5))\\n"
                            + "        )))\\n"
                            + "    }) { backdrop ->\\n"
                            + "        FluxLiquidGlassButton(backdrop, onClick = {}) {\\n"
                            + "            BasicText(\\\"Continue\\\")\\n"
                            + "        }\\n"
                            + "    }\\n"
                            + "}"
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.NEUMORPHISM,
                    null,
                    R.string.design_systems_neumorphism_title,
                    R.string.design_systems_neumorphism_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_NATIVE_STYLES,
                    false,
                    "https://en.wikipedia.org/wiki/Neumorphism",
                    "XML + Java — apply the component style, then attach the generated dual soft-shadow drawable:\n\n"
                            + "<Button\n"
                            + "    android:id=\"@+id/neu_button\"\n"
                            + "    style=\"@style/Widget.Flux.Neumorphism.Button\"\n"
                            + "    android:layout_width=\"wrap_content\"\n"
                            + "    android:layout_height=\"wrap_content\"\n"
                            + "    android:text=\"Soft button\" />\n\n"
                            + "import androidx.core.content.ContextCompat;\n"
                            + "import com.flux.design.FluxNeumorphicBackground;\n\n"
                            + "Button button = findViewById(R.id.neu_button);\n"
                            + "float d = getResources().getDisplayMetrics().density;\n"
                            + "FluxNeumorphicBackground.apply(button,\n"
                            + "    ContextCompat.getColor(this, R.color.flux_neu_surface),\n"
                            + "    ContextCompat.getColor(this, R.color.flux_neu_shadow_dark),\n"
                            + "    ContextCompat.getColor(this, R.color.flux_neu_shadow_light), 14f*d, 8f*d, 3f*d);\n\n"
                            + "The helper is installed in com.flux.design and draws both blurred shadow passes in software. " 
                            + "Surface/Card: @style/Widget.Flux.Neumorphism.Surface / .Card\n"
                            + "Text field: @style/Widget.Flux.Neumorphism.TextField\n"
                            + "Switch: @style/Widget.Flux.Neumorphism.Switch\n"
                            + "Text: @style/TextAppearance.Flux.Neumorphism.Body"
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.NEO_BRUTALISM,
                    null,
                    R.string.design_systems_neo_brutalism_title,
                    R.string.design_systems_neo_brutalism_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_NATIVE_STYLES,
                    false,
                    "https://www.nngroup.com/articles/brutalism-antidesign/",
                    "XML — bold flat colors, heavy black outlines and offset hard shadows:\n\n"
                            + "<Button\n"
                            + "    style=\"@style/Widget.Flux.NeoBrutalism.Button\"\n"
                            + "    android:layout_width=\"wrap_content\"\n"
                            + "    android:layout_height=\"wrap_content\"\n"
                            + "    android:text=\"MAKE IT BOLD\" />\n\n"
                            + "Surface/Card: @style/Widget.Flux.NeoBrutalism.Surface / .Card\n"
                            + "Text field: @style/Widget.Flux.NeoBrutalism.TextField\n"
                            + "Switch: @style/Widget.Flux.NeoBrutalism.Switch\n"
                            + "Headline: @style/TextAppearance.Flux.NeoBrutalism.Headline"
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.RETRO_SYNTHWAVE,
                    null,
                    R.string.design_systems_retro_synthwave_title,
                    R.string.design_systems_retro_synthwave_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_NATIVE_STYLES,
                    false,
                    "https://en.wikipedia.org/wiki/Synthwave",
                    "XML — neon gradient buttons, cyan/pink outlines and dark retro surfaces:\n\n"
                            + "<Button\n"
                            + "    style=\"@style/Widget.Flux.Synthwave.Button\"\n"
                            + "    android:layout_width=\"wrap_content\"\n"
                            + "    android:layout_height=\"wrap_content\"\n"
                            + "    android:text=\"NIGHT DRIVE\" />\n\n"
                            + "Surface/Card: @style/Widget.Flux.Synthwave.Surface / .Card\n"
                            + "Text field: @style/Widget.Flux.Synthwave.TextField\n"
                            + "Switch: @style/Widget.Flux.Synthwave.Switch\n"
                            + "Neon headline: @style/TextAppearance.Flux.Synthwave.Neon"
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.GLASSMORPHISM,
                    "com.github.Dimezis:BlurView:version-4.0.0",
                    R.string.design_systems_glassmorphism_title,
                    R.string.design_systems_glassmorphism_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_NATIVE_STYLES,
                    false,
                    "https://github.com/Dimezis/BlurView",
                    "Java — add a BlurTarget behind the glass surface and attach BlurView to it:\n\n"
                            + "BlurView blur = findViewById(R.id.blur_view);\n"
                            + "BlurTarget target = findViewById(R.id.blur_target);\n"
                            + "blur.setupWith(target).setBlurRadius(16f);\n"
                            + "blur.setOverlayColor(0x55ffffff);\n\n"
                            + "Apply @style/Widget.Flux.Glassmorphism.Surface to the foreground container. "
                            + "Card: @style/Widget.Flux.Glassmorphism.Card; input: @style/Widget.Flux.Glassmorphism.TextField; "
                            + "switch: @style/Widget.Flux.Glassmorphism.Switch. This includes actual backdrop blur, translucent fill and a fine border."
            ),
            new DesignSystemDefinition(
                    DesignSystemProjectConfig.FROSTED_GLASS,
                    "com.github.Dimezis:BlurView:version-4.0.0",
                    R.string.design_systems_frosted_glass_title,
                    R.string.design_systems_frosted_glass_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_NATIVE_STYLES,
                    false,
                    "https://github.com/Dimezis/BlurView",
                    "Java — install a BlurTarget behind the content and configure the blur layer:\n\n"
                            + "BlurView blur = findViewById(R.id.frosted_blur);\n"
                            + "BlurTarget target = findViewById(R.id.blur_target);\n"
                            + "blur.setupWith(target).setBlurRadius(22f);\n"
                            + "blur.setOverlayColor(0x66f4f8ff);\n\n"
                            + "Apply @style/Widget.Flux.FrostedGlass.Surface to the glass panel. "
                            + "Card: @style/Widget.Flux.FrostedGlass.Card; input: @style/Widget.Flux.FrostedGlass.TextField; "
                            + "switch: @style/Widget.Flux.FrostedGlass.Switch. The generated light/dark resources provide the frost tint and border."
            )
    };

    private String scId;
    private LinearLayout itemsContainer;
    private boolean rebuildingRows;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);

        scId = getIntent().getStringExtra("sc_id");
        if (TextUtils.isEmpty(scId)) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setTitle(R.string.design_systems_activity_title);
        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

        androidx.core.widget.NestedScrollView scrollView =
                new androidx.core.widget.NestedScrollView(this);
        scrollView.setFillViewport(true);
        itemsContainer = new LinearLayout(this);
        itemsContainer.setOrientation(LinearLayout.VERTICAL);
        itemsContainer.setPadding(dp(20), dp(18), dp(20), dp(28));
        scrollView.addView(itemsContainer, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(view -> finish());

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars());
            root.setPadding(0, bars.top, 0, bars.bottom);
            return insets;
        });

        rebuildRows();
    }

    private void rebuildRows() {
        if (itemsContainer == null) return;
        rebuildingRows = true;
        itemsContainer.removeAllViews();

        TextView heading = new TextView(this);
        heading.setText(R.string.design_systems_library_description);
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        heading.setTextColor(color(R.attr.colorOnSurfaceVariant));
        heading.setLineSpacing(dp(2), 1f);
        heading.setPadding(dp(2), 0, dp(2), dp(18));
        itemsContainer.addView(heading);

        itemsContainer.addView(createInfoCard());

        addSection(R.string.design_systems_group_android_views);
        addGroup(GROUP_ANDROID_VIEWS);
        addSection(R.string.design_systems_group_compose);
        addGroup(GROUP_COMPOSE);
        addSection(R.string.design_systems_group_native_tokens);
        addGroup(GROUP_NATIVE_TOKENS);
        addSection(R.string.design_systems_group_native_styles);
        addGroup(GROUP_NATIVE_STYLES);
        rebuildingRows = false;
    }

    private void addGroup(int group) {
        for (DesignSystemDefinition definition : LIBRARIES) {
            if (definition.group == group) {
                itemsContainer.addView(createLibraryCard(definition));
            }
        }
    }

    private View createInfoCard() {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(18));
        card.setCardElevation(0f);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(ColorStateList.valueOf(color(R.attr.colorOutlineVariant)));
        card.setCardBackgroundColor(color(R.attr.colorSurfaceContainerHighest));

        TextView note = new TextView(this);
        note.setText(R.string.design_systems_note);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        note.setTextColor(color(R.attr.colorOnSurfaceVariant));
        note.setLineSpacing(dp(2), 1f);
        note.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.addView(note);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(20);
        card.setLayoutParams(params);
        return card;
    }

    private void addSection(int titleResource) {
        TextView title = new TextView(this);
        title.setText(titleResource);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setLetterSpacing(0.08f);
        title.setTextColor(color(R.attr.colorPrimary));
        title.setPadding(dp(2), dp(4), dp(2), dp(10));
        itemsContainer.addView(title);
    }

    @NonNull
    private View createLibraryCard(DesignSystemDefinition definition) {
        boolean enabled = DesignSystemProjectConfig.isEnabled(scId, definition.id);

        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(20));
        card.setCardElevation(0f);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(ColorStateList.valueOf(color(R.attr.colorOutlineVariant)));
        card.setCardBackgroundColor(color(R.attr.colorSurfaceContainerLow));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(14));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        MaterialCardView iconSurface = new MaterialCardView(this);
        iconSurface.setRadius(dp(14));
        iconSurface.setCardElevation(0f);
        iconSurface.setCardBackgroundColor(color(R.attr.colorSecondaryContainer));
        ImageView icon = new ImageView(this);
        icon.setImageResource(definition.iconResource);
        icon.setColorFilter(color(R.attr.colorOnSecondaryContainer));
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setPadding(dp(10), dp(10), dp(10), dp(10));
        iconSurface.addView(icon, new MaterialCardView.LayoutParams(dp(44), dp(44)));
        topRow.addView(iconSurface, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(dp(12), 0, dp(8), 0);

        TextView title = new TextView(this);
        title.setText(definition.titleResource);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(color(R.attr.colorOnSurface));

        TextView description = new TextView(this);
        description.setText(definition.descriptionResource);
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        description.setTextColor(color(R.attr.colorOnSurfaceVariant));
        description.setLineSpacing(dp(2), 1f);
        description.setPadding(0, dp(4), 0, 0);

        labels.addView(title);
        labels.addView(description);
        topRow.addView(labels, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        SwitchCompat toggle = new SwitchCompat(this);
        toggle.setChecked(enabled);
        toggle.setContentDescription(getString(definition.titleResource));
        topRow.addView(toggle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(topRow);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(0, dp(12), 0, 0);

        TextView status = new TextView(this);
        status.setText(enabled ? definition.statusResource : R.string.design_systems_not_enabled);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        status.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        status.setTextColor(color(enabled ? R.attr.colorPrimary : R.attr.colorOnSurfaceVariant));
        actions.addView(status, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialButton exampleButton = createSmallButton(R.string.design_systems_usage);
        exampleButton.setOnClickListener(view -> showUsageDialog(definition));
        actions.addView(exampleButton);

        MaterialButton docsButton = createSmallButton(R.string.design_systems_docs);
        docsButton.setOnClickListener(view -> openDocumentation(definition));
        LinearLayout.LayoutParams docsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(38));
        docsParams.leftMargin = dp(8);
        actions.addView(docsButton, docsParams);

        content.addView(actions);
        card.addView(content);

        toggle.setOnCheckedChangeListener((button, checked) -> {
            if (rebuildingRows) return;
            if (checked) {
                rebuildingRows = true;
                button.setChecked(false);
                rebuildingRows = false;
                confirmEnable(definition);
            } else {
                confirmDisable(definition);
            }
        });

        card.setOnClickListener(view -> toggle.setChecked(!toggle.isChecked()));

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(12);
        card.setLayoutParams(cardParams);
        return card;
    }

    private MaterialButton createSmallButton(int textResource) {
        MaterialButton button = new MaterialButton(this);
        button.setText(textResource);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        button.setMinHeight(dp(38));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setCornerRadius(dp(12));
        button.setStrokeWidth(dp(1));
        button.setStrokeColor(ColorStateList.valueOf(color(R.attr.colorOutlineVariant)));
        button.setBackgroundTintList(ColorStateList.valueOf(color(R.attr.colorSurfaceContainer)));
        button.setTextColor(color(R.attr.colorOnSurface));
        button.setPadding(dp(10), 0, dp(10), 0);
        return button;
    }

    private void confirmEnable(DesignSystemDefinition definition) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.design_systems_enable_title)
                .setMessage(getString(R.string.design_systems_enable_message,
                        getString(definition.titleResource)))
                .setPositiveButton(R.string.design_systems_enable,
                        (dialog, which) -> enableDefinition(definition))
                .setNegativeButton(R.string.common_word_cancel,
                        (dialog, which) -> rebuildRows())
                .setOnCancelListener(dialog -> rebuildRows())
                .show();
    }

    private void enableDefinition(DesignSystemDefinition definition) {
        if (isResourceOnlyStyle(definition.id)) {
            if (DesignSystemResources.installStylePack(scId, definition.id)
                    && DesignSystemProjectConfig.setEnabled(scId, definition.id, true)) {
                rebuildRows();
            } else {
                DesignSystemResources.removeStylePack(scId, definition.id);
                showError(getString(R.string.design_systems_resource_install_failed));
            }
            return;
        }

        if (DesignSystemProjectConfig.IBM_CARBON.equals(definition.id)) {
            if (DesignSystemResources.installCarbon(scId)
                    && DesignSystemProjectConfig.setEnabled(scId, definition.id, true)) {
                rebuildRows();
            } else {
                DesignSystemResources.removeCarbon(scId);
                showError(getString(R.string.design_systems_resource_install_failed));
            }
            return;
        }

        if (definition.requiresComposeCompiler) {
            showProgressMessage(R.string.design_systems_compiler_setup);
            ComposeCompilerPluginInstaller.ensureCached(scId,
                    new ComposeCompilerPluginInstaller.Callback() {
                        @Override
                        public void onReady() {
                            if (isFinishing() || isDestroyed()) return;
                            openDependencyDownloader(definition);
                        }

                        @Override
                        public void onError(Exception error) {
                            if (isFinishing() || isDestroyed()) return;
                            showError(getString(R.string.design_systems_compiler_failed, error.getMessage()));
                        }
                    });
        } else {
            openDependencyDownloader(definition);
        }
    }

    private void openDependencyDownloader(DesignSystemDefinition definition) {
        if (getSupportFragmentManager().findFragmentByTag(FRAGMENT_TAG) != null) return;

        Bundle arguments = new Bundle();
        arguments.putBoolean("notAssociatedWithProject", false);
        arguments.putSerializable("buildSettings", new BuildSettings(scId));
        arguments.putString("localLibFile",
                LocalLibrariesUtil.getLocalLibFile(scId).getAbsolutePath());
        arguments.putInt("minSdk", new ProjectSettings(scId).getMinSdkVersion());
        arguments.putString("presetDependency", definition.coordinate);
        arguments.putBoolean("skipSubdependencies", false);

        LibraryDownloaderDialogFragment fragment = new LibraryDownloaderDialogFragment();
        fragment.setArguments(arguments);
        fragment.setOnLibraryDownloadedTask(() -> {
            boolean resourcesReady = true;
            if (DesignSystemProjectConfig.MATERIAL3_EXPRESSIVE.equals(definition.id)) {
                resourcesReady = DesignSystemResources.installMaterial3Expressive(scId);
            } else if (isPhaseTwoBlurStyle(definition.id)) {
                resourcesReady = DesignSystemResources.installStylePack(scId, definition.id);
            } else if (DesignSystemProjectConfig.LIQUID_GLASS.equals(definition.id)) {
                resourcesReady = DesignSystemResources.installLiquidGlass(scId);
            }
            if (!resourcesReady) {
                if (isPhaseTwoBlurStyle(definition.id)) {
                    removeBlurDependencyIfUnused(definition.id, definition.coordinate);
                    DesignSystemResources.removeStylePack(scId, definition.id);
                } else {
                    if (DesignSystemProjectConfig.LIQUID_GLASS.equals(definition.id)) {
                        DesignSystemResources.removeLiquidGlass(scId);
                    }
                    removeDependencyGroup(definition.coordinate);
                }
                showError(getString(R.string.design_systems_resource_install_failed));
                rebuildRows();
                return;
            }
            if (definition.requiresComposeCompiler
                    && !ComposeCompilerPluginInstaller.activate(scId)) {
                if (DesignSystemProjectConfig.LIQUID_GLASS.equals(definition.id)) {
                    DesignSystemResources.removeLiquidGlass(scId);
                }
                removeDependencyGroup(definition.coordinate);
                showError(getString(R.string.design_systems_compiler_activate_failed));
                rebuildRows();
                return;
            }
            if (!DesignSystemProjectConfig.setEnabled(scId, definition.id, true)) {
                if (isPhaseTwoBlurStyle(definition.id)) {
                    removeBlurDependencyIfUnused(definition.id, definition.coordinate);
                } else {
                    removeDependencyGroup(definition.coordinate);
                }
                if (DesignSystemProjectConfig.MATERIAL3_EXPRESSIVE.equals(definition.id)) {
                    DesignSystemResources.removeMaterial3Expressive(scId);
                }
                if (isPhaseTwoBlurStyle(definition.id)) {
                    DesignSystemResources.removeStylePack(scId, definition.id);
                }
                if (DesignSystemProjectConfig.LIQUID_GLASS.equals(definition.id)) {
                    DesignSystemResources.removeLiquidGlass(scId);
                }
                if (!DesignSystemProjectConfig.hasAnyComposeSystem(scId)) {
                    ComposeCompilerPluginInstaller.deactivate(scId);
                }
                showError(getString(R.string.design_systems_state_save_failed));
                rebuildRows();
                return;
            }
            if (definition.requiresComposeCompiler
                    && !DesignSystemResources.updateComposeComponentHost(scId)) {
                DesignSystemProjectConfig.setEnabled(scId, definition.id, false);
                if (DesignSystemProjectConfig.LIQUID_GLASS.equals(definition.id)) {
                    DesignSystemResources.removeLiquidGlass(scId);
                }
                removeDependencyGroup(definition.coordinate);
                if (!DesignSystemProjectConfig.hasAnyComposeSystem(scId)) {
                    ComposeCompilerPluginInstaller.deactivate(scId);
                }
                showError(getString(R.string.design_systems_resource_install_failed));
            }
            rebuildRows();
        });
        fragment.show(getSupportFragmentManager(), FRAGMENT_TAG);
    }

    private void confirmDisable(DesignSystemDefinition definition) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.design_systems_disable_title)
                .setMessage(getString(R.string.design_systems_disable_message,
                        getString(definition.titleResource)))
                .setPositiveButton(R.string.design_systems_disable,
                        (dialog, which) -> disableDefinition(definition))
                .setNegativeButton(R.string.common_word_cancel,
                        (dialog, which) -> rebuildRows())
                .setOnCancelListener(dialog -> rebuildRows())
                .show();
    }

    private void disableDefinition(DesignSystemDefinition definition) {
        // Persist the disabled state before removing project files. If storage
        // fails, leave the installed dependencies and resources untouched.
        if (!DesignSystemProjectConfig.setEnabled(scId, definition.id, false)) {
            showError(getString(R.string.design_systems_state_save_failed));
            rebuildRows();
            return;
        }
        if (definition.requiresComposeCompiler
                && !DesignSystemResources.updateComposeComponentHost(scId)) {
            DesignSystemProjectConfig.setEnabled(scId, definition.id, true);
            showError(getString(R.string.design_systems_resource_install_failed));
            rebuildRows();
            return;
        }

        if (DesignSystemProjectConfig.IBM_CARBON.equals(definition.id)) {
            DesignSystemResources.removeCarbon(scId);
        } else if (definition.coordinate != null) {
            boolean sharedBlurStillEnabled =
                    (DesignSystemProjectConfig.GLASSMORPHISM.equals(definition.id)
                            && DesignSystemProjectConfig.isEnabled(scId, DesignSystemProjectConfig.FROSTED_GLASS))
                    || (DesignSystemProjectConfig.FROSTED_GLASS.equals(definition.id)
                            && DesignSystemProjectConfig.isEnabled(scId, DesignSystemProjectConfig.GLASSMORPHISM));
            if (!sharedBlurStillEnabled) removeDependencyGroup(definition.coordinate);
        }

        if (DesignSystemProjectConfig.MATERIAL3_EXPRESSIVE.equals(definition.id)) {
            DesignSystemResources.removeMaterial3Expressive(scId);
        }
        if (isResourceOnlyStyle(definition.id) || isPhaseTwoBlurStyle(definition.id)) {
            DesignSystemResources.removeStylePack(scId, definition.id);
        }
        if (DesignSystemProjectConfig.LIQUID_GLASS.equals(definition.id)) {
            DesignSystemResources.removeLiquidGlass(scId);
        }

        if (!DesignSystemProjectConfig.hasAnyComposeSystem(scId)) {
            ComposeCompilerPluginInstaller.deactivate(scId);
        }
        rebuildRows();
    }

    private void removeDependencyGroup(String coordinate) {
        if (coordinate != null) LocalLibrariesUtil.removeDependencyGroup(scId, coordinate);
    }

    private void removeBlurDependencyIfUnused(String styleId, String coordinate) {
        boolean siblingEnabled =
                (DesignSystemProjectConfig.GLASSMORPHISM.equals(styleId)
                        && DesignSystemProjectConfig.isEnabled(scId, DesignSystemProjectConfig.FROSTED_GLASS))
                || (DesignSystemProjectConfig.FROSTED_GLASS.equals(styleId)
                        && DesignSystemProjectConfig.isEnabled(scId, DesignSystemProjectConfig.GLASSMORPHISM));
        if (!siblingEnabled) removeDependencyGroup(coordinate);
    }

    private boolean isResourceOnlyStyle(String id) {
        return DesignSystemProjectConfig.NEUMORPHISM.equals(id)
                || DesignSystemProjectConfig.NEO_BRUTALISM.equals(id)
                || DesignSystemProjectConfig.RETRO_SYNTHWAVE.equals(id);
    }

    private boolean isPhaseTwoBlurStyle(String id) {
        return DesignSystemProjectConfig.GLASSMORPHISM.equals(id)
                || DesignSystemProjectConfig.FROSTED_GLASS.equals(id);
    }



    private void showUsageDialog(DesignSystemDefinition definition) {
        ScrollView scrollView = new ScrollView(this);
        TextView code = new TextView(this);
        code.setText(definition.usageExample);
        code.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        code.setTypeface(Typeface.MONOSPACE);
        code.setTextColor(color(R.attr.colorOnSurface));
        code.setPadding(dp(16), dp(14), dp(16), dp(14));
        code.setLineSpacing(dp(3), 1f);
        code.setTextIsSelectable(true);
        scrollView.addView(code, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(definition.titleResource) + " — "
                        + getString(R.string.design_systems_usage))
                .setView(scrollView)
                .setPositiveButton(R.string.design_systems_copy_example, (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager)
                            getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText(
                                getString(definition.titleResource), definition.usageExample));
                        Snackbar.make(itemsContainer, R.string.design_systems_example_copied,
                                Snackbar.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.design_systems_close, null)
                .show();
    }

    private void openDocumentation(DesignSystemDefinition definition) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(definition.documentationUrl)));
        } catch (Exception e) {
            showError(getString(R.string.design_systems_docs_unavailable));
        }
    }

    private void showProgressMessage(int messageResource) {
        Snackbar.make(itemsContainer, messageResource, Snackbar.LENGTH_LONG)
                .setAction(R.string.design_systems_dismiss, view -> { })
                .show();
    }

    private void showError(String message) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.design_systems_error_title)
                .setMessage(message)
                .setPositiveButton(R.string.common_word_ok, null)
                .show();
    }

    private int color(int attribute) {
        return ThemeUtils.getColor(this, attribute);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class DesignSystemDefinition {
        final String id;
        final String coordinate;
        final int titleResource;
        final int descriptionResource;
        final int iconResource;
        final int group;
        final boolean requiresComposeCompiler;
        final int statusResource;
        final String documentationUrl;
        final String usageExample;

        DesignSystemDefinition(String id, String coordinate, int titleResource,
                               int descriptionResource, int iconResource, int group,
                               boolean requiresComposeCompiler, String documentationUrl,
                               String usageExample) {
            this.id = id;
            this.coordinate = coordinate;
            this.titleResource = titleResource;
            this.descriptionResource = descriptionResource;
            this.iconResource = iconResource;
            this.group = group;
            this.requiresComposeCompiler = requiresComposeCompiler;
            this.documentationUrl = documentationUrl;
            this.usageExample = usageExample;
            this.statusResource = requiresComposeCompiler
                    ? R.string.design_systems_status_compose
                    : id.equals(DesignSystemProjectConfig.IBM_CARBON)
                            ? R.string.design_systems_status_tokens
                            : (id.equals(DesignSystemProjectConfig.NEUMORPHISM)
                                    || id.equals(DesignSystemProjectConfig.NEO_BRUTALISM)
                                    || id.equals(DesignSystemProjectConfig.RETRO_SYNTHWAVE)
                                    || id.equals(DesignSystemProjectConfig.GLASSMORPHISM)
                                    || id.equals(DesignSystemProjectConfig.FROSTED_GLASS))
                                    ? R.string.design_systems_status_native_styles
                                    : R.string.design_systems_status_android_views;
        }
    }
}
