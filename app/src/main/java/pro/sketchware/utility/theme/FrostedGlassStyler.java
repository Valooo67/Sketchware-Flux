package pro.sketchware.utility.theme;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.util.Log;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.LinearLayout;

import androidx.appcompat.widget.SwitchCompat;
import androidx.drawerlayout.widget.DrawerLayout;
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
    private static final String DRAWER_WRAPPER_TAG = "flux_frosted_drawer_wrapper";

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
            BlurTarget target = null;
            View explicitTarget = activity.findViewById(pro.sketchware.R.id.flux_blur_target);
            if (explicitTarget instanceof BlurTarget) {
                target = (BlurTarget) explicitTarget;
            } else if (content.getChildCount() == 1
                    && content.getChildAt(0) instanceof BlurTarget) {
                target = (BlurTarget) content.getChildAt(0);
            } else if (content.getChildCount() == 1
                    && content.getChildAt(0) instanceof DrawerLayout
                    && hasDirectBlurTarget((DrawerLayout) content.getChildAt(0))) {
                DrawerLayout drawer = (DrawerLayout) content.getChildAt(0);
                for (int i = 0; i < drawer.getChildCount(); i++) {
                    if (drawer.getChildAt(i) instanceof BlurTarget) {
                        target = (BlurTarget) drawer.getChildAt(i);
                        break;
                    }
                }
            } else if (content.getChildCount() == 1
                    && content.getChildAt(0) instanceof DrawerLayout) {
                // For activities whose root is DrawerLayout (including the
                // visual designer), keep the drawer outside the sampled target.
                // This gives the drawer a real sibling backdrop to blur.
                DrawerLayout drawer = (DrawerLayout) content.getChildAt(0);
                ViewGroup.LayoutParams rootParams = drawer.getLayoutParams();
                int count = drawer.getChildCount();
                View[] children = new View[count];
                DrawerLayout.LayoutParams[] params = new DrawerLayout.LayoutParams[count];
                int contentIndex = -1;
                for (int i = 0; i < count; i++) {
                    children[i] = drawer.getChildAt(i);
                    if (!(children[i].getLayoutParams() instanceof DrawerLayout.LayoutParams)) {
                        return;
                    }
                    params[i] = new DrawerLayout.LayoutParams(
                            (DrawerLayout.LayoutParams) children[i].getLayoutParams());
                    if (params[i].gravity == Gravity.NO_GRAVITY) contentIndex = i;
                }
                if (contentIndex < 0) return;

                View contentPane = children[contentIndex];
                target = new BlurTarget(activity);
                drawer.removeAllViews();
                FrameLayout.LayoutParams paneParams = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT);
                target.addView(contentPane, paneParams);
                drawer.addView(target, params[contentIndex]);
                for (int i = 0; i < count; i++) {
                    if (i != contentIndex) drawer.addView(children[i], params[i]);
                }
                content.removeView(drawer);
                content.addView(drawer, rootParams);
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

            if (target == null) return;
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
            installDrawerBackdrop(activity, target);
        } catch (RuntimeException error) {
            // Appearance is optional: never let an unsupported root/container
            // contract crash an otherwise usable activity.
            Log.w("FrostedGlassStyler",
                    "Could not initialize Frosted Glass for " + activity.getClass().getName(),
                    error);
        }
    }

    private static boolean hasDirectBlurTarget(DrawerLayout drawer) {
        for (int i = 0; i < drawer.getChildCount(); i++) {
            if (drawer.getChildAt(i) instanceof BlurTarget) return true;
        }
        return false;
    }

    /**
     * Drawer panels are siblings of the scrolling content target in the
     * supported DrawerLayout structure. Wrap each drawer in a FrameLayout so
     * its BlurView can sample the content target behind it without sampling
     * itself or rearranging the drawer's internal layout.
     */
    private static void installDrawerBackdrop(Activity activity, BlurTarget target) {
        View contentBranch = target;
        android.view.ViewParent ancestor = contentBranch.getParent();
        while (ancestor != null && !(ancestor instanceof DrawerLayout)) {
            if (!(ancestor instanceof View)) return;
            contentBranch = (View) ancestor;
            ancestor = contentBranch.getParent();
        }
        if (!(ancestor instanceof DrawerLayout)) return;

        DrawerLayout drawer = (DrawerLayout) ancestor;
        ViewGroup.LayoutParams contentParams = contentBranch.getLayoutParams();
        if (contentParams instanceof DrawerLayout.LayoutParams
                && ((DrawerLayout.LayoutParams) contentParams).gravity != Gravity.NO_GRAVITY) {
            // The target belongs to a drawer itself, not the content pane.
            return;
        }
        for (int i = 0; i < drawer.getChildCount(); i++) {
            View child = drawer.getChildAt(i);
            if (child == contentBranch || DRAWER_WRAPPER_TAG.equals(child.getTag())) continue;
            ViewGroup.LayoutParams rawParams = child.getLayoutParams();
            if (!(rawParams instanceof DrawerLayout.LayoutParams)) continue;
            DrawerLayout.LayoutParams drawerParams =
                    new DrawerLayout.LayoutParams((DrawerLayout.LayoutParams) rawParams);
            if (drawerParams.gravity == Gravity.NO_GRAVITY) continue;

            FrameLayout wrapper = new FrameLayout(activity);
            wrapper.setTag(DRAWER_WRAPPER_TAG);
            GradientDrawable outline = new GradientDrawable();
            outline.setColor(Color.TRANSPARENT);
            outline.setCornerRadius(dpStatic(activity, 24));
            wrapper.setBackground(outline);
            wrapper.setClipToOutline(true);

            BlurView blur = new BlurView(activity);
            blur.setBackgroundColor(Color.TRANSPARENT);
            blur.setOverlayColor(isNight(activity) ? 0x55313b49 : 0x55EAF1FC);
            blur.setupWith(target).setBlurRadius(18f);
            wrapper.addView(blur, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            drawer.removeViewAt(i);
            // The drawer's own opaque root background would cover the
            // backdrop. Its foreground children keep their own surfaces.
            child.setBackgroundColor(Color.TRANSPARENT);
            wrapper.addView(child, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            drawer.addView(wrapper, i, drawerParams);
        }
    }

    private static boolean isNight(Activity activity) {
        return (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private static int dpStatic(Activity activity, float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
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

    /**
     * Applies only the glass surface treatment here. A BlurView must sample a
     * sibling backdrop target, never a target made from the card's own children.
     * The old implementation wrapped the card contents in a local BlurTarget and
     * sampled that same content, which blurred foreground controls and produced
     * bright rectangular bands instead of a backdrop blur.
     *
     * Backdrop blur is installed by the screen layout where a real sibling
     * BlurTarget/BlurView relationship can be guaranteed. Unsupported arbitrary
     * card hierarchies are deliberately left as translucent glass, not faked.
     */
    private void decorateCard(Activity activity, BlurTarget rootTarget, MaterialCardView card) {
        boolean dark = isDark(activity);
        card.setCardBackgroundColor(dark ? 0x55313b49 : 0x55f4f8ff);
        card.setStrokeWidth(dp(activity, 1));
        card.setStrokeColor(dark ? 0x667b8da4 : 0x6690a7c2);
        card.setCardElevation(dp(activity, 1.5f));
        card.setClipToOutline(true);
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
