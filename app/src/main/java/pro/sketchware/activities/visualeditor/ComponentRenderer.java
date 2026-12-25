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
        DesignTokens tokens = DesignTokens.forSource(context, source, darkMode);
        View component = createBase(context, tokens, type, value, variant, checked,
                Math.max(0, Math.min(100, progressValue)), imageUri);
        if (treatment != null && !"None".equals(treatment)) {
            DesignTokens treatmentTokens = DesignTokens.forSource(context, treatment, darkMode);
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
            return createSourceButton(c, t, value, variant, false, false);
        }
        if ("Icon Button".equals(type)) {
            return createSourceButton(c, t, value, variant, true, false);
        }
        if ("Floating Action Button".equals(type)) {
            return createSourceButton(c, t, value, variant, true, true);
        }
        if ("Switch".equals(type)) {
            return createSwitch(c, t, value, checked);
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
            boolean antSlider = "Ant Design".equals(t.source);
            boolean fluentSlider = "Microsoft Fluent 2".equals(t.source);
            boolean material2Slider = "Material 2".equals(t.source);
            int trackHeight = appleSlider ? 3 : carbonSlider || material2Slider ? 2
                    : antSlider ? 4 : fluentSlider ? 2 : 4;
            int thumbSize = appleSlider ? 28 : carbonSlider ? 12
                    : material2Slider ? 12 : antSlider ? 14 : fluentSlider ? 16 : 18;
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
            thumb.setColor(appleSlider ? Color.WHITE : (antSlider || fluentSlider
                    ? Color.WHITE : t.colors.surface));
            thumb.setStroke(dp(c, carbonSlider ? 1 : antSlider ? 2 : 1), t.colors.primary);
            thumb.setSize(dp(c, thumbSize), dp(c, thumbSize));
            slider.setThumb(thumb);
            slider.setThumbOffset(dp(c, thumbSize / 2));
            wrap.addView(slider, new LinearLayout.LayoutParams(-1, dp(c, t.minimumTouchTarget)));
            return wrap;
        }
        if ("Heading".equals(type)) {
            TextView heading = text(c, t, value, t.typographyScale.titleSize, t.colors.onSurface);
            heading.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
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
            return createSourceTextField(c, t, type, value, variant);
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
            return createTabs(c, t, type, variant);
        }
        if ("Card".equals(type)) {
            return createSourceCard(c, t, value, variant);
        }
        if ("List Item".equals(type)) {
            return createSourceListItem(c, t, value, variant);
        }
        if ("Chip".equals(type)) {
            return createSourceChip(c, t, value, variant);
        }
        if ("Badge".equals(type)) {
            return createSourceBadge(c, t, value);
        }
        if ("Avatar".equals(type)) {
            return createSourceAvatar(c, t, value);
        }
        if ("Progress".equals(type)) {
            return createSourceLinearProgress(c, t, progressValue);
        }
        if ("Bottom App Bar".equals(type)) {
            return createSourceBottomAppBar(c, t);
        }
        if ("Navigation Rail".equals(type)) {
            return createSourceNavigationRail(c, t);
        }
        if ("Accordion".equals(type)) {
            return createSourceAccordion(c, t, value, variant);
        }
        if ("Circular Progress".equals(type) || "Spinner".equals(type)) {
            return createSourceCircularProgress(c, t, value);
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
            title.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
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
            return createSourceDialogPreview(c, t, value);
        }
        if ("Bottom Sheet".equals(type)) {
            LinearLayout sheet = new LinearLayout(c);
            sheet.setOrientation(LinearLayout.VERTICAL);
            sheet.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 18));
            int sheetRadius = "Material 3".equals(t.source) ? 28
                    : "Material 2".equals(t.source) ? 16
                    : "Apple HIG · iOS 18".equals(t.source) ? 16
                    : "IBM Carbon".equals(t.source) ? 0
                    : "Microsoft Fluent 2".equals(t.source) || "Ant Design".equals(t.source) ? 8
                    : t.shapeScale.large;
            int sheetStroke = "Apple HIG · iOS 18".equals(t.source)
                    || "IBM Carbon".equals(t.source) ? 0 : t.colors.outline;
            sheet.setBackground(rounded(c, t.colors.surface, sheetRadius,
                    sheetStroke, sheetStroke == 0 ? 0 : t.shapeScale.stroke));
            View handle = new View(c);
            handle.setBackground(rounded(c,
                    "Apple HIG · iOS 18".equals(t.source) ? 0xff8e8e93 : t.colors.outline,
                    4, 0, 0));
            LinearLayout.LayoutParams hp = lpLocal(c, 36, 4);
            hp.gravity = Gravity.CENTER;
            hp.bottomMargin = dp(c, 14);
            if ("Material 3".equals(t.source) || "Apple HIG · iOS 18".equals(t.source)) {
                sheet.addView(handle, hp);
            }
            TextView title = text(c, t, value, t.titleTextSize, t.colors.onSurface);
            title.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
            sheet.addView(title);
            sheet.addView(text(c, t, "Sheet content and actions", 13, t.colors.onSurfaceVariant));
            sheet.setOnClickListener(v -> {
                BottomSheetDialog dialog = new BottomSheetDialog(c);
                LinearLayout content = new LinearLayout(c);
                content.setOrientation(LinearLayout.VERTICAL);
                content.setPadding(dp(c, 20), dp(c, 18), dp(c, 20), dp(c, 24));
                content.setBackground(rounded(c, t.colors.surface, sheetRadius,
                        sheetStroke, sheetStroke == 0 ? 0 : t.shapeScale.stroke));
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
            return createSourceMenu(c, t);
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
            return createSourcePagination(c, t);
        }
        if ("Table".equals(type)) {
            return createSourceTable(c, t);
        }
        if ("Date Picker".equals(type) || "Calendar".equals(type)) {
            return createSourcePickerField(c, t, value, true);
        }
        if ("Time Picker".equals(type)) {
            return createSourcePickerField(c, t, value, false);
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
            return createSourceFileUpload(c, t, value);
        }
        if ("Tree".equals(type)) {
            return createSourceTree(c, t, value);
        }
        if ("Divider".equals(type)) {
            View divider = new View(c);
            int color = "Ant Design".equals(t.source) ? 0xfff0f0f0
                    : "Apple HIG · iOS 18".equals(t.source) ? 0xffc6c6c8
                    : "IBM Carbon".equals(t.source) ? 0xffe0e0e0
                    : t.colors.outline;
            divider.setBackgroundColor(color);
            return divider;
        }
        if ("Top App Bar".equals(type)) {
            return createSourceTopAppBar(c, t, value);
        }
        if ("Bottom Navigation".equals(type)) {
            return createSourceBottomNavigation(c, t);
        }
        if ("Image".equals(type)) {
            FrameLayout imageFrame = new FrameLayout(c);
            imageFrame.setMinimumWidth(dp(c, 128));
            imageFrame.setMinimumHeight(dp(c, 104));
            int imageRadius = "IBM Carbon".equals(t.source) ? 0
                    : "Microsoft Fluent 2".equals(t.source) ? 4
                    : "Ant Design".equals(t.source) ? 8
                    : "Apple HIG · iOS 18".equals(t.source) ? 12 : t.shapeScale.medium;
            int imageStroke = "Apple HIG · iOS 18".equals(t.source) ? 0
                    : "Ant Design".equals(t.source) ? 0xfff0f0f0 : t.colors.outline;
            imageFrame.setBackground(rounded(c, t.colors.surfaceVariant,
                    imageRadius, imageStroke, imageStroke == 0 ? 0 : t.shapeScale.stroke));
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

    private static View createSourceDialogPreview(Context c, DesignTokens t, String value) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        int radius = carbon ? 0 : apple ? 14 : fluent ? 8 : ant ? 8 : m3 ? 28 : 2;
        int padding = carbon ? 16 : apple ? 20 : 20;
        int fill = carbon ? 0xfff4f4f4 : ant ? Color.WHITE : t.colors.surface;
        int stroke = ant ? 0xfff0f0f0 : carbon ? 0 : t.colors.outline;

        LinearLayout preview = new LinearLayout(c);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setPadding(dp(c, padding), dp(c, 16), dp(c, padding), dp(c, 12));
        preview.setBackground(rounded(c, fill, radius, stroke, stroke == 0 ? 0 : 1));
        preview.setElevation(dp(c, m2 ? 8 : m3 ? 6 : apple ? 4 : fluent || ant ? 8 : 0));
        TextView title = text(c, t, value, apple ? 17 : carbon ? 20 : m3 ? 24 : 16,
                t.colors.onSurface);
        title.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
        preview.addView(title);
        TextView body = text(c, t, "Dialog supporting text", 14, t.colors.onSurfaceVariant);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(-1, -2);
        bodyParams.topMargin = dp(c, 8);
        preview.addView(body, bodyParams);
        LinearLayout actions = new LinearLayout(c);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(-1, -2);
        actionParams.topMargin = dp(c, 16);
        TextView cancel = text(c, t, m2 ? "CANCEL" : "Cancel", 14, t.colors.primary);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(dp(c, 10), 0, dp(c, 10), 0);
        actions.addView(cancel, lpLocal(c, -2, 40));
        TextView confirm = text(c, t, m2 ? "CONFIRM" : "Confirm", 14,
                (carbon || fluent || ant) ? Color.WHITE : t.colors.primary);
        confirm.setGravity(Gravity.CENTER);
        confirm.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        if (carbon) confirm.setBackgroundColor(0xff0f62fe);
        else if (fluent) confirm.setBackground(rounded(c, 0xff0f6cbd, 4, 0, 0));
        else if (ant) confirm.setBackground(rounded(c, 0xff1677ff, 6, 0, 0));
        else confirm.setBackgroundColor(Color.TRANSPARENT);
        actions.addView(confirm, lpLocal(c, -2, 40));
        preview.addView(actions, actionParams);
        preview.setClickable(true);
        preview.setFocusable(true);
        preview.setOnClickListener(v -> showSourceDialog(c, t, value));
        return preview;
    }

    private static void showSourceDialog(Context c, DesignTokens t, String titleText) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        int radius = carbon ? 0 : apple ? 14 : fluent ? 8 : ant ? 8 : m3 ? 28 : 2;
        int padding = carbon ? 16 : apple ? 20 : 24;
        int fill = carbon ? 0xfff4f4f4 : ant ? Color.WHITE : t.colors.surface;

        android.app.Dialog dialog = new android.app.Dialog(c);
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(c, padding), dp(c, 18), dp(c, padding), dp(c, 12));
        panel.setBackground(rounded(c, fill, radius,
                ant ? 0xfff0f0f0 : t.colors.outline, carbon ? 0 : 1));
        panel.setElevation(dp(c, m2 ? 16 : m3 ? 12 : apple ? 4 : 12));

        TextView heading = text(c, t, titleText, apple ? 17 : carbon ? 20 : m3 ? 24 : 16,
                t.colors.onSurface);
        heading.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
        panel.addView(heading);
        TextView message = text(c, t, "Dialog supporting text", 14, t.colors.onSurfaceVariant);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(-1, -2);
        messageParams.topMargin = dp(c, 8);
        panel.addView(message, messageParams);

        LinearLayout actions = new LinearLayout(c);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-1, -2);
        actionsParams.topMargin = dp(c, 18);
        TextView cancel = text(c, t, m2 ? "CANCEL" : "Cancel", 14, t.colors.primary);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        actions.addView(cancel, lpLocal(c, -2, 40));
        cancel.setOnClickListener(v -> dialog.dismiss());

        TextView confirm = text(c, t, m2 ? "CONFIRM" : "Confirm", 14,
                (carbon || fluent || ant) ? Color.WHITE : t.colors.primary);
        confirm.setGravity(Gravity.CENTER);
        confirm.setPadding(dp(c, 14), 0, dp(c, 14), 0);
        if (carbon) confirm.setBackgroundColor(0xff0f62fe);
        else if (fluent) confirm.setBackground(rounded(c, 0xff0f6cbd, 4, 0, 0));
        else if (ant) confirm.setBackground(rounded(c, 0xff1677ff, 6, 0, 0));
        actions.addView(confirm, lpLocal(c, -2, 40));
        confirm.setOnClickListener(v -> dialog.dismiss());
        panel.addView(actions, actionsParams);

        dialog.setContentView(panel);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            window.setLayout(dp(c, 320), android.view.WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private static View createSourceMenu(Context c, DesignTokens t) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        int height = carbon ? 48 : apple ? 44 : fluent ? 32 : ant ? 40 : m2 ? 48 : 48;
        int radius = carbon ? 0 : apple ? 12 : fluent ? 4 : ant ? 6 : m3 ? 12 : 2;
        int padding = carbon ? 16 : apple ? 16 : fluent ? 8 : ant ? 12 : 16;
        int fill = carbon ? 0xfff4f4f4 : ant ? Color.WHITE : t.colors.surface;
        int stroke = carbon ? 0 : ant ? 0xfff0f0f0 : t.colors.outline;
        int elevation = carbon ? 0 : apple ? 1 : fluent ? 4 : ant ? 4 : 8;

        LinearLayout menu = new LinearLayout(c);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setBackground(rounded(c, fill, radius, stroke, stroke == 0 ? 0 : 1));
        menu.setElevation(dp(c, elevation));
        for (String itemText : new String[] {"Open", "Duplicate", "Share"}) {
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(c, padding), 0, dp(c, padding), 0);
            TextView item = text(c, t, itemText, apple ? 17 : 14, t.colors.onSurface);
            row.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
            if (carbon) {
                ImageView trailing = materialIcon(c, t, "chevron_right_24", 16);
                row.addView(trailing, lpLocal(c, 20, 20));
            }
            menu.addView(row, lpLocal(c, -1, height));
        }
        menu.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(c, menu);
            popup.getMenu().add("Open");
            popup.getMenu().add("Duplicate");
            popup.getMenu().add("Share");
            popup.show();
        });
        return menu;
    }

    private static View createSourcePagination(Context c, DesignTokens t) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        int size = apple ? 30 : carbon || fluent || ant ? 32 : m2 ? 36 : 40;
        int radius = carbon ? 0 : apple ? size / 2 : fluent ? 4 : ant ? 6 : t.shapeScale.small;
        int gap = carbon ? 0 : 4;
        LinearLayout pages = new LinearLayout(c);
        pages.setGravity(Gravity.CENTER);
        for (int i = 1; i <= 4; i++) {
            boolean active = i == 1;
            TextView page = text(c, t, String.valueOf(i), 13,
                    active ? (apple ? Color.WHITE : t.colors.onPrimary) : t.colors.onSurface);
            page.setGravity(Gravity.CENTER);
            int fill = active ? (apple ? t.colors.primary : ant ? 0xff1677ff : t.colors.primary)
                    : Color.TRANSPARENT;
            int border = active ? 0 : carbon ? 0xffe0e0e0
                    : ant ? 0xffd9d9d9 : (apple || fluent) ? 0 : t.colors.outline;
            page.setBackground(rounded(c, fill, radius, border, border == 0 ? 0 : 1));
            LinearLayout.LayoutParams params = lpLocal(c, size, size);
            params.leftMargin = dp(c, gap / 2);
            params.rightMargin = dp(c, gap / 2);
            pages.addView(page, params);
        }
        return pages;
    }

    private static View createSourceTable(Context c, DesignTokens t) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        int headerHeight = carbon ? 40 : apple ? 44 : fluent ? 36 : ant ? 48 : 48;
        int rowHeight = carbon ? 48 : apple ? 44 : fluent ? 40 : ant ? 54 : 52;
        int horizontal = carbon ? 16 : apple ? 12 : fluent ? 12 : ant ? 16 : 12;
        int tableFill = carbon ? 0xfff4f4f4 : ant ? Color.WHITE : t.colors.surface;
        int headerFill = carbon ? 0xffe0e0e0 : ant ? 0xfffafafa
                : fluent ? 0xfff5f5f5 : apple ? 0xfff2f2f7 : t.colors.surfaceVariant;
        int divider = carbon ? 0xffe0e0e0 : ant ? 0xfff0f0f0
                : apple ? 0xffc6c6c8 : t.colors.outline;

        LinearLayout table = new LinearLayout(c);
        table.setOrientation(LinearLayout.VERTICAL);
        table.setBackground(rounded(c, tableFill, carbon ? 0 : apple ? 10 : ant ? 8 : t.shapeScale.small,
                ant ? 0xfff0f0f0 : carbon ? 0 : divider, ant || carbon ? 1 : t.shapeScale.stroke));
        String[][] cells = {{"Name", "Status", "Type"}, {"Alpha", "Ready", "App"}, {"Beta", "Draft", "Web"}};
        for (int rowIndex = 0; rowIndex < cells.length; rowIndex++) {
            final int row = rowIndex;
            LinearLayout line = new LinearLayout(c);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setBackgroundColor(row == 0 ? headerFill : tableFill);
            int height = row == 0 ? headerHeight : rowHeight;
            for (String cell : cells[rowIndex]) {
                TextView value = text(c, t, cell,
                        carbon || fluent ? 14 : 13,
                        row == 0 ? t.colors.onSurface : t.colors.onSurfaceVariant);
                value.setPadding(dp(c, horizontal), 0, dp(c, 4), 0);
                if (row == 0) value.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
                line.addView(value, new LinearLayout.LayoutParams(0, dp(c, height), 1));
            }
            table.addView(line, new LinearLayout.LayoutParams(-1, dp(c, height)));
            if (rowIndex < cells.length - 1) {
                View separator = new View(c);
                separator.setBackgroundColor(divider);
                table.addView(separator, lpLocal(c, -1, 1));
            }
        }
        return table;
    }

    private static View createSourcePickerField(Context c, DesignTokens t, String value, boolean date) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        int height = m2 ? 56 : apple ? 44 : carbon ? 40 : fluent || ant ? 32 : 56;
        int radius = carbon ? 0 : apple ? 10 : fluent ? 4 : ant ? 6 : m2 ? 4 : 4;
        int fill = carbon ? Color.WHITE : apple ? (t.darkMode ? 0xff2c2c2e : 0xffe5e5ea)
                : fluent ? Color.WHITE : ant ? Color.WHITE
                : m2 ? Color.WHITE : t.colors.surface;
        int stroke = carbon ? 0xff8d8d8d : apple ? 0
                : fluent ? 0xff8a8886 : ant ? 0xffd9d9d9 : t.colors.outline;

        LinearLayout picker = new LinearLayout(c);
        picker.setGravity(Gravity.CENTER_VERTICAL);
        picker.setPadding(dp(c, carbon ? 16 : 12), 0, dp(c, 12), 0);
        picker.setMinimumHeight(dp(c, height));
        if (carbon) picker.setBackground(new BottomBorderDrawable(fill, stroke, dp(c, 1)));
        else picker.setBackground(rounded(c, fill, radius, stroke, stroke == 0 ? 0 : 1));
        picker.addView(materialIcon(c, t, date ? "calendar" : "clock", 20),
                lpLocal(c, 24, 24));
        TextView pickerText = text(c, t, value, apple ? 17 : 14, t.colors.onSurface);
        LinearLayout.LayoutParams pickerTextParams = new LinearLayout.LayoutParams(0, -1, 1);
        pickerTextParams.leftMargin = dp(c, 8);
        picker.addView(pickerText, pickerTextParams);

        picker.setOnClickListener(v -> {
            if (date) {
                Calendar today = Calendar.getInstance();
                new DatePickerDialog(c, (view, year, month, day) ->
                        pickerText.setText(String.format(java.util.Locale.getDefault(),
                                "%02d/%02d/%04d", day, month + 1, year)),
                        today.get(Calendar.YEAR), today.get(Calendar.MONTH),
                        today.get(Calendar.DAY_OF_MONTH)).show();
            } else {
                Calendar now = Calendar.getInstance();
                new TimePickerDialog(c, (view, hour, minute) ->
                        pickerText.setText(String.format(java.util.Locale.getDefault(),
                                "%02d:%02d", hour, minute)),
                        now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show();
            }
        });
        return picker;
    }

    private static View createSourceFileUpload(Context c, DesignTokens t, String value) {
        boolean ant = "Ant Design".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        int radius = carbon ? 0 : apple ? 12 : fluent ? 4 : ant ? 6 : t.shapeScale.medium;
        int fill = carbon ? 0xfff4f4f4 : apple ? (t.darkMode ? 0xff2c2c2e : 0xfff2f2f7)
                : fluent ? 0xfff5f5f5 : Color.WHITE;
        int stroke = carbon ? 0xff8d8d8d : ant ? 0xffd9d9d9
                : fluent ? 0xff8a8886 : t.colors.outline;
        boolean dashed = ant || "Outlined".equals(value);
        LinearLayout upload = new LinearLayout(c);
        upload.setGravity(Gravity.CENTER_VERTICAL);
        upload.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        if (ant && dashed) {
            upload.setBackground(new DashedBorderDrawable(fill, stroke, dp(c, radius),
                    dp(c, 1), dp(c, 4), dp(c, 4)));
        } else {
            upload.setBackground(rounded(c, fill, radius, stroke, stroke == 0 ? 0 : 1));
        }
        upload.addView(materialIcon(c, t, "upload", 22), lpLocal(c, 28, 28));
        LinearLayout copy = new LinearLayout(c);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(c, 10), 0, 0, 0);
        copy.addView(text(c, t, value, 13, t.colors.onSurface));
        copy.addView(text(c, t, carbon ? "Drop file here or browse"
                : apple ? "Choose a file" : "Browse files", 11, t.colors.onSurfaceVariant));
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

    private static View createSourceTree(Context c, DesignTokens t, String value) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        int height = carbon ? 40 : ant ? 32 : fluent ? 32 : apple ? 36 : 40;
        LinearLayout tree = new LinearLayout(c);
        tree.setOrientation(LinearLayout.VERTICAL);
        String[] labels = {value, "Child item", "Another item"};
        for (int i = 0; i < labels.length; i++) {
            LinearLayout item = new LinearLayout(c);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(c, i == 0 ? 8 : 24), 0, dp(c, 8), 0);
            if (i == 0 && ant) item.setBackground(rounded(c, 0xffe6f4ff, 6, 0, 0));
            if (i == 0 && carbon) item.setBackgroundColor(0xffe0e0e0);
            ImageView expand = materialIcon(c, t,
                    i == 0 ? "expand" : "chevron_right_24", 16);
            item.addView(expand, lpLocal(c, 20, 20));
            TextView itemText = text(c, t, labels[i], apple ? 15 : 13,
                    i == 0 && ant ? t.colors.primary : t.colors.onSurface);
            LinearLayout.LayoutParams itemTextParams = new LinearLayout.LayoutParams(-1, -1);
            itemTextParams.leftMargin = dp(c, 6);
            item.addView(itemText, itemTextParams);
            tree.addView(item, lpLocal(c, -1, height));
        }
        return tree;
    }

    private static View createSourceBadge(Context c, DesignTokens t, String value) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);

        int height = carbon ? 24 : ant || apple ? 20 : fluent ? 16 : m3 ? 16 : 18;
        int radius = carbon ? 12 : ant || apple ? height / 2 : fluent ? 4 : height / 2;
        int fill = carbon ? 0xff0f62fe : fluent ? 0xffd13438
                : ant ? 0xffff4d4f : apple ? 0xffff3b30
                : m3 ? t.colors.primary : 0xffb00020;
        int textColor = Color.WHITE;
        TextView badge = text(c, t, value, carbon ? 12 : fluent || ant ? 12 : 11, textColor);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(dp(c, carbon ? 8 : ant ? 7 : 6), 0,
                dp(c, carbon ? 8 : ant ? 7 : 6), 0);
        badge.setMinHeight(dp(c, height));
        badge.setMinWidth(dp(c, ant ? 20 : 0));
        badge.setBackground(rounded(c, fill, radius, 0, 0));
        return badge;
    }

    private static View createSourceAvatar(Context c, DesignTokens t, String value) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        int size = carbon || fluent ? 32 : apple ? 36 : 40;
        int radius = carbon ? 0 : fluent ? 8 : size / 2;
        int fill = carbon ? 0xffe0e0e0 : fluent ? 0xfff0f0f0
                : apple ? 0xffe5e5ea : m3 ? t.colors.primaryContainer
                : ant ? 0xff1677ff : t.colors.primary;
        int textColor = carbon || fluent || apple ? t.colors.onSurface
                : m3 ? t.colors.onPrimaryContainer : Color.WHITE;
        String initials = value == null ? "JD" : value;
        TextView avatar = text(c, t, initials, carbon || fluent ? 13 : 14, textColor);
        avatar.setGravity(Gravity.CENTER);
        avatar.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
        avatar.setMinWidth(dp(c, size));
        avatar.setMinHeight(dp(c, size));
        avatar.setBackground(rounded(c, fill, radius, 0, 0));
        avatar.setContentDescription("Avatar " + initials);
        return avatar;
    }

    private static View createSourceLinearProgress(Context c, DesignTokens t, int progressValue) {
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        int height = carbon ? 4 : fluent || m2 ? 2 : apple ? 4 : ant ? 6 : 4;
        int radius = carbon ? 0 : height / 2;
        int track = carbon ? 0xffe0e0e0
                : fluent ? (t.darkMode ? 0xff3d3d3d : 0xffe0e0e0)
                : ant ? 0xfff5f5f5 : t.colors.surfaceVariant;
        int fill = t.colors.primary;

        ProgressBar progress = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(false);
        progress.setMax(100);
        progress.setProgress(progressValue);
        GradientDrawable trackDrawable = rounded(c, track, radius, 0, 0);
        GradientDrawable barDrawable = rounded(c, fill, radius, 0, 0);
        ClipDrawable clipped = new ClipDrawable(barDrawable, Gravity.START, ClipDrawable.HORIZONTAL);
        LayerDrawable layers = new LayerDrawable(new Drawable[] {trackDrawable, clipped});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        progress.setProgressDrawable(layers);
        progress.setMinimumHeight(dp(c, height));
        progress.setContentDescription("Progress " + progressValue + " percent");
        return progress;
    }

    private static View createSourceCircularProgress(Context c, DesignTokens t, String description) {
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        int size = apple ? 22 : ant ? 24 : fluent ? 32 : carbon ? 32 : 40;
        int thickness = ant || fluent ? 3 : carbon ? 4 : m2 ? 4 : 4;

        if ("Material 3".equals(t.source)) {
            com.google.android.material.progressindicator.CircularProgressIndicator progress =
                    new com.google.android.material.progressindicator.CircularProgressIndicator(c);
            progress.setIndeterminate(true);
            progress.setIndicatorSize(dp(c, 40));
            progress.setTrackThickness(dp(c, 4));
            progress.setIndicatorColor(t.colors.primary);
            progress.setTrackColor(t.colors.surfaceVariant);
            progress.setContentDescription(description);
            return progress;
        }
        ProgressBar progress = new ProgressBar(c);
        progress.setIndeterminate(true);
        progress.setIndeterminateTintList(ColorStateList.valueOf(
                apple ? t.colors.onSurfaceVariant : t.colors.primary));
        progress.setMinimumWidth(dp(c, size));
        progress.setMinimumHeight(dp(c, size));
        progress.setContentDescription(description);
        return progress;
    }

    private static View createSourceTopAppBar(Context c, DesignTokens t, String value) {
        boolean m2 = "Material 2".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        int height = apple ? 44 : fluent || carbon || ant ? 48 : m3 ? 64 : 56;
        int padding = carbon ? 16 : 12;
        int fill = carbon ? 0xfff4f4f4 : ant ? Color.WHITE : t.colors.surface;

        LinearLayout bar = new LinearLayout(c);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(c, padding), 0, dp(c, padding), 0);
        bar.setMinimumHeight(dp(c, height));
        bar.setBackgroundColor(fill);
        if (m2) bar.setElevation(dp(c, 4));
        else if (ant || carbon || fluent) {
            View separator = new View(c);
            separator.setBackgroundColor(carbon ? 0xffe0e0e0 : 0xfff0f0f0);
            bar.setForeground(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }

        ImageView back = materialIcon(c, t, "arrow_left", 20);
        back.setColorFilter(carbon ? t.colors.onSurface : t.colors.onSurfaceVariant);
        bar.addView(back, lpLocal(c, apple ? 32 : 40, -1));

        TextView title = text(c, t, value, apple ? 17 : carbon ? 16 : m3 ? 22 : 20,
                t.colors.onSurface);
        title.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
        title.setGravity(apple ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1);
        bar.addView(title, titleParams);

        ImageView actions = materialIcon(c, t, "more_vertical", 20);
        actions.setColorFilter(t.colors.onSurfaceVariant);
        bar.addView(actions, lpLocal(c, apple ? 32 : 36, -1));
        return bar;
    }

    private static View createSourceBottomAppBar(Context c, DesignTokens t) {
        boolean m2 = "Material 2".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        int height = m3 ? 80 : apple ? 50 : carbon || fluent || ant ? 48 : 56;
        int fill = carbon ? 0xfff4f4f4 : ant ? Color.WHITE : t.colors.surface;
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER);
        bar.setBackgroundColor(fill);
        bar.setMinimumHeight(dp(c, height));
        if (m2) bar.setElevation(dp(c, 4));
        int[] icons = {R.drawable.ic_mtrl_home, R.drawable.ic_mtrl_search,
                R.drawable.ic_mtrl_add, R.drawable.ic_mtrl_more_vertical};
        for (int i = 0; i < icons.length; i++) {
            FrameLayout cell = new FrameLayout(c);
            ImageView icon = new ImageView(c);
            icon.setImageResource(icons[i]);
            boolean selected = i == 0;
            icon.setColorFilter(selected ? t.colors.primary : t.colors.onSurfaceVariant);
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(c, 24), dp(c, 24),
                    Gravity.CENTER);
            cell.addView(icon, ip);
            if (m3 && selected) {
                cell.setBackground(rounded(c, t.colors.primaryContainer, 20, 0, 0));
            } else if (carbon && selected) {
                cell.setBackgroundColor(0xffe0e0e0);
            }
            bar.addView(cell, new LinearLayout.LayoutParams(0, dp(c, height), 1));
        }
        if (apple || ant) {
            View divider = new View(c);
            divider.setBackgroundColor(apple ? 0xffc6c6c8 : 0xfff0f0f0);
            // The component preview is only the navigation bar surface; the line
            // stays as a top-edge cue without changing the tap targets.
            bar.setBackground(rounded(c, fill, 0, 0, 0));
        }
        return bar;
    }

    private static View createSourceBottomNavigation(Context c, DesignTokens t) {
        boolean m2 = "Material 2".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        int height = m3 ? 80 : apple ? 49 : carbon || fluent ? 56 : ant ? 56 : 56;
        int iconSize = carbon || fluent || ant ? 20 : 24;
        LinearLayout nav = new LinearLayout(c);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(ant ? Color.WHITE : t.colors.surface);
        nav.setMinimumHeight(dp(c, height));
        if (m2) nav.setElevation(dp(c, 8));
        if (ant || apple) {
            nav.setBackground(rounded(c, ant ? Color.WHITE : t.colors.surface, 0,
                    ant ? 0xfff0f0f0 : 0xffc6c6c8, 1));
        }

        String[] labels = {"Home", "Search", "Profile"};
        String[] names = {"home", "search", "profile"};
        for (int i = 0; i < labels.length; i++) {
            boolean selected = i == 0;
            LinearLayout item = new LinearLayout(c);
            item.setGravity(Gravity.CENTER);
            item.setOrientation(LinearLayout.VERTICAL);
            if (m3 && selected) {
                item.setBackground(rounded(c, t.colors.primaryContainer, 18, 0, 0));
            } else if (ant && selected) {
                item.setBackground(rounded(c, 0xffe6f4ff, 6, 0, 0));
            } else if (carbon && selected) {
                item.setBackgroundColor(0xffe0e0e0);
            }
            ImageView icon = materialIcon(c, t, names[i], iconSize);
            icon.setColorFilter(selected ? t.colors.primary : t.colors.onSurfaceVariant);
            item.addView(icon, new LinearLayout.LayoutParams(-1, dp(c, 24)));
            if (m2 || m3 || apple || fluent || ant) {
                TextView label = text(c, t, labels[i], apple ? 10 : 11,
                        selected ? t.colors.primary : t.colors.onSurfaceVariant);
                label.setGravity(Gravity.CENTER);
                item.addView(label, new LinearLayout.LayoutParams(-1, dp(c, 18)));
            }
            nav.addView(item, new LinearLayout.LayoutParams(0, dp(c, height), 1));
        }
        return nav;
    }

    private static View createSourceNavigationRail(Context c, DesignTokens t) {
        boolean m2 = "Material 2".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        int width = m3 ? 80 : m2 ? 72 : fluent ? 56 : carbon ? 48 : ant ? 64 : 72;
        LinearLayout rail = new LinearLayout(c);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        rail.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 8));
        rail.setBackgroundColor(carbon ? 0xfff4f4f4 : ant ? Color.WHITE : t.colors.surface);
        rail.setMinimumWidth(dp(c, width));
        String[] names = {"home", "search", "grid", "profile"};
        String[] labels = {"Home", "Search", "Files", "Profile"};
        for (int i = 0; i < names.length; i++) {
            boolean selected = i == 0;
            LinearLayout item = new LinearLayout(c);
            item.setGravity(Gravity.CENTER);
            item.setOrientation(LinearLayout.VERTICAL);
            if (m3 && selected) {
                item.setBackground(rounded(c, t.colors.primaryContainer, 18, 0, 0));
            } else if (ant && selected) {
                item.setBackground(rounded(c, 0xffe6f4ff, 6, 0, 0));
            } else if (apple && selected) {
                item.setBackground(rounded(c, 0x2677aaff, 10, 0, 0));
            } else if (carbon && selected) {
                item.setBackground(rounded(c, 0xffe0e0e0, 0, 0xff0f62fe, 2));
            }
            ImageView icon = materialIcon(c, t, names[i], 22);
            icon.setColorFilter(selected ? t.colors.primary : t.colors.onSurfaceVariant);
            item.addView(icon, new LinearLayout.LayoutParams(-1, dp(c, 28)));
            TextView label = text(c, t, labels[i], 10,
                    selected ? t.colors.primary : t.colors.onSurfaceVariant);
            label.setGravity(Gravity.CENTER);
            item.addView(label, new LinearLayout.LayoutParams(-1, dp(c, 18)));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(c, width - 8), dp(c, 56));
            params.bottomMargin = dp(c, 4);
            rail.addView(item, params);
        }
        return rail;
    }

    private static View createSourceAccordion(Context c, DesignTokens t, String value, String variant) {
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        int headerHeight = apple ? 44 : fluent ? 32 : carbon ? 48 : ant ? 40 : 48;
        int radius = ant ? 6 : apple || carbon || fluent ? 0 : t.shapeScale.medium;
        int stroke = ant ? (t.darkMode ? 0xff424242 : 0xffd9d9d9)
                : carbon ? 0xffe0e0e0 : t.colors.outline;
        LinearLayout accordion = new LinearLayout(c);
        accordion.setOrientation(LinearLayout.VERTICAL);
        accordion.setBackground(rounded(c, t.colors.surface, radius,
                apple || fluent ? 0 : stroke, apple || fluent ? 0 : 1));
        LinearLayout header = new LinearLayout(c);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(c, carbon ? 16 : 12), 0, dp(c, 12), 0);
        TextView title = text(c, t, value, apple ? 17 : 14, t.colors.onSurface);
        title.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
        header.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
        ImageView icon = materialIcon(c, t, "arrow_down", 18);
        header.addView(icon, lpLocal(c, 24, 24));
        accordion.addView(header, new LinearLayout.LayoutParams(-1, dp(c, headerHeight)));

        TextView body = text(c, t, "Supporting information and additional details.", 13,
                t.colors.onSurfaceVariant);
        body.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 14));
        body.setVisibility("Expanded".equals(variant) ? View.VISIBLE : View.GONE);
        accordion.addView(body);
        if (carbon || fluent) {
            View divider = new View(c);
            divider.setBackgroundColor(stroke);
            accordion.addView(divider, lpLocal(c, -1, 1));
        }
        header.setClickable(true);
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
            icon.setImageResource(resolveIconResource(c, show ? "arrow_up" : "arrow_down"));
        });
        return accordion;
    }

    private static View createSourceButton(Context c, DesignTokens t, String value,
            String variant, boolean iconOnly, boolean floating) {
        if ("Material 3".equals(t.source)) {
            return createMaterial3Button(c, t, value, floating ? "Filled" : variant,
                    iconOnly, floating ? 56 : (iconOnly ? 48 : 0));
        }

        boolean m2 = "Material 2".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);

        int visualHeight = floating ? 56 : m2 ? 36 : apple ? 44
                : fluent || ant ? 32 : 48;
        int targetHeight = floating ? 56 : Math.max(t.minimumTouchTarget, visualHeight);
        int visualWidth = floating ? 56 : iconOnly
                ? (carbon ? 48 : apple ? 44 : m2 ? 48 : fluent || ant ? 32 : 48)
                : (carbon ? 64 : ant ? 64 : 72);
        int radius = floating ? 999 : m2 ? 4 : apple ? 11 : fluent ? 4
                : carbon ? 0 : ant ? 6 : t.shapeScale.large;

        int fill = t.colors.primary;
        int labelColor = t.colors.onPrimary;
        int stroke = 0;
        int elevation = 0;
        int strokeWidth = 0;

        if (m2) {
            if ("Outlined".equals(variant)) {
                fill = Color.WHITE;
                labelColor = t.colors.primary;
                stroke = t.colors.primary;
                strokeWidth = 1;
            } else if ("Text".equals(variant)) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.primary;
            } else if (floating) {
                fill = t.colors.secondary;
                labelColor = t.colors.onSecondary;
                elevation = 6;
            } else {
                elevation = 2;
            }
        } else if (apple) {
            if ("Gray".equals(variant)) {
                fill = t.darkMode ? 0xff3a3a3c : 0xffe5e5ea;
                labelColor = t.colors.onSurface;
            } else if ("Tinted".equals(variant)) {
                fill = t.darkMode ? 0x333a9cff : 0x2677aaff;
                labelColor = t.colors.primary;
            } else if ("Plain".equals(variant)) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.primary;
            }
        } else if (fluent) {
            if ("Secondary".equals(variant)) {
                fill = t.darkMode ? 0xff3d3d3d : 0xfff0f0f0;
                labelColor = t.colors.onSurface;
                stroke = t.darkMode ? 0xff666666 : 0xffd1d1d1;
                strokeWidth = 1;
            } else if ("Subtle".equals(variant)) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.onSurface;
            } else if ("Transparent".equals(variant)) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.onSurface;
            }
        } else if (carbon) {
            if ("Secondary".equals(variant)) {
                fill = t.darkMode ? 0xffc6c6c6 : 0xff393939;
                labelColor = t.darkMode ? 0xff161616 : 0xffffffff;
            } else if ("Tertiary".equals(variant)) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.primary;
                stroke = t.colors.primary;
                strokeWidth = 1;
            } else if ("Ghost".equals(variant)) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.primary;
            } else if ("Danger".equals(variant)) {
                fill = t.darkMode ? 0xffda1e28 : 0xffda1e28;
                labelColor = Color.WHITE;
            }
        } else if (ant) {
            if ("Default".equals(variant) || "Dashed".equals(variant)) {
                fill = Color.WHITE;
                labelColor = t.colors.onSurface;
                stroke = t.darkMode ? 0xff424242 : 0xffd9d9d9;
                strokeWidth = 1;
            } else if ("Text".equals(variant)) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.onSurface;
            } else if ("Link".equals(variant)) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.primary;
            }
        }

        if (floating && !apple && !fluent && !carbon && !ant && !m2) {
            fill = t.colors.primary;
            labelColor = t.colors.onPrimary;
        }

        if (iconOnly && !floating) {
            // Each family has a native icon-button surface: Carbon is square,
            // Ant/Fluent use compact rounded rectangles, iOS uses a circular hit area.
            if (m2 || apple) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.primary;
                stroke = 0;
                strokeWidth = 0;
            } else if (fluent || ant) {
                if ("Subtle".equals(variant) || "Transparent".equals(variant)) {
                    fill = Color.TRANSPARENT;
                    labelColor = t.colors.onSurface;
                }
            } else if (carbon) {
                fill = Color.TRANSPARENT;
                labelColor = t.colors.primary;
                stroke = 0;
                strokeWidth = 0;
            }
        }

        if (ant && "Dashed".equals(variant) && !iconOnly && !floating) {
            TextView dashed = text(c, t, value, 14, labelColor);
            dashed.setGravity(Gravity.CENTER);
            dashed.setPadding(dp(c, 15), 0, dp(c, 15), 0);
            dashed.setMinWidth(dp(c, visualWidth));
            dashed.setMinHeight(dp(c, visualHeight));
            dashed.setBackground(new DashedBorderDrawable(Color.WHITE,
                    t.darkMode ? 0xff424242 : 0xffd9d9d9, dp(c, radius),
                    dp(c, 1), dp(c, 4), dp(c, 4)));
            dashed.setClickable(true);
            dashed.setFocusable(true);
            View target = wrapTouchTarget(c, dashed, targetHeight);
            return target;
        }

        MaterialButton button = new MaterialButton(c);
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setMinHeight(dp(c, visualHeight));
        button.setMinWidth(dp(c, visualWidth));
        button.setCornerRadius(dp(c, radius));
        button.setBackgroundTintList(ColorStateList.valueOf(fill));
        button.setTextColor(labelColor);
        button.setStrokeColor(ColorStateList.valueOf(stroke == 0 ? Color.TRANSPARENT : stroke));
        button.setStrokeWidth(dp(c, strokeWidth));
        button.setRippleColor(ColorStateList.valueOf(0x22000000));
        button.setElevation(dp(c, elevation));
        button.setPadding(dp(c, carbon ? 16 : 12), 0, dp(c, carbon ? 16 : 12), 0);
        button.setTextSize(m2 || apple ? 14 : 14);
        button.setAllCaps(m2);
        button.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
        button.setGravity(carbon ? Gravity.CENTER_VERTICAL | Gravity.START : Gravity.CENTER);

        if (iconOnly || floating) {
            button.setText("");
            button.setIconResource(resolveIconResource(c, value == null || value.isEmpty() ? "add" : value));
            button.setIconTint(ColorStateList.valueOf(labelColor));
            button.setIconSize(dp(c, floating ? 24 : (carbon ? 20 : 20)));
            button.setIconPadding(0);
        } else {
            button.setText(value);
        }

        if (floating && apple) {
            button.setCornerRadius(dp(c, 28));
            button.setElevation(0f);
        }
        if (floating && fluent) {
            button.setCornerRadius(dp(c, 28));
            button.setElevation(dp(c, 4));
        }
        if (floating && carbon) {
            button.setCornerRadius(0);
            button.setElevation(0f);
        }
        if (floating && ant) {
            button.setCornerRadius(dp(c, 28));
            button.setElevation(dp(c, 2));
        }
        if (apple) {
            button.setTextSize(17);
            button.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
        } else if (carbon) {
            button.setTextSize(14);
            button.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
            button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        } else if (fluent || ant) {
            button.setTextSize(14);
        }

        if (floating) return button;
        return wrapTouchTarget(c, button, targetHeight);
    }

    private static View wrapTouchTarget(Context c, View control, int minimumHeightDp) {
        FrameLayout target = new FrameLayout(c);
        target.setMinimumHeight(dp(c, minimumHeightDp));
        target.setMinimumWidth(dp(c, Math.max(0, control.getMinimumWidth()
                / Math.max(1, (int) c.getResources().getDisplayMetrics().density))));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                control.getMinimumHeight() > 0 ? control.getMinimumHeight()
                        : ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        target.addView(control, params);
        target.setClickable(true);
        target.setOnClickListener(v -> control.performClick());
        target.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return target;
    }

    private static View createSourceTextField(Context c, DesignTokens t, String type,
            String value, String variant) {
        boolean multiLine = "Text Area".equals(type);
        boolean picker = "Dropdown".equals(type) || "Select".equals(type)
                || "Combobox".equals(type);
        boolean m3 = "Material 3".equals(t.source);
        if (m3) {
            TextInputLayout layout = new TextInputLayout(c);
            boolean filled = "Filled".equals(variant) || "Fluid".equals(variant);
            layout.setBoxBackgroundMode(filled ? TextInputLayout.BOX_BACKGROUND_FILLED
                    : TextInputLayout.BOX_BACKGROUND_OUTLINE);
            layout.setHint(value == null ? "" : value);
            layout.setBoxStrokeColor(t.colors.outline);
            layout.setBoxStrokeWidth(dp(c, 1));
            layout.setBoxStrokeWidthFocused(dp(c, 2));
            layout.setBoxBackgroundColor(filled ? t.colors.surfaceVariant : t.colors.surface);
            float corner = dp(c, 4);
            layout.setBoxCornerRadii(corner, corner, filled ? 0f : corner, filled ? 0f : corner);
            TextInputEditText input = new TextInputEditText(c);
            input.setTextSize(14);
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
            if (picker) {
                layout.setEndIconMode(TextInputLayout.END_ICON_CUSTOM);
                layout.setEndIconDrawable(R.drawable.ic_mtrl_arrow_down);
                layout.setEndIconTintList(ColorStateList.valueOf(t.colors.onSurfaceVariant));
                input.setFocusable(false);
                input.setClickable(true);
                Runnable showOptions = () -> showPreviewOptions(c, input, value);
                layout.setEndIconOnClickListener(v -> showOptions.run());
                input.setOnClickListener(v -> showOptions.run());
            }
            layout.addView(input, new LinearLayout.LayoutParams(-1, -2));
            return layout;
        }

        LinearLayout field = new LinearLayout(c);
        field.setOrientation(LinearLayout.HORIZONTAL);
        field.setGravity(multiLine ? Gravity.TOP : Gravity.CENTER_VERTICAL);
        field.setPadding(dp(c, t.source.equals("IBM Carbon") ? 16 : 12),
                dp(c, multiLine ? 8 : 0),
                dp(c, t.source.equals("IBM Carbon") ? 16 : 12),
                dp(c, multiLine ? 8 : 0));

        int visualHeight = multiLine ? (t.source.equals("IBM Carbon") ? 96 : 104)
                : "Material 2".equals(t.source) ? 56
                : "Apple HIG · iOS 18".equals(t.source) ? 44
                : "IBM Carbon".equals(t.source) ? ("Fluid".equals(variant) ? 48 : 40)
                : "Microsoft Fluent 2".equals(t.source) || "Ant Design".equals(t.source) ? 32
                : t.controlHeight;
        field.setMinimumHeight(dp(c, visualHeight));

        boolean carbon = "IBM Carbon".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        boolean filled = "Filled".equals(variant) || "Fluid".equals(variant);
        boolean underline = "Underlined".equals(variant) || "Underline".equals(variant);
        boolean borderless = "Borderless".equals(variant);
        int fill;
        int radius;
        int border;
        int borderWidth;

        if (carbon) {
            fill = filled ? 0xfff4f4f4 : Color.WHITE;
            radius = 0;
            border = t.darkMode ? 0xff6f6f6f : 0xff8d8d8d;
            borderWidth = 1;
            underline = true;
        } else if (apple) {
            fill = "Plain".equals(variant) ? Color.TRANSPARENT
                    : (t.darkMode ? 0xff2c2c2e : 0xffe5e5ea);
            radius = "Underlined".equals(variant) ? 0 : 10;
            border = 0;
            borderWidth = 0;
        } else if (fluent) {
            fill = filled ? (t.darkMode ? 0xff292929 : 0xfff0f0f0)
                    : (t.darkMode ? 0xff1c1c1c : Color.WHITE);
            radius = 4;
            border = t.darkMode ? 0xff666666 : 0xff8a8886;
            borderWidth = 1;
        } else if (ant) {
            fill = filled ? (t.darkMode ? 0xff303030 : 0xfff5f5f5)
                    : (t.darkMode ? 0xff141414 : Color.WHITE);
            radius = 6;
            border = t.darkMode ? 0xff424242 : 0xffd9d9d9;
            borderWidth = 1;
        } else { // Material 2
            fill = filled ? (t.darkMode ? 0xff2d2d2d : 0xfff5f5f5)
                    : (t.darkMode ? 0xff121212 : Color.WHITE);
            radius = 4;
            border = t.darkMode ? 0xffb3b3b3 : 0xff757575;
            borderWidth = 1;
        }

        if (!carbon && !apple && !fluent && !ant && !m2) {
            radius = t.shapeScale.medium;
        }

        if (underline || carbon) {
            field.setBackground(new BottomBorderDrawable(fill, border, dp(c, borderWidth)));
        } else if (borderless || (apple && "Plain".equals(variant))) {
            field.setBackgroundColor(fill);
        } else {
            field.setBackground(rounded(c, fill, radius, border, borderWidth));
        }

        if ("Search Field".equals(type)) {
            ImageView search = materialIcon(c, t, "search", 18);
            search.setColorFilter(t.colors.onSurfaceVariant);
            field.addView(search, lpLocal(c, 24, multiLine ? 32 : visualHeight));
        }

        EditText input = editText(c, value, t);
        input.setTextSize(apple ? 17 : 14);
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
            final boolean underlineField = underline;
            final boolean carbonField = carbon;
            final boolean appleField = apple;
            final boolean antField = ant;
            final int fieldFill = fill;
            final int fieldRadius = radius;
            final int fieldBorder = border;
            input.setOnFocusChangeListener((view, focused) -> {
                int focusColor = t.colors.primary;
                if (carbonField || underlineField) {
                    field.setBackground(new BottomBorderDrawable(fieldFill,
                            focused ? focusColor : fieldBorder, dp(c, focused ? 2 : 1)));
                } else if (appleField) {
                    field.setBackground(rounded(c, fieldFill, fieldRadius,
                            focused ? focusColor : 0, focused ? 1 : 0));
                } else if (antField) {
                    field.setBackground(rounded(c, fieldFill, fieldRadius,
                            focused ? focusColor : fieldBorder, focused ? 2 : 1));
                    field.setElevation(dp(c, focused ? 1 : 0));
                } else {
                    field.setBackground(rounded(c, fieldFill, fieldRadius,
                            focused ? focusColor : fieldBorder, focused ? 2 : 1));
                }
            });
        }
        field.addView(input, new LinearLayout.LayoutParams(0,
                multiLine ? -2 : -1, 1));

        if (picker) {
            ImageView arrow = materialIcon(c, t, "arrow_down", 18);
            field.addView(arrow, lpLocal(c, 24, multiLine ? 32 : visualHeight));
            field.setClickable(true);
            field.setOnClickListener(v -> showPreviewOptions(c, input, value));
        }
        return field;
    }

    private static void showPreviewOptions(Context c, EditText input, String title) {
        PopupMenu menu = new PopupMenu(c, input);
        menu.getMenu().add("Option 1").setOnMenuItemClickListener(item -> {
            input.setText(item.getTitle());
            return true;
        });
        menu.getMenu().add("Option 2").setOnMenuItemClickListener(item -> {
            input.setText(item.getTitle());
            return true;
        });
        menu.getMenu().add("Option 3").setOnMenuItemClickListener(item -> {
            input.setText(item.getTitle());
            return true;
        });
        menu.show();
    }

    private static View createSourceCard(Context c, DesignTokens t, String value, String variant) {
        boolean m2 = "Material 2".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);

        int radius = m2 ? 4 : m3 ? 12 : apple ? 12 : fluent ? 8 : carbon ? 0 : ant ? 8 : t.shapeScale.large;
        int padding = carbon ? 16 : ant ? 24 : apple ? 16 : 16;
        int fill = t.colors.surface;
        int stroke = 0;
        int strokeWidth = 0;
        int elevation = 0;

        if (m2) {
            elevation = "Outlined".equals(variant) ? 0 : 2;
            if ("Outlined".equals(variant)) {
                stroke = t.colors.outline;
                strokeWidth = 1;
            }
        } else if (m3) {
            fill = "Filled".equals(variant) ? t.colors.surfaceVariant : t.colors.surface;
            if ("Outlined".equals(variant)) {
                stroke = t.colors.outline;
                strokeWidth = 1;
            }
            if ("Elevated".equals(variant)) elevation = 1;
        } else if (apple) {
            fill = "Plain".equals(variant) ? Color.TRANSPARENT : t.colors.surfaceContainer;
        } else if (fluent) {
            fill = "Filled".equals(variant) ? t.colors.surfaceVariant : t.colors.surface;
            if ("Outline".equals(variant)) {
                stroke = t.colors.outline;
                strokeWidth = 1;
            }
            if ("Elevated".equals(variant)) elevation = 2;
        } else if (carbon) {
            fill = "Filled".equals(variant) ? 0xffe0e0e0 : 0xfff4f4f4;
            stroke = 0xffe0e0e0;
            strokeWidth = 1;
        } else if (ant) {
            fill = Color.WHITE;
            stroke = "Bordered".equals(variant) ? 0xfff0f0f0 : 0xfff0f0f0;
            strokeWidth = 1;
            if ("Hoverable".equals(variant)) elevation = 2;
        }

        if (m3 || m2 || fluent || ant) {
            MaterialCardView card = new MaterialCardView(c);
            card.setCardBackgroundColor(fill);
            card.setRadius(dp(c, radius));
            card.setStrokeColor(ColorStateList.valueOf(stroke == 0 ? Color.TRANSPARENT : stroke));
            card.setStrokeWidth(dp(c, strokeWidth));
            card.setCardElevation(dp(c, elevation));
            card.setUseCompatPadding(elevation > 0);
            card.setContentPadding(dp(c, padding), dp(c, padding),
                    dp(c, padding), dp(c, padding));
            LinearLayout content = createCardContent(c, t, value, padding);
            card.addView(content);
            return card;
        }

        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(c, padding), dp(c, padding), dp(c, padding), dp(c, padding));
        card.setBackground(rounded(c, fill, radius, stroke, strokeWidth));
        if (elevation > 0) card.setElevation(dp(c, elevation));
        if ("Clickable".equals(variant) || "Inset".equals(variant)) {
            card.setClickable(true);
            card.setFocusable(true);
        }
        LinearLayout content = createCardContent(c, t, value, padding);
        while (content.getChildCount() > 0) {
            View child = content.getChildAt(0);
            content.removeViewAt(0);
            card.addView(child);
        }
        return card;
    }

    private static LinearLayout createCardContent(Context c, DesignTokens t,
            String value, int padding) {
        LinearLayout content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        TextView heading = text(c, t, value, t.bodyTextSize, t.colors.onSurface);
        heading.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
        content.addView(heading, new LinearLayout.LayoutParams(-1, dp(c, 26)));
        content.addView(text(c, t, "Supporting content", t.bodyTextSize,
                t.colors.onSurfaceVariant), new LinearLayout.LayoutParams(-1, dp(c, 24)));
        return content;
    }

    private static View createSourceListItem(Context c, DesignTokens t, String value, String variant) {
        boolean m2 = "Material 2".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);

        boolean oneLine = "One line".equals(variant) || "Single line".equals(variant);
        boolean threeLines = "Three lines".equals(variant)
                || "Meta".equals(variant) || "Actions".equals(variant);
        int rowHeight = oneLine ? (carbon ? 48 : apple ? 44 : fluent ? 48 : ant ? 46 : 56)
                : threeLines ? (carbon ? 80 : apple ? 68 : fluent ? 72 : ant ? 72 : 88)
                : (carbon ? 64 : apple ? 56 : fluent ? 64 : ant ? 60 : 72);
        int horizontal = carbon ? 16 : apple ? 16 : fluent ? 12 : ant ? 16 : 16;

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(c, horizontal), 0, dp(c, horizontal), 0);
        row.setMinimumHeight(dp(c, rowHeight));

        if (m2 || m3 || apple || ant) {
            ImageView leading = materialIcon(c, t, "profile", apple || ant ? 32 : 40);
            LinearLayout.LayoutParams leadingParams = lpLocal(c, apple || ant ? 32 : 40,
                    apple || ant ? 32 : 40);
            leadingParams.rightMargin = dp(c, 12);
            row.addView(leading, leadingParams);
        } else if (fluent) {
            ImageView leading = materialIcon(c, t, "profile", 32);
            LinearLayout.LayoutParams leadingParams = lpLocal(c, 32, 32);
            leadingParams.rightMargin = dp(c, 12);
            row.addView(leading, leadingParams);
        } else if (carbon) {
            ImageView leading = materialIcon(c, t, "article", 20);
            LinearLayout.LayoutParams leadingParams = lpLocal(c, 20, 20);
            leadingParams.rightMargin = dp(c, 16);
            row.addView(leading, leadingParams);
        }

        LinearLayout copy = new LinearLayout(c);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.addView(text(c, t, value, apple ? 17 : 14, t.colors.onSurface));
        if (!oneLine) {
            copy.addView(text(c, t, "Supporting text", apple ? 13 : 12, t.colors.onSurfaceVariant));
        }
        if (threeLines) {
            copy.addView(text(c, t, "Additional metadata", 11, t.colors.onSurfaceVariant));
        }
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));

        if (apple || ant || m2 || m3) {
            row.addView(materialIcon(c, t, "chevron_right_24", 18), lpLocal(c, 20, 20));
        } else if (fluent || "Actions".equals(variant)) {
            row.addView(materialIcon(c, t, "more_vertical", 18), lpLocal(c, 24, 24));
        }

        if (carbon) {
            View divider = new View(c);
            divider.setBackgroundColor(0xffe0e0e0);
            LinearLayout wrap = new LinearLayout(c);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.addView(row, new LinearLayout.LayoutParams(-1, dp(c, rowHeight)));
            wrap.addView(divider, lpLocal(c, -1, 1));
            return wrap;
        }
        if (apple || ant) {
            row.setBackgroundColor(t.colors.surface);
            View separator = new View(c);
            separator.setBackgroundColor(apple ? 0xffc6c6c8 : 0xfff0f0f0);
            LinearLayout wrap = new LinearLayout(c);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.addView(row, new LinearLayout.LayoutParams(-1, dp(c, rowHeight)));
            wrap.addView(separator, lpLocal(c, -1, 1));
            return wrap;
        }

        if ("Selectable".equals(variant)) {
            row.setBackground(rounded(c, Color.TRANSPARENT, m3 ? 12 : 4, 0, 0));
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(v -> row.setBackground(rounded(c,
                    t.colors.primaryContainer, m3 ? 12 : 4, 0, 0)));
        }
        return row;
    }

    private static View createSourceChip(Context c, DesignTokens t, String value, String variant) {
        boolean m3 = "Material 3".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);

        boolean removable = "Input".equals(variant) || "Closable".equals(variant);
        boolean selectable = "Filter".equals(variant) || "Choice".equals(variant)
                || "Selection".equals(variant) || "Checkable".equals(variant)
                || "Action".equals(variant);
        if (m3) {
            com.google.android.material.chip.Chip chip = new com.google.android.material.chip.Chip(c);
            chip.setText(value);
            chip.setTextSize(13);
            chip.setCheckable(selectable);
            chip.setClickable(true);
            chip.setCloseIconVisible(removable);
            if (removable) chip.setCloseIconResource(R.drawable.ic_mtrl_close);
            chip.setChipBackgroundColor(ColorStateList.valueOf(t.colors.surfaceVariant));
            chip.setChipStrokeColor(ColorStateList.valueOf(t.colors.outline));
            chip.setChipStrokeWidth(dp(c, 1));
            chip.setChipCornerRadius(dp(c, 8));
            chip.setTextColor(t.colors.onSurface);
            chip.setMinHeight(dp(c, 32));
            chip.setOnCloseIconClickListener(v -> chip.setVisibility(View.GONE));
            return chip;
        }

        int height = ant || fluent ? 24 : carbon ? 24 : apple ? 32 : 32;
        int radius = ant ? 2 : carbon ? 12 : apple ? 16 : fluent ? 4 : m2 ? 8 : 8;
        int horizontal = ant ? 7 : carbon ? 8 : apple ? 12 : fluent ? 8 : 12;
        int fill = ant ? 0xfffafafa : carbon ? 0xffe0e0e0
                : apple ? 0xffe5e5ea : fluent ? 0xfff0f0f0
                : m2 ? 0xfff5f5f5 : t.colors.surfaceVariant;
        int stroke = ant ? 0xffd9d9d9 : (carbon ? 0 : t.colors.outline);
        int textColor = ant || carbon || fluent ? t.colors.onSurface : t.colors.onSurface;

        LinearLayout chip = new LinearLayout(c);
        chip.setGravity(Gravity.CENTER);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setPadding(dp(c, horizontal), 0, dp(c, horizontal), 0);
        chip.setMinimumHeight(dp(c, height));
        chip.setBackground(rounded(c, fill, radius, stroke, stroke == 0 ? 0 : 1));
        chip.setTag(false);
        chip.setContentDescription(value);
        TextView label = text(c, t, value, ant || fluent || carbon ? 12 : 13, textColor);
        chip.addView(label);
        if (removable) {
            ImageView close = materialIcon(c, t, "close", 12);
            LinearLayout.LayoutParams cp = lpLocal(c, 14, 14);
            cp.leftMargin = dp(c, 4);
            chip.addView(close, cp);
        } else if (selectable) {
            ImageView check = materialIcon(c, t, "check", 14);
            check.setVisibility(View.GONE);
            LinearLayout.LayoutParams cp = lpLocal(c, 14, 14);
            cp.leftMargin = dp(c, 4);
            chip.addView(check, cp);
        }
        if (selectable || removable) {
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setOnClickListener(v -> {
                if (removable) {
                    chip.setVisibility(View.GONE);
                    return;
                }
                boolean selected = !Boolean.TRUE.equals(chip.getTag());
                chip.setTag(selected);
                int activeFill = apple ? t.colors.primary
                        : carbon ? 0xffd0e2ff : fluent || ant ? t.colors.primaryContainer : t.colors.primaryContainer;
                int activeText = apple || carbon ? Color.WHITE
                        : fluent || ant ? t.colors.onPrimaryContainer : t.colors.onPrimaryContainer;
                label.setTextColor(selected ? activeText : textColor);
                if (chip.getChildCount() > 1) chip.getChildAt(1).setVisibility(selected
                        ? View.VISIBLE : View.GONE);
                chip.setBackground(rounded(c, selected ? activeFill : fill,
                        radius, selected ? 0 : stroke, selected ? 0 : (stroke == 0 ? 0 : 1)));
            });
        }
        return chip;
    }

    private static LinearLayout.LayoutParams lpLocal(Context c, int width, int height) {
        return new LinearLayout.LayoutParams(width < 0 ? width : dp(c, width),
                height < 0 ? height : dp(c, height));
    }

    private static Typeface sourceTypeface(Context c, DesignTokens t, int style) {
        if ("IBM Carbon".equals(t.source)) {
            int fontId = (style & Typeface.BOLD) != 0
                    ? R.font.ibm_plex_sans_semibold : R.font.ibm_plex_sans_regular;
            try {
                return c.getResources().getFont(fontId);
            } catch (RuntimeException ignored) {
                // Keep Carbon previews usable if a downstream fork removes the optional font files.
            }
        }
        return Typeface.create(t.typographyScale.fontFamily, style);
    }

    private static TextView text(Context c, DesignTokens t, String value, int size, int color) {
        TextView view = new TextView(c);
        view.setText(value == null ? "" : value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(sourceTypeface(c, t, Typeface.NORMAL));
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
        input.setTypeface(sourceTypeface(c, t, Typeface.NORMAL));
        input.setPadding(dp(c, 2), 0, dp(c, 2), 0);
        input.setBackgroundColor(Color.TRANSPARENT);
        return input;
    }

    private static View createCheckbox(Context c, DesignTokens t, String labelText,
            boolean initiallyChecked) {
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);

        int size = carbon || ant ? 16 : apple ? 20 : 18;
        int radius = carbon ? 0 : apple ? 4 : m2 ? 2 : 2;
        int borderWidth = m2 ? 2 : 1;
        int offFill = carbon ? Color.TRANSPARENT
                : apple ? (t.darkMode ? 0xff2c2c2e : Color.WHITE)
                : t.darkMode ? t.colors.surfaceVariant : Color.WHITE;
        int offStroke = ant ? (t.darkMode ? 0xff595959 : 0xffd9d9d9)
                : fluent ? (t.darkMode ? 0xff8a8a8a : 0xff616161)
                : carbon ? t.colors.onSurfaceVariant
                : m2 ? 0xff757575 : t.colors.outline;
        int selectedFill = t.colors.primary;

        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setMinimumHeight(dp(c, t.minimumTouchTarget));

        FrameLayout box = new FrameLayout(c);
        box.setBackground(rounded(c, initiallyChecked ? selectedFill : offFill,
                radius, initiallyChecked ? selectedFill : offStroke, borderWidth));
        ImageView check = materialIcon(c, t, "check", size - 4);
        check.setColorFilter(Color.WHITE);
        check.setVisibility(initiallyChecked ? View.VISIBLE : View.GONE);
        box.addView(check, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        row.addView(box, new LinearLayout.LayoutParams(dp(c, size), dp(c, size)));

        TextView caption = text(c, t, labelText, apple ? 17 : 14, t.colors.onSurface);
        LinearLayout.LayoutParams captionParams = new LinearLayout.LayoutParams(0, -2, 1);
        captionParams.leftMargin = dp(c, carbon ? 8 : 10);
        row.addView(caption, captionParams);
        row.setTag(initiallyChecked);
        row.setContentDescription(labelText);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            boolean next = !Boolean.TRUE.equals(row.getTag());
            row.setTag(next);
            box.setBackground(rounded(c, next ? selectedFill : offFill, radius,
                    next ? selectedFill : offStroke, borderWidth));
            check.setVisibility(next ? View.VISIBLE : View.GONE);
        });
        return row;
    }

    private static View createRadio(Context c, DesignTokens t, String labelText,
            boolean initiallyChecked) {
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        int size = carbon || ant || fluent ? 16 : apple ? 20 : 20;
        int dotSize = apple || m2 ? 10 : 8;
        int borderWidth = fluent || ant ? 1 : 2;
        int unselectedBorder = ant ? (t.darkMode ? 0xff595959 : 0xffd9d9d9)
                : fluent ? (t.darkMode ? 0xff8a8a8a : 0xff616161)
                : t.colors.outline;

        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setMinimumHeight(dp(c, t.minimumTouchTarget));
        FrameLayout ring = new FrameLayout(c);
        GradientDrawable ringShape = new GradientDrawable();
        ringShape.setShape(GradientDrawable.OVAL);
        ringShape.setColor(Color.TRANSPARENT);
        ringShape.setStroke(dp(c, borderWidth),
                initiallyChecked ? t.colors.primary : unselectedBorder);
        ring.setBackground(ringShape);
        View dot = new View(c);
        GradientDrawable dotShape = new GradientDrawable();
        dotShape.setShape(GradientDrawable.OVAL);
        dotShape.setColor(t.colors.primary);
        dot.setBackground(dotShape);
        dot.setVisibility(initiallyChecked ? View.VISIBLE : View.GONE);
        ring.addView(dot, new FrameLayout.LayoutParams(dp(c, dotSize),
                dp(c, dotSize), Gravity.CENTER));
        row.addView(ring, new LinearLayout.LayoutParams(dp(c, size), dp(c, size)));
        TextView caption = text(c, t, labelText, apple ? 17 : 14, t.colors.onSurface);
        LinearLayout.LayoutParams captionParams = new LinearLayout.LayoutParams(0, -2, 1);
        captionParams.leftMargin = dp(c, carbon ? 8 : 10);
        row.addView(caption, captionParams);
        row.setTag(initiallyChecked);
        row.setContentDescription(labelText);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            boolean next = !Boolean.TRUE.equals(row.getTag());
            row.setTag(next);
            ringShape.setStroke(dp(c, borderWidth), next ? t.colors.primary : unselectedBorder);
            dot.setVisibility(next ? View.VISIBLE : View.GONE);
        });
        return row;
    }

    private static View createSwitch(Context c, DesignTokens t, String labelText, boolean checked) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(c, t.minimumTouchTarget));
        TextView label = text(c, t, labelText, t.bodyTextSize, t.colors.onSurface);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));

        boolean m3 = "Material 3".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);

        if (m3) {
            MaterialSwitch control = new MaterialSwitch(c);
            int[][] states = new int[][] {
                    new int[] {android.R.attr.state_checked},
                    new int[] {}
            };
            control.setThumbTintList(new ColorStateList(states,
                    new int[] {t.colors.onPrimary, t.colors.outline}));
            control.setTrackTintList(new ColorStateList(states,
                    new int[] {t.colors.primary, t.colors.surfaceVariant}));
            control.setChecked(checked);
            control.setMinHeight(dp(c, t.minimumTouchTarget));
            row.addView(control, lpLocal(c, 56, t.minimumTouchTarget));
            return row;
        }

        int trackWidth = apple ? 51 : carbon ? 48 : ant ? 44 : fluent ? 40 : m2 ? 34 : 40;
        int trackHeight = apple ? 31 : carbon ? 24 : ant ? 22 : fluent ? 20 : m2 ? 14 : 20;
        int thumbSize = apple ? 27 : carbon ? 18 : ant ? 18 : fluent ? 12 : m2 ? 20 : 16;
        int inset = apple ? 2 : carbon ? 3 : ant ? 2 : fluent ? 4 : m2 ? 0 : 2;
        int trackRadius = m2 ? 7 : carbon ? 12 : trackHeight / 2;
        int thumbRadius = thumbSize / 2;
        int offTrack = apple ? (t.darkMode ? 0xff39393d : 0xffe5e5ea)
                : m2 ? 0x61000000
                : carbon ? 0xff8d8d8d
                : fluent ? (t.darkMode ? 0xff333333 : Color.WHITE)
                : ant ? (t.darkMode ? 0xff424242 : 0xffbfbfbf)
                : t.colors.surfaceVariant;
        int onTrack = apple ? 0xff34c759
                : m2 ? 0x8a6200ee
                : carbon ? 0xff24a148
                : t.colors.primary;
        int offThumb = apple || ant || fluent || carbon ? Color.WHITE
                : m2 ? 0xfffafafa : t.colors.surface;
        int onThumb = apple || ant || fluent || carbon ? Color.WHITE : t.colors.primary;

        FrameLayout target = new FrameLayout(c);
        target.setMinimumWidth(dp(c, Math.max(trackWidth, 44)));
        target.setMinimumHeight(dp(c, t.minimumTouchTarget));
        target.setFocusable(true);
        target.setClickable(true);
        target.setContentDescription(labelText);
        FrameLayout track = new FrameLayout(c);
        track.setBackground(rounded(c, checked ? onTrack : offTrack, trackRadius,
                (fluent && !checked) ? (t.darkMode ? 0xff8a8a8a : 0xff8a8886) : 0,
                (fluent && !checked) ? 1 : 0));
        target.addView(track, new FrameLayout.LayoutParams(dp(c, trackWidth),
                dp(c, trackHeight), Gravity.CENTER));

        View thumb = new View(c);
        thumb.setBackground(rounded(c, checked ? onThumb : offThumb, thumbRadius, 0, 0));
        thumb.setElevation(dp(c, (apple || ant) ? 1 : 0));
        FrameLayout.LayoutParams thumbParams = new FrameLayout.LayoutParams(
                dp(c, thumbSize), dp(c, thumbSize), Gravity.CENTER_VERTICAL | Gravity.START);
        thumbParams.leftMargin = dp(c, inset);
        track.addView(thumb, thumbParams);
        int travel = trackWidth - thumbSize - inset * 2;
        if (checked) thumb.setTranslationX(dp(c, travel));
        target.setTag(checked);

        final TextView state = carbon ? text(c, t, checked ? "On" : "Off", 12,
                t.colors.onSurfaceVariant) : null;
        if (state != null) {
            LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(dp(c, 28), -2);
            stateParams.leftMargin = dp(c, 8);
            row.addView(target);
            row.addView(state, stateParams);
        } else {
            row.addView(target);
        }

        View.OnClickListener toggle = v -> {
            boolean next = !Boolean.TRUE.equals(target.getTag());
            target.setTag(next);
            track.setBackground(rounded(c, next ? onTrack : offTrack, trackRadius,
                    (fluent && !next) ? (t.darkMode ? 0xff8a8a8a : 0xff8a8886) : 0,
                    (fluent && !next) ? 1 : 0));
            thumb.setBackground(rounded(c, next ? onThumb : offThumb, thumbRadius, 0, 0));
            thumb.animate().translationX(next ? dp(c, travel) : 0)
                    .setDuration(t.motionScale.standard)
                    .setInterpolator(t.motionScale.standardEasing).start();
            if (state != null) state.setText(next ? "On" : "Off");
        };
        target.setOnClickListener(toggle);
        row.setOnClickListener(v -> toggle.onClick(target));
        return row;
    }

    private static View createTabs(Context c, DesignTokens t, String componentType, String variant) {
        boolean segmented = "Segmented Control".equals(componentType)
                || "Segmented".equals(variant) || "Pill".equals(variant)
                || "Card".equals(variant) || "Contained".equals(variant);
        boolean apple = "Apple HIG · iOS 18".equals(t.source);
        boolean carbon = "IBM Carbon".equals(t.source);
        boolean ant = "Ant Design".equals(t.source);
        boolean m2 = "Material 2".equals(t.source);
        boolean m3 = "Material 3".equals(t.source);
        boolean fluent = "Microsoft Fluent 2".equals(t.source);
        int height = apple && segmented ? 32 : carbon ? 40 : fluent ? 40
                : ant ? 40 : 48;
        LinearLayout tabs = new LinearLayout(c);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER_VERTICAL);

        if (apple && segmented) {
            tabs.setPadding(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3));
            tabs.setBackground(rounded(c, t.darkMode ? 0xff2c2c2e : 0xffe5e5ea, 8, 0, 0));
        } else if (carbon && segmented) {
            tabs.setBackgroundColor(0xffe0e0e0);
        } else if (ant && segmented) {
            tabs.setPadding(dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2));
            tabs.setBackground(rounded(c, 0xfff5f5f5, 6, 0, 0));
        } else if (fluent && segmented) {
            tabs.setBackground(rounded(c, t.darkMode ? 0xff292929 : 0xfff0f0f0, 4, 0, 0));
        }

        String[] names = {"Overview", "Details", "Activity"};
        for (int i = 0; i < names.length; i++) {
            final int selected = i;
            LinearLayout segment = new LinearLayout(c);
            segment.setOrientation(LinearLayout.VERTICAL);
            segment.setGravity(Gravity.CENTER);
            TextView label = text(c, t, names[i], (apple ? 13 : 14),
                    i == 0 ? t.colors.primary : t.colors.onSurfaceVariant);
            label.setGravity(Gravity.CENTER);
            if (m2) label.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
            if (carbon || fluent) label.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
            if (ant) label.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    -1, segmented ? -1 : 0, segmented ? 0f : 1f);
            segment.addView(label, labelParams);
            View indicator = new View(c);
            if (!segmented) {
                indicator.setBackgroundColor(i == 0 ? t.colors.primary : Color.TRANSPARENT);
                segment.addView(indicator, lpLocal(c, -1, m2 ? 2 : 3));
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(c, height), 1);
            if (carbon) params.rightMargin = dp(c, 1);
            tabs.addView(segment, params);

            if (i == 0 && apple && segmented) {
                segment.setBackground(rounded(c, t.colors.surface, 6, 0, 0));
                segment.setElevation(dp(c, 1));
                label.setTextColor(t.colors.onSurface);
            } else if (i == 0 && ant && segmented) {
                segment.setBackground(rounded(c, t.colors.primary, 4, 0, 0));
                label.setTextColor(Color.WHITE);
            } else if (i == 0 && fluent && segmented) {
                segment.setBackground(rounded(c, t.colors.surface, 4, t.colors.outline, 1));
                label.setTextColor(t.colors.onSurface);
            } else if (i == 0 && carbon && segmented) {
                segment.setBackgroundColor(0xffffffff);
                label.setTextColor(t.colors.onSurface);
            }

            segment.setClickable(true);
            segment.setFocusable(true);
            segment.setOnClickListener(v -> {
                for (int j = 0; j < tabs.getChildCount(); j++) {
                    LinearLayout child = (LinearLayout) tabs.getChildAt(j);
                    TextView childLabel = (TextView) child.getChildAt(0);
                    boolean active = j == selected;
                    int activeColor = (apple && segmented) || (ant && segmented)
                            ? (apple ? t.colors.onSurface : Color.WHITE) : t.colors.primary;
                    childLabel.setTextColor(active ? activeColor : t.colors.onSurfaceVariant);
                    if (apple && segmented) {
                        child.setBackground(active ? rounded(c, t.colors.surface, 6, 0, 0) : null);
                        child.setElevation(active ? dp(c, 1) : 0);
                    } else if (ant && segmented) {
                        child.setBackground(active ? rounded(c, t.colors.primary, 4, 0, 0) : null);
                    } else if (fluent && segmented) {
                        child.setBackground(active ? rounded(c, t.colors.surface, 4, t.colors.outline, 1) : null);
                    } else if (carbon && segmented) {
                        child.setBackgroundColor(active ? Color.WHITE : 0xffe0e0e0);
                    } else if (!segmented || "Underline".equals(variant) || "Line".equals(variant)) {
                        child.setBackground(null);
                        if (child.getChildCount() > 1) {
                            child.getChildAt(1).setBackgroundColor(active
                                    ? t.colors.primary : Color.TRANSPARENT);
                        }
                    }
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
        return R.drawable.ic_mtrl_help;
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
        button.setMinHeight(dp(c, fixedSize > 0 ? fixedSize : 40));
        button.setMinWidth(dp(c, fixedSize > 0 ? fixedSize : 64));
        button.setCornerRadius(dp(c, fixedSize == 56 ? 28 : (fixedSize == 48 ? 24 : 20)));
        button.setTextSize(14);
        button.setTypeface(sourceTypeface(c, t, Typeface.BOLD));
        button.setAllCaps(false);
        if (iconOnly) {
            button.setText("");
            button.setIconResource(resolveIconResource(c, value == null || value.isEmpty() ? "add" : value));
            button.setIconTint(ColorStateList.valueOf("Filled".equals(variant)
                    ? t.colors.onPrimary : t.colors.primary));
            button.setIconSize(dp(c, 24));
        } else {
            button.setText(value);
        }

        int fill = t.colors.primary;
        int textColor = t.colors.onPrimary;
        int stroke = 0;
        int elevation = 0;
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
            elevation = 1;
        }
        button.setBackgroundTintList(ColorStateList.valueOf(fill));
        button.setTextColor(textColor);
        button.setStrokeColor(ColorStateList.valueOf(stroke == 0 ? Color.TRANSPARENT : stroke));
        button.setStrokeWidth(stroke == 0 ? 0 : dp(c, 1));
        button.setRippleColor(ColorStateList.valueOf(0x1f6750a4));
        button.setElevation(dp(c, elevation));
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
