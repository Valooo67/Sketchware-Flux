# Visual Editor component library

## Product rule

The editor does not select one design system for an entire project. The library exposes components grouped by their source language. Every inserted component stores its own source, variant, and optional visual treatment. One screen can therefore contain, for example, an iOS 18 button, a Material 3 card, a Fluent 2 switch, and an IBM Carbon text field.

The source filter in the component sheet is only a way to browse the library. It does not modify existing nodes or apply a theme to the project.

## Architecture

- `ComponentCatalog` defines component sources, available component types, categories, defaults, variants, and local visual treatments.
- `DesignTokens` provides the source-specific palette, geometry, spacing, typography, target size, elevation, gradients, and motion timing/easing profile.
- `ComponentRenderer` creates the Android preview widget for one node and composes an optional treatment around that node.
- `VisualEditorActivity` owns the canvas and node tree. It does not contain a project-wide design-system selector.

## Sources in the library

The initial source catalog includes Material 2, Material 3, Apple HIG / iOS 18, Microsoft Fluent 2, IBM Carbon, Ant Design, Liquid Glass, Frosted Glass, Neumorphism, Skeuomorphism, Flat Design, Swiss Style, Brutalism, Minimalism, and neutral layout primitives.

The same basic component roles are available across the six design-system families. Visual-language families expose a focused set of surface and control components. Layout primitives are separate and do not get fake visual previews.

## Token policy and source notes

Dimensions in the Android preview are expressed in dp and text sizes in sp. A web or desktop source token is not automatically equivalent to an Android dp value; platform-specific mappings must be reviewed rather than copied blindly.

- Apple HIG: the component profile uses the iOS 18 visual language and preserves Apple's 44 pt minimum hit-area principle as a 44 dp Android preview target. The Android system font is used as a fallback; Apple's SF Pro font is not redistributed. Liquid Glass is kept as a separate visual-language source, not silently folded into iOS 18.
- Material 2 and Material 3 have separate token profiles. Material 3 uses its own role-based palette and rounded shape scale rather than inheriting the Material 2 component treatment.
- Fluent 2: the implementation has separate color, shape, spacing, elevation, and motion tokens. Fluent's official token model distinguishes global tokens from semantic alias tokens.
- IBM Carbon: the spacing profile follows Carbon's 2/4/8-based scale. Carbon motion distinguishes productive and expressive movement; the preview uses productive motion for ordinary control feedback.
- Ant Design: the profile uses Ant Design's blue primary, compact control geometry, and small-radius surfaces. The Ant Design web defaults are not treated as identical to native mobile measurements.
- Liquid Glass and Frosted Glass: on Android these are visual approximations using the app's Prismal and BlurView dependencies. They are not Apple's private native compositor, and should not be described as pixel-identical optical refraction.
- Neumorphism and Skeuomorphism: the preview models their characteristic surfaces, gradients, strokes, and elevation. Native Android shadow rendering differs from the original multi-light design tools, so these previews are visual implementations rather than a universal renderer.

## Component-local treatments

Treatments such as Liquid Glass, Frosted Glass, Neumorphism, Skeuomorphism, Flat Design, Swiss Style, Brutalism, and Minimalism are selectable on an individual node from its Properties panel. They do not overwrite the source family or change other components.

Gradients are used only by styles that call for them. The default Material, Apple, Fluent, Carbon, and Ant profiles do not add decorative gradients to every control. Motion profiles define separate fast, standard, and emphasized durations with source-appropriate easing.

## Current implementation boundary

The current renderer covers the common mobile component set and the first pass of the source token profiles. It is not yet a complete standards conformance suite. Native control behavior, dark/high-contrast modes, Dynamic Type, platform-specific typography, complex state machines, and exact parity with every version of every upstream library still require separate validation. New components should be added only with a real preview renderer and a documented source profile.
