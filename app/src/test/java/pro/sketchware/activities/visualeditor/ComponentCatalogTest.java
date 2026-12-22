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
    public void structuralComponentsDoNotShowVisualPreviews() {
        List<ComponentCatalog.Entry> entries = ComponentCatalog.getEntries("Layout primitives", "");
        assertEquals(4, entries.size());
        for (ComponentCatalog.Entry entry : entries) {
            assertFalse(entry.type, entry.hasPreview);
        }
    }

    @Test
    public void visibleComponentsHaveRealPreviewEntries() {
        List<ComponentCatalog.Entry> entries = ComponentCatalog.getEntries("Apple HIG · iOS 18", "Button");
        assertEquals(3, entries.size());
        boolean foundButton = false;
        for (ComponentCatalog.Entry entry : entries) {
            assertTrue(entry.hasPreview);
            if ("Button".equals(entry.type)) foundButton = true;
        }
        assertTrue(foundButton);
    }

    private static boolean contains(String[] values, String expected) {
        for (String value : values) if (expected.equals(value)) return true;
        return false;
    }
}
