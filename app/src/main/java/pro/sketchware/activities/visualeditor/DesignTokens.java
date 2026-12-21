package pro.sketchware.activities.visualeditor;

import android.view.animation.PathInterpolator;
import android.view.animation.TimeInterpolator;

/**
 * Per-component design tokens.
 *
 * Dimensions are expressed in Android dp and typography in sp. These values
 * are platform-adapted implementation tokens; system guidelines remain the
 * source of truth where they specify semantic roles instead of fixed numbers.
 */
public final class DesignTokens {
    private DesignTokens() {}

    public final String source;
    public final int accent;
    public final int onAccent;
    public final int background;
    public final int surface;
    public final int surfaceAlt;
    public final int text;
    public final int secondaryText;
    public final int outline;
    public final int controlHeight;
    public final int minimumTouchTarget;
    public final int radiusSmall;
    public final int radiusMedium;
    public final int radiusLarge;
    public final int spacingSmall;
    public final int spacingMedium;
    public final int spacingLarge;
    public final int bodyTextSize;
    public final int titleTextSize;
    public final int cornerStrokeWidth;
    public final float elevation;
    public final int durationFast;
    public final int durationStandard;
    public final int durationEmphasized;
    public final TimeInterpolator standardMotion;
    public final TimeInterpolator enterMotion;
    public final TimeInterpolator exitMotion;
    public final int gradientStart;
    public final int gradientEnd;
    public final boolean usesGradient;
    public final boolean squareGeometry;

    private DesignTokens(String source, int accent, int onAccent, int background,
            int surface, int surfaceAlt, int text, int secondaryText, int outline,
            int controlHeight, int minimumTouchTarget, int radiusSmall,
            int radiusMedium, int radiusLarge, int spacingSmall, int spacingMedium,
            int spacingLarge, int bodyTextSize, int titleTextSize, int cornerStrokeWidth,
            float elevation, int durationFast, int durationStandard, int durationEmphasized,
            TimeInterpolator standardMotion, TimeInterpolator enterMotion,
            TimeInterpolator exitMotion, int gradientStart, int gradientEnd,
            boolean usesGradient, boolean squareGeometry) {
        this.source = source;
        this.accent = accent;
        this.onAccent = onAccent;
        this.background = background;
        this.surface = surface;
        this.surfaceAlt = surfaceAlt;
        this.text = text;
        this.secondaryText = secondaryText;
        this.outline = outline;
        this.controlHeight = controlHeight;
        this.minimumTouchTarget = minimumTouchTarget;
        this.radiusSmall = radiusSmall;
        this.radiusMedium = radiusMedium;
        this.radiusLarge = radiusLarge;
        this.spacingSmall = spacingSmall;
        this.spacingMedium = spacingMedium;
        this.spacingLarge = spacingLarge;
        this.bodyTextSize = bodyTextSize;
        this.titleTextSize = titleTextSize;
        this.cornerStrokeWidth = cornerStrokeWidth;
        this.elevation = elevation;
        this.durationFast = durationFast;
        this.durationStandard = durationStandard;
        this.durationEmphasized = durationEmphasized;
        this.standardMotion = standardMotion;
        this.enterMotion = enterMotion;
        this.exitMotion = exitMotion;
        this.gradientStart = gradientStart;
        this.gradientEnd = gradientEnd;
        this.usesGradient = usesGradient;
        this.squareGeometry = squareGeometry;
    }

    private static TimeInterpolator curve(float x1, float y1, float x2, float y2) {
        return new PathInterpolator(x1, y1, x2, y2);
    }

    public static DesignTokens forSource(String source) {
        if ("Material 2".equals(source)) {
            return new DesignTokens(source, 0xff6200ee, 0xffffffff,
                    0xfffafafa, 0xffffffff, 0xfff1f1f1, 0xff212121,
                    0xff666666, 0xff757575, 40, 48, 4, 4, 4,
                    8, 16, 24, 14, 20, 1, 2f, 100, 200, 300,
                    curve(0.4f, 0f, 0.2f, 1f), curve(0f, 0f, 0.2f, 1f),
                    curve(0.4f, 0f, 1f, 1f), 0xff6200ee, 0xff3700b3,
                    false, true);
        }
        if ("Material 3".equals(source)) {
            return new DesignTokens(source, 0xff6750a4, 0xffffffff,
                    0xfffffbfe, 0xfffffbfe, 0xfff3edf7, 0xff1d1b20,
                    0xff49454f, 0xff79747e, 40, 48, 8, 12, 20,
                    8, 16, 24, 14, 22, 1, 1f, 100, 250, 400,
                    curve(0.2f, 0f, 0f, 1f), curve(0.2f, 0f, 0f, 1f),
                    curve(0.3f, 0f, 1f, 1f), 0xff6750a4, 0xff625b71,
                    false, false);
        }
        if ("Apple HIG · iOS 18".equals(source)) {
            return new DesignTokens(source, 0xff007aff, 0xffffffff,
                    0xfff2f2f7, 0xffffffff, 0xffe5e5ea, 0xff1c1c1e,
                    0xff636366, 0xffc6c6c8, 44, 44, 8, 12, 16,
                    8, 16, 24, 17, 22, 1, 0f, 100, 220, 320,
                    curve(0.22f, 0.61f, 0.36f, 1f), curve(0.22f, 0.61f, 0.36f, 1f),
                    curve(0.4f, 0f, 1f, 1f), 0xff007aff, 0xff0051d5,
                    false, false);
        }
        if ("Microsoft Fluent 2".equals(source)) {
            return new DesignTokens(source, 0xff0f6cbd, 0xffffffff,
                    0xfff5f5f5, 0xffffffff, 0xfff0f0f0, 0xff242424,
                    0xff616161, 0xffd1d1d1, 40, 44, 4, 6, 8,
                    8, 12, 24, 14, 20, 1, 1f, 100, 167, 250,
                    curve(0.33f, 0f, 0.67f, 1f), curve(0.1f, 0.9f, 0.2f, 1f),
                    curve(0.4f, 0f, 1f, 1f), 0xff0f6cbd, 0xff115ea3,
                    false, false);
        }
        if ("IBM Carbon".equals(source)) {
            return new DesignTokens(source, 0xff0f62fe, 0xffffffff,
                    0xfff4f4f4, 0xffffffff, 0xffe0e0e0, 0xff161616,
                    0xff525252, 0xff8d8d8d, 48, 48, 0, 0, 0,
                    8, 16, 24, 14, 20, 1, 0f, 70, 110, 150,
                    curve(0.2f, 0f, 0.38f, 0.9f), curve(0f, 0f, 0.38f, 0.9f),
                    curve(0.2f, 0f, 1f, 0.9f), 0xff0f62fe, 0xff0043ce,
                    false, true);
        }
        if ("Ant Design".equals(source)) {
            return new DesignTokens(source, 0xff1677ff, 0xffffffff,
                    0xffffffff, 0xffffffff, 0xfffafafa, 0xff000000,
                    0xff595959, 0xffd9d9d9, 40, 44, 4, 6, 8,
                    8, 16, 24, 14, 20, 1, 1f, 100, 200, 300,
                    curve(0.645f, 0.045f, 0.355f, 1f), curve(0.23f, 1f, 0.32f, 1f),
                    curve(0.755f, 0.05f, 0.855f, 0.06f), 0xff1677ff, 0xff0958d9,
                    false, false);
        }
        if ("Liquid Glass".equals(source)) {
            return new DesignTokens(source, 0xff007aff, 0xffffffff,
                    0xffeef3fa, 0x99ffffff, 0x66ffffff, 0xff17212b,
                    0xff526575, 0x66ffffff, 44, 44, 18, 22, 28,
                    8, 16, 24, 15, 22, 1, 4f, 100, 240, 360,
                    curve(0.2f, 0.8f, 0.2f, 1f), curve(0.2f, 0.8f, 0.2f, 1f),
                    curve(0.4f, 0f, 1f, 1f), 0x99ffffff, 0x22b7d7ff,
                    false, false);
        }
        if ("Frosted Glass".equals(source)) {
            return new DesignTokens(source, 0xff376eaa, 0xffffffff,
                    0xffeaf0f8, 0x99ffffff, 0x66ffffff, 0xff17212b,
                    0xff526575, 0x6690a7c2, 44, 44, 16, 20, 24,
                    8, 16, 24, 15, 22, 1, 2f, 100, 220, 320,
                    curve(0.2f, 0f, 0f, 1f), curve(0.2f, 0f, 0f, 1f),
                    curve(0.3f, 0f, 1f, 1f), 0xffdce9fb, 0xfff4e5f4,
                    false, false);
        }
        if ("Neumorphism".equals(source)) {
            return new DesignTokens(source, 0xff56657a, 0xffffffff,
                    0xffe7ebf0, 0xffe7ebf0, 0xffdce2e9, 0xff293443,
                    0xff657387, 0xffdce2e9, 44, 44, 14, 18, 24,
                    8, 16, 24, 15, 22, 0, 6f, 120, 220, 320,
                    curve(0.2f, 0f, 0f, 1f), curve(0.2f, 0f, 0f, 1f),
                    curve(0.3f, 0f, 1f, 1f), 0xfff2f5f8, 0xffdce2e9,
                    true, false);
        }
        if ("Skeuomorphism".equals(source)) {
            return new DesignTokens(source, 0xff3d6c9e, 0xffffffff,
                    0xffe9eef3, 0xfff7f9fb, 0xffdce4ec, 0xff243447,
                    0xff586b7f, 0xff9aa9b8, 44, 44, 8, 10, 14,
                    8, 16, 24, 15, 22, 1, 3f, 120, 240, 360,
                    curve(0.2f, 0f, 0f, 1f), curve(0.2f, 0f, 0f, 1f),
                    curve(0.3f, 0f, 1f, 1f), 0xffffffff, 0xffd7e0e9,
                    true, false);
        }
        if ("Flat Design".equals(source)) {
            return new DesignTokens(source, 0xff2196f3, 0xffffffff,
                    0xffffffff, 0xffffffff, 0xfff5f5f5, 0xff212121,
                    0xff666666, 0xffeeeeee, 44, 44, 0, 0, 0,
                    8, 16, 24, 15, 22, 0, 0f, 90, 160, 220,
                    curve(0.2f, 0f, 0f, 1f), curve(0.2f, 0f, 0f, 1f),
                    curve(0.3f, 0f, 1f, 1f), 0xff2196f3, 0xff1976d2,
                    false, true);
        }
        if ("Swiss Style".equals(source)) {
            return new DesignTokens(source, 0xffed1c24, 0xffffffff,
                    0xffffffff, 0xffffffff, 0xfff1f1f1, 0xff111111,
                    0xff555555, 0xff111111, 44, 44, 0, 0, 0,
                    8, 16, 32, 16, 26, 1, 0f, 100, 180, 260,
                    curve(0.2f, 0f, 0f, 1f), curve(0.2f, 0f, 0f, 1f),
                    curve(0.3f, 0f, 1f, 1f), 0xffed1c24, 0xffed1c24,
                    false, true);
        }
        if ("Brutalism".equals(source)) {
            return new DesignTokens(source, 0xffffe500, 0xff111111,
                    0xffffe500, 0xffffe500, 0xffffffff, 0xff111111,
                    0xff111111, 0xff111111, 48, 48, 0, 0, 0,
                    8, 16, 24, 16, 24, 3, 4f, 80, 140, 200,
                    curve(0.2f, 0f, 0f, 1f), curve(0.2f, 0f, 0f, 1f),
                    curve(0.3f, 0f, 1f, 1f), 0xffffe500, 0xffffe500,
                    false, true);
        }
        if ("Minimalism".equals(source)) {
            return new DesignTokens(source, 0xff444444, 0xffffffff,
                    0xffffffff, 0xffffffff, 0xfff7f7f7, 0xff202020,
                    0xff777777, 0xffe8e8e8, 44, 44, 2, 4, 6,
                    8, 16, 24, 15, 22, 0, 0f, 100, 180, 260,
                    curve(0.2f, 0f, 0f, 1f), curve(0.2f, 0f, 0f, 1f),
                    curve(0.3f, 0f, 1f, 1f), 0xffffffff, 0xffffffff,
                    false, false);
        }
        // Layout primitives inherit a neutral M3-like measurement baseline.
        return forSource("Material 3");
    }
}
