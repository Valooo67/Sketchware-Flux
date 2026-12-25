package pro.sketchware.activities.visualeditor;

import android.content.Context;
import android.util.TypedValue;
import android.view.animation.PathInterpolator;
import android.animation.TimeInterpolator;

/**
 * Per-component design tokens.
 *
 * Dimensions are expressed in Android dp and typography in sp. These values
 * are platform-adapted implementation tokens; system guidelines remain the
 * source of truth where they specify semantic roles instead of fixed numbers.
 */
public final class DesignTokens {
    /** Semantic color roles exposed to component renderers. */
    public static final class ColorRoles {
        public final int primary, onPrimary, primaryContainer, onPrimaryContainer;
        public final int secondary, onSecondary, surface, surfaceContainer, surfaceVariant;
        public final int onSurface, onSurfaceVariant, outline, error, success, warning;
        private ColorRoles(int primary, int onPrimary, int primaryContainer,
                int onPrimaryContainer, int secondary, int onSecondary, int surface,
                int surfaceContainer, int surfaceVariant, int onSurface,
                int onSurfaceVariant, int outline, int error, int success, int warning) {
            this.primary = primary; this.onPrimary = onPrimary;
            this.primaryContainer = primaryContainer; this.onPrimaryContainer = onPrimaryContainer;
            this.secondary = secondary; this.onSecondary = onSecondary;
            this.surface = surface; this.surfaceContainer = surfaceContainer;
            this.surfaceVariant = surfaceVariant; this.onSurface = onSurface;
            this.onSurfaceVariant = onSurfaceVariant; this.outline = outline;
            this.error = error; this.success = success; this.warning = warning;
        }
    }

    /** Source-specific spacing tokens. Values are platform-adapted dp. */
    public static final class SpacingScale {
        private final int[] values;
        private SpacingScale(int[] values) { this.values = values.clone(); }
        public int get(int index) {
            if (values.length == 0) return 0;
            return values[Math.max(0, Math.min(index, values.length - 1))];
        }
        public int size() { return values.length; }
        public int[] toArray() { return values.clone(); }
    }

    /** Font stack and type ramp. Android uses its native fallback font. */
    public static final class TypographyScale {
        public final String fontFamily;
        public final int captionSize, bodySize, bodyLineHeight, titleSize, titleLineHeight;
        private TypographyScale(String fontFamily, int captionSize, int bodySize,
                int bodyLineHeight, int titleSize, int titleLineHeight) {
            this.fontFamily = fontFamily; this.captionSize = captionSize;
            this.bodySize = bodySize; this.bodyLineHeight = bodyLineHeight;
            this.titleSize = titleSize; this.titleLineHeight = titleLineHeight;
        }
    }

    public static final class ShapeScale {
        public final int small, medium, large, full, stroke;
        private ShapeScale(int small, int medium, int large, int full, int stroke) {
            this.small = small; this.medium = medium; this.large = large;
            this.full = full; this.stroke = stroke;
        }
    }

    public static final class MotionScale {
        public final int fast, standard, emphasized;
        public final TimeInterpolator standardEasing, entranceEasing, exitEasing;
        public final float springDampingRatio, springStiffness;
        private MotionScale(int fast, int standard, int emphasized,
                TimeInterpolator standardEasing, TimeInterpolator entranceEasing,
                TimeInterpolator exitEasing, float springDampingRatio, float springStiffness) {
            this.fast = fast; this.standard = standard; this.emphasized = emphasized;
            this.standardEasing = standardEasing; this.entranceEasing = entranceEasing;
            this.exitEasing = exitEasing; this.springDampingRatio = springDampingRatio;
            this.springStiffness = springStiffness;
        }
    }

    public static final class GradientScale {
        public final boolean enabled;
        public final int start, end, angleDegrees;
        private GradientScale(boolean enabled, int start, int end, int angleDegrees) {
            this.enabled = enabled; this.start = start; this.end = end;
            this.angleDegrees = angleDegrees;
        }
    }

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
    public final boolean darkMode;
    public final ColorRoles colors;
    public final SpacingScale spacingScale;
    public final TypographyScale typographyScale;
    public final ShapeScale shapeScale;
    public final MotionScale motionScale;
    public final GradientScale gradientScale;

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
        this.darkMode = false;
        this.colors = createColorRoles(source, false, accent, onAccent, surface,
                surfaceAlt, text, secondaryText, outline);
        this.spacingScale = new SpacingScale(spacingValues(source));
        this.typographyScale = typographyFor(source, bodyTextSize, titleTextSize);
        this.shapeScale = new ShapeScale(radiusSmall, radiusMedium, radiusLarge, 999, cornerStrokeWidth);
        this.motionScale = new MotionScale(durationFast, durationStandard, durationEmphasized,
                standardMotion, enterMotion, exitMotion,
                springDampingFor(source), springStiffnessFor(source));
        this.gradientScale = new GradientScale(usesGradient, gradientStart, gradientEnd,
                "Skeuomorphism".equals(source) ? 90 : 0);
    }

    /**
     * Material 3 must read semantic colors from the Activity theme. On Android 12+
     * that theme is overlaid by Monet; hard-coded preview tokens would otherwise
     * ignore the user's wallpaper palette even though the app theme is dynamic.
     */
    private DesignTokens(DesignTokens base, ColorRoles roles, boolean dark) {
        this.source = base.source;
        this.accent = roles.primary;
        this.onAccent = roles.onPrimary;
        this.background = roles.surface;
        this.surface = roles.surface;
        this.surfaceAlt = roles.surfaceContainer;
        this.text = roles.onSurface;
        this.secondaryText = roles.onSurfaceVariant;
        this.outline = roles.outline;
        this.controlHeight = base.controlHeight;
        this.minimumTouchTarget = base.minimumTouchTarget;
        this.radiusSmall = base.radiusSmall;
        this.radiusMedium = base.radiusMedium;
        this.radiusLarge = base.radiusLarge;
        this.spacingSmall = base.spacingSmall;
        this.spacingMedium = base.spacingMedium;
        this.spacingLarge = base.spacingLarge;
        this.bodyTextSize = base.bodyTextSize;
        this.titleTextSize = base.titleTextSize;
        this.cornerStrokeWidth = base.cornerStrokeWidth;
        this.elevation = base.elevation;
        this.durationFast = base.durationFast;
        this.durationStandard = base.durationStandard;
        this.durationEmphasized = base.durationEmphasized;
        this.standardMotion = base.standardMotion;
        this.enterMotion = base.enterMotion;
        this.exitMotion = base.exitMotion;
        this.gradientStart = base.gradientStart;
        this.gradientEnd = base.gradientEnd;
        this.usesGradient = base.usesGradient;
        this.squareGeometry = base.squareGeometry;
        this.darkMode = dark;
        this.colors = roles;
        this.spacingScale = base.spacingScale;
        this.typographyScale = base.typographyScale;
        this.shapeScale = base.shapeScale;
        this.motionScale = base.motionScale;
        this.gradientScale = base.gradientScale;
    }

    private DesignTokens(DesignTokens base, boolean dark) {
        this.source = base.source;
        this.accent = base.accent;
        this.onAccent = base.onAccent;
        int[] palette = dark ? darkPalette(base.source) : new int[] {
                base.background, base.surface, base.surfaceAlt, base.text,
                base.secondaryText, base.outline
        };
        this.background = palette[0];
        this.surface = palette[1];
        this.surfaceAlt = palette[2];
        this.text = palette[3];
        this.secondaryText = palette[4];
        this.outline = palette[5];
        this.controlHeight = base.controlHeight;
        this.minimumTouchTarget = base.minimumTouchTarget;
        this.radiusSmall = base.radiusSmall;
        this.radiusMedium = base.radiusMedium;
        this.radiusLarge = base.radiusLarge;
        this.spacingSmall = base.spacingSmall;
        this.spacingMedium = base.spacingMedium;
        this.spacingLarge = base.spacingLarge;
        this.bodyTextSize = base.bodyTextSize;
        this.titleTextSize = base.titleTextSize;
        this.cornerStrokeWidth = base.cornerStrokeWidth;
        this.elevation = base.elevation;
        this.durationFast = base.durationFast;
        this.durationStandard = base.durationStandard;
        this.durationEmphasized = base.durationEmphasized;
        this.standardMotion = base.standardMotion;
        this.enterMotion = base.enterMotion;
        this.exitMotion = base.exitMotion;
        this.gradientStart = base.gradientStart;
        this.gradientEnd = base.gradientEnd;
        this.usesGradient = base.usesGradient;
        this.squareGeometry = base.squareGeometry;
        this.darkMode = dark;
        this.colors = createColorRoles(base.source, dark, accent, onAccent, surface,
                surfaceAlt, text, secondaryText, outline);
        this.spacingScale = base.spacingScale;
        this.typographyScale = base.typographyScale;
        this.shapeScale = base.shapeScale;
        this.motionScale = base.motionScale;
        this.gradientScale = base.gradientScale;
    }

    private static ColorRoles createColorRoles(String source, boolean dark,
            int fallbackPrimary, int fallbackOnPrimary, int fallbackSurface,
            int fallbackSurfaceContainer, int fallbackOnSurface,
            int fallbackOnSurfaceVariant, int fallbackOutline) {
        int primary = fallbackPrimary;
        int onPrimary = fallbackOnPrimary;
        int primaryContainer = fallbackSurfaceContainer;
        int onPrimaryContainer = fallbackOnSurface;
        int secondary = fallbackPrimary;
        int onSecondary = fallbackOnPrimary;
        int surface = fallbackSurface;
        int surfaceContainer = fallbackSurfaceContainer;
        int surfaceVariant = fallbackSurfaceContainer;
        int onSurface = fallbackOnSurface;
        int onSurfaceVariant = fallbackOnSurfaceVariant;
        int outline = fallbackOutline;
        int error = 0xffba1a1a;
        int success = 0xff2e7d32;
        int warning = 0xffed6c02;

        if ("Material 3".equals(source)) {
            if (dark) {
                primary = 0xffd0bcff; onPrimary = 0xff381e72;
                primaryContainer = 0xff4f378b; onPrimaryContainer = 0xffeaddff;
                secondary = 0xffccc2dc; onSecondary = 0xff332d41;
                surface = 0xff141218; surfaceContainer = 0xff211f26;
                surfaceVariant = 0xff49454f; onSurface = 0xffe6e0e9;
                onSurfaceVariant = 0xffcac4d0; outline = 0xff938f99;
                error = 0xfff2b8b5;
            } else {
                primary = 0xff6750a4; onPrimary = 0xffffffff;
                primaryContainer = 0xffeaddff; onPrimaryContainer = 0xff21005d;
                secondary = 0xff625b71; onSecondary = 0xffffffff;
                surface = 0xfffffbfe; surfaceContainer = 0xfff3edf7;
                surfaceVariant = 0xffe7e0ec; onSurface = 0xff1d1b20;
                onSurfaceVariant = 0xff49454f; outline = 0xff79747e;
                error = 0xffb3261e;
            }
        } else if ("Material 2".equals(source)) {
            if (dark) {
                primary = 0xffbb86fc; onPrimary = 0xff000000;
                primaryContainer = 0xff3700b3; onPrimaryContainer = 0xffeaddff;
                secondary = 0xff03dac6; onSecondary = 0xff003731;
                surface = 0xff121212; surfaceContainer = 0xff1e1e1e;
                surfaceVariant = 0xff2d2d2d; onSurface = 0xffffffff;
                onSurfaceVariant = 0xffb3b3b3; outline = 0xff555555;
                error = 0xffcf6679;
            } else {
                primary = 0xff6200ee; onPrimary = 0xffffffff;
                primaryContainer = 0xffede7f6; onPrimaryContainer = 0xff311b92;
                secondary = 0xff018786; onSecondary = 0xffffffff;
                surface = 0xffffffff; surfaceContainer = 0xfff1f1f1;
                surfaceVariant = 0xffeeeeee; onSurface = 0xff212121;
                onSurfaceVariant = 0xff666666; outline = 0xff757575;
                error = 0xffb00020;
            }
        } else if ("Apple HIG · iOS 18".equals(source)) {
            if (dark) {
                primary = 0xff0a84ff; onPrimary = 0xffffffff;
                primaryContainer = 0xff12365a; onPrimaryContainer = 0xffd5e8ff;
                secondary = 0xffbf5af2; onSecondary = 0xff2b123d;
                surface = 0xff000000; surfaceContainer = 0xff1c1c1e;
                surfaceVariant = 0xff2c2c2e; onSurface = 0xffffffff;
                onSurfaceVariant = 0xff98989d; outline = 0xff48484a;
                error = 0xffff453a; success = 0xff30d158; warning = 0xffff9f0a;
            } else {
                primary = 0xff007aff; onPrimary = 0xffffffff;
                primaryContainer = 0xffd6eaff; onPrimaryContainer = 0xff003b73;
                secondary = 0xff5856d6; onSecondary = 0xffffffff;
                surface = 0xfff2f2f7; surfaceContainer = 0xffffffff;
                surfaceVariant = 0xffe5e5ea; onSurface = 0xff1c1c1e;
                onSurfaceVariant = 0xff636366; outline = 0xffc6c6c8;
                error = 0xffff3b30; success = 0xff34c759; warning = 0xffff9500;
            }
        } else if ("Microsoft Fluent 2".equals(source)) {
            if (dark) {
                primary = 0xff479ef5; onPrimary = 0xff001e3b;
                primaryContainer = 0xff0c3b66; onPrimaryContainer = 0xffcfe4fa;
                secondary = 0xff8ab4dc; onSecondary = 0xff102b45;
                surface = 0xff1c1c1c; surfaceContainer = 0xff292929;
                surfaceVariant = 0xff333333; onSurface = 0xfff5f5f5;
                onSurfaceVariant = 0xffd1d1d1; outline = 0xff666666;
            } else {
                primary = 0xff0f6cbd; onPrimary = 0xffffffff;
                primaryContainer = 0xffdcecf8; onPrimaryContainer = 0xff0c3b66;
                secondary = 0xff115ea3; onSecondary = 0xffffffff;
                surface = 0xfff5f5f5; surfaceContainer = 0xffffffff;
                surfaceVariant = 0xfff0f0f0; onSurface = 0xff242424;
                onSurfaceVariant = 0xff616161; outline = 0xffd1d1d1;
            }
        } else if ("IBM Carbon".equals(source)) {
            if (dark) {
                primary = 0xff78a9ff; onPrimary = 0xff002d9c;
                primaryContainer = 0xff002d9c; onPrimaryContainer = 0xffd0e2ff;
                secondary = 0xffa6c8ff; onSecondary = 0xff001d6c;
                surface = 0xff161616; surfaceContainer = 0xff262626;
                surfaceVariant = 0xff393939; onSurface = 0xfff4f4f4;
                onSurfaceVariant = 0xffc6c6c6; outline = 0xff6f6f6f;
            } else {
                primary = 0xff0f62fe; onPrimary = 0xffffffff;
                primaryContainer = 0xffd0e2ff; onPrimaryContainer = 0xff001d6c;
                secondary = 0xff0043ce; onSecondary = 0xffffffff;
                surface = 0xfff4f4f4; surfaceContainer = 0xffffffff;
                surfaceVariant = 0xffe0e0e0; onSurface = 0xff161616;
                onSurfaceVariant = 0xff525252; outline = 0xff8d8d8d;
            }
        } else if ("Ant Design".equals(source)) {
            if (dark) {
                primary = 0xff1668dc; onPrimary = 0xffffffff;
                primaryContainer = 0xff111a2c; onPrimaryContainer = 0xffd2e3ff;
                secondary = 0xff3c89e8; onSecondary = 0xff001a3a;
                surface = 0xff141414; surfaceContainer = 0xff1f1f1f;
                surfaceVariant = 0xff303030; onSurface = 0xfff0f0f0;
                onSurfaceVariant = 0xffb3b3b3; outline = 0xff424242;
            } else {
                primary = 0xff1677ff; onPrimary = 0xffffffff;
                primaryContainer = 0xffe6f4ff; onPrimaryContainer = 0xff003eb3;
                secondary = 0xff4096ff; onSecondary = 0xffffffff;
                surface = 0xffffffff; surfaceContainer = 0xfffafafa;
                surfaceVariant = 0xfff5f5f5; onSurface = 0xff000000;
                onSurfaceVariant = 0xff595959; outline = 0xffd9d9d9;
            }
        }

        return new ColorRoles(primary, onPrimary, primaryContainer, onPrimaryContainer,
                secondary, onSecondary, surface, surfaceContainer, surfaceVariant,
                onSurface, onSurfaceVariant, outline, error, success, warning);
    }

    private static float springDampingFor(String source) {
        if ("Apple HIG · iOS 18".equals(source)) return 0.82f;
        if ("Material 3".equals(source)) return 0.92f;
        if ("Liquid Glass".equals(source)) return 0.78f;
        return 1f;
    }

    private static float springStiffnessFor(String source) {
        if ("Apple HIG · iOS 18".equals(source)) return 380f;
        if ("Material 3".equals(source)) return 420f;
        if ("Liquid Glass".equals(source)) return 340f;
        return 400f;
    }

    private static int[] spacingValues(String source) {
        if ("IBM Carbon".equals(source))
            return new int[] {2, 4, 8, 12, 16, 24, 32, 40, 48, 64, 80, 96, 160};
        if ("Microsoft Fluent 2".equals(source))
            return new int[] {2, 4, 6, 8, 12, 16, 20, 24, 32, 40, 48};
        if ("Ant Design".equals(source))
            return new int[] {4, 8, 12, 16, 20, 24, 32, 40, 48, 64};
        if ("Apple HIG · iOS 18".equals(source))
            return new int[] {4, 8, 12, 16, 20, 24, 32, 40, 44};
        if ("Material 2".equals(source))
            return new int[] {4, 8, 16, 24, 32, 48, 64};
        if ("Material 3".equals(source))
            return new int[] {4, 8, 12, 16, 24, 32, 48, 64, 96};
        return new int[] {4, 8, 12, 16, 24, 32, 48};
    }

    private static TypographyScale typographyFor(String source, int body, int title) {
        // Fluent 2 recommends each host platform's native system typeface.
        // On Android this resolves to the platform sans-serif family.
        if ("Microsoft Fluent 2".equals(source))
            return new TypographyScale("sans-serif", 12, 14, 20, 20, 26);
        // Carbon uses IBM Plex Sans; ComponentRenderer loads the bundled OFL font.
        if ("IBM Carbon".equals(source))
            return new TypographyScale("IBM Plex Sans", 12, 14, 20, 20, 28);
        if ("Ant Design".equals(source))
            return new TypographyScale("sans-serif", 12, 14, 22, 20, 28);
        if ("Apple HIG · iOS 18".equals(source))
            return new TypographyScale("sans-serif", 12, 17, 22, 22, 28);
        return new TypographyScale("sans-serif", 12, body, 20, title, 28);
    }

    private static int[] darkPalette(String source) {
        if ("Apple HIG · iOS 18".equals(source))
            return new int[] {0xff000000, 0xff1c1c1e, 0xff2c2c2e, 0xffffffff, 0xff98989d, 0xff48484a};
        if ("Material 2".equals(source))
            return new int[] {0xff121212, 0xff1e1e1e, 0xff2d2d2d, 0xffffffff, 0xffb3b3b3, 0xff555555};
        if ("Material 3".equals(source))
            return new int[] {0xff141218, 0xff141218, 0xff36343b, 0xffe6e1e5, 0xffcac4d0, 0xff938f99};
        if ("Microsoft Fluent 2".equals(source))
            return new int[] {0xff1c1c1c, 0xff292929, 0xff333333, 0xfff5f5f5, 0xffd1d1d1, 0xff666666};
        if ("IBM Carbon".equals(source))
            return new int[] {0xff161616, 0xff262626, 0xff393939, 0xfff4f4f4, 0xffc6c6c6, 0xff6f6f6f};
        if ("Ant Design".equals(source))
            return new int[] {0xff141414, 0xff1f1f1f, 0xff303030, 0xfff0f0f0, 0xffb3b3b3, 0xff424242};
        return new int[] {0xff17191d, 0xff252a31, 0xff343b45, 0xfff4f6fa, 0xffc3cad4, 0xff68758a};
    }

    private static TimeInterpolator curve(float x1, float y1, float x2, float y2) {
        return new PathInterpolator(x1, y1, x2, y2);
    }

    private static int resolveThemeColor(Context context, int attribute, int fallback) {
        TypedValue value = new TypedValue();
        if (!context.getTheme().resolveAttribute(attribute, value, true)) return fallback;
        if (value.resourceId != 0) {
            try {
                return androidx.core.content.ContextCompat.getColor(context, value.resourceId);
            } catch (RuntimeException ignored) {
                return fallback;
            }
        }
        return value.data;
    }

    private static ColorRoles resolveMaterial3Colors(Context context, boolean dark) {
        ColorRoles fallback = createColorRoles("Material 3", dark,
                0xff6750a4, 0xffffffff,
                dark ? 0xff141218 : 0xfffffbfe,
                dark ? 0xff211f26 : 0xfff3edf7,
                dark ? 0xffe6e0e9 : 0xff1d1b20,
                dark ? 0xffcac4d0 : 0xff49454f,
                dark ? 0xff938f99 : 0xff79747e);
        int primary = resolveThemeColor(context,
                androidx.appcompat.R.attr.colorPrimary, fallback.primary);
        int onPrimary = resolveThemeColor(context,
                com.google.android.material.R.attr.colorOnPrimary, fallback.onPrimary);
        int primaryContainer = resolveThemeColor(context,
                com.google.android.material.R.attr.colorPrimaryContainer, fallback.primaryContainer);
        int onPrimaryContainer = resolveThemeColor(context,
                com.google.android.material.R.attr.colorOnPrimaryContainer, fallback.onPrimaryContainer);
        int secondary = resolveThemeColor(context,
                com.google.android.material.R.attr.colorSecondary, fallback.secondary);
        int onSecondary = resolveThemeColor(context,
                com.google.android.material.R.attr.colorOnSecondary, fallback.onSecondary);
        int surface = resolveThemeColor(context,
                com.google.android.material.R.attr.colorSurface, fallback.surface);
        int surfaceContainer = resolveThemeColor(context,
                com.google.android.material.R.attr.colorSurfaceContainer, fallback.surfaceContainer);
        int surfaceVariant = resolveThemeColor(context,
                com.google.android.material.R.attr.colorSurfaceVariant, fallback.surfaceVariant);
        int onSurface = resolveThemeColor(context,
                com.google.android.material.R.attr.colorOnSurface, fallback.onSurface);
        int onSurfaceVariant = resolveThemeColor(context,
                com.google.android.material.R.attr.colorOnSurfaceVariant, fallback.onSurfaceVariant);
        int outline = resolveThemeColor(context,
                com.google.android.material.R.attr.colorOutline, fallback.outline);
        // Material 3 keeps the semantic error role stable; Monet primarily
        // changes accent and surface roles, so retain the source error palette.
        return new ColorRoles(primary, onPrimary, primaryContainer, onPrimaryContainer,
                secondary, onSecondary, surface, surfaceContainer, surfaceVariant,
                onSurface, onSurfaceVariant, outline, fallback.error,
                fallback.success, fallback.warning);
    }

    public static DesignTokens forSource(Context context, String source, boolean darkMode) {
        if ("Material 3".equals(source) && context != null) {
            DesignTokens base = forSource(source);
            return new DesignTokens(base, resolveMaterial3Colors(context, darkMode), darkMode);
        }
        return forSource(source, darkMode);
    }

    public static DesignTokens forSource(String source, boolean darkMode) {
        DesignTokens base = forSource(source);
        return darkMode ? new DesignTokens(base, true) : base;
    }

    public static DesignTokens forSource(String source) {
        if ("Material 2".equals(source)) {
            return new DesignTokens(source, 0xff6200ee, 0xffffffff,
                    0xfffafafa, 0xffffffff, 0xfff1f1f1, 0xff212121,
                    0xff666666, 0xff757575, 36, 48, 4, 4, 4,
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
                    0xff616161, 0xffd1d1d1, 32, 44, 4, 6, 8,
                    8, 12, 16, 14, 20, 1, 0f, 100, 167, 250,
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
                    0xff595959, 0xffd9d9d9, 32, 44, 4, 6, 8,
                    8, 16, 24, 14, 20, 1, 0f, 100, 200, 300,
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
