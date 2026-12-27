package pro.sketchware.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Stateless JSON-RPC dispatcher for MCP protocol revision 2026-07-28.
 * Transport authentication and HTTP metadata checks are performed by FluxMcpHttpServer.
 */
public final class FluxMcpProtocol {
    public static final String PROTOCOL_VERSION = "2026-07-28";
    public static final String SERVER_NAME = "sketchware-flux";
    public static final String SERVER_VERSION = "0.1.0";

    private final FluxMcpWorkspace workspace;

    public FluxMcpProtocol(FluxMcpWorkspace workspace) {
        this.workspace = workspace;
    }

    public JsonObject handle(String body) {
        try {
            JsonElement parsed = JsonParser.parseString(body);
            if (!parsed.isJsonObject()) return error(null, -32600, "Invalid Request");
            return handle(parsed.getAsJsonObject());
        } catch (Exception e) {
            return error(null, -32700, "Parse error");
        }
    }

    public JsonObject handle(JsonObject request) {
        JsonElement id = request.get("id");
        boolean hasId = id != null && !id.isJsonNull();
        if (!"2.0".equals(getString(request, "jsonrpc", null))
                || !request.has("method") || !request.get("method").isJsonPrimitive()
                || !request.getAsJsonPrimitive("method").isString()) {
            return hasId ? error(id, -32600, "Invalid Request") : null;
        }

        String method = request.get("method").getAsString();
        // MCP operations are requests, not notifications. Never execute a tool call without a JSON-RPC id.
        if (!hasId) return null;
        JsonObject params = request.has("params") && request.get("params").isJsonObject()
                ? request.getAsJsonObject("params") : new JsonObject();

        try {
            JsonObject result;
            switch (method) {
                case "server/discover":
                    result = discover();
                    break;
                case "tools/list":
                    result = toolsList();
                    break;
                case "tools/call":
                    result = callTool(params);
                    break;
                default:
                    return hasId ? error(id, -32601, "Method not found: " + method) : null;
            }
            if (!hasId) return null;
            JsonObject response = new JsonObject();
            response.addProperty("jsonrpc", "2.0");
            response.add("id", id.deepCopy());
            result.add("_meta", createServerMeta());
            response.add("result", result);
            return response;
        } catch (InvalidParamsException e) {
            return hasId ? error(id, -32602, e.getMessage()) : null;
        } catch (Exception e) {
            if (!hasId) return null;
            JsonObject result = new JsonObject();
            result.add("content", textContent("Tool execution failed: " + safeMessage(e)));
            result.addProperty("isError", true);
            result.addProperty("resultType", "complete");
            JsonObject response = new JsonObject();
            response.addProperty("jsonrpc", "2.0");
            response.add("id", id.deepCopy());
            result.add("_meta", createServerMeta());
            response.add("result", result);
            return response;
        }
    }

    private JsonObject discover() {
        JsonObject result = new JsonObject();
        JsonArray versions = new JsonArray();
        versions.add(PROTOCOL_VERSION);
        result.add("supportedVersions", versions);

        JsonObject capabilities = new JsonObject();
        capabilities.add("tools", new JsonObject());
        result.add("capabilities", capabilities);

        result.addProperty("instructions",
                "This server provides scoped file and project tools for one Sketchware project. "
                        + "All paths are relative to that project's files directory.");
        result.addProperty("resultType", "complete");
        result.addProperty("ttlMs", 30000);
        result.addProperty("cacheScope", "private");
        return result;
    }

    private JsonObject toolsList() {
        JsonArray tools = new JsonArray();

        addTool(tools, "flux_project_info",
                "Get the selected Sketchware project's ID, real files directory and standard source/resource folders.",
                objectSchema(new JsonObject(), new JsonArray()),
                annotations(true, false, true));

        JsonObject treeProperties = new JsonObject();
        treeProperties.add("path", stringSchema("Directory relative to files/. Empty means the files root."));
        treeProperties.add("recursive", booleanSchema("Include descendants. Defaults to false."));
        treeProperties.add("maxEntries", integerSchema("Maximum number of entries, from 1 to 500. Defaults to 200."));
        addTool(tools, "flux_project_tree",
                "List real Sketchware project files under files/. Paths are relative to that directory, for example java/MainActivity.java or native_src/CMakeLists.txt.",
                objectSchema(treeProperties, new JsonArray()),
                annotations(true, false, true));

        JsonObject readProperties = new JsonObject();
        readProperties.add("path", stringSchema("Path relative to files/."));
        readProperties.add("encoding", enumSchema("Return UTF-8 text or Base64 for binary data.", "utf8", "base64"));
        addTool(tools, "flux_file_read",
                "Read a project file. Binary files must be requested with encoding=base64. Individual reads are limited to 4 MiB.",
                objectSchema(readProperties, required("path")),
                annotations(true, false, true));

        JsonObject writeProperties = new JsonObject();
        writeProperties.add("path", stringSchema("Destination path relative to files/."));
        writeProperties.add("content", stringSchema("File content. Supply Base64 text when encoding=base64."));
        writeProperties.add("encoding", enumSchema("Content encoding.", "utf8", "base64"));
        writeProperties.add("overwrite", booleanSchema("Allow replacing an existing file. Defaults to false."));
        addTool(tools, "flux_file_write",
                "Create or replace a project file. Use UTF-8 for source/configuration files and Base64 for binary assets or native libraries. Maximum decoded size: 4 MiB. AndroidManifest.xml is XML-validated before it is saved.",
                objectSchema(writeProperties, required("path", "content")),
                annotations(false, true, false));

        JsonObject createProperties = new JsonObject();
        createProperties.add("path", stringSchema("New file path relative to files/."));
        createProperties.add("content", stringSchema("Optional initial content; defaults to empty."));
        createProperties.add("encoding", enumSchema("Content encoding.", "utf8", "base64"));
        addTool(tools, "flux_file_create",
                "Create a new project file without replacing an existing file.",
                objectSchema(createProperties, required("path")),
                annotations(false, true, false));

        JsonObject directoryProperties = new JsonObject();
        directoryProperties.add("path", stringSchema("New directory path relative to files/."));
        addTool(tools, "flux_directory_create",
                "Create a directory in the selected Sketchware project's files tree.",
                objectSchema(directoryProperties, required("path")),
                annotations(false, true, false));

        JsonObject deleteProperties = new JsonObject();
        deleteProperties.add("path", stringSchema("Existing file or directory relative to files/."));
        deleteProperties.add("recursive", booleanSchema("Allow deleting a non-empty directory and its descendants. Defaults to false."));
        deleteProperties.add("confirm", booleanSchema("Must be true to confirm this irreversible deletion."));
        addTool(tools, "flux_file_delete",
                "Delete a file or directory. Set confirm=true after the user has authorized the deletion; non-empty directories also require recursive=true. This operation cannot be undone.",
                objectSchema(deleteProperties, required("path", "confirm")),
                annotations(false, true, false));

        JsonObject moveProperties = new JsonObject();
        moveProperties.add("from", stringSchema("Existing source path relative to files/."));
        moveProperties.add("to", stringSchema("New destination path relative to files/."));
        addTool(tools, "flux_file_move",
                "Move or rename a file or directory inside the same Sketchware project. Existing destinations are never overwritten.",
                objectSchema(moveProperties, required("from", "to")),
                annotations(false, true, false));

        JsonObject searchProperties = new JsonObject();
        searchProperties.add("query", stringSchema("Text to find in file names and, optionally, file contents."));
        searchProperties.add("includeContents", booleanSchema("Search UTF-8 text file contents as well as file names. Defaults to true."));
        searchProperties.add("maxResults", integerSchema("Maximum results, from 1 to 150. Defaults to 50.", 150));
        addTool(tools, "flux_file_search",
                "Search file names and optionally UTF-8 text contents within the project's files directory.",
                objectSchema(searchProperties, required("query")),
                annotations(true, false, true));

        JsonObject result = new JsonObject();
        result.add("tools", tools);
        result.addProperty("resultType", "complete");
        result.addProperty("ttlMs", 30000);
        result.addProperty("cacheScope", "private");
        return result;
    }

    private JsonObject callTool(JsonObject params) throws Exception {
        String name = requiredString(params, "name");
        JsonObject args = params.has("arguments") && params.get("arguments").isJsonObject()
                ? params.getAsJsonObject("arguments") : new JsonObject();
        JsonElement value;

        switch (name) {
            case "flux_project_info":
                value = workspace.projectInfo();
                break;
            case "flux_project_tree":
                value = workspace.tree(optionalString(args, "path", ""),
                        optionalBoolean(args, "recursive", false),
                        optionalInt(args, "maxEntries", 200));
                break;
            case "flux_file_read":
                value = textValue(workspace.readFile(requiredString(args, "path"),
                        optionalString(args, "encoding", "utf8")));
                break;
            case "flux_file_write":
                value = workspace.writeFile(requiredString(args, "path"),
                        requiredStringValue(args, "content"),
                        optionalString(args, "encoding", "utf8"),
                        optionalBoolean(args, "overwrite", false), false);
                break;
            case "flux_file_create":
                value = workspace.writeFile(requiredString(args, "path"),
                        optionalString(args, "content", ""),
                        optionalString(args, "encoding", "utf8"), false, true);
                break;
            case "flux_directory_create":
                value = workspace.createDirectory(requiredString(args, "path"));
                break;
            case "flux_file_delete":
                if (!optionalBoolean(args, "confirm", false)) {
                    throw new InvalidParamsException("Deletion requires confirm=true after explicit user approval.");
                }
                value = workspace.delete(requiredString(args, "path"),
                        optionalBoolean(args, "recursive", false));
                break;
            case "flux_file_move":
                value = workspace.move(requiredString(args, "from"), requiredString(args, "to"));
                break;
            case "flux_file_search":
                value = workspace.search(requiredString(args, "query"),
                        optionalBoolean(args, "includeContents", true),
                        optionalInt(args, "maxResults", 50));
                break;
            default:
                throw new InvalidParamsException("Unknown tool: " + name);
        }

        JsonObject result = new JsonObject();
        result.add("content", textContent(value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                ? value.getAsString() : value.toString()));
        if (value.isJsonObject() || value.isJsonArray()) result.add("structuredContent", value.deepCopy());
        result.addProperty("isError", false);
        result.addProperty("resultType", "complete");
        return result;
    }

    private static JsonObject createServerMeta() {
        JsonObject serverInfo = new JsonObject();
        serverInfo.addProperty("name", SERVER_NAME);
        serverInfo.addProperty("version", SERVER_VERSION);
        JsonObject meta = new JsonObject();
        meta.add("io.modelcontextprotocol/serverInfo", serverInfo);
        return meta;
    }

    private static JsonObject error(JsonElement id, int code, String message) {
        JsonObject response = new JsonObject();
        response.addProperty("jsonrpc", "2.0");
        if (id == null || id.isJsonNull()) response.add("id", com.google.gson.JsonNull.INSTANCE);
        else response.add("id", id.deepCopy());
        JsonObject error = new JsonObject();
        error.addProperty("code", code);
        error.addProperty("message", message);
        response.add("error", error);
        return response;
    }

    private static JsonArray textContent(String text) {
        JsonArray content = new JsonArray();
        JsonObject item = new JsonObject();
        item.addProperty("type", "text");
        item.addProperty("text", text);
        content.add(item);
        return content;
    }

    private static JsonElement textValue(String value) {
        return new com.google.gson.JsonPrimitive(value);
    }

    private static void addTool(JsonArray tools, String name, String description,
                                JsonObject inputSchema, JsonObject annotations) {
        JsonObject tool = new JsonObject();
        tool.addProperty("name", name);
        tool.addProperty("description", description);
        tool.add("inputSchema", inputSchema);
        tool.add("annotations", annotations);
        tools.add(tool);
    }

    private static JsonObject annotations(boolean readOnly, boolean destructive, boolean idempotent) {
        JsonObject result = new JsonObject();
        result.addProperty("readOnlyHint", readOnly);
        result.addProperty("destructiveHint", destructive);
        result.addProperty("idempotentHint", idempotent);
        result.addProperty("openWorldHint", false);
        return result;
    }

    private static JsonObject objectSchema(JsonObject properties, JsonArray required) {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        schema.add("properties", properties);
        schema.add("required", required);
        return schema;
    }

    private static JsonArray required(String... names) {
        JsonArray array = new JsonArray();
        for (String name : names) array.add(name);
        return array;
    }

    private static JsonObject stringSchema(String description) {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "string");
        schema.addProperty("description", description);
        return schema;
    }

    private static JsonObject booleanSchema(String description) {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "boolean");
        schema.addProperty("description", description);
        return schema;
    }

    private static JsonObject integerSchema(String description) {
        return integerSchema(description, 500);
    }

    private static JsonObject integerSchema(String description, int maximum) {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "integer");
        schema.addProperty("minimum", 1);
        schema.addProperty("maximum", maximum);
        schema.addProperty("description", description);
        return schema;
    }

    private static JsonObject enumSchema(String description, String... values) {
        JsonObject schema = stringSchema(description);
        JsonArray array = new JsonArray();
        for (String value : values) array.add(value);
        schema.add("enum", array);
        return schema;
    }

    private static String requiredString(JsonObject object, String key) throws InvalidParamsException {
        String value = optionalString(object, key, null);
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidParamsException("Missing required string parameter: " + key);
        }
        return value;
    }

    private static String requiredStringValue(JsonObject object, String key)
            throws InvalidParamsException {
        if (!object.has(key) || object.get(key).isJsonNull()
                || !object.get(key).isJsonPrimitive()
                || !object.getAsJsonPrimitive(key).isString()) {
            throw new InvalidParamsException("Missing required string parameter: " + key);
        }
        return object.get(key).getAsString();
    }

    private static String optionalString(JsonObject object, String key, String fallback)
            throws InvalidParamsException {
        if (!object.has(key) || object.get(key).isJsonNull()) return fallback;
        if (!object.get(key).isJsonPrimitive() || !object.getAsJsonPrimitive(key).isString()) {
            throw new InvalidParamsException("Parameter " + key + " must be a string.");
        }
        return object.get(key).getAsString();
    }

    private static boolean optionalBoolean(JsonObject object, String key, boolean fallback)
            throws InvalidParamsException {
        if (!object.has(key) || object.get(key).isJsonNull()) return fallback;
        if (!object.get(key).isJsonPrimitive() || !object.getAsJsonPrimitive(key).isBoolean()) {
            throw new InvalidParamsException("Parameter " + key + " must be a boolean.");
        }
        return object.get(key).getAsBoolean();
    }

    private static int optionalInt(JsonObject object, String key, int fallback)
            throws InvalidParamsException {
        if (!object.has(key) || object.get(key).isJsonNull()) return fallback;
        if (!object.get(key).isJsonPrimitive() || !object.getAsJsonPrimitive(key).isNumber()) {
            throw new InvalidParamsException("Parameter " + key + " must be an integer.");
        }
        try {
            return object.get(key).getAsInt();
        } catch (Exception e) {
            throw new InvalidParamsException("Parameter " + key + " must be an integer.");
        }
    }

    private static String getString(JsonObject object, String key, String fallback) {
        return object.has(key) && object.get(key).isJsonPrimitive()
                ? object.get(key).getAsString() : fallback;
    }

    private static String safeMessage(Exception error) {
        String message = error.getMessage();
        return message == null || message.trim().isEmpty()
                ? error.getClass().getSimpleName() : message;
    }

    private static final class InvalidParamsException extends Exception {
        InvalidParamsException(String message) {
            super(message);
        }
    }
}
