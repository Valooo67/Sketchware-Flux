package pro.sketchware.fragments.settings.appearance;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Arrays;

import a.a.a.qA;
import pro.sketchware.R;
import pro.sketchware.databinding.FragmentSettingsAppearanceBinding;
import pro.sketchware.utility.LanguageManager;
import pro.sketchware.utility.theme.ThemeManager;

public class SettingsAppearanceFragment extends qA {
    private FragmentSettingsAppearanceBinding binding;
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSettingsAppearanceBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupToolbar();
        updateAppearanceLabel();
        binding.themeMode.setOnClickListener(v -> showAppearancePicker());
        setupLanguageSetting();

        View content = binding.content;
        int left = content.getPaddingLeft();
        int top = content.getPaddingTop();
        int right = content.getPaddingRight();
        int bottom = content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(left + bars.left, top, right + bars.right, bottom);
            return insets;
        });
    }

    private void setupToolbar() {
        binding.toolbar.setNavigationOnClickListener(v -> {
            if (requireActivity().getSupportFragmentManager().getBackStackEntryCount() > 0) {
                requireActivity().getSupportFragmentManager().popBackStack();
            } else {
                requireActivity().onBackPressed();
            }
        });

        View appBar = binding.appBarLayout;
        int left = appBar.getPaddingLeft();
        int top = appBar.getPaddingTop();
        int right = appBar.getPaddingRight();
        int bottom = appBar.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(appBar, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom);
            return insets;
        });
    }

    private void updateAppearanceLabel() {
        int appearance = ThemeManager.getAppearance(requireContext());
        binding.themeModeCurrent.setText(appearance == ThemeManager.APPEARANCE_FROSTED_GLASS
                ? R.string.settings_appearance_frosted_glass
                : R.string.settings_appearance_material3);
    }

    private void showAppearancePicker() {
        String[] options = {
                getString(R.string.settings_appearance_material3),
                getString(R.string.settings_appearance_frosted_glass)
        };
        int selected = ThemeManager.getAppearance(requireContext());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_appearance_theme_mode)
                .setSingleChoiceItems(options, selected, (dialog, which) -> {
                    dialog.dismiss();
                    if (which != selected) {
                        ThemeManager.setAppearance(requireActivity(), which);
                    }
                })
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    private void setupLanguageSetting() {
        String[] languages = {LanguageManager.LANGUAGE_SYSTEM, LanguageManager.LANGUAGE_ENGLISH, LanguageManager.LANGUAGE_TURKISH,LanguageManager.LANGUAGE_PERSIAN,LanguageManager.LANGUAGE_PASHTO};
        String[] labels = {
                getString(R.string.settings_language_system),
                getString(R.string.settings_language_english),
                getString(R.string.settings_language_turkish),
                getString(R.string.settings_language_persian),
                getString(R.string.settings_language_pashto)
        };
        int current = Math.max(0, Arrays.asList(languages).indexOf(LanguageManager.getLanguage(requireContext())));
        binding.languageCurrent.setText(labels[current]);

        binding.language.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_language_title)
                .setSingleChoiceItems(labels, current, (dialog, which) -> {
                    dialog.dismiss();
                    if (which != current) {
                        LanguageManager.setLanguageAndRestart(requireContext().getApplicationContext(), languages[which]);
                    }
                })
                .setNegativeButton(R.string.common_word_cancel, null)
                .show());
    }

    private void updateThemeCardSelection(int theme) {
        unselectSelectedThemeCard();

        MaterialCardView newSelection = switch (theme) {
            case ThemeManager.THEME_LIGHT -> binding.themeLight;
            case ThemeManager.THEME_DARK -> binding.themeDark;
            default -> null;
        };

        if (newSelection != null && !binding.switchSystem.isChecked()) {
            newSelection.setChecked(true);
            selectedThemeCard = newSelection;
        }
    }

    private void unselectSelectedThemeCard() {
        if (selectedThemeCard != null) {
            selectedThemeCard.setChecked(false);
            selectedThemeCard = null;
        }
    }

    private void setThemeCardsEnabled(boolean enabled) {
        binding.themeLight.setEnabled(enabled);
        binding.themeDark.setEnabled(enabled);

        float alpha = enabled ? 1.0f : 0.5f;
        binding.themeLight.animate().alpha(alpha).start();
        binding.themeDark.animate().alpha(alpha).start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
