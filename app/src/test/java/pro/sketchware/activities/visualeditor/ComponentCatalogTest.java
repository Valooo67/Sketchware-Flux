package pro.sketchware.activities.visualeditor;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class ComponentCatalogTest {

    @Test
    public void designSystemsAndTreatmentsAreSeparate() {
        assertTrue(ComponentCatalog.isKnownSource("Material 3"));
        assertTrue(ComponentCatalog.isKnownSource("Apple HIG · iOS 18"));
        assertFalse(ComponentCatalog.isKnownSource("Liquid Glass"));
        assertTrue(contains(ComponentCatalog.getTreatments(), "Liquid Glass"));
        assertTrue(contains(ComponentCatalog.getTreatments(), "Frosted Glass"));
    }

    @Test
    public void buttonVariantsFollowTheSelectedDesignSystem() {
        assertEquals("Contained", ComponentCatalog.getVariants("Material 2", "Button").get(0));
        assertEquals("Filled", ComponentCatalog.getVariants("Material 3", "Button").get(0));
        assertEquals("Gray", ComponentCatalog.getVariants("Apple HIG · iOS 18", "Button").get(1));
        assertEquals("Subtle", ComponentCatalog.getVariants("Microsoft Fluent 2", "Button").get(2));
        assertEquals("Tertiary", ComponentCatalog.getVariants("IBM Carbon", "Button").get(2));
        assertEquals("Dashed", ComponentCatalog.getVariants("Ant Design", "Button").get(2));
    }

    @Test
    public void newlyInstalledDesignSystemsAreAvailableAsDistinctSources() {
        for (String source : new String[] {
                "Material 3 Expressive", "Compose Material 3", "Neumorphism",
                "Neo-Brutalism", "Retro / Synthwave", "Glassmorphism", "Frosted Glass"
        }) {
            assertTrue(source, ComponentCatalog.isKnownSource(source));
            assertFalse(source, ComponentCatalog.getEntries(source, "").isEmpty());
        }
    }

    @Test
    public void material3ExpressiveExposesOnlyItsOfficialWidgetVariants() {
        assertEquals("Filled", ComponentCatalog.getVariants(
                "Material 3 Expressive", "Button").get(0));
        assertEquals("Outlined", ComponentCatalog.getVariants(
                "Material 3 Expressive", "Button").get(2));
        assertEquals("Filled", ComponentCatalog.getVariants(
                "Material 3 Expressive", "Icon Button").get(0));
        assertEquals("Large", ComponentCatalog.getVariants(
                "Material 3 Expressive", "Floating Action Button").get(2));
        assertEquals("Expressive", ComponentCatalog.getVariants(
                "Material 3 Expressive", "Bottom Navigation").get(0));
    }

    @Test
    public void nativeStylePacksExposePerControlStyles() {
        assertEquals("Inset", ComponentCatalog.getVariants("Neumorphism", "Text Field").get(0));
        assertEquals("Hard Shadow", ComponentCatalog.getVariants("Neo-Brutalism", "Card").get(0));
        assertEquals("Neon", ComponentCatalog.getVariants("Retro / Synthwave", "Button").get(0));
        assertEquals("Glass", ComponentCatalog.getVariants("Glassmorphism", "Card").get(0));
        assertEquals("Frosted", ComponentCatalog.getVariants("Frosted Glass", "Card").get(0));
    }

    @Test
    public void fluentOriginalWidgetsAreActuallyExposedInThePalette() {
        for (String type : new String[] {
                "Dialog", "Tooltip", "Pagination", "Breadcrumb", "Calendar",
                "Alert", "Accordion", "Top App Bar", "Navigation Rail"
        }) {
            assertTrue(type, FluxPalette.isCanvasComponent("Microsoft Fluent 2", type));
        }
        assertFalse(FluxPalette.isCanvasComponent("Apple HIG · iOS 18", "Tooltip"));
        assertFalse(FluxPalette.isCanvasComponent("Material 3 Expressive", "Dialog"));
    }

    @Test
    public void liquidGlassPaletteContainsItsImplementedInteractiveControls() {
        for (String type : new String[] {
                "Button", "Icon Button", "Floating Action Button", "Card",
                "Text Field", "Search Field", "Switch", "Slider", "Tabs",
                "Segmented Control", "Bottom Navigation"
        }) {
            assertTrue(type, FluxPalette.isCanvasComponent("Apple Liquid Glass · iOS 27", type));
        }
    }

    @Test
    public void nativeComponentVariantsResolveToGeneratedProjectStyles() {
        assertEquals("@style/Widget.Flux.FrostedGlass.Button.ClearFrost",
                FluxPalette.getStyleResourceFor("Frosted Glass", "Button", "Clear Frost"));
        assertEquals("@style/Widget.Flux.FrostedGlass.Card.DenseFrost",
                FluxPalette.getStyleResourceFor("Frosted Glass", "Card", "Dense Frost"));
        assertEquals("@style/Widget.Flux.Neumorphism.TextField.Underline",
                FluxPalette.getStyleResourceFor("Neumorphism", "Text Field", "Underline"));
        assertEquals("@style/Widget.Flux.Synthwave.Button.Neon",
                FluxPalette.getStyleResourceFor("Retro / Synthwave", "Button", "Neon"));
        assertEquals("@style/Widget.Flux.Glassmorphism.TextField.Borderless",
                FluxPalette.getStyleResourceFor("Glassmorphism", "Search Field", "Borderless"));
        assertEquals("@style/Widget.FluxCarbon.Button",
                FluxPalette.getStyleResourceFor("IBM Carbon", "Button", "Primary"));
        assertEquals("@style/Widget.FluxCarbon.CheckBox",
                FluxPalette.getStyleResourceFor("IBM Carbon", "Checkbox", "Default"));
        assertEquals("@style/Widget.FluxCarbon.Button.Secondary",
                FluxPalette.getStyleResourceFor("IBM Carbon", "Button", "Secondary"));
        assertEquals("@style/Widget.FluxCarbon.Card.Clickable",
                FluxPalette.getStyleResourceFor("IBM Carbon", "Card", "Clickable"));
        assertEquals("@style/Widget.FluxCarbon.TextField.Underlined",
                FluxPalette.getStyleResourceFor("IBM Carbon", "Text Field", "Underlined"));
        assertEquals("@style/Widget.FluxCarbon.Chip.Tag",
                FluxPalette.getStyleResourceFor("IBM Carbon", "Chip", "Tag"));
        assertEquals("@style/Widget.FluxCarbon.ListItem.TwoLines",
                FluxPalette.getStyleResourceFor("IBM Carbon", "List Item", "Two lines"));
        assertEquals("@style/Widget.FluxCarbon.Tabs.Plain",
                FluxPalette.getStyleResourceFor("IBM Carbon", "Tabs", "Plain"));
        assertEquals("@style/Widget.FluxAnt.Button.Dashed",
                FluxPalette.getStyleResourceFor("Ant Design", "Button", "Dashed"));
        assertEquals("@style/Widget.FluxAnt.Card.Hoverable",
                FluxPalette.getStyleResourceFor("Ant Design", "Card", "Hoverable"));
        assertEquals("@style/Widget.FluxAnt.TextField.Borderless",
                FluxPalette.getStyleResourceFor("Ant Design", "Text Field", "Borderless"));
        assertEquals("@style/Widget.FluxAnt.Chip.Closable",
                FluxPalette.getStyleResourceFor("Ant Design", "Chip", "Closable"));
        assertEquals("@style/Widget.FluxAnt.ListItem.Meta",
                FluxPalette.getStyleResourceFor("Ant Design", "List Item", "Meta"));
    }

    @Test
    public void structuralComponentsDoNotShowVisualPreviews() {
        List<ComponentCatalog.Entry> entries = ComponentCatalog.getEntries("Layout primitives", "");
        assertEquals(4, entries.size());
        for (ComponentCatalog.Entry entry : entries) {
            assertFalse(entry.type, entry.hasPreview);
        }
    }

    @Test
    public void visibleComponentsHaveRealPreviewEntries() {
        List<ComponentCatalog.Entry> entries = ComponentCatalog.getEntries("Apple HIG · iOS 18", "");
        assertFalse(entries.isEmpty());
        boolean foundButton = false;
        for (ComponentCatalog.Entry entry : entries) {
            assertTrue(entry.hasPreview);
            if ("Button".equals(entry.type)) foundButton = true;
        }
        assertTrue(foundButton);
    }


    @Test
    public void textComponentsOnlyOfferNonSurfaceTreatments() {
        assertFalse(contains(ComponentCatalog.getTreatments("Text"), "Liquid Glass"));
        assertFalse(contains(ComponentCatalog.getTreatments("Heading"), "Neumorphism"));
        assertTrue(contains(ComponentCatalog.getTreatments("Card"), "Liquid Glass"));
    }

    @Test
    public void cardVariantsFollowComponentSource() {
        assertEquals("Grouped", ComponentCatalog.getVariants("Apple HIG · iOS 18", "Card").get(0));
        assertEquals("Hoverable", ComponentCatalog.getVariants("Ant Design", "Card").get(2));
        assertEquals("Clickable", ComponentCatalog.getVariants("IBM Carbon", "Card").get(1));
    }

    @Test
    public void chipVariantsFollowTheSelectedDesignSystem() {
        assertEquals("Choice", ComponentCatalog.getVariants("Apple HIG · iOS 18", "Chip").get(1));
        assertEquals("Suggestion", ComponentCatalog.getVariants("Microsoft Fluent 2", "Chip").get(2));
        assertEquals("Tag", ComponentCatalog.getVariants("IBM Carbon", "Chip").get(2));
        assertEquals("Closable", ComponentCatalog.getVariants("Ant Design", "Chip").get(2));
    }

    @Test
    public void listItemVariantsFollowTheSelectedDesignSystem() {
        assertEquals("Single line", ComponentCatalog.getVariants("Microsoft Fluent 2", "List Item").get(0));
        assertEquals("Selectable", ComponentCatalog.getVariants("IBM Carbon", "List Item").get(2));
        assertEquals("Meta", ComponentCatalog.getVariants("Ant Design", "List Item").get(1));
    }

    @Test
    public void fontFamilyCatalogContainsSourceAndAvailableOverrides() {
        String[] families = ComponentCatalog.getFontFamilies();
        for (String expected : new String[] {
                "Source default", "Sans Serif", "Serif", "Monospace", "Condensed", "Gilroy"
        }) {
            assertTrue("Missing font family: " + expected, contains(families, expected));
            assertTrue(ComponentCatalog.isKnownFontFamily(expected));
        }
        families[0] = "changed";
        assertTrue(contains(ComponentCatalog.getFontFamilies(), "Source default"));
        assertFalse(ComponentCatalog.isKnownFontFamily("Unknown family"));
    }

    @Test
    public void iconCatalogContainsCommonActionsAndIsDefensivelyCopied() {
        String[] icons = ComponentCatalog.getIconNames();
        for (String expected : new String[] {
                "add", "home", "search", "settings", "star",
                "calendar", "camera", "folder", "circle_play"
        }) {
            assertTrue("Missing icon: " + expected, contains(icons, expected));
        }
        icons[0] = "changed";
        assertTrue(contains(ComponentCatalog.getIconNames(), "add"));
    }

    @Test
    public void imageComponentsAreAvailableAsVisibleAssetPreviews() {
        for (String source : new String[] {
                "Material 2", "Material 3", "Apple HIG · iOS 18",
                "Microsoft Fluent 2", "IBM Carbon", "Ant Design"
        }) {
            boolean foundImage = false;
            for (ComponentCatalog.Entry entry : ComponentCatalog.getEntries(source, "Image")) {
                if ("Image".equals(entry.type)) {
                    assertTrue(entry.hasPreview);
                    assertEquals(source, entry.source);
                    foundImage = true;
                }
            }
            assertTrue(source + " should expose an Image component", foundImage);
        }
    }

    @Test
    public void layoutAndStructuralComponentsDoNotOfferSurfaceTreatments() {
        for (String type : new String[] {"Row", "Column", "Container", "Spacer", "Divider"}) {
            assertArrayEquals(new String[] {"None"}, ComponentCatalog.getTreatments(type));
        }
    }

    @Test
    public void controlAndImageTreatmentsAreComponentSpecific() {
        assertTrue(contains(ComponentCatalog.getTreatments("Switch"), "Liquid Glass"));
        assertTrue(contains(ComponentCatalog.getTreatments("Switch"), "Frosted Glass"));
        assertFalse(contains(ComponentCatalog.getTreatments("Switch"), "Brutalism"));
        assertTrue(contains(ComponentCatalog.getTreatments("Image"), "Frosted Glass"));
        assertFalse(contains(ComponentCatalog.getTreatments("Image"), "Neumorphism"));
    }

    @Test
    public void imageComponentExposesRealScaleModes() {
        List<String> variants = ComponentCatalog.getVariants("Apple HIG · iOS 18", "Image");
        assertEquals(4, variants.size());
        assertTrue(variants.contains("Crop"));
        assertTrue(variants.contains("Fit"));
        assertTrue(variants.contains("Center"));
        assertTrue(variants.contains("Stretch"));
    }

    @Test
    public void actionAndContentComponentsOfferOnlyApplicableTreatments() {
        for (String type : new String[] {
                "Button", "Card", "List Item", "Dialog", "Tabs", "Table", "Date Picker"
        }) {
            assertTrue(type, contains(ComponentCatalog.getTreatments(type), "Frosted Glass"));
            assertTrue(type, contains(ComponentCatalog.getTreatments(type), "Liquid Glass"));
        }
        assertFalse(contains(ComponentCatalog.getTreatments("Text"), "Frosted Glass"));
        assertArrayEquals(new String[] {"None"}, ComponentCatalog.getTreatments("Unknown"));
    }

    private static boolean contains(String[] values, String expected) {
        for (String value : values) if (expected.equals(value)) return true;
        return false;
    }
}
