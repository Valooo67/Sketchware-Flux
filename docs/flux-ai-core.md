# Flux AI Core

Flux AI Core is a project-scoped AI assistant and MCP client built into Sketchware Flux.

## AI provider configuration

Open **Project Explorer → Flux AI → AI settings**.

The client uses the OpenAI-compatible Chat Completions API:
- Endpoint: the API base URL ending in `/v1` or `/ai/v1`, or a complete `/chat/completions` URL.
- Model ID: the provider's exact model identifier.
- API key: optional for local endpoints; stored encrypted with an AES-GCM key held by Android Keystore.
- Temperature: clamped to 0–2.
- Maximum output tokens: clamped to 1–32768.

The Cloudflare preset fills the Workers AI OpenAI-compatible endpoint shape:
`https://api.cloudflare.com/client/v4/accounts/<ACCOUNT_ID>/ai/v1`
Replace the account ID and provide an API token with Workers AI access. The model ID is editable.

Remote APIs must use HTTPS. Plain HTTP is accepted only for loopback hosts (`localhost`, `127.0.0.1`, or `::1`). Redirects are disabled so an Authorization header is not forwarded to a different host. Responses are capped at 1 MiB. Chat history currently lives in the active activity session and is not uploaded to Flux services.

## Project context

When opened from Project Explorer, the assistant receives the active Sketchware project ID, basic project metadata and a bounded snapshot of up to 80 paths from the real `.sketchware/data/<project-id>/files` tree. It does not silently upload source-file contents. The system prompt explicitly treats Sketchware projects as native Sketchware projects, not Gradle projects.

## MCP client

Open **Project Explorer → Flux AI → MCP client** and enter:
- The MCP endpoint URL.
- Its bearer token.

Remote MCP endpoints must use HTTPS. HTTP is allowed only for loopback. The client sends the stateless MCP revision `2026-07-28` metadata and discovers tools through `tools/list`.

Tools are shown with their advertised descriptions. Arguments are entered as a JSON object. Any tool advertised with `destructiveHint=true` requires a second confirmation before it is called. The Flux server additionally requires `confirm=true` for deletion.

## Current scope

This implementation provides chat completions and a manual MCP tool browser/runner. It does not yet automatically translate AI tool-call responses into MCP executions, stream token-by-token responses, persist chat transcripts, or implement provider-specific non-OpenAI request formats. Those are separate follow-up capabilities rather than hidden claims of this stage.
