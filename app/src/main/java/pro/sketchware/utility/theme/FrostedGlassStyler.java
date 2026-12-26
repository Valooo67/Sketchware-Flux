package pro.sketchware.utility.theme;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.util.Log;
import android.widget.CompoundButton;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.LinearLayout;

import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.appcompat.widget.ActionMenuView;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.slider.Slider;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputLayout;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;

/**
 * Applies the app-level Frosted Glass treatment. Component preview canvases
 * opt out so the visual editor's per-component source remains independent.
 */
public final class FrostedGlassStyler {
    private static final WeakHashMap<BlurTarget, FrostedGlassStyler> INSTALLED =
            new WeakHashMap<>();
    private static final String COMPONENT_PREVIEW_TAG = "flux_component_preview_canvas";

    private final WeakReference<Activity> activityRef;
    private final WeakReference<BlurTarget> targetRef;
    private final WeakHashMap<View, Boolean> decorated = new WeakHashMap<>();
    private final ViewTreeObserver.OnGlobalLayoutListener layoutListener = this::scan;

    private FrostedGlassStyler(Activity activity, BlurTarget target) {
        activityRef = new WeakReference<>(activity);
        targetRef = new WeakReference<>(target);
    }

    /** Installs a backdrop target around an activity root when one is not present. */
    public static void install(Activity activity) {
        if (activity == null
                || ThemeManager.getAppearance(activity) != ThemeManager.APPEARANCE_FROSTED_GLASS) {
            return;
        }

        try {
            View contentView = activity.findViewById(android.R.id.content);
            if (!(contentView instanceof ViewGroup)) return;
            ViewGroup content = (ViewGroup) contentView;
            BlurTarget target;
            View explicitTarget = activity.findViewById(pro.sketchware.R.id.flux_blur_target);
            if (explicitTarget instanceof BlurTarget) {
                target = (BlurTarget) explicitTarget;
            } else if (content.getChildCount() == 1
                    && content.getChildAt(0) instanceof BlurTarget) {
                target = (BlurTarget) content.getChildAt(0);
            } else {
                int childCount = content.getChildCount();
                if (childCount == 0) return;

                // Snapshot the original hierarchy first. If any parent rejects the
                // wrapper, restore every child before returning to the normal UI.
                View[] children = new View[childCount];
                ViewGroup.LayoutParams[] originalParams =
                        new ViewGroup.LayoutParams[childCount];
                for (int i = 0; i < childCount; i++) {
                    children[i] = content.getChildAt(i);
                    originalParams[i] = children[i].getLayoutParams();
                }

                target = new BlurTarget(activity);
                try {
                    for (int i = 0; i < children.length; i++) {
                        View child = children[i];
                        content.removeView(child);
                        ViewGroup.LayoutParams sourceParams = originalParams[i];
                        FrameLayout.LayoutParams frameParams;
                        if (sourceParams == null) {
                            frameParams = new FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT);
                        } else if (sourceParams instanceof FrameLayout.LayoutParams) {
                            frameParams = new FrameLayout.LayoutParams(
                                    (FrameLayout.LayoutParams) sourceParams);
                        } else {
                            frameParams = new FrameLayout.LayoutParams(sourceParams);
                        }
                        target.addView(child, frameParams);
                    }
                    content.addView(target, new ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT));
                } catch (RuntimeException error) {
                    target.removeAllViews();
                    for (int i = 0; i < children.length; i++) {
                        View child = children[i];
                        if (child.getParent() instanceof ViewGroup) {
                            ((ViewGroup) child.getParent()).removeView(child);
                        }
                        if (child.getParent() == null) {
                            content.addView(child,
                                    Math.min(i, content.getChildCount()), originalParams[i]);
                        }
                    }
                    Log.w("FrostedGlassStyler",
                            "Could not install the root blur target; keeping the original layout",
                            error);
                    return;
                }
            }

            FrostedGlassStyler styler = INSTALLED.get(target);
            if (styler == null) {
                styler = new FrostedGlassStyler(activity, target);
                INSTALLED.put(target, styler);
                ViewTreeObserver observer = target.getViewTreeObserver();
                if (observer.isAlive()) {
                    observer.addOnGlobalLayoutListener(styler.layoutListener);
                }
            }
            styler.scan();
        } catch (RuntimeException error) {
            // Appearance is optional: never let an unsupported root/container
            // contract crash an otherwise usable activity.
            Log.w("FrostedGlassStyler",
                    "Could not initialize Frosted Glass for " + activity.getClass().getName(),
                    error);
        }
    }

    private void scan() {
        BlurTarget target = targetRef.get();
        if (target != null) scan(target);
    }

    private void scan(View view) {
        if (view == null || COMPONENT_PREVIEW_TAG.equals(view.getTag())
                || view instanceof BlurView) {
            return;
        }

        Activity activity = activityRef.get();
        BlurTarget target = targetRef.get();
        if (activity == null || target == null) return;

        try {
            if (view instanceof MaterialCardView) {
                decorateCard(activity, target, (MaterialCardView) view);
            }
            if (decorated.put(view, Boolean.TRUE) == null) {
                if (isBlurControl(view)) {
                    wrapControlWithBlur(activity, target, view);
                }
                decorateSurface(activity, view);
            }

            // Wrapping a control changes its parent's child list. Walk a stable
            // snapshot so a live hierarchy mutation cannot skip or revisit nodes.
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                View[] children = new View[group.getChildCount()];
                for (int i = 0; i < children.length; i++) {
                    children[i] = group.getChildAt(i);
                }
                for (View child : children) {
                    if (child != null && child.getParent() == group) {
                        scan(child);
                    }
                }
            }
        } catch (RuntimeException error) {
            // Glass is an optional appearance layer. A widget with a custom
            // ViewGroup contract must never take down the editor or the app.
            Log.w("FrostedGlassStyler",
                    "Skipped unsupported glass decoration for " + view.getClass().getName(), error);
        }
    }

    private void decorateCard(Activity activity, BlurTarget rootTarget, MaterialCardView card) {
        boolean dark = isDark(activity);
        card.setCardBackgroundColor(dark ? 0x88313b49 : 0x88f4f8ff);
        card.setStrokeWidth(dp(activity, 1));
        card.setStrokeColor(dark ? 0x887b8da4 : 0x8890a7c2);
        card.setCardElevation(dp(activity, 1.5f));
        card.setClipToOutline(true);

        if (containsBlurView(card)) return;

        // A BlurView must never be a descendant of the BlurTarget it samples.
        // Give each card a local target and keep its BlurView as a sibling,
        // behind the content. The activity root target may contain this pair:
        // the local BlurView samples only its own local target.
        BlurTarget cardContent = new BlurTarget(activity);
        BlurView blur = new BlurView(activity);
        blur.setOverlayColor(dark ? 0x55313b49 : 0x55f4f8ff);
        blur.setBackgroundColor(Color.TRANSPARENT);
        blur.setupWith(cardContent).setBlurRadius(14f);

        int childCount = card.getChildCount();
        View[] children = new View[childCount];
        ViewGroup.LayoutParams[] params = new ViewGroup.LayoutParams[childCount];
        for (int i = 0; i < childCount; i++) {
            children[i] = card.getChildAt(i);
            params[i] = children[i].getLayoutParams();
        }

        try {
            for (View child : children) {
                card.removeView(child);
                cardContent.addView(child, child.getLayoutParams());
            }
            FrameLayout.LayoutParams fill = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            card.addView(blur, 0, new FrameLayout.LayoutParams(fill));
            card.addView(cardContent, 1, new FrameLayout.LayoutParams(fill));
        } catch (RuntimeException error) {
            card.removeView(blur);
            card.removeView(cardContent);
            for (int i = 0; i < children.length; i++) {
                View child = children[i];
                if (child.getParent() instanceof ViewGroup) {
                    ((ViewGroup) child.getParent()).removeView(child);
                }
                if (child.getParent() == null) {
                    card.addView(child, Math.min(i, card.getChildCount()), params[i]);
                }
            }
            throw error;
        }
    }

    private boolean containsBlurView(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            if (group.getChildAt(i) instanceof BlurView) return true;
        }
        return false;
    }

    /**
     * Only controls with a simple, well-defined parent can be wrapped.
     * Complex containers such as RecyclerView, Toolbar, and choice groups are
     * deliberately excluded so their internal layout contracts remain intact.
     */
    private boolean isBlurControl(View view) {
        if (view instanceof EditText && view.getParent() instanceof TextInputLayout) return false;
        if (view instanceof RadioButton && view.getParent() instanceof RadioGroup) return false;
        if (view instanceof MaterialButton && view.getParent() instanceof MaterialButtonToggleGroup) return false;
        if (view instanceof Chip && view.getParent() instanceof ChipGroup) return false;
        if (view instanceof TextView && view.getParent() instanceof ActionMenuView) return false;

        return view instanceof MaterialButton
                || view instanceof TextInputLayout
                || view instanceof Chip
                || view instanceof SwitchCompat
                || view instanceof CompoundButton
                || view instanceof Slider
                || view instanceof ImageButton;
    }

    private boolean hasSafeBlurParent(ViewGroup parent) {
        return parent instanceof LinearLayout
                || parent instanceof LinearLayoutCompat
                || parent instanceof FrameLayout
                || parent instanceof RelativeLayout;
    }

    /**
     * Adds the blur in a wrapper only for common linear/frame/relative parents.
     * The wrapper receives the original parent LayoutParams; the control receives
     * FrameLayout params. Complex parents are left untouched rather than risking
     * measurement, touch, or accessibility regressions.
     */
    private void wrapControlWithBlur(Activity activity, BlurTarget rootTarget, View control) {
        if (!(control.getParent() instanceof ViewGroup)) return;
        ViewGroup parent = (ViewGroup) control.getParent();
        if (!hasSafeBlurParent(parent)) return;

        int index = parent.indexOfChild(control);
        ViewGroup.LayoutParams originalParams = control.getLayoutParams();
        if (index < 0 || originalParams == null) return;

        boolean dark = isDark(activity);
        FrameLayout wrapper = new FrameLayout(activity);
        wrapper.setFocusable(false);
        wrapper.setClickable(false);
        wrapper.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        float radius = control instanceof MaterialButton
                ? ((MaterialButton) control).getCornerRadius()
                : control instanceof Chip ? ((Chip) control).getChipCornerRadius()
                : control instanceof SwitchCompat || control instanceof CompoundButton
                    ? dp(activity, 24) : dp(activity, 12);
        if (radius <= 0) radius = dp(activity, 12);

        GradientDrawable surface = new GradientDrawable();
        surface.setColor(dark ? 0x55313b49 : 0x55f4f8ff);
        surface.setCornerRadius(radius);
        surface.setStroke(dp(activity, 1),
                dark ? 0x667b8da4 : 0x6690a7c2);
        wrapper.setBackground(surface);
        wrapper.setClipToOutline(true);

        // Keep the blur and sampled content as siblings. Sampling the activity's
        // root target from a BlurView inside that same target creates a feedback
        // loop on the rendering pipeline and is unsupported by BlurView.
        BlurTarget controlContent = new BlurTarget(activity);
        BlurView blur = new BlurView(activity);
        blur.setOverlayColor(dark ? 0x55313b49 : 0x55f4f8ff);
        blur.setBackgroundColor(Color.TRANSPARENT);
        blur.setupWith(controlContent).setBlurRadius(12f);

        FrameLayout.LayoutParams fill = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        wrapper.addView(blur, new FrameLayout.LayoutParams(fill));
        wrapper.addView(controlContent, new FrameLayout.LayoutParams(fill));

        parent.removeViewAt(index);
        try {
            controlContent.addView(control, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            parent.addView(wrapper, index, originalParams);
        } catch (RuntimeException error) {
            wrapper.removeView(controlContent);
            if (control.getParent() instanceof ViewGroup) {
                ((ViewGroup) control.getParent()).removeView(control);
            }
            parent.removeView(wrapper);
            parent.addView(control, Math.min(index, parent.getChildCount()), originalParams);
            throw error;
        }
    }

    private void decorateSurface(Activity activity, View view) {
        boolean dark = isDark(activity);
        int fill = dark ? 0x99313b49 : 0x99f4f8ff;
        int stroke = dark ? 0x997b8da4 : 0x9990a7c2;
        ColorStateList fillList = ColorStateList.valueOf(fill);
        ColorStateList strokeList = ColorStateList.valueOf(stroke);

        if (view instanceof MaterialButton) {
            MaterialButton button = (MaterialButton) view;
            button.setBackgroundTintList(fillList);
            button.setStrokeWidth(dp(activity, 1));
            button.setStrokeColor(strokeList);
        } else if (view instanceof TextInputLayout) {
            TextInputLayout input = (TextInputLayout) view;
            input.setBoxBackgroundColor(fill);
            input.setBoxStrokeColorStateList(strokeList);
        } else if (view instanceof EditText) {
            EditText input = (EditText) view;
            input.setBackgroundTintList(strokeList);
            input.setHintTextColor(dark ? 0xffaebed0 : 0xff647d9a);
        } else if (view instanceof TextView && view.isClickable()) {
            ((TextView) view).setBackgroundTintList(fillList);
        } else if (view instanceof ImageButton) {
            view.setBackgroundTintList(fillList);
        } else if (view instanceof Chip) {
            Chip chip = (Chip) view;
            chip.setChipBackgroundColor(fillList);
            chip.setChipStrokeColor(strokeList);
            chip.setChipStrokeWidth(dp(activity, 1));
        } else if (view instanceof SwitchCompat) {
            SwitchCompat toggle = (SwitchCompat) view;
            toggle.setThumbTintList(ColorStateList.valueOf(dark ? 0xffc7d9ee : 0xff5d7da2));
            toggle.setTrackTintList(ColorStateList.valueOf(dark ? 0x886e829b : 0x66849fbd));
        } else if (view instanceof CompoundButton) {
            ((CompoundButton) view).setButtonTintList(
                    ColorStateList.valueOf(dark ? 0xffb7cee8 : 0xff456d9a));
        } else if (view instanceof Slider) {
            Slider slider = (Slider) view;
            slider.setThumbTintList(ColorStateList.valueOf(dark ? 0xffc7d9ee : 0xff456d9a));
            slider.setTrackActiveTintList(ColorStateList.valueOf(dark ? 0xff8eb5df : 0xff789dc5));
            slider.setTrackInactiveTintList(ColorStateList.valueOf(dark ? 0x667b8da4 : 0x6690a7c2));
        } else if (view instanceof ProgressBar) {
            ProgressBar progress = (ProgressBar) view;
            progress.setProgressTintList(ColorStateList.valueOf(dark ? 0xff9ec5ed : 0xff537da9));
            progress.setIndeterminateTintList(ColorStateList.valueOf(dark ? 0xff9ec5ed : 0xff537da9));
        } else if (view instanceof MaterialToolbar || view instanceof AppBarLayout
                || view instanceof TabLayout || view instanceof NavigationView
                || view instanceof NavigationBarView) {
            view.setBackgroundColor(dark ? 0x99313b49 : 0x99f4f8ff);
        }
    }

    private boolean isDark(Activity activity) {
        return (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private int dp(Activity activity, float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
