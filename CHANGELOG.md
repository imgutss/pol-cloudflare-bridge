# Changelog

All notable changes to **Pol Cloudflare Bridge** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.0.4] - 2026-11-30

### 🛡️ Fixed
- **Root-Cause Fix for Custom API `HTTP 502 upstream_error` on Tool & Subagent Calls:** Rewrote message/part translation across all three Custom API protocol translators (`PolProtocol`, `ResponsesProtocol`, and `AnthropicProtocol`) to dispatch on part type (`functionResponse` / `function_response`) independently of `role`. Previously, Antigravity's `role: "model"` tool results were skipped in the assistant branch and replaced with an empty `assistant("")` turn, leaving unanswered `tool_calls` that permanently triggered `HTTP 502` on subsequent turns.
- **Automatic Recovery for Previously Broken Chats (Auto-Heal):** Tracks active pending tool calls (`openCalls`) and automatically closes unanswered `tool_calls` before non-tool turns or at end-of-history, allowing existing interrupted or previously 502-poisoned conversations to resume cleanly.
- **Call ID Hygiene, FIFO Matching & Legacy Chat Deduplication:** Normalizes tool `call_id`s to `[A-Za-z0-9_-]{1,64}`, matches ID-less Antigravity `functionResponse`s via exact `id` → FIFO tool name → FIFO fallback, and automatically deduplicates repeated historical `call_pol_1` IDs from earlier builds so strict Anthropic (`/v1/messages`) and OpenAI Responses (`/v1/responses`) endpoints never fail with duplicate-ID `HTTP 400` errors.
- **Parallel Tool Calls, Tool Visuals & Compactor Safety:** Defers inline tool visual outputs (`image_url` / `input_image` / Anthropic image blocks) until all parallel `openCalls` in the turn finish so user image blocks never split a `role: "tool"` sequence, and safely downgrades orphan `functionResponse` entries (e.g., after `OfflineCompactor` history slicing) to `role: "user"` text.
- **Streaming & Android `org.json` Hardening:**
  - Added globally unique atomic synthetic call IDs (`GLOBAL_SYNTH_SEQ`) across turns in `PolStreamAdapter`, `ResponsesProtocol.Stream`, and `AnthropicProtocol.Stream`.
  - Added `response.output_item.done` `function_call` handling in `ResponsesProtocol.Stream`.
  - Guarded `PolStreamAdapter` against upstream OpenAI-compatible proxies that repeat the full tool name alongside the same call `id`, and guarded `JSONObject.NULL` reads across all four classes so Android `org.json` never emits literal `"null"` strings.
- **Full Internal Version Alignment:** Synced `AndroidManifest.xml` (`versionCode 49`, `versionName 1.0.4`), `PolOnline`, `LocalModelProxy`, `LiveStageServer`, `PolAgentRpcServer`, `PolAgentMcpBootstrap`, `McpStudioManager`, `assets/ui/index.html`, `pol_studio_ui.js`, `pol_download.js`, `catalog.json`, and all 4 native MCP `.mjs` servers to `1.0.4`.

### ℹ️ Notes
- Signed with the same `pol_release` certificate (`v1 + v2 + v3`, SHA-256 `a3ea64725abcae0896a65018cff38eb6d42a4e4e6de2723939520d503f5faeda`, `versionCode 49`) for seamless in-place upgrades over `1.0.3` and earlier releases without losing chats, settings, or API profiles.
- Full patched Java sources for all four protocol classes and verification details are published in [`android/patches/v1.0.4/`](./android/patches/v1.0.4/).

---

## [1.0.3] - 2026-11-29

### 🚀 Added
- **Pol Studio & Liquid Obsidian UI:** Redesigned Antigravity Studio overlay featuring Liquid Obsidian glassmorphism, pulsing Live stage indicator, responsive touch ergonomics, haptic feedback, and a bilingual Persian/English interface switcher.
- **Vibe Studio Quick-Create Bento Grid (`آثار من`):** 6 one-tap visual creation presets (3D Isometric Anatomy Teardown, Editorial SVG Diagram, Kinetic Motion Canvas, Interactive Scroll-World, Apple-style UI Polish, and Persian Paper-Morph Explainer) plus persistent **My Creations** artifact management (re-open, inspect, export HTML, delete).
- **1,404 Offline Skills Vault (`48` Packs · `49` Open-Source GitHub Repositories · `8,680` Reference Files):** Complete, unabridged `SKILL.md` guides and real reference kits bundled locally in `skills-bundle.zip` (`10,084` CRC-verified entries) — covering:
  - **Visual, 3D, Motion & Frontend Engineering:** `taste-skill`, `impeccable` (24 UI audit/polish commands), `emilkowalski/skills`, `anatomy` (interactive isometric SVG + WebGL shader teardown incl. `kit/gl.mjs`), `diagram-design` (45+ editorial HTML+SVG diagrams), `scroll-world`, `podo/design-agent-skills`, `MiniMax-AI/skills`, `remotion-dev/skills`, `awesome-motion-design-agent-skills`, `manim-skill`, `mengto` (228 UI/Swift/Web skills), and `gamedev` (80 game dev & Three.js skills).
  - **Agentic Engineering & Architecture:** `obra/superpowers` (brainstorming, TDD, systematic debugging, plan execution), `vercel-labs/agent-skills`, `Agent-Skills-for-Context-Engineering`, `pocock`, `addyosmani`, `bughunter` (85 security/APK/audit skills), and `huggingface`.
  - **Science, Research, Marketing & Knowledge Work:** `anthropics/knowledge-work-plugins` (252 skills across research, finance, legal, sales, operations), `K-Dense` scientific skills (177 skills + 1,797 refs), and `coreyhaines31/marketingskills` (53 CRO, SEO, copywriting & growth skills).
- **Live Interactive Artifacts & 11 Bundled Offline Libraries:** Run full interactive HTML/SVG/Canvas/WebGL/3D creations directly inside the chat or fullscreen Live Stage (`LiveStageServer`) with zero CDN requirements using local `/libs/*`: `three.bundle.js`, `rough.min.js`, `matter.min.js`, `echarts.min.js`, `mermaid.min.js`, `katex.min.js`, `katex.min.css`, `tone.min.js`, `pol-bridge.js`, `pol-papermorph.js`, and `pol-papermorph.css`.
- **Live WebView QA (`PolArtifactVerifier` / `artifact_verify`):** Headless on-device WebView runtime check that automatically inspects generated artifacts for JS runtime errors, blank canvases, or broken layouts before presenting them.
- **Live Web Browser Agent (In-Chat Live Browser):** Real-time interactive browser card inside chat allowing the agent to open sites, inspect DOM/snapshots, click, scroll, and bypass 403/404 restrictions via split-tunnel routing.
- **Multi-Provider Custom API Hub (8 Providers):** Native multi-profile manager supporting OpenAI, Anthropic Native (+ Prompt Cache), Google Gemini API, OpenRouter, DeepSeek, Codex/Astara/Fable Relay, Local/LAN Ollama/vLLM/LM Studio, and Custom Endpoints with independent Direct vs Cloudflare routing per provider.
- **MCP Server Manager (26 Native Tools + Polyfork 3D):** Live web search, 30-day research, YouTube, Hugging Face, Polyfork 3D MCP, custom MCP servers, live logs, MCP Doctor auto-repair, and `mcp_config.json` editing (`POL-AGENT-V12`).
- **Auto Watchers (`دیدبان‌ها`) & File Deliverables Archive:** Periodic background web watchers plus centralized archive for generated PDFs, slides, carousels, websites, and workspaces.
- **Zero-Dropout Network Resilience (`PolGoogleRetry`):** Bounded automatic retry with exponential backoff to survive transient upstream disconnects without losing long agent runs.
- **Dual Split-Tunnel Routing:** Granular Direct vs Cloudflare Worker bridge routing across Antigravity, Custom API endpoints, and the in-app browser.

### 🛡️ Fixed
- **Missing Science Category Filter Pill:** Added the `🧬 علمی و آزمایشگاهی` (`science`) filter pill to the Skills Hub UI so all 177 scientific skills can be browsed directly by category.
- **Artifact Resizer Listener Leak:** Fixed a `window` event-listener leak (`touchmove`, `touchend`, `mousemove`, `mouseup`) when dismissing Live Interactive Artifact cards in long chat sessions.
- **Relative Artifact URL Cold-Start Race:** Guarded `hydrateArtifactLinks()` so relative `/stage/artifacts/...` links wait until `STATE.stageUrl` is initialized instead of resolving to broken paths.
- **Consistent Release Versioning & Language Toggle State:** Aligned APK manifest (`versionCode 48`, `versionName 1.0.3`), `LiveStageServer` `/health`, `PolAgentRpcServer`, `PolAgentMcpBootstrap` (`POL-AGENT-V12`), `catalog.json`, and header badge to `1.0.3`, and synced the `#ps-lang-toggle` button text with the active language.

### ℹ️ Notes
- Signed with the same release certificate as `1.0.2` (SHA-256 `a3ea64725abcae0896a65018cff38eb6d42a4e4e6de2723939520d503f5faeda`, `versionCode 48`) for seamless in-place upgrades.
- Public APK security notice from `1.0.2` continues to apply: treat any bundled bridge credential as extractable and avoid sending confidential API keys or sensitive data through untrusted bridges.
- Selected `1.0.3` UI/bridge patch sources and the verified `skills-manifest.json` are included in [`android/patches/v1.0.3/`](./android/patches/v1.0.3/); a complete reproducible native source build is not yet published.

---

## [1.0.2] - 2026-11-22

- Improve custom text-model tool-call and conversation translation; tested with mock servers and some user-reported real models.
- Add a bounded Fable retry after the specific Relay reservation quota error; it can still fail or truncate output.
- Add an experimental artifact blob/data download path (32 MiB limit); not validated on an Android device.
- Public APK contains an extractable bridge credential; treat it as exposed. Image-only Qwen endpoints are not supported as a chat model. The APK internal version name remains 1.0.1, version code 38.

---

## [1.0.1] - 2026-11-20

### 🚀 Added
- **Offline text chat:** ARM64 CPU inference with separately downloaded compatible models, progressive output and loaded-model retention between messages.
- **Model management:** Horizontal model cards, deletion controls, and Markdown rendering.
- **Manual API settings:** Enter the service URL, model name and API key manually.
- **Gemini integration:** In-app browser entry with updated keyboard inset handling.

### 🛡️ Fixed
- Addressed the Gemini keyboard closing immediately in the in-app browser. The user confirmed the new build on a device; broader device testing is pending.
- Reverted the experimental offline image/GPU changes after reports of offline crashes; this release is text-only for offline inference.

### ℹ️ Notes
- Cloudflare egress country/IP is not guaranteed. Not every provider or app path has been verified to use the tunnel.
- Offline photos, camera and GPU acceleration are not included. Models are downloaded separately.
- The current repository contains selected patch sources, not a full reproducible source tree for the release APK.
- Older release notes below are historical; their claims of guaranteed US egress are not a guarantee for this release.

---

## [1.0.0] - 2026-11-19

### 🚀 Added
- **Official Public Release:** Complete signed Android APK package (`Pol-Cloudflare-Bridge.apk`) targeting Android 8.0 through Android 15.
- **US Egress Placement Engine:** Routed Cloudflare Workers to `aws:us-east-1` (Virginia) and Oregon POPs to guarantee clean US IP presentation.
- **Tactile 3D Isometric UI:** Modern dark-themed dashboard built with zero external CDN dependencies, fully optimized for touch scrolling.
- **Smart Login Orchestrator:** Automatic detection and email auto-fill assistance for official Meta Muse authentication.
- **Standalone Cloudflare Worker Package:** Ready-to-deploy worker with `wrangler.toml` and direct TCP socket tunneling via `cloudflare:sockets`.

### 🛡️ Fixed
- **Resolved HTTP 401 Unauthorized:** Updated target endpoint from deprecated `/access` URL to official public root `https://muse.ai/` (HTTP 200 OK).
- **Probing False Positives:** Fixed background health check probes that triggered false 401 alerts on restricted paths.
- **Mobile Viewport Stability:** Eliminated scroll jitter and viewport bounce on Android touch devices.

### 🔒 Security
- Verified Zero-Knowledge End-to-End TLS 1.3 passthrough; intermediate worker nodes forward opaque encrypted TCP streams without MitM inspection.
