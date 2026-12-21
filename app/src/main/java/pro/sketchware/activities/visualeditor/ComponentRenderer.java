package pro.sketchware.activities.visualeditor;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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

import com.matrix.prismal.PrismalFrameLayout;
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
        boolean darkMode = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        DesignTokens tokens = DesignTokens.forSource(source, darkMode);
        View component = createBase(context, tokens, type, value, variant);
        String sourceTreatment = isTreatmentSource(source) ? source : "None";
        if (!"None".equals(sourceTreatment)) {
            component = applyTreatment(context, component, sourceTreatment, blurTarget, tokens);
        }
        if (treatment != null && !"None".equals(treatment)
                && !treatment.equals(sourceTreatment)) {
            DesignTokens treatmentTokens = DesignTokens.forSource(treatment, darkMode);
            component = applyTreatment(context, component, treatment, blurTarget, treatmentTokens);
        }
        return component;
    }

    private static boolean isTreatmentSource(String source) {
        return "Liquid Glass".equals(source) || "Frosted Glass".equals(source)
                || "Neumorphism".equals(source) || "Skeuomorphism".equals(source)
                || "Flat Design".equals(source) || "Swiss Style".equals(source)
                || "Brutalism".equals(source) || "Minimalism".equals(source);
    }

    private static View createBase(Context c, DesignTokens t, String type,
            String value, String variant) {
        if ("Text".equals(type)) {
            TextView text = text(c, value, t.bodyTextSize, t.text);
            text.setPadding(dp(c, t.spacingScale.get(2)), dp(c, t.spacingScale.get(1)),
                    dp(c, t.spacingScale.get(2)), dp(c, t.spacingScale.get(1)));
            text.setLineSpacing(dp(c, t.typographyScale.bodyLineHeight - t.typographyScale.bodySize), 1f);
            return text;
        }
        if ("Button".equals(type)) {
            TextView button = text(c, value, t.bodyTextSize, t.onAccent);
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
            TextView button = text(c, value == null || value.isEmpty() ? "＋" : value, 22, t.accent);
            button.setGravity(Gravity.CENTER);
            button.setMinWidth(dp(c, t.minimumTouchTarget));
            button.setMinHeight(dp(c, t.minimumTouchTarget));
            button.setBackground(ripple(c, rounded(c,t.surfaceAlt, t.radiusLarge, t.outline, t.cornerStrokeWidth), 0x22000000));
            addPressMotion(button, t);
            return button;
        }
        if ("Floating Action Button".equals(type)) {
            TextView fab = text(c, value == null || value.isEmpty() ? "+" : value, 24, t.onAccent);
            fab.setGravity(Gravity.CENTER);
            fab.setMinWidth(dp(c, 56));
            fab.setMinHeight(dp(c, 56));
            fab.setBackground(ripple(c, rounded(c,t.accent, 28, 0, 0), 0x33ffffff));
            fab.setElevation(dp(c, Math.max(2f, t.elevation)));
            addPressMotion(fab, t);
            return fab;
        }
        if ("Text Field".equals(type) || "Search Field".equals(type) || "Dropdown".equals(type)) {
            LinearLayout field = new LinearLayout(c);
            field.setGravity(Gravity.CENTER_VERTICAL);
            field.setOrientation(LinearLayout.HORIZONTAL);
            field.setPadding(dp(c, t.spacingScale.get(3)), 0, dp(c, t.spacingScale.get(2)), 0);
            field.setMinimumHeight(dp(c, t.controlHeight + 4));
            int fill = "Filled".equals(variant) ? t.surfaceAlt : t.surface;
            int stroke = "Underlined".equals(variant) ? 0 : t.outline;
            field.setBackground(rounded(c,fill, t.radiusMedium, stroke, t.cornerStrokeWidth));
            if ("Search Field".equals(type)) {
                TextView searchIcon = text(c, "⌕", 20, t.secondaryText);
                searchIcon.setGravity(Gravity.CENTER);
                field.addView(searchIcon, new LinearLayout.LayoutParams(dp(c, 26), -1));
            }
            if ("Dropdown".equals(type)) {
                EditText input = editText(c, value, t);
                input.setFocusable(false);
                input.setClickable(false);
                field.addView(input, new LinearLayout.LayoutParams(0, -1, 1));
                TextView arrow = text(c, "⌄", 18, t.secondaryText);
                arrow.setGravity(Gravity.CENTER);
                field.addView(arrow, new LinearLayout.LayoutParams(dp(c, 24), -1));
                field.setOnClickListener(v -> v.setSelected(!v.isSelected()));
            } else {
                EditText input = editText(c, value, t);
                input.setOnFocusChangeListener((view, focused) -> {
                    int border = focused ? t.accent : t.outline;
                    field.setBackground(rounded(c, fill, t.shapeScale.medium, border,
                            focused ? Math.max(2, t.shapeScale.stroke + 1) : t.shapeScale.stroke));
                });
                field.addView(input, new LinearLayout.LayoutParams(0, -1, 1));
            }
            if ("Underlined".equals(variant)) {
                field.setBackground(rounded(c, t.surface, 0, t.outline, 1));
            }
            return field;
        }
        if ("Switch".equals(type)) {
            return createSwitch(c, t, false);
        }
        if ("Checkbox".equals(type)) {
            CheckBox check = new CheckBox(c);
            check.setText(value);
            check.setTextSize(t.bodyTextSize);
            check.setTextColor(t.text);
            check.setChecked(true);
            check.setButtonTintList(ColorStateList.valueOf(t.accent));
            check.setMinHeight(dp(c, t.minimumTouchTarget));
            return check;
        }
        if ("Radio Button".equals(type)) {
            RadioButton radio = new RadioButton(c);
            radio.setText(value);
            radio.setTextSize(t.bodyTextSize);
            radio.setTextColor(t.text);
            radio.setChecked(true);
            radio.setButtonTintList(ColorStateList.valueOf(t.accent));
            radio.setMinHeight(dp(c, t.minimumTouchTarget));
            return radio;
        }
        if ("Slider".equals(type)) {
            LinearLayout wrap = new LinearLayout(c);
            wrap.setOrientation(LinearLayout.VERTICAL);
            TextView title = text(c, value, 12, t.secondaryText);
            wrap.addView(title, new LinearLayout.LayoutParams(-1, dp(c, 24)));
            SeekBar slider = new SeekBar(c);
            slider.setMax(100);
            slider.setProgress(58);
            slider.setProgressTintList(ColorStateList.valueOf(t.accent));
            slider.setThumbTintList(ColorStateList.valueOf(t.accent));
            slider.setMinHeight(dp(c, t.minimumTouchTarget));
            wrap.addView(slider, new LinearLayout.LayoutParams(-1, dp(c, t.minimumTouchTarget)));
            return wrap;
        }
        if ("Tabs".equals(type)) {
            return createTabs(c, t, variant);
        }
        if ("Card".equals(type)) {
            LinearLayout card = new LinearLayout(c);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(c, t.spacingScale.get(4)), dp(c, t.spacingScale.get(3)),
                    dp(c, t.spacingScale.get(4)), dp(c, t.spacingScale.get(3)));
            int stroke = "Outlined".equals(variant) ? t.outline : 0;
            int fill = "Filled".equals(variant) ? t.surfaceAlt : t.surface;
            card.setBackground(rounded(c, fill, t.shapeScale.large, stroke, t.shapeScale.stroke));
            if ("Elevated".equals(variant) || "Default".equals(variant)) {
                card.setElevation(dp(c, t.elevation));
            }
            TextView heading = text(c, value, t.bodyTextSize, t.text);
            heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            card.addView(heading, new LinearLayout.LayoutParams(-1, dp(c, 26)));
            TextView supporting = text(c, "Supporting content", 12, t.secondaryText);
            card.addView(supporting, new LinearLayout.LayoutParams(-1, dp(c, 24)));
            return card;
        }
        if ("List Item".equals(type)) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
            row.setMinimumHeight(dp(c, t.minimumTouchTarget));
            TextView leading = text(c, "●", 12, t.accent);
            row.addView(leading, new LinearLayout.LayoutParams(dp(c, 28), -2));
            LinearLayout copy = new LinearLayout(c);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy.addView(text(c, value, t.bodyTextSize, t.text));
            copy.addView(text(c, "Supporting text", 12, t.secondaryText));
            row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            TextView trailing = text(c, "›", 22, t.secondaryText);
            row.addView(trailing);
            return row;
        }
        if ("Chip".equals(type)) {
            TextView chip = text(c, value, 13, t.text);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(c, 14), 0, dp(c, 14), 0);
            chip.setMinHeight(dp(c, 32));
            chip.setBackground(ripple(c, rounded(c,t.surfaceAlt, t.radiusLarge, t.outline, t.cornerStrokeWidth), 0x22000000));
            return chip;
        }
        if ("Badge".equals(type)) {
            TextView badge = text(c, value, 11, t.onAccent);
            badge.setGravity(Gravity.CENTER);
            badge.setPadding(dp(c, 8), 3, dp(c, 8), 3);
            badge.setBackground(rounded(c,t.accent, 20, 0, 0));
            return badge;
        }
        if ("Avatar".equals(type)) {
            TextView avatar = text(c, value == null ? "JD" : value, 14, t.onAccent);
            avatar.setGravity(Gravity.CENTER);
            avatar.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            avatar.setMinWidth(dp(c, 40));
            avatar.setMinHeight(dp(c, 40));
            avatar.setBackground(rounded(c,t.accent, 40, 0, 0));
            return avatar;
        }
        if ("Progress".equals(type)) {
            ProgressBar progress = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
            progress.setIndeterminate(false);
            progress.setMax(100);
            progress.setProgress(62);
            progress.setProgressTintList(ColorStateList.valueOf(t.accent));
            progress.setProgressBackgroundTintList(ColorStateList.valueOf(t.surfaceAlt));
            progress.setMinimumHeight(dp(c, 4));
            return progress;
        }
        if ("Divider".equals(type)) {
            View divider = new View(c);
            divider.setBackgroundColor(t.outline);
            return divider;
        }
        if ("Top App Bar".equals(type)) {
            LinearLayout bar = new LinearLayout(c);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setPadding(dp(c, 12), 0, dp(c, 12), 0);
            bar.setMinimumHeight(dp(c, 56));
            bar.setBackgroundColor(t.surface);
            TextView back = text(c, "‹", 26, t.accent);
            bar.addView(back, new LinearLayout.LayoutParams(dp(c, 40), -1));
            TextView title = text(c, value, t.titleTextSize, t.text);
            title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
            TextView actions = text(c, "⋯", 24, t.text);
            actions.setGravity(Gravity.CENTER);
            bar.addView(actions, new LinearLayout.LayoutParams(dp(c, 36), -1));
            return bar;
        }
        if ("Bottom Navigation".equals(type)) {
            LinearLayout nav = new LinearLayout(c);
            nav.setOrientation(LinearLayout.HORIZONTAL);
            nav.setGravity(Gravity.CENTER);
            nav.setBackgroundColor(t.surface);
            String[] labels = {"Home", "Search", "Profile"};
            for (int i = 0; i < labels.length; i++) {
                LinearLayout item = new LinearLayout(c);
                item.setGravity(Gravity.CENTER);
                item.setOrientation(LinearLayout.VERTICAL);
                TextView icon = text(c, new String[]{"⌂", "⌕", "●"}[i], 18, i == 0 ? t.accent : t.secondaryText);
                icon.setGravity(Gravity.CENTER);
                item.addView(icon, new LinearLayout.LayoutParams(-1, dp(c, 24)));
                TextView label = text(c, labels[i], 10, i == 0 ? t.accent : t.secondaryText);
                label.setGravity(Gravity.CENTER);
                item.addView(label, new LinearLayout.LayoutParams(-1, dp(c, 18)));
                nav.addView(item, new LinearLayout.LayoutParams(0, dp(c, 56), 1));
            }
            return nav;
        }
        if ("Image".equals(type)) {
            FrameLayout imageFrame = new FrameLayout(c);
            imageFrame.setMinimumHeight(dp(c, 104));
            imageFrame.setBackground(rounded(c,t.surfaceAlt, t.radiusMedium, t.outline, t.cornerStrokeWidth));
            TextView placeholder = text(c, "Image preview", 12, t.secondaryText);
            placeholder.setGravity(Gravity.CENTER);
            imageFrame.addView(placeholder, new FrameLayout.LayoutParams(-1, -1));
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
            FrameLayout container = new FrameLayout(c);
            container.setMinimumHeight(dp(c, 64));
            container.setBackground(rounded(c,t.surfaceAlt, t.radiusMedium, t.outline, t.cornerStrokeWidth));
            return container;
        }
        if ("Spacer".equals(type)) {
            Space spacer = new Space(c);
            spacer.setMinimumHeight(dp(c, 24));
            return spacer;
        }
        TextView fallback = text(c, value, t.bodyTextSize, t.text);
        fallback.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        return fallback;
    }

    private static TextView text(Context c, String value, int size, int color) {
        TextView view = new TextView(c);
        view.setText(value == null ? "" : value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private static EditText editText(Context c, String hint, DesignTokens t) {
        EditText input = new EditText(c);
        input.setSingleLine(true);
        input.setTextSize(t.bodyTextSize);
        input.setHint(hint == null ? "" : hint);
        input.setTextColor(t.text);
        input.setHintTextColor(t.secondaryText);
        input.setPadding(dp(c, 2), 0, dp(c, 2), 0);
        input.setBackgroundColor(Color.TRANSPARENT);
        return input;
    }

    private static View createSwitch(Context c, DesignTokens t, boolean checked) {
        FrameLayout track = new FrameLayout(c);
        track.setMinimumWidth(dp(c, 52));
        track.setMinimumHeight(dp(c, 32));
        int activeTrack = "Apple HIG · iOS 18".equals(t.source) ? 0xff34c759 : t.accent;
        int inactiveTrack = "Apple HIG · iOS 18".equals(t.source) ? 0xffe9e9eb : t.surfaceAlt;
        track.setBackground(rounded(c, checked ? activeTrack : inactiveTrack,
                30, t.outline, t.cornerStrokeWidth));
        View thumb = new View(c);
        int size = dp(c, 24);
        FrameLayout.LayoutParams thumbParams = new FrameLayout.LayoutParams(size, size,
                Gravity.CENTER_VERTICAL | Gravity.START);
        thumbParams.leftMargin = dp(c, 4);
        thumb.setBackground(rounded(c,Color.WHITE, 20, 0, 0));
        thumb.setElevation(1);
        track.addView(thumb, thumbParams);
        if (checked) thumb.setTranslationX(dp(c, 20));
        track.setTag(checked);
        track.setContentDescription("Switch");
        track.setOnClickListener(v -> {
            boolean next = !Boolean.TRUE.equals(track.getTag());
            track.setTag(next);
            track.setBackground(rounded(c, next ? activeTrack : inactiveTrack,
                    30, t.outline, t.cornerStrokeWidth));
            thumb.animate().translationX(next ? dp(c, 20) : 0)
                    .setDuration(t.durationStandard).setInterpolator(t.standardMotion).start();
        });
        return track;
    }

    private static View createTabs(Context c, DesignTokens t, String variant) {
        LinearLayout tabs = new LinearLayout(c);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER);
        if ("Pill".equals(variant)) {
            tabs.setPadding(3, 3, 3, 3);
            tabs.setBackground(rounded(c,t.surfaceAlt, t.radiusMedium, 0, 0));
        } else if ("Underline".equals(variant)) {
            tabs.setBackgroundColor(t.surface);
        }
        String[] names = {"Overview", "Details", "Activity"};
        for (int i = 0; i < names.length; i++) {
            final int selected = i;
            TextView tab = text(c, names[i], 12, i == 0 ? t.accent : t.secondaryText);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(dp(c, 6), 0, dp(c, 6), 0);
            if (i == 0 && "Pill".equals(variant)) {
                tab.setBackground(rounded(c,t.surface, t.radiusSmall, 0, 0));
                tab.setTextColor(t.text);
            }
            tabs.addView(tab, new LinearLayout.LayoutParams(0, dp(c, 40), 1));
            tab.setOnClickListener(v -> {
                for (int j = 0; j < tabs.getChildCount(); j++) {
                    TextView child = (TextView) tabs.getChildAt(j);
                    boolean active = j == selected;
                    child.setTextColor(active ? t.accent : t.secondaryText);
                    if ("Pill".equals(variant)) {
                        child.setBackground(active ? rounded(c,t.surface, t.radiusSmall, 0, 0) : null);
                        if (active) child.setTextColor(t.text);
                    } else if ("Underline".equals(variant)) {
                        child.setBackground(active ? rounded(c,t.accent, 0, 0, 0) : null);
                    }
                }
            });
        }
        return tabs;
    }

    private static void styleButtonBackground(Context c, TextView button, DesignTokens t, String variant) {
        int fill = t.accent;
        int label = t.onAccent;
        int stroke = 0;
        if ("Outlined".equals(variant)) {
            fill = t.surface;
            label = t.accent;
            stroke = t.accent;
        } else if ("Text".equals(variant)) {
            fill = Color.TRANSPARENT;
            label = t.accent;
        } else if ("Tonal".equals(variant)) {
            fill = t.surfaceAlt;
            label = t.accent;
        } else if ("Danger".equals(variant)) {
            fill = 0xffba1a1a;
            label = Color.WHITE;
        }
        button.setTextColor(label);
        button.setBackground(ripple(c, rounded(c,fill, t.radiusLarge, stroke, t.cornerStrokeWidth), 0x22000000));
        button.setElevation(dp(c, t.elevation));
    }

    private static void addPressMotion(View view, DesignTokens t) {
        view.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.97f).scaleY(0.97f).alpha(0.92f)
                        .setDuration(t.durationFast).setInterpolator(t.standardMotion).start();
            } else if (event.getAction() == android.view.MotionEvent.ACTION_UP
                    || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).alpha(1f)
                        .setDuration(t.durationStandard).setInterpolator(t.enterMotion).start();
            }
            return false;
        });
    }

    public static View applyTreatment(Context c, View content, String treatment,
            BlurTarget blurTarget, DesignTokens tokens) {
        if (content == null || treatment == null || "None".equals(treatment)) return content;
        if ("Liquid Glass".equals(treatment)) {
            PrismalFrameLayout glass = new PrismalFrameLayout(c);
            glass.setCornerRadius(dp(c, tokens.radiusLarge));
            glass.setBlurRadius(16f);
            glass.setBackground(rounded(c, 0x70ffffff, tokens.radiusLarge,
                    0x99ffffff, Math.max(1, tokens.cornerStrokeWidth)));
            glass.addView(content, new FrameLayout.LayoutParams(-1, -2));
            return glass;
        }
        if ("Frosted Glass".equals(treatment)) {
            FrameLayout surface = new FrameLayout(c);
            surface.setBackground(rounded(c, 0x70ffffff, tokens.radiusLarge,
                    0x6690a7c2, Math.max(1, tokens.cornerStrokeWidth)));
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
            FrameLayout surface = new FrameLayout(c);
            surface.setPadding(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3));
            GradientDrawable softSurface = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[] {tokens.gradientScale.start, tokens.gradientScale.end});
            softSurface.setCornerRadius(dp(c, tokens.radiusLarge));
            softSurface.setStroke(dp(c, 1), tokens.outline);
            surface.setBackground(softSurface);
            surface.setElevation(dp(c, 6));
            surface.addView(content, new FrameLayout.LayoutParams(-1, -2));
            return surface;
        }
        if ("Skeuomorphism".equals(treatment)) {
            FrameLayout surface = new FrameLayout(c);
            GradientDrawable skin = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[] {tokens.gradientScale.start, tokens.gradientScale.end});
            skin.setCornerRadius(dp(c, tokens.radiusMedium));
            skin.setStroke(dp(c, Math.max(1, tokens.cornerStrokeWidth)), tokens.outline);
            surface.setBackground(skin);
            surface.setPadding(dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2));
            surface.setElevation(dp(c, Math.max(2f, tokens.elevation)));
            surface.addView(content, new FrameLayout.LayoutParams(-1, -2));
            return surface;
        }
        if ("Brutalism".equals(treatment)) {
            FrameLayout surface = new FrameLayout(c);
            surface.setBackground(rounded(c, tokens.background, 0, tokens.outline,
                    Math.max(2, tokens.cornerStrokeWidth)));
            surface.setPadding(dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2));
            surface.setElevation(dp(c, 4));
            surface.addView(content, new FrameLayout.LayoutParams(-1, -2));
            return surface;
        }
        if ("Flat Design".equals(treatment) || "Swiss Style".equals(treatment)
                || "Minimalism".equals(treatment)) {
            if (content instanceof ViewGroup) {
                content.setElevation(0f);
            } else {
                content.setElevation(0f);
            }
            if ("Swiss Style".equals(treatment)) {
                content.setBackground(rounded(c, tokens.surface, 0, tokens.outline, 0));
            } else if ("Minimalism".equals(treatment)) {
                content.setBackgroundColor(Color.TRANSPARENT);
            } else {
                content.setBackground(rounded(c, tokens.surface, 0, 0, 0));
            }
        }
        return content;
    }

    private static GradientDrawable rounded(Context c, int fill, int radius, int stroke, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(c, Math.max(0, radius)));
        if (stroke != 0 && strokeWidth > 0) drawable.setStroke(Math.max(1, dp(c, strokeWidth)), stroke);
        return drawable;
    }

    private static RippleDrawable ripple(Context c, GradientDrawable background, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), background, null);
    }

    private static int dp(Context c, float value) {
        return (int) (value * c.getResources().getDisplayMetrics().density + 0.5f);
    }
}
