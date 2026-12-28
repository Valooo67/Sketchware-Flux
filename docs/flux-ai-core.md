# Flux AI Core

Flux AI Core is a project-scoped AI assistant with an OpenAI-compatible chat transport and an MCP client built into Sketchware Flux.

## Provider configuration

Open **Project Explorer → Flux AI → AI settings**.

Configure:
- The API base URL ending in /v1 or /ai/v1, or a complete /chat/completions URL.
- The provider's exact model ID.
- The API key (optional for trusted local endpoints).
- Temperature and maximum output tokens.

The Cloudflare Workers AI preset uses:
- Endpoint: https://api.cloudflare.com/client/v4/accounts/<ACCOUNT_ID>/ai/v1
- Model: @cf/google/gemma-4-26b-a4b-it

Replace the account ID and provide a Cloudflare API token with Workers AI access. The model remains editable. For automatic MCP function calling, choose a provider/model that supports the standard Chat Completions tools and tool_calls fields.

Cloudflare references:
- https://developers.cloudflare.com/workers-ai/configuration/open-ai-compatibility/
- https://developers.cloudflare.com/workers-ai/features/function-calling/

## Project context and privacy

When opened from Project Explorer, Flux AI receives the active Sketchware project ID, basic project metadata and a bounded snapshot of up to 80 paths from the real .sketchware/data/<project-id>/files tree. It does not silently upload source-file contents. The system prompt explicitly treats Sketchware projects as native Sketchware projects, not Gradle projects.

Prompts, project ID, metadata and the bounded path snapshot are sent to the API endpoint configured by the user. Project file contents are sent to that provider only after the user approves an MCP file-read or content-search operation. Metadata and directory-tree tools can run without approval; source-content access cannot. Chat transcripts are stored locally per project, encrypted with AES-GCM using an Android Keystore key. They are not sent to Flux services. A damaged or invalidated Keystore key clears the affected encrypted settings/history rather than falling back to plaintext. Each stored transcript is limited to 512 KiB.

## MCP client and agent loop

Open **Project Explorer → Flux AI → MCP client** and enter:
- The MCP endpoint URL.
- Its bearer token.

Remote MCP endpoints must use HTTPS. HTTP is allowed only for loopback. Redirects are disabled, request/response sizes are bounded, and the client sends the stateless MCP revision 2026-07-28 metadata.

When both MCP fields are configured, Flux AI discovers the server's tools and exposes their names, descriptions and JSON input schemas to the selected model using standard Chat Completions function calling. The agent handles up to five model/tool rounds and at most twelve MCP calls per user message. The model receives each tool result and can continue reasoning before producing a final answer.

Safety policy:
- Only tools explicitly annotated readOnlyHint=true can run without a confirmation.
- Any write-capable or unknown tool requires an approval dialog showing its name and arguments.
- Deletion receives confirm=true only after approval. The MCP server independently enforces this confirmation.
- Tool-call count and discovered-tool count are bounded.

The manual MCP tool browser remains available. Tools can be inspected and run with JSON arguments; the same read-only/confirmation policy applies.

## Streaming and compatibility

Chat Completions uses Server-Sent Events when the provider supports streaming. Streamed text is shown as it arrives, and streamed tool-call fragments are assembled before execution. If a provider rejects streaming, Flux AI retries with a standard non-streaming request. If the provider also rejects function-calling requests, Flux AI falls back to plain chat and displays a warning; automatic MCP tools are unavailable for that provider/model.

Only the OpenAI-compatible Chat Completions request/response format is implemented. Provider-native Anthropic Messages and OpenAI Responses payloads are not implemented. The provider/model must support standard function calling for automatic MCP execution.

## Bounded behavior

- API requests and responses are limited to 1 MiB.
- MCP requests and responses are limited to 2 MiB.
- Project context includes at most 80 file paths.
- At most 64 MCP tool definitions are offered to the model.
- At most five model/tool rounds and twelve tool calls run per user message.
- The encrypted per-project chat transcript is limited to 512 KiB.
