package pro.sketchware.mcp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class FluxMcpProtocolTest {
    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void discoversServerAndListsProjectTools() throws Exception {
        FluxMcpProtocol protocol = new FluxMcpProtocol(new FluxMcpWorkspace(
                temporaryFolder.newFolder("project-456")));

        JsonObject discover = request(1, "server/discover");
        JsonObject discoverResponse = protocol.handle(discover);
        assertEquals(1, discoverResponse.get("id").getAsInt());
        assertTrue(discoverResponse.getAsJsonObject("result")
                .getAsJsonArray("supportedVersions").toString().contains("2026-07-28"));

        JsonObject list = request(2, "tools/list");
        JsonObject listResponse = protocol.handle(list);
        JsonArray tools = listResponse.getAsJsonObject("result").getAsJsonArray("tools");
        assertTrue(tools.size() >= 8);
        assertTrue(tools.toString().contains("flux_file_read"));
        assertTrue(tools.toString().contains("flux_project_tree"));
    }

    @Test
    public void readToolReturnsPlainFileContentsInTextContent() throws Exception {
        File project = temporaryFolder.newFolder("project-789");
        File javaDirectory = new File(project, "files/java");
        assertTrue(javaDirectory.mkdirs());
        Files.write(new File(javaDirectory, "Main.java").toPath(),
                "class Main {}".getBytes(StandardCharsets.UTF_8));
        FluxMcpProtocol protocol = new FluxMcpProtocol(new FluxMcpWorkspace(project));

        JsonObject request = request(3, "tools/call");
        JsonObject params = new JsonObject();
        params.addProperty("name", "flux_file_read");
        JsonObject arguments = new JsonObject();
        arguments.addProperty("path", "java/Main.java");
        params.add("arguments", arguments);
        request.add("params", params);

        JsonObject response = protocol.handle(request);
        JsonObject result = response.getAsJsonObject("result");
        assertEquals("class Main {}", result.getAsJsonArray("content")
                .get(0).getAsJsonObject().get("text").getAsString());
        assertEquals(false, result.get("isError").getAsBoolean());
    }

    @Test
    public void returnsJsonRpcErrorForUnknownMethod() {
        FluxMcpProtocol protocol = new FluxMcpProtocol(
                new FluxMcpWorkspaceUnchecked(temporaryFolder.getRoot()).workspace);
        JsonObject response = protocol.handle(request(4, "method/does-not-exist"));
        assertEquals(-32601, response.getAsJsonObject("error").get("code").getAsInt());
    }

    @Test
    public void doesNotExecuteToolNotificationsWithoutRequestId() throws Exception {
        File project = temporaryFolder.newFolder("project-notification");
        FluxMcpProtocol protocol = new FluxMcpProtocol(new FluxMcpWorkspace(project));

        JsonObject notification = new JsonObject();
        notification.addProperty("jsonrpc", "2.0");
        notification.addProperty("method", "tools/call");
        JsonObject params = new JsonObject();
        params.addProperty("name", "flux_file_create");
        JsonObject arguments = new JsonObject();
        arguments.addProperty("path", "java/ShouldNotExist.java");
        params.add("arguments", arguments);
        notification.add("params", params);

        assertEquals(null, protocol.handle(notification));
        assertTrue(!new File(project, "files/java/ShouldNotExist.java").exists());
    }

    @Test
    public void deletionRequiresExplicitConfirmation() throws Exception {
        File project = temporaryFolder.newFolder("project-delete-confirm");
        File file = new File(project, "files/java/KeepMe.java");
        assertTrue(file.getParentFile().mkdirs());
        assertTrue(file.createNewFile());
        FluxMcpProtocol protocol = new FluxMcpProtocol(new FluxMcpWorkspace(project));

        JsonObject request = request(5, "tools/call");
        JsonObject params = new JsonObject();
        params.addProperty("name", "flux_file_delete");
        JsonObject arguments = new JsonObject();
        arguments.addProperty("path", "java/KeepMe.java");
        params.add("arguments", arguments);
        request.add("params", params);

        JsonObject response = protocol.handle(request);
        assertEquals(-32602, response.getAsJsonObject("error").get("code").getAsInt());
        assertTrue(file.exists());
    }

    private JsonObject request(int id, String method) {
        JsonObject request = new JsonObject();
        request.addProperty("jsonrpc", "2.0");
        request.addProperty("id", id);
        request.addProperty("method", method);
        return request;
    }

    /**
     * Keeps the checked IOException out of the one-line test setup above.
     */
    private static final class FluxMcpWorkspaceUnchecked {
        final FluxMcpWorkspace workspace;

        FluxMcpWorkspaceUnchecked(File root) {
            try {
                workspace = new FluxMcpWorkspace(root);
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        }
    }
}
