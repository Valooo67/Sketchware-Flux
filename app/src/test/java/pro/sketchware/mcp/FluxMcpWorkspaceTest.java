package pro.sketchware.mcp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;

public class FluxMcpWorkspaceTest {
    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    private FluxMcpWorkspace createWorkspace() throws Exception {
        File project = temporaryFolder.newFolder("project-123");
        return new FluxMcpWorkspace(project);
    }

    @Test
    public void createsReadsSearchesMovesAndDeletesProjectFiles() throws Exception {
        FluxMcpWorkspace workspace = createWorkspace();
        workspace.writeFile("java/MainActivity.java",
                "class MainActivity { String title = \"Flux\"; }",
                "utf8", false, true);

        assertEquals("class MainActivity { String title = \"Flux\"; }",
                workspace.readFile("java/MainActivity.java", "utf8"));
        assertTrue(workspace.search("MainActivity", true, 20).size() > 0);

        workspace.move("java/MainActivity.java", "java/Editor/MainActivity.java");
        assertEquals("class MainActivity { String title = \"Flux\"; }",
                workspace.readFile("java/Editor/MainActivity.java", "utf8"));
        workspace.delete("java/Editor/MainActivity.java", false);
        assertFalse(new File(temporaryFolder.getRoot(),
                "project-123/files/java/Editor/MainActivity.java").exists());
    }

    @Test
    public void supportsBase64BinaryFilesAndAtomicReplacement() throws Exception {
        FluxMcpWorkspace workspace = createWorkspace();
        byte[] binary = new byte[]{0, 1, 2, 3, 10, 13, -1};
        String base64 = Base64.getEncoder().encodeToString(binary);

        workspace.writeFile("native_libs/arm64-v8a/libexample.so",
                base64, "base64", false, true);
        assertEquals(base64, workspace.readFile(
                "native_libs/arm64-v8a/libexample.so", "base64"));

        workspace.writeFile("assets/config.json", "{\"value\":1}", "utf8", false, true);
        workspace.writeFile("assets/config.json", "{\"value\":2}", "utf8", true, false);
        assertEquals("{\"value\":2}", workspace.readFile("assets/config.json", "utf8"));
    }

    @Test
    public void rejectsTraversalAndAbsolutePaths() throws Exception {
        FluxMcpWorkspace workspace = createWorkspace();
        try {
            workspace.readFile("../outside.txt", "utf8");
            fail("Parent traversal must be rejected.");
        } catch (IllegalArgumentException | SecurityException expected) {
            // Expected: paths are restricted to this project's files directory.
        }
        try {
            workspace.writeFile("/tmp/outside.txt", "bad", "utf8", false, true);
            fail("Absolute paths must be rejected.");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }

    @Test
    public void validatesManifestBeforeSaving() throws Exception {
        FluxMcpWorkspace workspace = createWorkspace();
        String valid = "<?xml version=\"1.0\"?><manifest package=\"com.example.app\"/>";
        workspace.writeFile("AndroidManifest.xml", valid, "utf8", false, true);
        assertEquals(valid, workspace.readFile("AndroidManifest.xml", "utf8"));
        try {
            workspace.writeFile("AndroidManifest.xml", "<broken", "utf8", true, false);
            fail("Malformed Manifest XML must be rejected.");
        } catch (java.io.IOException expected) {
            assertTrue(expected.getMessage().contains("Manifest validation failed"));
        }
        assertEquals(valid, workspace.readFile("AndroidManifest.xml", "utf8"));
    }

    @Test
    public void rejectsSymbolicLinkAtWorkspaceRoot() throws Exception {
        File project = temporaryFolder.newFolder("project-symlink-root");
        File target = new File(project, "other");
        assertTrue(target.mkdirs());
        Files.createSymbolicLink(new File(project, "files").toPath(), target.toPath());
        try {
            new FluxMcpWorkspace(project);
            fail("A symbolic link must not replace the Sketchware files root.");
        } catch (SecurityException expected) {
            assertTrue(expected.getMessage().contains("symbolic link"));
        }
    }

    @Test
    public void refusesToReplaceExistingFileUnlessOverwriteIsEnabled() throws Exception {
        FluxMcpWorkspace workspace = createWorkspace();
        workspace.writeFile("assets/file.txt", "first", "utf8", false, true);
        try {
            workspace.writeFile("assets/file.txt", "second", "utf8", false, true);
            fail("Create-only write must preserve the existing file.");
        } catch (java.io.IOException expected) {
            assertEquals("first", workspace.readFile("assets/file.txt", "utf8"));
        }
    }
}
