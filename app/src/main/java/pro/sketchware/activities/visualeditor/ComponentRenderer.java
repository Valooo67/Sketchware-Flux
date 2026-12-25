package pro.sketchware.activities.visualeditor;

import pro.sketchware.R;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.content.ActivityNotFoundException;
import android.content.res.ColorStateList;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import java.util.Calendar;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.content.res.Configuration;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.widget.Space;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;
import android.widget.PopupMenu;

import com.bumptech.glide.Glide;
import com.matrix.prismal.PrismalFrameLayout;
import com.matrix.prismal.PrismalLiquidGlass;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.radiobutton.MaterialRadioButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;

/**
 * Creates one component at a time from its own source family.
 * A node's family and treatment are local to that node; no global theme is read.
 */
public final class ComponentRenderer {
    private ComponentRenderer() {}

    public static View render(Context context, String source, String type, String value,
            String variant, String treatment, BlurTarget blurTarget) {
        boolean checked = "Checkbox".equals(type) || "Radio Button".equals(type);
        int progressValue = "Slider".equals(type) ? 58 : 62;
        return render(context, source, type, value, variant, treatment, blurTarget,
                checked, progressValue);
    }

    public static View render(Context context, String source, String type, String value,
            String variant, String treatment, BlurTarget blurTarget,
            boolean checked, int progressValue) {
        return render(context, source, type, value, variant, treatment, blurTarget,
                checked, progressValue, null);
    }

    public static View render(Context context, String source, String type, String value,
            String variant, String treatment, BlurTarget blurTarget,
            boolean checked, int progressValue, String imageUri) {
        boolean darkMode = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        DesignTokens tokens = DesignTokens.forSource(source, darkMode);
        View component = createBase(context, tokens, type, value, variant, checked,
                Math.max(0, Math.min(100, progressValue)), imageUri);
        if (treatment != null && !"None".equals(treatment)) {
            DesignTokens treatmentTokens = DesignTokens.forSource(treatment, darkMode);
            component = applyTreatment(context, component, treatment, blurTarget, treatmentTokens);
        }
        return component;
    }

    private static View createBase(Context c, DesignTokens t, String type,
            String value, String variant, boolean checked, int progressValue, String imageUri) {
        if ("Text".equals(type)) {
            TextView text = text(c, t, value, t.bodyTextSize, t.colors.onSurface);
            text.setPadding(dp(c, t.spacingScale.get(2)), dp(c, t.spacingScale.get(1)),
                    dp(c, t.spacingScale.get(2)), dp(c, t.spacingScale.get(1)));
            text.setLineSpacing(dp(c, t.typographyScale.bodyLineHeight - t.typographyScale.bodySize), 1f);
            return text;
        }
        if ("Button".equals(type)) {
            if ("Material 3".equals(t.source)) {
                return createMaterial3Button(c, t, value, variant, false, 0);
            }
            TextView button = text(c, t, value, t.bodyTextSize, t.colors.onPrimary);
            button.setGravity(Gravity.CENTER);
            button.setTypeface(Typeface.create(t.typographyScale.fontFamily, Typeface.BOLD));
            button.setMinHeight(dp(c, Math.max(t.controlHeight, t.minimumTouchTarget)));
            button.setMinWidth(dp(c, 72));
            button.setPadding(dp(c, t.spacingLarge), 0, dp(c, t.spacingLarge), 0);
            styleButtonBackground(c, button, t, variant);
            addPressMotion(button, t);
            return button;
        }
        if ("Icon Button".equals(type)) {
            if ("Material 3".equals(t.source)) {
                return createMaterial3Button(c, t, value, variant, true, 48);
            }
            return createIconSurface(c, t, value, variant, 48, false);
        }
        if ("Floating Action Button".equals(type)) {
            if ("Material 3".equals(t.source)) {
                return createMaterial3Button(c, t, value, "Filled", true, 56);
            }
            return createIconSurface(c, t, value, variant, 56, true);

        }
        if ("Switch".equals(type)) {
            return createSwitch(c, t, checked);
        }
        if ("Checkbox".equals(type)) {
            if ("Material 3".equals(t.source)) {
                MaterialCheckBox check = new MaterialCheckBox(c);
                check.setText(value);
                check.setTextSize(t.bodyTextSize);
                check.setTextColor(t.colors.onSurface);
                check.setChecked(checked);
                check.setButtonTintList(ColorStateList.valueOf(t.colors.primary));
                check.setMinHeight(dp(c, t.minimumTouchTarget));
                return check;
            }
            return createCheckbox(c, t, value, checked);
        }
        if ("Radio Button".equals(type)) {
            if ("Material 3".equals(t.source)) {
                MaterialRadioButton radio = new MaterialRadioButton(c);
                radio.setText(value);
                radio.setTextSize(t.bodyTextSize);
                radio.setTextColor(t.colors.onSurface);
                radio.setChecked(checked);
                radio.setButtonTintList(ColorStateList.valueOf(t.colors.primary));
                radio.setMinHeight(dp(c, t.minimumTouchTarget));
                return radio;
            }
            return createRadio(c, t, value, checked);
        }
        if ("Slider".equals(type)) {
            if ("Material 3".equals(t.source)) {
                LinearLayout wrap = new LinearLayout(c);
                wrap.setOrientation(LinearLayout.VERTICAL);
                wrap.addView(text(c, t, value, 12, t.colors.onSurfaceVariant),
                        new LinearLayout.LayoutParams(-1, dp(c, 24)));
                com.google.android.material.slider.Slider slider =
                        new com.google.android.material.slider.Slider(c);
                slider.setValueFrom(0f);
                slider.setValueTo(100f);
                slider.setStepSize(1f);
                slider.setValue(Math.max(0, Math.min(100, progressValue)));
                slider.setThumbTintList(ColorStateList.valueOf(t.colors.primary));
                slider.setTrackActiveTintList(ColorStateList.valueOf(t.colors.primary));
                slider.setTrackInactiveTintList(ColorStateList.valueOf(t.colors.surfaceVariant));
                wrap.addView(slider, new LinearLayout.LayoutParams(-1,
                        dp(c, Math.max(48, t.minimumTouchTarget))));
                return wrap;
            }
            LinearLayout wrap = new LinearLayout(c);
            wrap.setOrientation(LinearLayout.VERTICAL);
            TextView title = text(c, t, value, 12, t.colors.onSurfaceVariant);
            wrap.addView(title, new LinearLayout.LayoutParams(-1, dp(c, 24)));
            SeekBar slider = new SeekBar(c);
            slider.setMax(100);
            slider.setProgress(progressValue);
            slider.setMinHeight(dp(c, t.minimumTouchTarget));
            slider.setPadding(dp(c, 8), 0, dp(c, 8), 0);
            boolean carbonSlider = "IBM Carbon".equals(t.source);
            boolean appleSlider = "Apple HIG · iOS 18".equals(t.source);
            int trackHeight = appleSlider ? 4 : carbonSlider ? 2
                    : "Material 2".equals(t.source) ? 2 : 4;
            int thumbSize = appleSlider ? 28 : carbonSlider ? 12
                    : "Material 2".equals(t.source) ? 12 : 18;
            int trackRadius = carbonSlider ? 0 : trackHeight / 2;
            GradientDrawable trackBackground = rounded(c, t.colors.surfaceVariant,
                    trackRadius, 0, 0);
            GradientDrawable trackProgress = rounded(c, t.colors.primary,
                    trackRadius, 0, 0);
            ClipDrawable clippedProgress = new ClipDrawable(trackProgress,
                    Gravity.START, ClipDrawable.HORIZONTAL);
            LayerDrawable progressLayers = new LayerDrawable(
                    new Drawable[] {trackBackground, clippedProgress});
            progressLayers.setId(0, android.R.id.background);
            progressLayers.setId(1, android.R.id.progress);
            slider.setProgressDrawable(progressLayers);
            GradientDrawable thumb = new GradientDrawable();
            thumb.setShape(carbonSlider ? GradientDrawable.RECTANGLE : GradientDrawable.OVAL);
            thumb.setColor(appleSlider ? Color.WHITE : t.colors.surface);
            thumb.setStroke(dp(c, carbonSlider ? 1 : 2), t.colors.primary);
            thumb.setSize(dp(c, thumbSize), dp(c, thumbSize));
            slider.setThumb(thumb);
            slider.setThumbOffset(dp(c, thumbSize / 2));
            wrap.addView(slider, new LinearLayout.LayoutParams(-1, dp(c, t.minimumTouchTarget)));
            return wrap;
        }
        if ("Heading".equals(type)) {
            TextView heading = text(c, t, value, t.typographyScale.titleSize, t.colors.onSurface);
            heading.setTypeface(Typeface.create(t.typographyScale.fontFamily, Typeface.BOLD));
            heading.setPadding(dp(c, t.spacingScale.get(2)), dp(c, t.spacingScale.get(1)),
                    dp(c, t.spacingScale.get(2)), dp(c, t.spacingScale.get(1)));
            return heading;
        }
        if ("Icon".equals(type)) {
            ImageView icon = new ImageView(c);
            icon.setImageResource(resolveIconResource(c, value));
            icon.setColorFilter(t.colors.primary);
            icon.setContentDescription(value);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setMinimumWidth(dp(c, t.minimumTouchTarget));
            icon.setMinimumHeight(dp(c, t.minimumTouchTarget));
            return icon;
        }
        if ("Text Area".equals(type) || "Password Field".equals(type)
                || "Number Input".equals(type) || "Text Field".equals(type)
                || "Search Field".equals(type) || "Dropdown".equals(type)
                || "Select".equals(type) || "Combobox".equals(type)) {
            boolean multiLine = "Text Area".equals(type);
            if ("Material 3".equals(t.source)) {
                TextInputLayout layout = new TextInputLayout(c);
                boolean filledM3 = "Filled".equals(variant) || "Fluid".equals(variant);
                layout.setBoxBackgroundMode(filledM3
                        ? TextInputLayout.BOX_BACKGROUND_FILLED
                        : TextInputLayout.BOX_BACKGROUND_OUTLINE);
                layout.setHint(value == null ? "" : value);
                layout.setBoxStrokeColor(t.colors.outline);
                layout.setBoxBackgroundColor(filledM3 ? t.colors.surfaceVariant : t.colors.surface);
                TextInputEditText input = new TextInputEditText(c);
                input.setTextSize(t.bodyTextSize);
                input.setTextColor(t.colors.onSurface);
                input.setHintTextColor(t.colors.onSurfaceVariant);
                input.setSingleLine(!multiLine);
                if (multiLine) {
                    input.setMinLines(3);
                    input.setMaxLines(5);
                    input.setGravity(Gravity.TOP | Gravity.START);
                } else if ("Password Field".equals(type)) {
                    input.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                            | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
                } else if ("Number Input".equals(type)) {
                    input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                            | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
                }
                if ("Search Field".equals(type)) {
                    layout.setStartIconDrawable(resolveIconResource(c, "search"));
                    layout.setStartIconTintList(ColorStateList.valueOf(t.colors.onSurfaceVariant));
                }
                if ("Dropdown".equals(type) || "Select".equals(type) || "Combobox".equals(type)) {
                    layout.setEndIconMode(TextInputLayout.END_ICON_CUSTOM);
                    layout.setEndIconDrawable(R.drawable.ic_mtrl_arrow_down);
                    layout.setEndIconTintList(ColorStateList.valueOf(t.colors.onSurfaceVariant));
                    input.setFocusable(false);
                    input.setClickable(true);
                    Runnable showOptions = () -> {
                        PopupMenu menu = new PopupMenu(c, input);
                        for (String option : new String[] {"Option 1", "Option 2", "Option 3"}) {
                            menu.getMenu().add(option).setOnMenuItemClickListener(item -> {
                                input.setText(item.getTitle());
                                return true;
                            });
                        }
                        menu.show();
                    };
                    layout.setEndIconOnClickListener(v -> showOptions.run());
                    input.setOnClickListener(v -> showOptions.run());
                }
                layout.addView(input, new ViewGroup.LayoutParams(-1, -2));
                return layout;
            }
            boolean picker = "Dropdown".equals(type) || "Select".equals(type)
                    || "Combobox".equals(type);
            LinearLayout field = new LinearLayout(c);
            field.setGravity(multiLine ? Gravity.TOP : Gravity.CENTER_VERTICAL);
            field.setOrientation(LinearLayout.HORIZONTAL);
            field.setPadding(dp(c, t.spacingScale.get(3)), dp(c, multiLine ? 8 : 0),
                    dp(c, t.spacingScale.get(2)), dp(c, multiLine ? 8 : 0));
            field.setMinimumHeight(dp(c, multiLine ? 96 : t.controlHeight + 4));
            boolean filled = "Filled".equals(variant) || "Fluid".equals(variant);
            boolean underline = "Underlined".equals(variant) || "Underline".equals(variant);
            boolean borderless = "Borderless".equals(variant);
            int fill = filled ? t.colors.surfaceVariant
                    : ("Plain".equals(variant) ? Color.TRANSPARENT : t.colors.surface);
            int stroke = underline || borderless ? 0 : t.colors.outline;
            int radius = "Rounded".equals(variant) ? Math.max(16, t.shapeScale.large)
                    : t.shapeScale.medium;
            field.setBackground(rounded(c, fill, radius, stroke, t.shapeScale.stroke));
            if ("Search Field".equals(type)) {
                ImageView searchIcon = materialIcon(c, t, "search", 22);
                field.addView(searchIcon, new LinearLayout.LayoutParams(dp(c, 26), -1));
            }
            EditText input = editText(c, value, t);
            input.setSingleLine(!multiLine);
            if (multiLine) {
                input.setMinLines(3);
                input.setMaxLines(5);
                input.setGravity(Gravity.TOP | Gravity.START);
            } else if ("Password Field".equals(type)) {
                input.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
            } else if ("Number Input".equals(type)) {
                input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                        | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            }
            if (picker) {
                input.setFocusable(false);
                input.setClickable(false);
            } else {
                input.setOnFocusChangeListener((view, focused) -> {
                    int border = focused ? t.colors.primary
                            : (borderless ? Color.TRANSPARENT : t.colors.outline);
                    if (underline || borderless) {
                        field.setBackground(new BottomBorderDrawable(fill, border,
                                dp(c, focused ? 2 : 1)));
                    } else {
                        field.setBackground(rounded(c, fill, radius, border,
                                focused ? Math.max(2, t.shapeScale.stroke + 1) : t.shapeScale.stroke));
                    }
                });
            }
            field.addView(input, new LinearLayout.LayoutParams(0,
                    multiLine ? -2 : -1, 1));
            if (picker) {
                ImageView arrow = materialIcon(c, t, "arrow_down", 20);
                field.addView(arrow, new LinearLayout.LayoutParams(dp(c, 24), -1));
                field.setOnClickListener(v -> {
                    PopupMenu menu = new PopupMenu(c, field);
                    for (String option : new String[] {"Option 1", "Option 2", "Option 3"}) {
                        menu.getMenu().add(option).setOnMenuItemClickListener(item -> {
                            input.setText(item.getTitle());
                            return true;
                        });
                    }
                    menu.show();
                });
            }
            if (underline) {
                field.setBackground(new BottomBorderDrawable(fill, t.colors.outline, dp(c, 1)));
            } else if (borderless) {
                field.setBackground(new BottomBorderDrawable(fill, Color.TRANSPARENT, 0));
            }
            return field;
        }
        if ("Stepper".equals(type)) {
            LinearLayout stepper = new LinearLayout(c);
            stepper.setOrientation(LinearLayout.HORIZONTAL);
            stepper.setGravity(Gravity.CENTER_VERTICAL);
            ImageView minus = materialIcon(c, t, "indeterminate", 22);
            ImageView plus = materialIcon(c, t, "add", 22);
            TextView number = text(c, t, "1", 16, t.colors.onSurface);
            number.setGravity(Gravity.CENTER);
            for (View control : new View[] {minus, number, plus}) {
                control.setMinimumWidth(dp(c, 44));
                control.setMinimumHeight(dp(c, 44));
                control.setBackground(rounded(c, t.colors.surfaceVariant, t.shapeScale.medium,
                        t.colors.outline, t.shapeScale.stroke));
            }
            minus.setPadding(dp(c, 10), dp(c, 10), dp(c, 10), dp(c, 10));
            plus.setPadding(dp(c, 10), dp(c, 10), dp(c, 10), dp(c, 10));
            stepper.addView(minus, lpLocal(c, 44, 44));
            stepper.addView(number, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 44)));
            stepper.addView(plus, lpLocal(c, 44, 44));
            minus.setOnClickListener(v -> {
                int n = Math.max(0, Integer.parseInt(number.getText().toString()) - 1);
                number.setText(String.valueOf(n));
            });
            plus.setOnClickListener(v -> {
                int n = Integer.parseInt(number.getText().toString()) + 1;
                number.setText(String.valueOf(n));
            });
            return stepper;
        }
        if ("Tabs".equals(type) || "Segmented Control".equals(type)) {
            return createTabs(c, t, variant);
        }
        if ("Card".equals(type)) {
            if ("Material 3".equals(t.source)) {
                MaterialCardView card = new MaterialCardView(c);
                card.setCardBackgroundColor(t.colors.surface);
                card.setRadius(dp(c, t.shapeScale.large));
                card.setStrokeWidth("Outlined".equals(variant) ? dp(c, 1) : 0);
                card.setStrokeColor(ColorStateList.valueOf(t.colors.outline));
                card.setCardElevation("Elevated".equals(variant) ? dp(c, 2) : 0);
                LinearLayout content = new LinearLayout(c);
                content.setOrientation(LinearLayout.VERTICAL);
                content.setPadding(dp(c, t.spacingScale.get(4)), dp(c, t.spacingScale.get(3)),
                        dp(c, t.spacingScale.get(4)), dp(c, t.spacingScale.get(3)));
                TextView heading = text(c, t, value, t.bodyTextSize, t.colors.onSurface);
                heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                content.addView(heading, new LinearLayout.LayoutParams(-1, dp(c, 26)));
                content.addView(text(c, t, "Supporting content", 12, t.colors.onSurfaceVariant),
                        new LinearLayout.LayoutParams(-1, dp(c, 24)));
                card.addView(content);
                return card;
            }
            LinearLayout card = new LinearLayout(c);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(c, t.spacingScale.get(4)), dp(c, t.spacingScale.get(3)),
                    dp(c, t.spacingScale.get(4)), dp(c, t.spacingScale.get(3)));
            boolean outlined = "Outlined".equals(variant) || "Outline".equals(variant)
                    || "Bordered".equals(variant);
            boolean filled = "Filled".equals(variant) || "Grouped".equals(variant)
                    || "Inset".equals(variant);
            int stroke = outlined ? t.colors.outline : 0;
            int fill = filled ? t.colors.surfaceVariant
                    : ("Plain".equals(variant) ? Color.TRANSPARENT : t.colors.surface);
            card.setBackground(rounded(c, fill, t.shapeScale.large, stroke, t.shapeScale.stroke));
            if ("Elevated".equals(variant) || "Default".equals(variant)
                    || "Hoverable".equals(variant)) {
                card.setElevation(dp(c, t.elevation));
            }
            if ("Clickable".equals(variant)) addPressMotion(card, t);
            TextView heading = text(c, t, value, t.bodyTextSize, t.colors.onSurface);
            heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            card.addView(heading, new LinearLayout.LayoutParams(-1, dp(c, 26)));
            TextView supporting = text(c, t, "Supporting content", 12, t.colors.onSurfaceVariant);
            card.addView(supporting, new LinearLayout.LayoutParams(-1, dp(c, 24)));
            return card;
        }
        if ("List Item".equals(type)) {
            boolean oneLine = "One line".equals(variant) || "Single line".equals(variant);
            boolean threeLines = "Three lines".equals(variant)
                    || "Meta".equals(variant) || "Actions".equals(variant);
            boolean selectable = "Selectable".equals(variant);
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(c, 12), dp(c, "One line".equals(variant) ? 6 : 8),
                    dp(c, 12), dp(c, "One line".equals(variant) ? 6 : 8));
            row.setMinimumHeight(dp(c, oneLine ? Math.max(48, t.minimumTouchTarget)
                    : Math.max(56, t.minimumTouchTarget)));
            ImageView leading = materialIcon(c, t, "profile", 22);
            row.addView(leading, new LinearLayout.LayoutParams(dp(c, 28), dp(c, 28)));
            LinearLayout copy = new LinearLayout(c);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy.addView(text(c, t, value, t.bodyTextSize, t.colors.onSurface));
            if (!oneLine) {
                copy.addView(text(c, t, "Supporting text", 12, t.colors.onSurfaceVariant));
            }
            if (threeLines) {
                copy.addView(text(c, t, "Additional metadata", 11, t.colors.onSurfaceVariant));
            }
            row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            ImageView trailing = materialIcon(c, t,
                    "Actions".equals(variant) ? "more_vertical" : "chevron_right_24", 20);
            row.addView(trailing, lpLocal(c, 24, 24));
            if (selectable) {
                row.setClickable(true);
                row.setFocusable(true);
                row.setTag(false);
                row.setOnClickListener(v -> {
                    boolean selected = !Boolean.TRUE.equals(row.getTag());
                    row.setTag(selected);
                    row.setBackground(rounded(c,
                            selected ? t.colors.primaryContainer : Color.TRANSPARENT,
                            t.shapeScale.medium, selected ? t.colors.primary : 0,
                            t.shapeScale.stroke));
                    leading.setColorFilter(selected ? t.colors.primary : t.colors.onSurfaceVariant);
                });
            }
            return row;
        }
        if ("Chip".equals(type)) {
            boolean carbonTag = "Tag".equals(variant);
            if ("Material 3".equals(t.source)) {
                boolean removableM3 = "Input".equals(variant) || "Closable".equals(variant);
                boolean selectableM3 = "Filter".equals(variant) || "Choice".equals(variant)
                        || "Selection".equals(variant) || "Checkable".equals(variant)
                        || "Assist".equals(variant);
                com.google.android.material.chip.Chip chip =
                        new com.google.android.material.chip.Chip(c);
                chip.setText(value);
                chip.setTextSize(13);
                chip.setCheckable(selectableM3);
                chip.setClickable(true);
                chip.setCloseIconVisible(removableM3);
                if (removableM3) chip.setCloseIconResource(R.drawable.ic_mtrl_close);
                chip.setChipBackgroundColor(ColorStateList.valueOf(t.colors.surfaceVariant));
                chip.setChipStrokeColor(ColorStateList.valueOf(t.colors.outline));
                chip.setChipStrokeWidth(dp(c, 1));
                chip.setChipCornerRadius(dp(c, t.shapeScale.full));
                chip.setTextColor(t.colors.onSurface);
                chip.setMinHeight(dp(c, 32));
                chip.setOnCloseIconClickListener(v -> chip.setVisibility(View.GONE));
                return chip;
            }
            boolean removable = "Input".equals(variant) || "Closable".equals(variant);
            boolean selectable = "Filter".equals(variant) || "Choice".equals(variant)
                    || "Selection".equals(variant) || "Checkable".equals(variant)
                    || "Action".equals(variant);
            float radius = carbonTag ? t.shapeScale.small : t.shapeScale.full;
            LinearLayout chip = new LinearLayout(c);
            chip.setGravity(Gravity.CENTER);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setPadding(dp(c, carbonTag ? 10 : 14), 0, dp(c, carbonTag ? 10 : 14), 0);
            chip.setMinimumHeight(dp(c, 32));
            chip.setFocusable(true);
            chip.setClickable(true);
            chip.setTag(false);
            TextView chipLabel = text(c, t, value, 13, t.colors.onSurface);
            chip.addView(chipLabel);
            if (removable) {
                ImageView close = materialIcon(c, t, "close", 16);
                LinearLayout.LayoutParams closeParams = lpLocal(c, 16, 16);
                closeParams.leftMargin = dp(c, 6);
                chip.addView(close, closeParams);
            } else if (selectable) {
                ImageView check = materialIcon(c, t, "check", 16);
                check.setVisibility(View.GONE);
                LinearLayout.LayoutParams checkParams = lpLocal(c, 16, 16);
                checkParams.leftMargin = dp(c, 6);
                chip.addView(check, checkParams);
            }
            int neutralFill = "Default".equals(variant) || "Suggestion".equals(variant)
                    || "Assist".equals(variant) || "Tag".equals(variant)
                    ? t.colors.surface : t.colors.surfaceVariant;
            int neutralStroke = "Plain".equals(variant) ? 0 : t.colors.outline;
            int selectedFill = t.colors.primaryContainer;
            int selectedText = t.colors.onPrimaryContainer;
            chip.setBackground(ripple(c, rounded(c, neutralFill, (int) radius,
                    neutralStroke, t.shapeScale.stroke), 0x22000000));
            chip.setOnClickListener(v -> {
                if (removable) {
                    chip.setVisibility(View.GONE);
                    return;
                }
                if (!selectable) return;
                boolean selected = !Boolean.TRUE.equals(chip.getTag());
                chip.setTag(selected);
                chipLabel.setTextColor(selected ? selectedText : t.colors.onSurface);
                if (chip.getChildCount() > 1) chip.getChildAt(1).setVisibility(selected
                        ? View.VISIBLE : View.GONE);
                chip.setBackground(ripple(c, rounded(c,
                        selected ? selectedFill : neutralFill, (int) radius,
                        selected ? 0 : neutralStroke, t.shapeScale.stroke), 0x22000000));
            });
            return chip;
        }
        if ("Badge".equals(type)) {
            TextView badge = text(c, t, value, 11, t.colors.onPrimary);
            badge.setGravity(Gravity.CENTER);
            badge.setPadding(dp(c, 8), 3, dp(c, 8), 3);
            badge.setBackground(rounded(c,t.colors.primary, 20, 0, 0));
            return badge;
        }
        if ("Avatar".equals(type)) {
            TextView avatar = text(c, t, value == null ? "JD" : value, 14, t.colors.onPrimary);
            avatar.setGravity(Gravity.CENTER);
            avatar.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            int size = "Microsoft Fluent 2".equals(t.source) ? 32 : 40;
            int radius = "IBM Carbon".equals(t.source) ? 4
                    : "Microsoft Fluent 2".equals(t.source) ? 8 : size / 2;
            int fill = "IBM Carbon".equals(t.source)
                    ? t.colors.primary : t.colors.primary;
            avatar.setMinWidth(dp(c, size));
            avatar.setMinHeight(dp(c, size));
            avatar.setBackground(rounded(c, fill, radius, 0, 0));
            avatar.setContentDescription("Avatar " + value);
            return avatar;
        }
        if ("Progress".equals(type)) {
            if ("Material 3".equals(t.source)) {
                com.google.android.material.progressindicator.LinearProgressIndicator progress =
                        new com.google.android.material.progressindicator.LinearProgressIndicator(c);
                progress.setIndeterminate(false);
                progress.setMax(100);
                progress.setProgressCompat(progressValue, false);
                progress.setIndicatorColor(t.colors.primary);
                progress.setTrackColor(t.colors.surfaceVariant);
                progress.setTrackThickness(dp(c, 4));
                return progress;
            }
            ProgressBar progress = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
            progress.setIndeterminate(false);
            progress.setMax(100);
            progress.setProgress(progressValue);
            progress.setProgressTintList(ColorStateList.valueOf(t.colors.primary));
            progress.setProgressBackgroundTintList(ColorStateList.valueOf(t.colors.surfaceVariant));
            progress.setMinimumHeight(dp(c, 4));
            return progress;
        }
        if ("Bottom App Bar".equals(type)) {
            LinearLayout bar = new LinearLayout(c);
            bar.setGravity(Gravity.CENTER);
            bar.setBackgroundColor(t.colors.surface);
            int[] actions = {R.drawable.ic_mtrl_home, R.drawable.ic_mtrl_add,
                    R.drawable.ic_mtrl_search, R.drawable.ic_mtrl_more_vertical};
            for (int action : actions) {
                ImageView item = new ImageView(c);
                item.setImageResource(action);
                item.setColorFilter(t.colors.primary);
                item.setContentDescription("Navigation action");
                item.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                bar.addView(item, new LinearLayout.LayoutParams(0, dp(c, 56), 1));
            }
            return bar;
        }
        if ("Navigation Rail".equals(type)) {
            LinearLayout rail = new LinearLayout(c);
            rail.setOrientation(LinearLayout.VERTICAL);
            rail.setGravity(Gravity.CENTER);
            rail.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 8));
            rail.setBackgroundColor(t.colors.surface);
            int[] items = {R.drawable.ic_mtrl_home, R.drawable.ic_mtrl_search,
                    R.drawable.ic_mtrl_grid, R.drawable.ic_mtrl_profile};
            for (int i = 0; i < items.length; i++) {
                ImageView item = new ImageView(c);
                item.setImageResource(items[i]);
                item.setColorFilter(i == 0 ? t.colors.primary : t.colors.onSurfaceVariant);
                item.setContentDescription("Navigation destination");
                item.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                rail.addView(item, lpLocal(c, 56, 48));
            }
            return rail;
        }
        if ("Accordion".equals(type)) {
            LinearLayout accordion = new LinearLayout(c);
            accordion.setOrientation(LinearLayout.VERTICAL);
            accordion.setBackground(rounded(c, t.colors.surface, t.shapeScale.medium,
                    t.colors.outline, t.shapeScale.stroke));
            LinearLayout header = new LinearLayout(c);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(dp(c, 14), 0, dp(c, 12), 0);
            header.setMinimumHeight(dp(c, 48));
            TextView headerTitle = text(c, t, value, t.bodyTextSize, t.colors.onSurface);
            header.addView(headerTitle, new LinearLayout.LayoutParams(0, -1, 1));
            ImageView expandIcon = materialIcon(c, t, "arrow_down", 20);
            header.addView(expandIcon, lpLocal(c, 24, 24));
            TextView body = text(c, t, "Supporting information and additional details.", 13,
                    t.colors.onSurfaceVariant);
            body.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 14));
            body.setVisibility("Expanded".equals(variant) ? View.VISIBLE : View.GONE);
            accordion.addView(header);
            accordion.addView(body);
            header.setOnClickListener(v -> {
                boolean show = body.getVisibility() != View.VISIBLE;
                if (show) {
                    body.setVisibility(View.VISIBLE);
                    body.setAlpha(0f);
                    body.setTranslationY(dp(c, -4));
                    body.animate().alpha(1f).translationY(0f)
                            .setDuration(t.motionScale.standard)
                            .setInterpolator(t.motionScale.entranceEasing).start();
                } else {
                    body.animate().alpha(0f).translationY(dp(c, -4))
                            .setDuration(t.motionScale.fast)
                            .setInterpolator(t.motionScale.exitEasing)
                            .withEndAction(() -> body.setVisibility(View.GONE)).start();
                }
                expandIcon.setImageResource(resolveIconResource(c, show ? "arrow_up" : "arrow_down"));
            });
            return accordion;
        }
        if ("Circular Progress".equals(type) || "Spinner".equals(type)) {
            ProgressBar progress = new ProgressBar(c);
            progress.setIndeterminate(true);
            progress.setIndeterminateTintList(ColorStateList.valueOf(t.colors.primary));
            progress.setMinimumWidth(dp(c, 40));
            progress.setMinimumHeight(dp(c, 40));
            progress.setContentDescription(value);
            return progress;
        }
        if ("Skeleton".equals(type)) {
            LinearLayout skeleton = new LinearLayout(c);
            skeleton.setOrientation(LinearLayout.VERTICAL);
            skeleton.setPadding(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
            for (int i = 0; i < 3; i++) {
                View line = new View(c);
                line.setBackground(rounded(c, t.colors.surfaceVariant, 6, 0, 0));
                LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(
                        i == 0 ? dp(c, 164) : dp(c, i == 1 ? 132 : 94), dp(c, 10));
                lineParams.bottomMargin = dp(c, 8);
                skeleton.addView(line, lineParams);
            }
            return skeleton;
        }
        if ("Alert".equals(type)) {
            LinearLayout alert = new LinearLayout(c);
            alert.setOrientation(LinearLayout.HORIZONTAL);
            int tone = "Success".equals(variant) ? t.colors.success
                    : "Warning".equals(variant) ? t.colors.warning
                    : "Error".equals(variant) ? t.colors.error : t.colors.primary;
            View rail = new View(c);
            rail.setBackgroundColor(tone);
            alert.addView(rail, new LinearLayout.LayoutParams(dp(c, 4), -1));
            LinearLayout copy = new LinearLayout(c);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
            TextView title = text(c, t, value, t.bodyTextSize, t.colors.onSurface);
            title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            copy.addView(title);
            copy.addView(text(c, t, "Additional context for this message.", 12, t.colors.onSurfaceVariant));
            alert.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            alert.setBackground(rounded(c, t.colors.surface, t.shapeScale.medium, t.colors.outline, 1));
            return alert;
        }
        if ("Toast".equals(type)) {
            LinearLayout toast = new LinearLayout(c);
            toast.setGravity(Gravity.CENTER_VERTICAL);
            toast.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
            toast.setBackground(rounded(c, 0xff323232, t.shapeScale.large, 0, 0));
            toast.setElevation(dp(c, 4));
            ImageView done = materialIcon(c, t, "done", 18);
            done.setColorFilter(Color.WHITE);
            toast.addView(done, lpLocal(c, 20, 20));
            TextView toastText = text(c, t, value, 13, Color.WHITE);
            LinearLayout.LayoutParams toastTextParams = new LinearLayout.LayoutParams(-2, -2);
            toastTextParams.leftMargin = dp(c, 8);
            toast.addView(toastText, toastTextParams);
            toast.setOnClickListener(v -> android.widget.Toast.makeText(
                    c, value, android.widget.Toast.LENGTH_SHORT).show());
            return toast;
        }
        if ("Tooltip".equals(type)) {
            TextView tooltip = text(c, t, value, 12, t.colors.onPrimary);
            tooltip.setPadding(dp(c, 10), dp(c, 7), dp(c, 10), dp(c, 7));
            tooltip.setBackground(rounded(c, 0xff333333, 6, 0, 0));
            tooltip.setTooltipText(value);
            return tooltip;
        }
        if ("Dialog".equals(type)) {
            LinearLayout dialogPreview = new LinearLayout(c);
            dialogPreview.setOrientation(LinearLayout.VERTICAL);
            dialogPreview.setPadding(dp(c, 18), dp(c, 16), dp(c, 18), dp(c, 14));
            dialogPreview.setBackground(rounded(c, t.colors.surface, t.shapeScale.large,
                    t.colors.outline, t.shapeScale.stroke));
            TextView title = text(c, t, value, t.titleTextSize, t.colors.onSurface);
            title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            dialogPreview.addView(title);
            dialogPreview.addView(text(c, t, "Dialog supporting text", 13, t.colors.onSurfaceVariant));
            TextView actions = text(c, t, "CANCEL                         CONFIRM", 12, t.colors.primary);
            actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            dialogPreview.addView(actions, lpLocal(c, -1, 44));
            actions.setOnClickListener(v -> new MaterialAlertDialogBuilder(c)
                    .setTitle(value)
                    .setMessage("Dialog supporting text")
                    .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                    .setPositiveButton("Confirm", (d, w) -> d.dismiss())
                    .show());
            return dialogPreview;
        }
        if ("Bottom Sheet".equals(type)) {
            LinearLayout sheet = new LinearLayout(c);
            sheet.setOrientation(LinearLayout.VERTICAL);
            sheet.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 18));
            sheet.setBackground(rounded(c, t.colors.surface, t.shapeScale.large,
                    t.colors.outline, t.shapeScale.stroke));
            View handle = new View(c);
            handle.setBackground(rounded(c, t.colors.outline, 4, 0, 0));
            LinearLayout.LayoutParams hp = lpLocal(c, 36, 4);
            hp.gravity = Gravity.CENTER;
            hp.bottomMargin = dp(c, 14);
            sheet.addView(handle, hp);
            TextView title = text(c, t, value, t.titleTextSize, t.colors.onSurface);
            title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            sheet.addView(title);
            sheet.addView(text(c, t, "Sheet content and actions", 13, t.colors.onSurfaceVariant));
            sheet.setOnClickListener(v -> {
                BottomSheetDialog dialog = new BottomSheetDialog(c);
                LinearLayout content = new LinearLayout(c);
                content.setOrientation(LinearLayout.VERTICAL);
                content.setPadding(dp(c, 20), dp(c, 18), dp(c, 20), dp(c, 24));
                content.setBackground(rounded(c, t.colors.surface, t.shapeScale.large,
                        t.colors.outline, t.shapeScale.stroke));
                TextView sheetTitle = text(c, t, value, t.titleTextSize, t.colors.onSurface);
                content.addView(sheetTitle, lpLocal(c, -1, 40));
                content.addView(text(c, t, "Sheet content and actions", 14,
                        t.colors.onSurfaceVariant), lpLocal(c, -1, 48));
                dialog.setContentView(content);
                dialog.show();
            });
            return sheet;
        }
        if ("Menu".equals(type)) {
            LinearLayout menu = new LinearLayout(c);
            menu.setOrientation(LinearLayout.VERTICAL);
            menu.setBackground(rounded(c, t.colors.surface, t.shapeScale.medium,
                    t.colors.outline, t.shapeScale.stroke));
            for (String itemText : new String[] {"Open", "Duplicate", "Share"}) {
                TextView item = text(c, t, itemText, 14, t.colors.onSurface);
                item.setPadding(dp(c, 14), 0, dp(c, 14), 0);
                menu.addView(item, lpLocal(c, -1, 44));
            }
            menu.setElevation(dp(c, 4));
            menu.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(c, menu);
                popup.getMenu().add("Open");
                popup.getMenu().add("Duplicate");
                popup.getMenu().add("Share");
                popup.show();
            });
            return menu;
        }
        if ("Breadcrumb".equals(type)) {
            LinearLayout crumbs = new LinearLayout(c);
            crumbs.setGravity(Gravity.CENTER_VERTICAL);
            String[] parts = {"Home", "Library", value};
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) crumbs.addView(materialIcon(c, t, "chevron_right_24", 16),
                        lpLocal(c, 16, 16));
                TextView crumb = text(c, t, parts[i], 12,
                        i == parts.length - 1 ? t.colors.onSurface : t.colors.primary);
                crumbs.addView(crumb);
            }
            return crumbs;
        }
        if ("Pagination".equals(type)) {
            LinearLayout pages = new LinearLayout(c);
            pages.setGravity(Gravity.CENTER);
            for (int i = 1; i <= 4; i++) {
                TextView page = text(c, t, String.valueOf(i), 13,
                        i == 1 ? t.colors.onPrimary : t.colors.onSurface);
                page.setGravity(Gravity.CENTER);
                page.setBackground(rounded(c, i == 1 ? t.colors.primary : t.colors.surface,
                        t.shapeScale.small, i == 1 ? 0 : t.colors.outline, t.shapeScale.stroke));
                pages.addView(page, lpLocal(c, 36, 36));
            }
            return pages;
        }
        if ("Table".equals(type)) {
            LinearLayout table = new LinearLayout(c);
            table.setOrientation(LinearLayout.VERTICAL);
            table.setBackground(rounded(c, t.colors.surface, t.shapeScale.small,
                    t.colors.outline, t.shapeScale.stroke));
            String[][] cells = {{"Name", "Status", "Type"}, {"Alpha", "Ready", "App"}, {"Beta", "Draft", "Web"}};
            for (int row = 0; row < cells.length; row++) {
                LinearLayout line = new LinearLayout(c);
                for (String cell : cells[row]) {
                    TextView text = text(c, t, cell, 11, row == 0 ? t.colors.onSurface : t.colors.onSurfaceVariant);
                    text.setPadding(dp(c, 8), 0, dp(c, 4), 0);
                    if (row == 0) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                    line.addView(text, new LinearLayout.LayoutParams(0, dp(c, 36), 1));
                }
                table.addView(line);
                if (row < cells.length - 1) {
                    View separator = new View(c);
                    separator.setBackgroundColor(t.colors.outline);
                    table.addView(separator, lpLocal(c, -1, 1));
                }
            }
            return table;
        }
        if ("Date Picker".equals(type) || "Calendar".equals(type)) {
            LinearLayout picker = new LinearLayout(c);
            picker.setGravity(Gravity.CENTER_VERTICAL);
            picker.setPadding(dp(c, 12), 0, dp(c, 12), 0);
            picker.setMinimumHeight(dp(c, t.controlHeight));
            picker.setBackground(rounded(c, t.colors.surface, t.shapeScale.medium,
                    t.colors.outline, t.shapeScale.stroke));
            picker.addView(materialIcon(c, t, "calendar", 20), lpLocal(c, 24, 24));
            TextView pickerText = text(c, t, value, 14, t.colors.onSurface);
            LinearLayout.LayoutParams pickerTextParams = new LinearLayout.LayoutParams(0, -1, 1);
            pickerTextParams.leftMargin = dp(c, 8);
            picker.addView(pickerText, pickerTextParams);
            picker.setOnClickListener(v -> {
                Calendar today = Calendar.getInstance();
                new DatePickerDialog(c, (view, year, month, day) ->
                        pickerText.setText(String.format(java.util.Locale.getDefault(),
                                "%02d/%02d/%04d", day, month + 1, year)),
                        today.get(Calendar.YEAR), today.get(Calendar.MONTH),
                        today.get(Calendar.DAY_OF_MONTH)).show();
            });
            return picker;
        }
        if ("Time Picker".equals(type)) {
            LinearLayout picker = new LinearLayout(c);
            picker.setGravity(Gravity.CENTER_VERTICAL);
            picker.setPadding(dp(c, 12), 0, dp(c, 12), 0);
            picker.setMinimumHeight(dp(c, t.controlHeight));
            picker.setBackground(rounded(c, t.colors.surface, t.shapeScale.medium,
                    t.colors.outline, t.shapeScale.stroke));
            picker.addView(materialIcon(c, t, "clock", 20), lpLocal(c, 24, 24));
            TextView pickerText = text(c, t, value, 14, t.colors.onSurface);
            LinearLayout.LayoutParams pickerTextParams = new LinearLayout.LayoutParams(0, -1, 1);
            pickerTextParams.leftMargin = dp(c, 8);
            picker.addView(pickerText, pickerTextParams);
            picker.setOnClickListener(v -> {
                Calendar now = Calendar.getInstance();
                new TimePickerDialog(c, (view, hour, minute) ->
                        pickerText.setText(String.format(java.util.Locale.getDefault(),
                                "%02d:%02d", hour, minute)),
                        now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show();
            });
            return picker;
        }
        if ("Carousel".equals(type)) {
            HorizontalScrollView scroll = new HorizontalScrollView(c);
            scroll.setHorizontalScrollBarEnabled(false);
            LinearLayout items = new LinearLayout(c);
            items.setOrientation(LinearLayout.HORIZONTAL);
            for (String title : new String[] {"Featured", "Recommended", "Recent"}) {
                LinearLayout card = new LinearLayout(c);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8));
                card.setBackground(rounded(c, t.colors.surfaceVariant, t.shapeScale.medium,
                        t.colors.outline, t.shapeScale.stroke));
                ImageView artwork = materialIcon(c, t, "image", 26);
                card.addView(artwork, lpLocal(c, 28, 28));
                card.addView(text(c, t, title, 12, t.colors.onSurface));
                LinearLayout.LayoutParams cp = lpLocal(c, 112, 82);
                cp.rightMargin = dp(c, 8);
                items.addView(card, cp);
            }
            scroll.addView(items);
            return scroll;
        }
        if ("File Upload".equals(type)) {
            LinearLayout upload = new LinearLayout(c);
            upload.setGravity(Gravity.CENTER_VERTICAL);
            upload.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
            upload.setBackground(rounded(c, t.colors.surface, t.shapeScale.medium,
                    t.colors.outline, t.shapeScale.stroke));
            upload.addView(materialIcon(c, t, "upload", 22), lpLocal(c, 28, 28));
            LinearLayout copy = new LinearLayout(c);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy.setPadding(dp(c, 10), 0, 0, 0);
            copy.addView(text(c, t, value, 13, t.colors.onSurface));
            copy.addView(text(c, t, "Browse files", 11, t.colors.onSurfaceVariant));
            upload.addView(copy);
            upload.setClickable(true);
            upload.setFocusable(true);
            upload.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    c.startActivity(Intent.createChooser(intent, "Choose file"));
                } catch (ActivityNotFoundException ignored) {
                    android.widget.Toast.makeText(c, "No file picker available",
                            android.widget.Toast.LENGTH_SHORT).show();
                }
            });
            return upload;
        }
        if ("Tree".equals(type)) {
            LinearLayout tree = new LinearLayout(c);
            tree.setOrientation(LinearLayout.VERTICAL);
            String[] labels = {value, "Child item", "Another item"};
            for (int i = 0; i < labels.length; i++) {
                LinearLayout item = new LinearLayout(c);
                item.setGravity(Gravity.CENTER_VERTICAL);
                ImageView expand = materialIcon(c, t, i == 0 ? "expand" : "chevron_right_24", 16);
                item.addView(expand, lpLocal(c, 20, 20));
                TextView itemText = text(c, t, labels[i], 13, t.colors.onSurface);
                LinearLayout.LayoutParams itemTextParams = new LinearLayout.LayoutParams(-1, -1);
                itemTextParams.leftMargin = dp(c, 6);
                item.addView(itemText, itemTextParams);
                item.setPadding(dp(c, i == 0 ? 0 : 16), 0, 0, 0);
                tree.addView(item, lpLocal(c, -1, 30));
            }
            return tree;
        }
        if ("Divider".equals(type)) {
            View divider = new View(c);
            divider.setBackgroundColor(t.colors.outline);
            return divider;
        }
        if ("Top App Bar".equals(type)) {
            LinearLayout bar = new LinearLayout(c);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setPadding(dp(c, 12), 0, dp(c, 12), 0);
            bar.setMinimumHeight(dp(c, 56));
            bar.setBackgroundColor(t.colors.surface);
            ImageView back = materialIcon(c, t, "arrow_left", 24);
            bar.addView(back, new LinearLayout.LayoutParams(dp(c, 40), -1));
            TextView title = text(c, t, value, t.titleTextSize, t.colors.onSurface);
            title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
            ImageView actions = materialIcon(c, t, "more_vertical", 22);
            bar.addView(actions, new LinearLayout.LayoutParams(dp(c, 36), -1));
            return bar;
        }
        if ("Bottom Navigation".equals(type)) {
            LinearLayout nav = new LinearLayout(c);
            nav.setOrientation(LinearLayout.HORIZONTAL);
            nav.setGravity(Gravity.CENTER);
            nav.setBackgroundColor(t.colors.surface);
            String[] labels = {"Home", "Search", "Profile"};
            for (int i = 0; i < labels.length; i++) {
                LinearLayout item = new LinearLayout(c);
                item.setGravity(Gravity.CENTER);
                item.setOrientation(LinearLayout.VERTICAL);
                ImageView icon = materialIcon(c, t,
                        new String[]{"home", "search", "profile"}[i], 20);
                icon.setColorFilter(i == 0 ? t.colors.primary : t.colors.onSurfaceVariant);
                item.addView(icon, new LinearLayout.LayoutParams(-1, dp(c, 24)));
                TextView label = text(c, t, labels[i], 10, i == 0 ? t.colors.primary : t.colors.onSurfaceVariant);
                label.setGravity(Gravity.CENTER);
                item.addView(label, new LinearLayout.LayoutParams(-1, dp(c, 18)));
                nav.addView(item, new LinearLayout.LayoutParams(0, dp(c, 56), 1));
            }
            return nav;
        }
        if ("Image".equals(type)) {
            FrameLayout imageFrame = new FrameLayout(c);
            imageFrame.setMinimumWidth(dp(c, 128));
            imageFrame.setMinimumHeight(dp(c, 104));
            imageFrame.setBackground(rounded(c, t.colors.surfaceVariant,
                    t.shapeScale.medium, t.colors.outline, t.shapeScale.stroke));
            imageFrame.setClipToOutline(true);

            ImageView image = new ImageView(c);
            image.setScaleType(imageScaleType(variant));
            image.setImageResource(R.drawable.ic_mtrl_image);
            image.setColorFilter(t.colors.onSurfaceVariant);
            image.setContentDescription(value == null || value.isEmpty() ? "Image" : value);
            if (imageUri != null && !imageUri.isEmpty()) {
                image.clearColorFilter();
                try {
                    Glide.with(image)
                            .load(Uri.parse(imageUri))
                            .placeholder(R.drawable.ic_mtrl_image)
                            .error(R.drawable.ic_mtrl_image)
                            .into(image);
                } catch (RuntimeException ignored) {
                    image.setImageResource(R.drawable.ic_mtrl_image);
                    image.setColorFilter(t.colors.onSurfaceVariant);
                }
            }
            imageFrame.addView(image, new FrameLayout.LayoutParams(-1, -1));
            return imageFrame;
        }
        if ("Row".equals(type)) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setMinimumHeight(dp(c, 48));
            return row;
        }
        if ("Column".equals(type)) {
            LinearLayout column = new LinearLayout(c);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setMinimumHeight(dp(c, 48));
            return column;
        }
        if ("Container".equals(type)) {
            LinearLayout container = new LinearLayout(c);
            container.setOrientation(LinearLayout.VERTICAL);
            container.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
            container.setMinimumHeight(dp(c, 64));
            container.setBackground(rounded(c, t.colors.surfaceVariant,
                    t.shapeScale.medium, t.colors.outline, t.shapeScale.stroke));
            container.addView(text(c, t, value, t.bodyTextSize, t.colors.onSurface));
            return container;
        }
        if ("Spacer".equals(type)) {
            Space spacer = new Space(c);
            spacer.setMinimumHeight(dp(c, 24));
            return spacer;
        }
        TextView fallback = text(c, t, value, t.bodyTextSize, t.colors.onSurface);
        fallback.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        return fallback;
    }

    private static LinearLayout.LayoutParams lpLocal(Context c, int width, int height) {
        return new LinearLayout.LayoutParams(width < 0 ? width : dp(c, width),
                height < 0 ? height : dp(c, height));
    }

    private static TextView text(Context c, DesignTokens t, String value, int size, int color) {
        TextView view = new TextView(c);
        view.setText(value == null ? "" : value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(t.typographyScale.fontFamily, Typeface.NORMAL));
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private static EditText editText(Context c, String hint, DesignTokens t) {
        EditText input = new EditText(c);
        input.setSingleLine(true);
        input.setTextSize(t.bodyTextSize);
        input.setHint(hint == null ? "" : hint);
        input.setTextColor(t.colors.onSurface);
        input.setHintTextColor(t.colors.onSurfaceVariant);
        input.setPadding(dp(c, 2), 0, dp(c, 2), 0);
        input.setBackgroundColor(Color.TRANSPARENT);
        return input;
    }

    private static View createCheckbox(Context c, DesignTokens t, String labelText,
            boolean initiallyChecked) {
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean material2 = "Material 2".equals(t.source);
        int size = apple ? 22 : carbon ? 16 : material2 ? 18 : fluent ? 18 : 18;
        int radius = apple ? 5 : carbon ? 0 : material2 ? 2 : fluent ? 4 : 3;

        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setMinimumHeight(dp(c, t.minimumTouchTarget));
        FrameLayout box = new FrameLayout(c);
        box.setBackground(rounded(c, initiallyChecked ? t.colors.primary : t.colors.surface,
                radius, initiallyChecked ? t.colors.primary : t.colors.outline,
                dp(c, material2 ? 1 : 1)));
        ImageView check = materialIcon(c, t, "check", size - 4);
        check.setColorFilter(Color.WHITE);
        check.setVisibility(initiallyChecked ? View.VISIBLE : View.GONE);
        box.addView(check, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        row.addView(box, new LinearLayout.LayoutParams(dp(c, size), dp(c, size)));
        TextView caption = text(c, t, labelText, t.bodyTextSize, t.colors.onSurface);
        LinearLayout.LayoutParams captionParams = new LinearLayout.LayoutParams(0, -2, 1);
        captionParams.leftMargin = dp(c, t.spacingScale.get(2));
        row.addView(caption, captionParams);
        row.setTag(initiallyChecked);
        row.setContentDescription(labelText);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            boolean next = !Boolean.TRUE.equals(row.getTag());
            row.setTag(next);
            box.setBackground(rounded(c, next ? t.colors.primary : t.colors.surface,
                    radius, next ? t.colors.primary : t.colors.outline, 1));
            check.setVisibility(next ? View.VISIBLE : View.GONE);
        });
        return row;
    }

    private static View createRadio(Context c, DesignTokens t, String labelText,
            boolean initiallyChecked) {
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        int size = apple ? 22 : carbon ? 16 : fluent ? 18 : 20;
        int dotSize = apple ? 10 : 8;

        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setMinimumHeight(dp(c, t.minimumTouchTarget));
        FrameLayout ring = new FrameLayout(c);
        GradientDrawable ringShape = new GradientDrawable();
        ringShape.setShape(GradientDrawable.OVAL);
        ringShape.setColor(Color.TRANSPARENT);
        ringShape.setStroke(dp(c, 2), initiallyChecked ? t.colors.primary : t.colors.outline);
        ring.setBackground(ringShape);
        View dot = new View(c);
        GradientDrawable dotShape = new GradientDrawable();
        dotShape.setShape(GradientDrawable.OVAL);
        dotShape.setColor(t.colors.primary);
        dot.setBackground(dotShape);
        dot.setVisibility(initiallyChecked ? View.VISIBLE : View.GONE);
        ring.addView(dot, new FrameLayout.LayoutParams(dp(c, dotSize), dp(c, dotSize), Gravity.CENTER));
        row.addView(ring, new LinearLayout.LayoutParams(dp(c, size), dp(c, size)));
        TextView caption = text(c, t, labelText, t.bodyTextSize, t.colors.onSurface);
        LinearLayout.LayoutParams captionParams = new LinearLayout.LayoutParams(0, -2, 1);
        captionParams.leftMargin = dp(c, t.spacingScale.get(2));
        row.addView(caption, captionParams);
        row.setTag(initiallyChecked);
        row.setContentDescription(labelText);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            boolean next = !Boolean.TRUE.equals(row.getTag());
            row.setTag(next);
            ringShape.setStroke(dp(c, 2), next ? t.colors.primary : t.colors.outline);
            dot.setVisibility(next ? View.VISIBLE : View.GONE);
        });
        return row;
    }

    private static View createSwitch(Context c, DesignTokens t, boolean checked) {
        if ("Material 3".equals(t.source)) {
            MaterialSwitch materialSwitch = new MaterialSwitch(c);
            materialSwitch.setChecked(checked);
            materialSwitch.setText("Switch");
            materialSwitch.setTextColor(t.colors.onSurface);
            materialSwitch.setThumbTintList(ColorStateList.valueOf(t.colors.onPrimary));
            materialSwitch.setTrackTintList(ColorStateList.valueOf(t.colors.primaryContainer));
            materialSwitch.setMinHeight(dp(c, t.minimumTouchTarget));
            return materialSwitch;
        }
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean material2 = "Material 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        int trackWidth = apple ? 51 : fluent ? 36 : carbon ? 40 : material2 ? 34 : ant ? 36 : 52;
        int trackHeight = apple ? 31 : fluent ? 20 : carbon ? 24 : material2 ? 14 : ant ? 20 : 32;
        int thumbSize = apple ? 27 : fluent ? 16 : carbon ? 16 : material2 ? 20 : ant ? 16 : 24;
        int thumbInset = apple ? 2 : fluent ? 2 : carbon ? 2 : material2 ? 0 : ant ? 2 : 4;
        int trackRadius = apple ? trackHeight / 2 : fluent ? 4 : carbon ? 0
                : material2 ? 7 : ant ? 10 : trackHeight / 2;
        int thumbRadius = apple || material2 ? thumbSize / 2
                : carbon ? 0 : fluent || ant ? 4 : thumbSize / 2;
        int activeTrack = apple ? t.colors.success : t.colors.primary;
        int inactiveTrack = apple ? (t.darkMode ? 0xff39393d : 0xffe9e9eb)
                : t.colors.surfaceVariant;

        FrameLayout hitTarget = new FrameLayout(c);
        hitTarget.setMinimumWidth(dp(c, Math.max(trackWidth, t.minimumTouchTarget)));
        hitTarget.setMinimumHeight(dp(c, t.minimumTouchTarget));
        hitTarget.setFocusable(true);
        hitTarget.setClickable(true);
        hitTarget.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        hitTarget.setContentDescription("Switch");

        FrameLayout track = new FrameLayout(c);
        track.setBackground(rounded(c, checked ? activeTrack : inactiveTrack,
                trackRadius, t.colors.outline, material2 ? 1 : t.shapeScale.stroke));
        FrameLayout.LayoutParams trackParams =
                new FrameLayout.LayoutParams(dp(c, trackWidth), dp(c, trackHeight), Gravity.CENTER);
        hitTarget.addView(track, trackParams);

        View thumb = new View(c);
        FrameLayout.LayoutParams thumbParams = new FrameLayout.LayoutParams(
                dp(c, thumbSize), dp(c, thumbSize), Gravity.CENTER_VERTICAL | Gravity.START);
        thumbParams.leftMargin = dp(c, thumbInset);
        thumb.setBackground(rounded(c, Color.WHITE, thumbRadius, 0, 0));
        thumb.setElevation(dp(c, 1));
        track.addView(thumb, thumbParams);

        final int travel = trackWidth - thumbSize - thumbInset * 2;
        if (checked) thumb.setTranslationX(dp(c, travel));
        hitTarget.setTag(checked);
        hitTarget.setOnClickListener(v -> {
            boolean next = !Boolean.TRUE.equals(hitTarget.getTag());
            hitTarget.setTag(next);
            track.setBackground(rounded(c, next ? activeTrack : inactiveTrack,
                    trackRadius, t.colors.outline, material2 ? 1 : t.shapeScale.stroke));
            thumb.animate().translationX(next ? dp(c, travel) : 0)
                    .setDuration(t.motionScale.standard)
                    .setInterpolator(t.motionScale.standardEasing).start();
        });
        return hitTarget;
    }

    private static View createTabs(Context c, DesignTokens t, String variant) {
        LinearLayout tabs = new LinearLayout(c);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER);
        if ("Pill".equals(variant) || "Segmented".equals(variant)
                || "Card".equals(variant) || "Contained".equals(variant)) {
            tabs.setPadding(3, 3, 3, 3);
            tabs.setBackground(rounded(c,t.colors.surfaceVariant, t.shapeScale.medium, 0, 0));
        } else if ("Underline".equals(variant) || "Line".equals(variant)) {
            tabs.setBackgroundColor(t.colors.surface);
        }
        String[] names = {"Overview", "Details", "Activity"};
        for (int i = 0; i < names.length; i++) {
            final int selected = i;
            TextView tab = text(c, t, names[i], 12, i == 0 ? t.colors.primary : t.colors.onSurfaceVariant);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(dp(c, 6), 0, dp(c, 6), 0);
            if (i == 0 && ("Pill".equals(variant) || "Segmented".equals(variant)
                    || "Card".equals(variant) || "Contained".equals(variant))) {
                tab.setBackground(rounded(c,t.colors.surface, t.shapeScale.small, 0, 0));
                tab.setTextColor(t.colors.onSurface);
            }
            tabs.addView(tab, new LinearLayout.LayoutParams(0, dp(c, 40), 1));
            tab.setOnClickListener(v -> {
                for (int j = 0; j < tabs.getChildCount(); j++) {
                    TextView child = (TextView) tabs.getChildAt(j);
                    boolean active = j == selected;
                    child.setTextColor(active ? t.colors.primary : t.colors.onSurfaceVariant);
                    if ("Pill".equals(variant) || "Segmented".equals(variant)
                            || "Card".equals(variant) || "Contained".equals(variant)) {
                        child.setBackground(active ? rounded(c, t.colors.surface,
                                t.shapeScale.small, 0, 0) : null);
                        if (active) child.setTextColor(t.colors.onSurface);
                    } else if ("Underline".equals(variant) || "Line".equals(variant)) {
                        child.setBackground(active ? rounded(c, t.colors.primary, 0, 0, 0) : null);
                    }
                    child.animate().scaleX(active ? 1f : 0.98f)
                            .setDuration(t.motionScale.fast)
                            .setInterpolator(t.motionScale.standardEasing).start();
                }
            });
        }
        return tabs;
    }

    private static void styleButtonBackground(Context c, TextView button,
            DesignTokens t, String variant) {
        styleButtonBackground(c, button, t, variant, t.shapeScale.large);
    }

    private static void styleButtonBackground(Context c, TextView button,
            DesignTokens t, String variant, int radius) {
        int fill = t.colors.primary;
        int label = t.colors.onPrimary;
        int stroke = 0;
        if ("Outlined".equals(variant) || "Tertiary".equals(variant)
                || "Dashed".equals(variant) || "Default".equals(variant)) {
            fill = t.colors.surface;
            label = t.colors.primary;
            stroke = t.colors.primary;
        } else if ("Text".equals(variant) || "Plain".equals(variant)
                || "Subtle".equals(variant) || "Transparent".equals(variant)
                || "Link".equals(variant) || "Ghost".equals(variant)) {
            fill = Color.TRANSPARENT;
            label = t.colors.primary;
        } else if ("Tonal".equals(variant) || "Tinted".equals(variant)) {
            fill = t.colors.primaryContainer;
            label = t.colors.onPrimaryContainer;
        } else if ("Gray".equals(variant) || "Secondary".equals(variant)) {
            fill = t.colors.surfaceVariant;
            label = t.colors.onSurface;
        } else if ("Danger".equals(variant)) {
            fill = t.colors.error;
            label = Color.WHITE;
        }
        button.setTextColor(label);
        Drawable background = "Dashed".equals(variant)
                ? new DashedBorderDrawable(fill, stroke == 0 ? t.colors.primary : stroke,
                        dp(c, radius), dp(c, Math.max(1, t.shapeScale.stroke)),
                        dp(c, 6), dp(c, 4))
                : rounded(c, fill, radius, stroke, t.shapeScale.stroke);
        button.setBackground(ripple(c, background, 0x22000000));
        button.setElevation(dp(c, t.elevation));
    }

    private static void addPressMotion(View view, DesignTokens t) {
        view.setClickable(true);
        view.setFocusable(true);
        view.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.97f).scaleY(0.97f).alpha(0.92f)
                        .setDuration(t.motionScale.fast).setInterpolator(t.motionScale.standardEasing).start();
            } else if (event.getAction() == android.view.MotionEvent.ACTION_UP
                    || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).alpha(1f)
                        .setDuration(t.motionScale.standard).setInterpolator(t.motionScale.entranceEasing).start();
            }
            return false;
        });
    }

    private static int resolveIconResource(Context context, String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
        switch (normalized) {
            case "★": case "star": normalized = "star"; break;
            case "+": case "＋": case "plus": normalized = "add"; break;
            case "−": case "minus": normalized = "indeterminate"; break;
            case "⌕": case "search": normalized = "search"; break;
            case "⌄": case "▾": case "expand_more": normalized = "arrow_down"; break;
            case "⌃": case "expand_less": normalized = "arrow_up"; break;
            case "⋯": case "more": normalized = "more_vertical"; break;
            case "›": case "▸": normalized = "chevron_right_24"; break;
            case "‹": case "back": case "previous": normalized = "arrow_left"; break;
            case "⌂": case "home": normalized = "home"; break;
            case "▣": normalized = "grid"; break;
            case "●": normalized = "profile"; break;
            case "◷": normalized = "clock"; break;
            case "▦": normalized = "calendar"; break;
            case "▧": normalized = "image"; break;
            case "↥": normalized = "upload"; break;
            case "✓": normalized = "done"; break;
            case "×": normalized = "close"; break;
            case "play": normalized = "circle_play"; break;
            case "pause": normalized = "circle_pause"; break;
            case "next": normalized = "arrow_right"; break;
        }
        normalized = normalized.replaceAll("[^a-z0-9_]", "_");
        int resource = context.getResources().getIdentifier(
                "ic_mtrl_" + normalized, "drawable", context.getPackageName());
        if (resource != 0) return resource;
        return android.R.drawable.ic_menu_help;
    }

    private static ImageView materialIcon(Context c, DesignTokens t, String name, int sizeDp) {
        ImageView icon = new ImageView(c);
        icon.setImageResource(resolveIconResource(c, name));
        icon.setColorFilter(t.colors.onSurfaceVariant);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setContentDescription(name.replace('_', ' '));
        icon.setMinimumWidth(dp(c, sizeDp));
        icon.setMinimumHeight(dp(c, sizeDp));
        return icon;
    }

    private static View createIconSurface(Context c, DesignTokens t, String value,
            String variant, int sizeDp, boolean circular) {
        FrameLayout surface = new FrameLayout(c);
        int size = dp(c, sizeDp);
        surface.setMinimumWidth(size);
        surface.setMinimumHeight(size);
        ImageView icon = new ImageView(c);
        icon.setImageResource(resolveIconResource(c, value == null || value.isEmpty() ? "add" : value));
        icon.setColorFilter("Outlined".equals(variant) || "Text".equals(variant)
                ? t.colors.primary : t.colors.onPrimary);
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(
                dp(c, circular ? 24 : 22), dp(c, circular ? 24 : 22), Gravity.CENTER);
        surface.addView(icon, iconParams);
        int fill = "Tonal".equals(variant) ? t.colors.primaryContainer
                : ("Outlined".equals(variant) || "Text".equals(variant) ? t.colors.surface : t.colors.primary);
        int stroke = "Outlined".equals(variant) ? t.colors.primary : 0;
        surface.setBackground(ripple(c, rounded(c, fill,
                circular ? sizeDp / 2 : t.shapeScale.large, stroke, t.shapeScale.stroke), 0x22000000));
        surface.setElevation(dp(c, circular ? Math.max(2f, t.elevation) : 0f));
        addPressMotion(surface, t);
        return surface;
    }

    private static MaterialButton createMaterial3Button(Context c, DesignTokens t, String value,
            String variant, boolean iconOnly, int fixedSize) {
        MaterialButton button = new MaterialButton(c);
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setMinHeight(dp(c, fixedSize > 0 ? fixedSize : t.controlHeight));
        button.setMinWidth(dp(c, fixedSize > 0 ? fixedSize : 88));
        button.setCornerRadius(dp(c, fixedSize == 56 ? 28 : (fixedSize == 48 ? 24 : t.shapeScale.large)));
        button.setTextSize(t.bodyTextSize);
        if (iconOnly) {
            button.setText("");
            button.setIconResource(resolveIconResource(c, value == null || value.isEmpty() ? "add" : value));
            button.setIconTint(ColorStateList.valueOf("Filled".equals(variant)
                    ? t.colors.onPrimary : t.colors.primary));
            button.setIconSize(dp(c, 24));
        } else {
            button.setText(value);
            button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }

        int fill = t.colors.primary;
        int textColor = t.colors.onPrimary;
        int stroke = 0;
        if ("Tonal".equals(variant)) {
            fill = t.colors.primaryContainer;
            textColor = t.colors.onPrimaryContainer;
        } else if ("Outlined".equals(variant)) {
            fill = Color.TRANSPARENT;
            textColor = t.colors.primary;
            stroke = t.colors.outline;
        } else if ("Text".equals(variant)) {
            fill = Color.TRANSPARENT;
            textColor = t.colors.primary;
        } else if ("Elevated".equals(variant)) {
            fill = t.colors.surfaceContainer;
            textColor = t.colors.primary;
        }
        button.setBackgroundTintList(ColorStateList.valueOf(fill));
        button.setTextColor(textColor);
        button.setStrokeColor(ColorStateList.valueOf(stroke == 0 ? Color.TRANSPARENT : stroke));
        button.setStrokeWidth(stroke == 0 ? 0 : dp(c, 1));
        button.setElevation(dp(c, "Elevated".equals(variant) ? 2 : t.elevation));
        addPressMotion(button, t);
        return button;
    }

    private static ImageView.ScaleType imageScaleType(String variant) {
        if ("Fit".equals(variant)) return ImageView.ScaleType.FIT_CENTER;
        if ("Center".equals(variant)) return ImageView.ScaleType.CENTER;
        if ("Stretch".equals(variant)) return ImageView.ScaleType.FIT_XY;
        return ImageView.ScaleType.CENTER_CROP;
    }

    public static View applyTreatment(Context c, View content, String treatment,
            BlurTarget blurTarget, DesignTokens tokens) {
        if (content == null || treatment == null || "None".equals(treatment)) return content;
        if ("Liquid Glass".equals(treatment)) {
            PrismalFrameLayout glass = new PrismalFrameLayout(c);
            // Apply Prismal's calibrated OpenGL lens, then tune the optical
            // profile for Flux controls. This is shader refraction, not a blur-only tint.
            PrismalLiquidGlass.applyBase(glass);
            glass.setCornerRadius(dp(c, tokens.shapeScale.large));
            glass.setBlurRadius(3.2f);
            glass.setIOR(1.68f);
            glass.setNormalStrength(1.7f);
            glass.setDisplacementScale(1.38f);
            glass.setLiquidDomeStrength(0.78f);
            glass.setFresnelReflectStrength(1.42f);
            glass.setLensRefractionScale(1.24f);
            glass.setChromaticAberration(0.9f);
            glass.setTransmittance(tokens.darkMode ? 0.82f : 0.9f);
            glass.setBrightness(tokens.darkMode ? 1.08f : 1.12f);
            glass.setHighlightWidth(1.0f);
            glass.setRimStrength(1.42f);
            glass.setSpecular(1.7f, 124f);
            glass.setCausticIntensity(0.24f);
            glass.setGlassColor(tokens.darkMode ? 0x383c5068 : 0x30ffffff);
            glass.setLightDirection(-0.45f, -0.78f);
            glass.setShadowProperties(tokens.darkMode ? 0x66000000 : 0x550d2744, 0.38f);
            glass.setBackgroundColor(Color.TRANSPARENT);
            glass.addOnLayoutChangeListener((view, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> {
                int width = right - left;
                int height = bottom - top;
                int minDimension = Math.min(width, height);
                if (width <= 0 || height <= 0 || minDimension <= 0) return;
                // Prismal's lens thickness is a pixel-space edge ramp. Keep it
                // below ~20% of the smaller dimension so compact controls retain
                // a flat centre instead of becoming a glowing ring.
                float thickness = Math.min(minDimension * 0.13f,
                        Math.max(dp(c, 1.5f), minDimension * 0.12f));
                glass.setThickness(thickness);
                glass.setHeightBlurFactor(Math.max(dp(c, 2f), minDimension * 0.22f));
                glass.setRefractionInset(minDimension * 0.06f);
                glass.setEdgeRefractionFalloff(3.9f);
                glass.post(() -> glass.updateBackground());
            });
            glass.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View view) {
                    view.post(() -> glass.updateBackground());
                }

                @Override
                public void onViewDetachedFromWindow(View view) {
                }
            });
            glass.addView(content, new FrameLayout.LayoutParams(-1, -2));
            return glass;
        }
        if ("Frosted Glass".equals(treatment)) {
            FrameLayout surface = new FrameLayout(c);
            surface.setBackground(rounded(c, 0x70ffffff, tokens.shapeScale.large,
                    0x6690a7c2, Math.max(1, tokens.shapeScale.stroke)));
            surface.setClipToOutline(true);
            if (blurTarget != null) {
                BlurView blur = new BlurView(c);
                blur.setOverlayColor(tokens.darkMode ? 0x66303948 : 0x66f8fbff);
                blur.setBackgroundColor(Color.TRANSPARENT);
                blur.setupWith(blurTarget).setBlurRadius(18f);
                surface.addView(blur, new FrameLayout.LayoutParams(-1, -1));
            }
            surface.addView(content, new FrameLayout.LayoutParams(-1, -2));
            surface.setElevation(dp(c, 2));
            return surface;
        }
        if ("Neumorphism".equals(treatment)) {
            NeumorphicSurface surface = new NeumorphicSurface(c,
                    tokens.colors.surface, dp(c, tokens.shapeScale.large),
                    dp(c, 10), dp(c, 4), tokens.gradientScale.start, tokens.gradientScale.end);
            surface.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
            surface.addView(content, new FrameLayout.LayoutParams(-1, -2));
            return surface;
        }
        if ("Skeuomorphism".equals(treatment)) {
            FrameLayout surface = new FrameLayout(c);
            GradientDrawable skin = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[] {tokens.gradientScale.start, tokens.gradientScale.end});
            skin.setCornerRadius(dp(c, tokens.shapeScale.medium));
            skin.setStroke(dp(c, Math.max(1, tokens.shapeScale.stroke)), tokens.colors.outline);
            surface.setBackground(skin);
            surface.setPadding(dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2));
            surface.setElevation(dp(c, Math.max(2f, tokens.elevation)));
            surface.addView(content, new FrameLayout.LayoutParams(-1, -2));
            return surface;
        }
        if ("Brutalism".equals(treatment)) {
            FrameLayout surface = new FrameLayout(c);
            surface.setBackground(rounded(c, tokens.background, 0, tokens.colors.outline,
                    Math.max(2, tokens.shapeScale.stroke)));
            surface.setPadding(dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2));
            surface.setElevation(dp(c, 4));
            styleTree(content, 0xff111111, true, false);
            surface.addView(content, new FrameLayout.LayoutParams(-1, -2));
            return surface;
        }
        if ("Flat Design".equals(treatment)) {
            styleTree(content, tokens.colors.onSurface, false, true);
            content.setBackground(rounded(c, tokens.colors.surface, 0, 0, 0));
            content.setElevation(0f);
        } else if ("Swiss Style".equals(treatment)) {
            styleTree(content, 0xff111111, true, true);
            content.setBackground(rounded(c, Color.WHITE, 0, 0, 0));
            content.setElevation(0f);
        } else if ("Minimalism".equals(treatment)) {
            styleTree(content, tokens.colors.onSurface, false, true);
            if (content instanceof TextView) content.setBackgroundColor(Color.TRANSPARENT);
            content.setElevation(0f);
        }
        return content;
    }

    private static void styleTree(View view, int textColor, boolean strong, boolean removeElevation) {
        if (view == null) return;
        if (removeElevation) view.setElevation(0f);
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            text.setTextColor(textColor);
            if (strong) text.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                styleTree(group.getChildAt(i), textColor, strong, removeElevation);
            }
        }
    }


    /**
     * Soft raised surface with two directional shadows. This approximates a
     * neumorphic material without relying on a single default Android elevation.
     */
    private static final class NeumorphicSurface extends FrameLayout {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int fillColor;
        private final int radiusPx;
        private final int shadowRadiusPx;
        private final int offsetPx;
        private final int gradientStart;
        private final int gradientEnd;

        NeumorphicSurface(Context context, int fillColor, int radiusPx,
                int shadowRadiusPx, int offsetPx, int gradientStart, int gradientEnd) {
            super(context);
            this.fillColor = fillColor;
            this.radiusPx = radiusPx;
            this.shadowRadiusPx = shadowRadiusPx;
            this.offsetPx = offsetPx;
            this.gradientStart = gradientStart;
            this.gradientEnd = gradientEnd;
            setWillNotDraw(false);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setClipChildren(false);
            setClipToPadding(false);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float inset = shadowRadiusPx + offsetPx;
            RectF bounds = new RectF(inset, inset,
                    getWidth() - inset, getHeight() - inset);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(bounds.left, bounds.top,
                    bounds.right, bounds.bottom, gradientStart, gradientEnd,
                    Shader.TileMode.CLAMP));
            paint.setShadowLayer(shadowRadiusPx, -offsetPx, -offsetPx, 0xfffafcff);
            canvas.drawRoundRect(bounds, radiusPx, radiusPx, paint);
            paint.clearShadowLayer();
            paint.setShadowLayer(shadowRadiusPx, offsetPx, offsetPx, 0x55000000);
            canvas.drawRoundRect(bounds, radiusPx, radiusPx, paint);
            paint.clearShadowLayer();
            canvas.drawRoundRect(bounds, radiusPx, radiusPx, paint);
            paint.setShader(null);
        }
    }


    private static final class BottomBorderDrawable extends Drawable {
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int fillColor;
        private final int lineColor;
        private final float lineWidth;

        BottomBorderDrawable(int fillColor, int lineColor, float lineWidth) {
            this.fillColor = fillColor;
            this.lineColor = lineColor;
            this.lineWidth = lineWidth;
            fillPaint.setStyle(Paint.Style.FILL);
            linePaint.setStyle(Paint.Style.STROKE);
            linePaint.setStrokeWidth(Math.max(0, lineWidth));
        }

        @Override public void draw(Canvas canvas) {
            android.graphics.Rect bounds = getBounds();
            fillPaint.setColor(fillColor);
            canvas.drawRect(bounds, fillPaint);
            if (lineWidth > 0 && Color.alpha(lineColor) > 0) {
                linePaint.setColor(lineColor);
                float y = bounds.bottom - lineWidth / 2f;
                canvas.drawLine(bounds.left, y, bounds.right, y, linePaint);
            }
        }

        @Override public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
            linePaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override public void setColorFilter(ColorFilter filter) {
            fillPaint.setColorFilter(filter);
            linePaint.setColorFilter(filter);
            invalidateSelf();
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    private static final class DashedBorderDrawable extends Drawable {
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int fillColor;
        private final int borderColor;
        private final float radius;
        private final float strokeWidth;

        DashedBorderDrawable(int fillColor, int borderColor, float radius,
                float strokeWidth, float dashWidth, float dashGap) {
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            this.radius = radius;
            this.strokeWidth = strokeWidth;
            fillPaint.setStyle(Paint.Style.FILL);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(Math.max(1, strokeWidth));
            borderPaint.setPathEffect(new DashPathEffect(
                    new float[] {Math.max(1, dashWidth), Math.max(1, dashGap)}, 0));
        }

        @Override public void draw(Canvas canvas) {
            android.graphics.Rect bounds = getBounds();
            android.graphics.RectF rect = new android.graphics.RectF(bounds);
            rect.inset(strokeWidth / 2f, strokeWidth / 2f);
            fillPaint.setColor(fillColor);
            canvas.drawRoundRect(rect, radius, radius, fillPaint);
            borderPaint.setColor(borderColor);
            canvas.drawRoundRect(rect, radius, radius, borderPaint);
        }

        @Override public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
            borderPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override public void setColorFilter(ColorFilter filter) {
            fillPaint.setColorFilter(filter);
            borderPaint.setColorFilter(filter);
            invalidateSelf();
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    private static GradientDrawable rounded(Context c, int fill, int radius, int stroke, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(c, Math.max(0, radius)));
        if (stroke != 0 && strokeWidth > 0) drawable.setStroke(Math.max(1, dp(c, strokeWidth)), stroke);
        return drawable;
    }

    private static RippleDrawable ripple(Context c, Drawable background, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), background, null);
    }

    private static int dp(Context c, float value) {
        return (int) (value * c.getResources().getDisplayMetrics().density + 0.5f);
    }
}
