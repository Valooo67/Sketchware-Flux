package com.besome.sketch.editor.view.palette;

import static pro.sketchware.utility.SketchwareUtil.dpToPx;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.besome.sketch.lib.ui.CustomScrollView;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import java.util.HashMap;

import a.a.a.wB;
import dev.aldi.sayuti.editor.view.palette.IconBadgeView;
import dev.aldi.sayuti.editor.view.palette.IconBottomNavigationView;
import dev.aldi.sayuti.editor.view.palette.IconCardView;
import dev.aldi.sayuti.editor.view.palette.IconCircleImageView;
import dev.aldi.sayuti.editor.view.palette.IconCodeView;
import dev.aldi.sayuti.editor.view.palette.IconCollapsingToolbar;
import dev.aldi.sayuti.editor.view.palette.IconGoogleSignInButton;
import dev.aldi.sayuti.editor.view.palette.IconLottieAnimation;
import dev.aldi.sayuti.editor.view.palette.IconMaterialButton;
import dev.aldi.sayuti.editor.view.palette.IconOTPView;
import dev.aldi.sayuti.editor.view.palette.IconPatternLockView;
import dev.aldi.sayuti.editor.view.palette.IconRadioGroup;
import dev.aldi.sayuti.editor.view.palette.IconRecyclerView;
import dev.aldi.sayuti.editor.view.palette.IconSwipeRefreshLayout;
import dev.aldi.sayuti.editor.view.palette.IconTabLayout;
import dev.aldi.sayuti.editor.view.palette.IconTextInputLayout;
import dev.aldi.sayuti.editor.view.palette.IconViewPager;
import dev.aldi.sayuti.editor.view.palette.IconWaveSideBar;
import dev.aldi.sayuti.editor.view.palette.IconYoutubePlayer;
import mod.agus.jcoderz.editor.view.palette.IconAnalogClock;
import mod.agus.jcoderz.editor.view.palette.IconAutoCompleteTextView;
import mod.agus.jcoderz.editor.view.palette.IconDatePicker;
import mod.agus.jcoderz.editor.view.palette.IconDigitalClock;
import mod.agus.jcoderz.editor.view.palette.IconGridView;
import mod.agus.jcoderz.editor.view.palette.IconMultiAutoCompleteTextView;
import mod.agus.jcoderz.editor.view.palette.IconRadioButton;
import mod.agus.jcoderz.editor.view.palette.IconRatingBar;
import mod.agus.jcoderz.editor.view.palette.IconSearchView;
import mod.agus.jcoderz.editor.view.palette.IconTimePicker;
import mod.agus.jcoderz.editor.view.palette.IconVideoView;
import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.widgets.IconCustomWidget;

public class PaletteWidget extends LinearLayout {

    public MaterialCardView cardView;
    private LinearLayout layoutContainer;
    private LinearLayout widgetsContainer;
    private TextView titleLayouts;
    private TextView titleWidgets;
    private CustomScrollView scrollView;
    private LinearLayout activeLayoutCategory;
    private LinearLayout activeWidgetCategory;

    public PaletteWidget(Context context) {
        super(context);
        initialize(context);
    }

    public PaletteWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        initialize(context);
    }

    public void addCustomWidgets(View view) {
        layoutContainer.addView(view);
    }

    public View customWidget(HashMap<String, Object> map) {
        String title = map.get("title").toString();
        String name = map.get("name").toString();
        String widgetClass = String.valueOf(map.get("Class"));

        if (widgetClass.equals("Layouts")) {
            IconCustomWidget iconBase = new IconCustomWidget(map, getContext());
            if (activeLayoutCategory != null) {
                activeLayoutCategory.addView(iconBase);
            } else {
                layoutContainer.addView(iconBase);
            }
            return iconBase;
        }

        IconBase iconBase = new IconCustomWidget(map, getContext());
        iconBase.setText(title);
        iconBase.setName(name);
        if (widgetClass.equals("AndroidX")) {
            if (activeLayoutCategory != null) {
                activeLayoutCategory.addView(iconBase);
            } else {
                layoutContainer.addView(iconBase);
            }
        } else if (activeWidgetCategory != null) {
            activeWidgetCategory.addView(iconBase);
        } else {
            widgetsContainer.addView(iconBase);
        }
        return iconBase;
    }

    public View a(PaletteWidget.a layoutType, String tag) {
        LinearLayout layout = switch (layoutType) {
            case a -> new IconLinearHorizontal(getContext());
            case b -> new IconLinearVertical(getContext());
            case c -> new IconScrollViewHorizontal(getContext());
            case d -> new IconScrollViewVertical(getContext());
        };

        if (tag != null && !tag.isEmpty()) {
            layout.setTag(tag);
        }

        if (activeLayoutCategory != null) {
            activeLayoutCategory.addView(layout);
        } else {
            layoutContainer.addView(layout);
        }
        return layout;
    }

    public View a(PaletteWidget.b widgetType, String tag, String text, String resourceName) {
        IconBase iconBase;
        switch (widgetType) {
            case a -> iconBase = new IconButton(getContext());
            case c -> iconBase = new IconEditText(getContext());
            case b -> iconBase = new IconTextView(getContext());
            case d -> {
                iconBase = new IconImageView(getContext());
                ((IconImageView) iconBase).setResourceName(resourceName);
            }
            case e -> iconBase = new IconListView(getContext());
            case f -> iconBase = new IconSpinner(getContext());
            case g -> iconBase = new IconCheckBox(getContext());
            case h -> iconBase = new IconWebView(getContext());
            case i -> iconBase = new IconSwitch(getContext());
            case j -> iconBase = new IconSeekBar(getContext());
            case k -> iconBase = new IconCalendarView(getContext());
            case l -> iconBase = new IconAdView(getContext());
            case m -> iconBase = new IconProgressBar(getContext());
            case n -> iconBase = new IconMapView(getContext());
            default -> iconBase = new IconBase(getContext());
        }

        if (tag != null && !tag.isEmpty()) {
            iconBase.setTag(tag);
        }

        iconBase.setText(text);
        iconBase.setName(resourceName);
        if (activeWidgetCategory != null) {
            activeWidgetCategory.addView(iconBase);
        } else {
            widgetsContainer.addView(iconBase);
        }
        return iconBase;
    }

    public void removeWidgetLayouts() {
        layoutContainer.removeAllViews();
        activeLayoutCategory = null;
    }

    private void initialize(Context context) {
        wB.a(context, this, R.layout.palette_widget);
        layoutContainer = findViewById(R.id.layout);
        widgetsContainer = findViewById(R.id.widget);
        titleLayouts = findViewById(R.id.tv_layout);
        titleWidgets = findViewById(R.id.tv_widget);
        titleLayouts.setText(Helper.getResString(R.string.view_panel_title_layouts));
        titleWidgets.setText(Helper.getResString(R.string.view_panel_title_widgets));
        scrollView = findViewById(R.id.scv);
        cardView = findViewById(R.id.cardView);
    }

    public void removeWidgets() {
        widgetsContainer.removeAllViews();
        activeWidgetCategory = null;
    }

    public void extraTitle(String title, int targetType) {
        extraTitle(title, targetType, title);
    }

    /**
     * Adds a persistent, collapsible section to the existing component palette.
     * targetType 0 is the Layouts column; targetType 1 is the Widgets column.
     */
    public void extraTitle(String title, int targetType, String categoryKey) {
        Context context = getContext();
        LinearLayout target = targetType == 0 ? layoutContainer : widgetsContainer;

        LinearLayout section = new LinearLayout(context);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setLayoutParams(new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        MaterialCardView header = new MaterialCardView(context);
        LayoutParams headerParams = new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(40));
        headerParams.setMargins(dpToPx(4), dpToPx(6), dpToPx(4), dpToPx(3));
        header.setLayoutParams(headerParams);
        header.setRadius(dpToPx(10));
        header.setCardElevation(0f);
        header.setStrokeWidth(dpToPx(1));
        header.setCardBackgroundColor(MaterialColors.getColor(
                header, R.attr.colorSurfaceContainerHigh));
        header.setStrokeColor(MaterialColors.getColor(
                header, R.attr.colorPrimary));
        header.setClickable(true);
        header.setFocusable(true);

        LinearLayout headerContent = new LinearLayout(context);
        headerContent.setOrientation(LinearLayout.HORIZONTAL);
        headerContent.setGravity(Gravity.CENTER_VERTICAL);
        headerContent.setPadding(dpToPx(12), 0, dpToPx(10), 0);

        TextView titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextSize(13);
        titleView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        titleView.setSingleLine(true);
        titleView.setTextColor(MaterialColors.getColor(
                titleView, R.attr.colorOnSurface));
        headerContent.addView(titleView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        ImageView expandIcon = new ImageView(context);
        expandIcon.setImageResource(R.drawable.ic_mtrl_arrow_down);
        expandIcon.setColorFilter(MaterialColors.getColor(
                expandIcon, R.attr.colorPrimary));
        headerContent.addView(expandIcon, new LinearLayout.LayoutParams(
                dpToPx(22), dpToPx(22)));
        header.addView(headerContent);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutParams(new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        String safeKey = categoryKey == null ? title : categoryKey;
        safeKey = safeKey.replaceAll("[^A-Za-z0-9_-]", "_")
                + "_" + Integer.toHexString((categoryKey == null ? title : categoryKey).hashCode());
        String preferenceKey = "expanded_" + targetType + "_" + safeKey;
        SharedPreferences preferences = context.getSharedPreferences(
                "flux_component_palette", Context.MODE_PRIVATE);
        boolean initiallyExpanded = preferences.getBoolean(preferenceKey, true);
        content.setVisibility(initiallyExpanded ? View.VISIBLE : View.GONE);
        expandIcon.setImageResource(initiallyExpanded
                ? R.drawable.ic_mtrl_arrow_up : R.drawable.ic_mtrl_arrow_down);
        header.setContentDescription(context.getString(
                initiallyExpanded
                        ? R.string.component_palette_collapse_category
                        : R.string.component_palette_expand_category,
                title));

        header.setOnClickListener(v -> {
            boolean expand = content.getVisibility() != View.VISIBLE;
            content.setVisibility(expand ? View.VISIBLE : View.GONE);
            expandIcon.setImageResource(expand
                    ? R.drawable.ic_mtrl_arrow_up : R.drawable.ic_mtrl_arrow_down);
            header.setContentDescription(context.getString(
                    expand
                            ? R.string.component_palette_collapse_category
                            : R.string.component_palette_expand_category,
                    title));
            preferences.edit().putBoolean(preferenceKey, expand).apply();
        });

        section.addView(header);
        section.addView(content);
        target.addView(section);

        if (targetType == 0) {
            activeLayoutCategory = content;
        } else {
            activeWidgetCategory = content;
        }
    }

    /** Ends category capture after a batch of generated palette entries. */
    public void finishExtraTitleGroups() {
        activeLayoutCategory = null;
        activeWidgetCategory = null;
    }

    public View extraWidget(String tag, String title, String name) {
        IconBase iconBase;
        Context context = getContext();
        iconBase = switch (title) {
            case "DatePicker" -> new IconDatePicker(context);
            case "RatingBar" -> new IconRatingBar(context);
            case "SearchView" -> new IconSearchView(context);
            case "DigitalClock" -> new IconDigitalClock(context);
            case "RadioButton" -> new IconRadioButton(context);
            case "GridView" -> new IconGridView(context);
            case "AutoCompleteTextView" -> new IconAutoCompleteTextView(context);
            case "MultiAutoCompleteTextView" -> new IconMultiAutoCompleteTextView(context);
            case "VideoView" -> new IconVideoView(context);
            case "TimePicker" -> new IconTimePicker(context);
            case "AnalogClock" -> new IconAnalogClock(context);
            case "ViewPager" -> new IconViewPager(context);
            case "BadgeView" -> new IconBadgeView(context);
            case "PatternLockView" -> new IconPatternLockView(context);
            case "WaveSideBar" -> new IconWaveSideBar(context);
            case "SignInButton" -> new IconGoogleSignInButton(context);
            case "MaterialButton" -> new IconMaterialButton(context);
            case "CircleImageView" -> {
                IconCircleImageView circleImageView = new IconCircleImageView(context);
                circleImageView.setResourceName(name);
                yield circleImageView;
            }
            case "LottieAnimation" -> new IconLottieAnimation(context);
            case "YoutubePlayer" -> new IconYoutubePlayer(context);
            case "OTPView" -> new IconOTPView(context);
            case "CodeView" -> new IconCodeView(context);
            case "RecyclerView" -> new IconRecyclerView(context);
            default -> new IconBase(context);
        };
        if (tag != null && !tag.isEmpty()) {
            iconBase.setTag(tag);
        }

        iconBase.setText(title);
        iconBase.setName(name);
        if (activeWidgetCategory != null) {
            activeWidgetCategory.addView(iconBase);
        } else {
            widgetsContainer.addView(iconBase);
        }
        return iconBase;
    }

    public View extraWidgetLayout(String tag, String name) {
        IconBase iconBase;
        Context context = getContext();
        iconBase = switch (name) {
            case "TabLayout" -> new IconTabLayout(context);
            case "BottomNavigationView" -> new IconBottomNavigationView(context);
            case "CollapsingToolbarLayout" -> new IconCollapsingToolbar(context);
            case "SwipeRefreshLayout" -> new IconSwipeRefreshLayout(context);
            case "RadioGroup" -> new IconRadioGroup(context);
            case "CardView" -> new IconCardView(context);
            case "TextInputLayout" -> new IconTextInputLayout(context);
            case "RelativeLayout" -> new IconRelativeLayout(context);
            default -> new IconBase(context);
        };
        if (tag != null && !tag.isEmpty()) {
            iconBase.setTag(tag);
        }

        if (activeLayoutCategory != null) {
            activeLayoutCategory.addView(iconBase);
        } else {
            layoutContainer.addView(iconBase);
        }
        return iconBase;
    }

    public void setLayoutVisible(int visibility) {
        layoutContainer.setVisibility(visibility);
        titleLayouts.setVisibility(visibility);
    }

    public void setScrollEnabled(boolean scrollEnabled) {
        if (scrollEnabled) {
            scrollView.b();
        } else {
            scrollView.a();
        }
    }

    public void setWidgetVisible(int visibility) {
        widgetsContainer.setVisibility(visibility);
        titleWidgets.setVisibility(visibility);
    }

    public enum a {
        a, //eLinearHorizontal
        b, //eLinearVertical
        c, //eScrollHorizontal
        d //eScrollVertical
    }

    public enum b {
        a, //eButton
        b, //eTextView
        c, //eEditText
        d, //eImageView
        e, //eListView
        f, //eSpinner
        g, //eCheckBox
        h, //eWebView
        i, //eSwitch
        j, //eSeekBar
        k, //eCalenderView
        l, //eAddView
        m, //eProgressBar
        n, //eMapView
        o //eRadioButton
    }
}