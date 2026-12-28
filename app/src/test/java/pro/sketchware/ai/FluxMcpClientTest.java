package pro.sketchware.ai;

import com.google.gson.JsonObject;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FluxMcpClientTest {

    @Test
    public void explicitlyReadOnlyToolDoesNotRequireConfirmation() {
        JsonObject value = new JsonObject();
        value.addProperty("name", "flux_project_tree");
        JsonObject annotations = new JsonObject();
        annotations.addProperty("readOnlyHint", true);
        annotations.addProperty("destructiveHint", false);
        value.add("annotations", annotations);

        FluxMcpClient.Tool tool = new FluxMcpClient.Tool(value);
        assertTrue(tool.readOnly);
        assertFalse(tool.requiresConfirmation);
    }

    @Test
    public void writeToolRequiresConfirmation() {
        JsonObject value = new JsonObject();
        value.addProperty("name", "flux_file_write");
        JsonObject annotations = new JsonObject();
        annotations.addProperty("readOnlyHint", false);
        annotations.addProperty("destructiveHint", true);
        value.add("annotations", annotations);

        FluxMcpClient.Tool tool = new FluxMcpClient.Tool(value);
        assertTrue(tool.destructive);
        assertTrue(tool.requiresConfirmation);
    }

    @Test
    public void unknownToolAnnotationsDefaultToConfirmation() {
        JsonObject value = new JsonObject();
        value.addProperty("name", "external_tool");

        FluxMcpClient.Tool tool = new FluxMcpClient.Tool(value);
        assertFalse(tool.readOnly);
        assertTrue(tool.requiresConfirmation);
    }
    @Test
    public void fileReadRequiresApprovalBecauseContentsGoToProvider() {
        JsonObject value = new JsonObject();
        value.addProperty("name", "flux_file_read");
        JsonObject annotations = new JsonObject();
        annotations.addProperty("readOnlyHint", true);
        annotations.addProperty("destructiveHint", false);
        value.add("annotations", annotations);

        FluxMcpClient.Tool tool = new FluxMcpClient.Tool(value);
        assertTrue(tool.readOnly);
        assertTrue(tool.requiresConfirmation);
    }

}
