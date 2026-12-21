# Visual Editor component library

## Product rule

The editor does not select one design system for an entire project. The library exposes components grouped by their source language. Every inserted component stores its own source, variant, and optional visual treatment. One screen can therefore contain, for example, an iOS 18 button, a Material 3 card, a Fluent 2 switch, and an IBM Carbon text field.

The source filter in the component sheet is only a way to browse the library. The default `All` filter searches every source. It does not modify existing nodes or apply a theme to the project.
The editor UI itself uses the host app appearance; it does not expose a design-system selector for its own panels.

## Architecture

- `ComponentCatalog` defines component sources, available component types, categories, defaults, variants, and local visual treatments.
- `DesignTokens` provides semantic color roles, a source-specific spacing scale, typography ramp and line height, shape scale, minimum touch target, elevation, gradient profile, and separate motion durations/easing for entrance, exit, and standard interactions.
- Dark-mode source palettes are selected from the current Android UI mode. Components keep their own source palette while adapting surface and text roles.
- `ComponentRenderer` creates the Android preview widget for one node and composes an optional treatment around that node.
- `VisualEditorActivity` owns the canvas and node tree. It does not contain a project-wide design-system selector.

## Sources in the library

The initial source catalog includes Material 2, Material 3, Apple HIG / iOS 18, Microsoft Fluent 2, IBM Carbon, Ant Design, Liquid Glass, Frosted Glass, Neumorphism, Skeuomorphism, Flat Design, Swiss Style, Brutalism, Minimalism, and neutral layout primitives.

The catalog currently exposes 56 component types: text/heading/icon, buttons, input fields, switches, checkboxes, radio buttons, sliders, steppers, segmented controls, tabs, cards, list items, accordions, chips, badges, avatars, progress indicators, skeletons, app/navigation bars, navigation rail, dialogs, bottom sheets, alerts, toast and tooltip previews, menus, breadcrumbs, pagination, tables, date/time/calendar controls, images, carousel, file upload, tree, and layout primitives. These are shared semantic roles rendered through each selected source profile; this is not yet a claim that every source ships every official upstream widget or exact native implementation.

Visual-language families expose the common component roles and apply their per-node material/profile. Layout primitives are separate and do not get palette thumbnails. The component picker defaults to `All` and uses source filters for browsing only.

## Token policy and source notes

Dimensions in the Android preview are expressed in dp and text sizes in sp. A web or desktop source token is not automatically equivalent to an Android dp value; platform-specific mappings must be reviewed rather than copied blindly.

- Apple HIG: the component profile uses the iOS 18 visual language and preserves Apple's 44 pt minimum hit-area principle as a 44 dp Android preview target. The Android system font is used as a fallback; Apple's SF Pro font is not redistributed. Liquid Glass is kept as a separate visual-language source, not silently folded into iOS 18.
- Material 2 and Material 3 have separate token profiles. Material 3 uses its own role-based palette and rounded shape scale rather than inheriting the Material 2 component treatment.
- Fluent 2: the implementation has separate color, shape, spacing, elevation, and motion tokens. Fluent's official token model distinguishes global tokens from semantic alias tokens.
- IBM Carbon: the spacing profile follows Carbon's 2/4/8-based scale. Carbon motion distinguishes productive and expressive movement; the preview uses productive motion for ordinary control feedback.
- Ant Design: the profile uses Ant Design's blue primary, compact control geometry, and small-radius surfaces. The Ant Design web defaults are not treated as identical to native mobile measurements.
- Liquid Glass and Frosted Glass: on Android these are visual approximations using the app's Prismal and BlurView dependencies. They are not Apple's private native compositor, and should not be described as pixel-identical optical refraction.
- Neumorphism: the preview uses two directional software-shadow layers and a soft surface gradient. Native Android shadow rendering differs from the original multi-light design tools.
- Skeuomorphism: the preview uses top-to-bottom surface gradients, strokes, and elevation. It is not a full texture/material renderer.
- Flat Design, Swiss Style, Brutalism, and Minimalism: these are component-local style treatments. Their current pass adjusts surface, elevation, type emphasis, and geometry; advanced grid rules, expressive type layouts, and per-component style guides still need dedicated implementations.

## Component-local treatments

Treatments such as Liquid Glass, Frosted Glass, Neumorphism, Skeuomorphism, Flat Design, Swiss Style, Brutalism, and Minimalism are selectable on an individual node from its Properties panel. They do not overwrite the source family or change other components.

Gradients are used only by styles that call for them. The default Material, Apple, Fluent, Carbon, and Ant profiles do not add decorative gradients to every control. Motion profiles define separate fast, standard, and emphasized durations with source-appropriate easing.

## Current implementation boundary

The current renderer covers the shared mobile component set and the first pass of the source token profiles. Dark-mode surface/text roles are wired into the renderer; exact per-system dark color ramps and high-contrast variants still need a full conformance pass. The inspector currently exposes text, variant, enabled/disabled state, and a per-component treatment. The canvas uses a component tree and supports nesting inside Row, Column, and Container primitives. The component renderer includes interactive previews for switches, segmented tabs, steppers, accordions, menus, date/time pickers, dialogs, bottom sheets, toast samples, and file picking. The editor chrome resolves the host app's Material 3 or Frosted Glass theme instead of adding a project-wide design-system selector.

This is not yet a complete standards conformance suite. Remaining work includes source-by-source inventory completeness, source-native typography asset handling, Dynamic Type and font scaling, high-contrast mode, exact per-component state machines and keyboard/focus behavior, complete native accessibility semantics, responsive/adaptive breakpoints, component export/code-generation, persistent project/document storage, drag-and-drop/reordering, and automated visual regression testing. The current editor canvas remains an in-memory prototype model and is not connected to Sketchware's project XML / code generation pipeline yet. On Android, iOS SF Pro and Microsoft Segoe UI are not redistributed; the renderer uses the platform sans-serif fallback. Liquid Glass uses Prismal/BlurView on Android and does not provide Apple's private compositor or true optical refraction. Neumorphism is still a layered surface approximation rather than a physically accurate dual-light/shadow renderer.

Do not label a source as fully standards-conformant until its tokens, visual snapshots, interaction states, accessibility, and export behavior have been checked against the upstream specification. New components should be added only with a real preview renderer and a documented source profile.
