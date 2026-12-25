package com.besome.sketch.editor.manage.library.designsystems;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.ViewCompat;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.HashMap;

import dev.aldi.sayuti.editor.manage.LibraryDownloaderDialogFragment;
import dev.aldi.sayuti.editor.manage.LocalLibrariesUtil;
import mod.hey.studios.build.BuildSettings;
import mod.hey.studios.project.ProjectSettings;
import pro.sketchware.R;
import pro.sketchware.utility.ThemeUtils;

/** Per-project switches for optional native Android UI libraries. */
public class DesignSystemsLibraryActivity extends BaseAppCompatActivity {

    private static final String FRAGMENT_TAG = "design_system_library_downloader";

    // Coordinates are published Android artifacts; Lottie and CircleImageView
    // are intentionally omitted because Flux already includes them.
    private static final DesignSystemDefinition[] LIBRARIES = {
            new DesignSystemDefinition("com.github.Dimezis:BlurView:version-4.0.0",
                    R.string.design_systems_blur_view_title,
                    R.string.design_systems_blur_view_description),
            new DesignSystemDefinition("com.github.PhilJay:MPAndroidChart:v3.1.0",
                    R.string.design_systems_charts_title,
                    R.string.design_systems_charts_description),
            new DesignSystemDefinition("com.github.chrisbanes:PhotoView:2.3.0",
                    R.string.design_systems_photo_view_title,
                    R.string.design_systems_photo_view_description),
            new DesignSystemDefinition("com.ramotion.foldingcell:folding-cell:1.2.3",
                    R.string.design_systems_folding_cell_title,
                    R.string.design_systems_folding_cell_description),
            new DesignSystemDefinition("com.ramotion.circlemenu:circle-menu:0.3.2",
                    R.string.design_systems_circle_menu_title,
                    R.string.design_systems_circle_menu_description),
            new DesignSystemDefinition("com.ramotion.paperonboarding:paper-onboarding:1.1.3",
                    R.string.design_systems_paper_onboarding_title,
                    R.string.design_systems_paper_onboarding_description)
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
        itemsContainer = new LinearLayout(this);
        itemsContainer.setOrientation(LinearLayout.VERTICAL);
        itemsContainer.setPadding(dp(16), dp(12), dp(16), dp(24));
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

        TextView intro = new TextView(this);
        intro.setText(R.string.design_systems_library_description);
        intro.setTextSize(14);
        intro.setTextColor(ThemeUtils.getColor(this, R.attr.colorOnSurfaceVariant));
        intro.setPadding(dp(4), 0, dp(4), dp(12));
        itemsContainer.addView(intro);

        for (DesignSystemDefinition definition : LIBRARIES) {
            itemsContainer.addView(createLibraryCard(definition));
        }
        rebuildingRows = false;
    }

    @NonNull
    private View createLibraryCard(DesignSystemDefinition definition) {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(20));
        card.setCardElevation(dp(1));
        card.setUseCompatPadding(true);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(12), dp(14));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(this);
        title.setText(definition.titleResource);
        title.setTextSize(16);
        title.setTextColor(ThemeUtils.getColor(this, R.attr.colorOnSurface));
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);

        TextView description = new TextView(this);
        description.setText(definition.descriptionResource);
        description.setTextSize(13);
        description.setTextColor(ThemeUtils.getColor(this, R.attr.colorOnSurfaceVariant));
        description.setPadding(0, dp(4), 0, 0);

        labels.addView(title);
        labels.addView(description);
        row.addView(labels, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        SwitchCompat toggle = new SwitchCompat(this);
        toggle.setChecked(isEnabledForProject(definition.coordinate));
        row.addView(toggle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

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

        card.addView(row);
        card.setOnClickListener(view -> toggle.setChecked(!toggle.isChecked()));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);
        return card;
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class DesignSystemDefinition {
        final String coordinate;
        final int titleResource;
        final int descriptionResource;

        DesignSystemDefinition(String coordinate, int titleResource, int descriptionResource) {
            this.coordinate = coordinate;
            this.titleResource = titleResource;
            this.descriptionResource = descriptionResource;
        }
    }
}
