# Android Patch Overview — Release 1.0.4 (versionCode 49)

This directory contains the patched protocol translator sources compiled into `classes3.dex` inside **`Pol-Cloudflare-Bridge-1.0.4.apk`** (`app.pol.bridge`, `versionCode: 49`, `versionName: "1.0.4"`).

## Root Cause Fixed (`HTTP 502 upstream_error` on Custom API Tool / Subagent Calls)

Google Antigravity (`v1internal:streamGenerateContent`) emits tool outputs (`functionResponse` / `function_response`) under **`role: "model"`** (and often without an explicit `id` field) rather than `role: "user"`.

In `1.0.3`, all three Custom API translators (`PolProtocol.toOpenAiChat`, `ResponsesProtocol.toResponsesRequest`, and `AnthropicProtocol.toAnthropicRequest`) branched on `role == "model" || "assistant"` first and did not extract `functionResponse` parts in that branch. As a result, after an `assistant(tool_calls)` turn, the bridge emitted an empty `assistant(content="")` message with no `role: "tool"` / `function_call_output` / `tool_result` reply. Strict OpenAI-compatible, Responses, and Anthropic upstreams rejected the unanswered tool call with `HTTP 502 upstream_error` (or `HTTP 400`), permanently poisoning that conversation for all subsequent turns.

## Patched Files (`app.pol.protocol.*`)

| File | Key Changes |
| :--- | :--- |
| `PolProtocol.java` | Part-first `functionResponse` / `function_response` extraction independent of `role`; eliminates empty `assistant("")` turns; active `openCalls` queue with exact `id` → FIFO `name` → FIFO matching; `call_id` normalization & deduplication (`[A-Za-z0-9_-]{1,64}`, unique across legacy multi-turn histories); auto-healing of unanswered `tool_calls` before non-tool turns and at end-of-history (recovers previously broken chats); orphan `functionResponse` downgrade to `role: "user"` text (protects against `OfflineCompactor` mid-pair slicing); deferral of tool visual images until all parallel `openCalls` complete; Android `JSONObject.NULL`-safe string helper; guaranteed valid JSON object string for function arguments. |
| `ResponsesProtocol.java` | Full part-first `functionResponse` parity, `openCalls` tracking, `call_id` hygiene & deduplication, unanswered call auto-heal, orphan downgrade, deferred tool images, and `response.output_item.done` `function_call` support in `ResponsesProtocol.Stream`. |
| `AnthropicProtocol.java` | Full part-first `functionResponse` parity, `openCalls` tracking, unique `tool_use` / `tool_result` ID deduplication (prevents `HTTP 400: tool_use ids must be unique` on legacy chats), auto-heal, orphan downgrade, deferred `user` media blocks during parallel tool calls, and automatic `user`-first conversation guard. |
| `PolStreamAdapter.java` | Globally unique atomic synthetic `call_id` generation across turns (`GLOBAL_SYNTH_SEQ`), protection against buggy upstream proxies repeating full tool names alongside the same call `id`, and Android `JSONObject.NULL`-safe parsing across `reasoning_content`, `content`, and `tool_calls`. |

## Version Alignment & Packaging Verification (`1.0.4` · `versionCode 49`)

- **Manifest:** `versionCode: 49`, `versionName: "1.0.4"`, package `app.pol.bridge`.
- **Internal version strings synced to `1.0.4`:** `PolOnline`, `LocalModelProxy`, `LiveStageServer`, `PolAgentRpcServer`, `PolAgentMcpBootstrap`, `McpStudioManager`, `assets/ui/index.html`, `assets/web/generated/patches/pol_studio_ui.js`, `assets/web/generated/patches/pol_download.js`, `assets/pol-studio/skills/catalog.json`, and all 4 native MCP server `.mjs` scripts (all JS/MJS validated with `node --check`, JSON validated with strict parser).
- **Bytecode & ABI:** Compiled with `javac --release 8` + `D8 8.5.35 --min-api 26`, 84/84 cross-DEX ABI references verified across `classes3.dex` and `classes6.dex`, all invoked framework APIs audited for Android API 26+ compatibility, round-trip verified with `baksmali` + `jadx`.
- **Signature & integrity:** Signed with `pol_release` (`v1 + v2 + v3` verified, signer cert SHA-256 `a3ea64725abcae0896a65018cff38eb6d42a4e4e6de2723939520d503f5faeda`), all `561` ZIP entries CRC-verified, all `37` `STORED` entries 4-byte aligned.
- **APK Checksums (`Pol-Cloudflare-Bridge-1.0.4.apk`, `205,816,615` bytes):**
  - **SHA-256:** `790636f392eb8e12b006bddef9a06877fd624b3308c62bd8bf0a3afe7732dae0`
  - **MD5:** `b52354c7b23d0dc7b794846d17673cf4`
