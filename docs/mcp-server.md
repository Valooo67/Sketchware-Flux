# Sketchware Flux MCP server

Flux includes an optional, project-scoped MCP server over Streamable HTTP.

## Start it

1. Open a Sketchware project.
2. Open **Project Explorer → MCP server**.
3. Keep LAN access disabled for phone-local clients. The default endpoint is:
   `http://127.0.0.1:8765/mcp`
4. Copy the generated bearer token and configure the MCP client to send:
   `Authorization: Bearer <token>`
5. Tap **Start**. The server runs as an Android foreground service and displays an ongoing notification. Use **Stop** in the screen or notification to close it.

The token is stored in the app's private preferences. It is not written into the project or repository. Generating a new token invalidates the previous one and is allowed only while the server is stopped.

## Network access

The listener binds to `127.0.0.1` by default. LAN access is an explicit opt-in and binds to all network interfaces. When enabled, the server validates the Host and Origin against the phone's local addresses and still requires the bearer token for every request. LAN traffic uses plain HTTP: the token and project contents are not encrypted in transit. Use LAN access only on a trusted network. The server does not automatically start after reboot.

## Protocol

This implementation speaks the stateless MCP revision `2026-07-28` over Streamable HTTP. It accepts `POST /mcp` requests with JSON bodies and requires:

- `Content-Type: application/json`
- `Accept: application/json, text/event-stream`
- `Authorization: Bearer <token>`
- `MCP-Protocol-Version: 2026-07-28`
- `Mcp-Method` matching the JSON-RPC `method`
- `Mcp-Name` matching `params.name` for `tools/call`

Every JSON-RPC request must include `params._meta.io.modelcontextprotocol/protocolVersion` set to `2026-07-28` and an object-valued `params._meta.io.modelcontextprotocol/clientCapabilities`. Client identification may be supplied in `params._meta.io.modelcontextprotocol/clientInfo`. The server is stateless: there is no `initialize` handshake or session ID for this revision.

## Available tools

| Tool | Purpose |
| --- | --- |
| `flux_project_info` | Read the selected project ID and real Sketchware source folders. |
| `flux_project_tree` | List files and directories under the project's `files/` folder. |
| `flux_file_read` | Read UTF-8 text or Base64 binary content. |
| `flux_file_write` | Create or replace a file; replacement requires `overwrite=true`. |
| `flux_file_create` | Create a file without replacing an existing file. |
| `flux_directory_create` | Create a project directory. |
| `flux_file_move` | Move or rename a file or directory within the project. |
| `flux_file_delete` | Delete a file or directory; requires `confirm=true`, and non-empty folders also require `recursive=true`. |
| `flux_file_search` | Search file names and optionally UTF-8 text contents. |

All paths are relative to `.sketchware/data/<project-id>/files/`. Examples:

- `java/MainActivity.java`
- `assets/config.json`
- `resource/drawable/icon.xml`
- `native_src/CMakeLists.txt`
- `native_libs/arm64-v8a/libexample.so`

The generated Android project under `.sketchware/mysc/` is not the editable source of truth and is not exposed as the workspace root. `AndroidManifest.xml` is the project override stored under `files/`; text writes to it are XML-validated before saving.

Each file read/write is limited to 4 MiB. Binary files use Base64. This is intentionally bounded to avoid unbounded memory use in the Android process. Paths are canonicalized and kept within the selected project's `files/` directory; symlinks and path traversal are rejected.

## Scope and limitations

The server currently exposes project metadata and file operations. It does not expose arbitrary phone storage, execute shell commands, install packages, start native builds, invoke arbitrary application code, or act as a generic remote-control API for every Flux screen. Those require separate, explicitly scoped tools and permission checks.
