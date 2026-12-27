package pro.sketchware.project;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ProjectBuildOverridesTest {

    @Test
    public void allowsGradleConfigurationFiles() {
        assertTrue(ProjectBuildOverrides.isAllowedOverridePath("build.gradle"));
        assertTrue(ProjectBuildOverrides.isAllowedOverridePath("settings.gradle"));
        assertTrue(ProjectBuildOverrides.isAllowedOverridePath("gradle.properties"));
        assertTrue(ProjectBuildOverrides.isAllowedOverridePath("app/build.gradle"));
    }

    @Test
    public void allowsCustomSourcesAndResources() {
        assertTrue(ProjectBuildOverrides.isAllowedOverridePath(
                "app/src/main/java/com/example/CustomActivity.java"));
        assertTrue(ProjectBuildOverrides.isAllowedOverridePath(
                "app/src/main/res/values/custom.xml"));
        assertTrue(ProjectBuildOverrides.isAllowedOverridePath(
                "app/src/main/assets/config.json"));
    }

    @Test
    public void manifestIsManagedByItsDedicatedEditor() {
        assertFalse(ProjectBuildOverrides.isAllowedOverridePath(
                "app/src/main/AndroidManifest.xml"));
    }

    @Test
    public void documentationDoesNotGetCopiedIntoGeneratedProject() {
        assertFalse(ProjectBuildOverrides.isAllowedOverridePath("README.md"));
    }

    @Test
    public void rejectsAbsoluteAndTraversalPaths() {
        assertFalse(ProjectBuildOverrides.isAllowedOverridePath("/build.gradle"));
        assertFalse(ProjectBuildOverrides.isAllowedOverridePath("../build.gradle"));
        assertFalse(ProjectBuildOverrides.isAllowedOverridePath("app/../build.gradle"));
    }
}