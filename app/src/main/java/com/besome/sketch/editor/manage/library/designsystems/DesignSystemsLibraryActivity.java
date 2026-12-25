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
 * Optional Android View libraries available to projects.
 *
 * Enabling a library downloads its AAR/JAR and registers it in the project's
 * existing local-library manifest. The generated app can then use its classes
 * from layout XML and Java. Simple View classes are also exposed in the existing
 * Native UI palette; programmatic and Fragment-based APIs remain code examples.
 */
public class DesignSystemsLibraryActivity extends BaseAppCompatActivity {

    private static final String FRAGMENT_TAG = "design_system_library_downloader";
    private static final int GROUP_EFFECTS = 0;
    private static final int GROUP_COMPONENTS = 1;

    private static final DesignSystemDefinition[] LIBRARIES = {
            new DesignSystemDefinition(
                    "com.github.Dimezis:BlurView:version-4.0.0",
                    R.string.design_systems_blur_view_title,
                    R.string.design_systems_blur_view_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_EFFECTS,
                    true,
                    "https://github.com/Dimezis/BlurView",
                    "XML\n<eightbitlab.com.blurview.BlurTarget\n    android:id=\"@+id/target\"\n    android:layout_width=\"match_parent\"\n    android:layout_height=\"match_parent\">\n    <!-- Content to blur -->\n</eightbitlab.com.blurview.BlurTarget>\n\n<eightbitlab.com.blurview.BlurView\n    android:id=\"@+id/blurView\"\n    android:layout_width=\"match_parent\"\n    android:layout_height=\"wrap_content\" />\n\nJAVA\nBlurView blurView = findViewById(R.id.blurView);\nBlurTarget target = findViewById(R.id.target);\nblurView.setupWith(target)\n        .setBlurRadius(16f);"
            ),
            new DesignSystemDefinition(
                    "com.github.PhilJay:MPAndroidChart:v3.1.0",
                    R.string.design_systems_charts_title,
                    R.string.design_systems_charts_description,
                    R.drawable.ic_mtrl_animation,
                    GROUP_COMPONENTS,
                    true,
                    "https://github.com/PhilJay/MPAndroidChart",
                    "XML\n<com.github.mikephil.charting.charts.LineChart\n    android:id=\"@+id/chart\"\n    android:layout_width=\"match_parent\"\n    android:layout_height=\"240dp\" />\n\nJAVA\nLineChart chart = findViewById(R.id.chart);\nArrayList<Entry> entries = new ArrayList<>();\nentries.add(new Entry(0f, 4f));\nentries.add(new Entry(1f, 7f));\nLineDataSet set = new LineDataSet(entries, \"Values\");\nchart.setData(new LineData(set));\nchart.invalidate();"
            ),
            new DesignSystemDefinition(
                    "com.github.chrisbanes:PhotoView:2.3.0",
                    R.string.design_systems_photo_view_title,
                    R.string.design_systems_photo_view_description,
                    R.drawable.ic_mtrl_image,
                    GROUP_COMPONENTS,
                    true,
                    "https://github.com/Baseflow/PhotoView",
                    "XML\n<com.github.chrisbanes.photoview.PhotoView\n    android:id=\"@+id/photo_view\"\n    android:layout_width=\"match_parent\"\n    android:layout_height=\"match_parent\" />\n\nJAVA\nPhotoView photoView = findViewById(R.id.photo_view);\nphotoView.setImageResource(R.drawable.your_image);"
            ),
            new DesignSystemDefinition(
                    "com.ramotion.foldingcell:folding-cell:1.2.3",
                    R.string.design_systems_folding_cell_title,
                    R.string.design_systems_folding_cell_description,
                    R.drawable.ic_mtrl_animation,
                    GROUP_COMPONENTS,
                    false,
                    "https://github.com/Ramotion/folding-cell-android",
                    "XML\n<com.ramotion.foldingcell.FoldingCell\n    android:id=\"@+id/folding_cell\"\n    android:layout_width=\"match_parent\"\n    android:layout_height=\"wrap_content\">\n    <!-- Add exactly two child layouts: content first, title second. -->\n</com.ramotion.foldingcell.FoldingCell>\n\nJAVA\nFoldingCell cell = findViewById(R.id.folding_cell);\ncell.setOnClickListener(view -> cell.toggle(false));\n\nSet the content child to visibility=gone and use wrap_content heights. The content layout must be at least twice as tall as the title layout."
            ),
            new DesignSystemDefinition(
                    "com.ramotion.circlemenu:circle-menu:0.3.2",
                    R.string.design_systems_circle_menu_title,
                    R.string.design_systems_circle_menu_description,
                    R.drawable.ic_mtrl_tune,
                    GROUP_COMPONENTS,
                    false,
                    "https://github.com/Ramotion/circle-menu-android",
                    "JAVA\nList<Integer> icons = Arrays.asList(\n        R.drawable.ic_home,\n        R.drawable.ic_search,\n        R.drawable.ic_settings);\nList<Integer> colors = Arrays.asList(\n        Color.BLUE, Color.GREEN, Color.RED);\nCircleMenuView menu = new CircleMenuView(this, icons, colors);\ncontainer.addView(menu);\n\nReplace the sample drawable names with icons that exist in your project."
            ),
            new DesignSystemDefinition(
                    "com.ramotion.paperonboarding:paper-onboarding:1.1.3",
                    R.string.design_systems_paper_onboarding_title,
                    R.string.design_systems_paper_onboarding_description,
                    R.drawable.ic_library_books_24,
                    GROUP_COMPONENTS,
                    false,
                    "https://github.com/Ramotion/paper-onboarding-android",
                    "JAVA\nPaperOnboardingPage page = new PaperOnboardingPage(\n        \"Welcome\",\n        \"A short description\",\n        Color.parseColor(\"#607D8B\"),\n        R.drawable.your_main_icon,\n        R.drawable.your_small_icon);\nArrayList<PaperOnboardingPage> pages = new ArrayList<>();\npages.add(page);\nPaperOnboardingFragment fragment =\n        PaperOnboardingFragment.newInstance(pages);\ngetSupportFragmentManager().beginTransaction()\n        .add(R.id.fragment_container, fragment)\n        .commit();\n\nCreate a fragment_container in your screen layout and replace the sample drawable names with project resources."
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

        LocalLibrariesUtil.getLocalLibraries(scId);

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
            androidx.core.graphics.Insets systemBars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars());
            root.setPadding(0, systemBars.top, 0, systemBars.bottom);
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

        addSection(R.string.design_systems_group_effects);
        for (DesignSystemDefinition definition : LIBRARIES) {
            if (definition.group == GROUP_EFFECTS) {
                itemsContainer.addView(createLibraryCard(definition));
            }
        }

        addSection(R.string.design_systems_group_components);
        for (DesignSystemDefinition definition : LIBRARIES) {
            if (definition.group == GROUP_COMPONENTS) {
                itemsContainer.addView(createLibraryCard(definition));
            }
        }
        rebuildingRows = false;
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
        boolean installed = isEnabledForProject(definition.coordinate);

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
        toggle.setChecked(installed);
        toggle.setContentDescription(getString(definition.titleResource));
        topRow.addView(toggle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(topRow);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(0, dp(12), 0, 0);

        TextView status = new TextView(this);
        status.setText(!installed
                ? R.string.design_systems_not_installed
                : definition.paletteComponent
                        ? R.string.design_systems_installed_palette
                        : R.string.design_systems_installed_api);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        status.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        status.setTextColor(color(installed
                ? R.attr.colorPrimary
                : R.attr.colorOnSurfaceVariant));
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
                confirmInstall(definition);
            } else {
                confirmRemove(definition);
            }
        });

        card.setOnClickListener(view -> {
            if (view == exampleButton || view == docsButton || view == toggle) return;
            toggle.setChecked(!toggle.isChecked());
        });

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

    private boolean isEnabledForProject(String coordinate) {
        for (HashMap<String, Object> library : LocalLibrariesUtil.getLocalLibraries(scId)) {
            if (coordinate.equals(library.get("dependency"))) return true;
        }
        return false;
    }

    private void confirmInstall(DesignSystemDefinition definition) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.design_systems_enable_title)
                .setMessage(getString(definition.descriptionResource))
                .setPositiveButton(R.string.design_systems_install,
                        (dialog, which) -> openDependencyDownloader(definition))
                .setNegativeButton(R.string.common_word_cancel,
                        (dialog, which) -> rebuildRows())
                .setOnCancelListener(dialog -> rebuildRows())
                .show();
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

        LibraryDownloaderDialogFragment fragment = new LibraryDownloaderDialogFragment();
        fragment.setArguments(arguments);
        fragment.setOnLibraryDownloadedTask(this::rebuildRows);
        fragment.show(getSupportFragmentManager(), FRAGMENT_TAG);
    }

    private void confirmRemove(DesignSystemDefinition definition) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.design_systems_disable_title)
                .setMessage(R.string.design_systems_disable_message)
                .setPositiveButton(R.string.design_systems_remove,
                        (dialog, which) -> removeDependencyGroup(definition.coordinate))
                .setNegativeButton(R.string.common_word_cancel,
                        (dialog, which) -> rebuildRows())
                .setOnCancelListener(dialog -> rebuildRows())
                .show();
    }

    private void removeDependencyGroup(String coordinate) {
        ArrayList<HashMap<String, Object>> libraries =
                LocalLibrariesUtil.getLocalLibraries(scId);
        libraries.removeIf(library -> coordinate.equals(library.get("dependency")));
        LocalLibrariesUtil.rewriteLocalLibFile(scId, new Gson().toJson(libraries));
        rebuildRows();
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

        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(definition.titleResource) + " — "
                        + getString(R.string.design_systems_usage))
                .setView(scrollView)
                .setPositiveButton(R.string.design_systems_copy_example, (d, which) -> {
                    ClipboardManager clipboard = (ClipboardManager)
                            getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText(
                                getString(definition.titleResource), definition.usageExample));
                        Snackbar.make(itemsContainer, R.string.design_systems_example_copied,
                                Snackbar.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.design_systems_close, null);
        dialog.show();
    }

    private void openDocumentation(DesignSystemDefinition definition) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(definition.documentationUrl)));
        } catch (Exception e) {
            Snackbar.make(itemsContainer, R.string.design_systems_docs_unavailable,
                    Snackbar.LENGTH_LONG).show();
        }
    }

    private int color(int attribute) {
        return ThemeUtils.getColor(this, attribute);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class DesignSystemDefinition {
        final String coordinate;
        final int titleResource;
        final int descriptionResource;
        final int iconResource;
        final int group;
        final boolean paletteComponent;
        final String documentationUrl;
        final String usageExample;

        DesignSystemDefinition(String coordinate, int titleResource, int descriptionResource,
                               int iconResource, int group, boolean paletteComponent,
                               String documentationUrl, String usageExample) {
            this.coordinate = coordinate;
            this.titleResource = titleResource;
            this.descriptionResource = descriptionResource;
            this.iconResource = iconResource;
            this.group = group;
            this.paletteComponent = paletteComponent;
            this.documentationUrl = documentationUrl;
            this.usageExample = usageExample;
        }
    }
}
