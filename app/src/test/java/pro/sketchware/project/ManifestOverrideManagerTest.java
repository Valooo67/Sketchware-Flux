package pro.sketchware.project;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

public class ManifestOverrideManagerTest {

    @Test
    public void acceptsValidAndroidManifest() {
        String xml = "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
                + "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" "
                + "package=\"com.example.app\"><application /></manifest>";

        assertNull(ManifestOverrideManager.validate(xml));
    }

    @Test
    public void rejectsWrongRootElement() {
        String error = ManifestOverrideManager.validate(
                "<resources package=\"com.example.app\" />");

        assertEquals("The root element must be <manifest>.", error);
    }

    @Test
    public void rejectsManifestWithoutPackage() {
        String error = ManifestOverrideManager.validate(
                "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" />");

        assertEquals("The manifest package attribute is missing.", error);
    }

    @Test
    public void rejectsMalformedXml() {
        String error = ManifestOverrideManager.validate(
                "<manifest package=\"com.example.app\"><application></manifest>");

        assertNotNull(error);
    }

    @Test
    public void rejectsExternalEntityDeclarations() {
        String xml = "<!DOCTYPE manifest [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>"
                + "<manifest package=\"com.example.app\"><application>&x;</application></manifest>";

        assertNotNull(ManifestOverrideManager.validate(xml));
    }
}