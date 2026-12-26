<div align="center">

<img src="./docs/assets/pol-community-cover.png" width="100%" alt="Pol Cloudflare Bridge — Cloudflare, Meta Muse, Google Gemini, Antigravity and Offline AI" />

<br/><br/>

# 🌌 Pol Cloudflare Bridge

**Cloudflare Auto-Worker · Full Browser · Meta Muse · Google Gemini · Antigravity · Offline GGUF AI — unified in one Android app.**

<br/>

<a href="https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5"><img src="https://img.shields.io/badge/⬇_Download_APK-v1.0.5-8B5CF6?style=for-the-badge&logo=android&logoColor=white" alt="Download Pol 1.0.5 APK" /></a>&nbsp;
<a href="./README_FA.md"><img src="https://img.shields.io/badge/راهنمای_فارسی-Persian-06B6D4?style=for-the-badge" alt="Persian README" /></a>&nbsp;
<a href="https://github.com/imgutss/pol-cloudflare-bridge/stargazers"><img src="https://img.shields.io/badge/★_Star-Support-F97316?style=for-the-badge" alt="Star Repository" /></a>
<br/><br/>

### 🎬 [آموزش لاگین میوز — Muse Login Tutorial](https://black-swordsman-chambers-guts.vercel.app/videos#pol-videos)

> Pol Cloudflare Bridge tutorial videos: from Muse login to Antigravity, Gemini and offline AI.


<br/><br/>

<sub><code>Android 8–15</code> &nbsp;·&nbsp; <code>arm64-v8a · armeabi-v7a · universal</code> &nbsp;·&nbsp; <code>v1.0.5 (vc 67)</code> &nbsp;·&nbsp; <code>Auto-Worker</code> &nbsp;·&nbsp; <code>Muse &amp; Gemini</code> &nbsp;·&nbsp; <code>1,404 Built-in + Unbounded Online Skills</code> &nbsp;·&nbsp; <code>6 Offline GGUF Models</code></sub>

<br/>

[What's New in 1.0.5](#whats-new) &nbsp;·&nbsp; [All Capabilities](#capabilities) &nbsp;·&nbsp; [Branching Architecture](#architecture) &nbsp;·&nbsp; [Scale &amp; Models](#vault) &nbsp;·&nbsp; [Quick Start](#start) &nbsp;·&nbsp; [Download](#download)

</div>

<br/>

<img src="./docs/assets/pol-bento.svg" width="100%" alt="Four Core Pillars of Pol 1.0.5: Bridge/Muse/Gemini, Antigravity itself, built-in plus unbounded online skills, Offline GGUF AI" />

<br/>


<a id="whats-new"></a>

## 🆕 What's New in 1.0.5 — تازه‌های نسخه ۱.۰.۵

<img src="./docs/assets/pol-v105.svg" width="100%" alt="Pol 1.0.5: full browser, stronger Antigravity, every phone" />

<table>
<tr>
<td width="50%" valign="top">

### 🌐 A Real Browser — مرورگر کامل
Full-screen browser with **Pol's own design** (no copied UI, no emoji, minimal icons). All **8 search engines**, addresses and link clicks stay **inside Pol** through the bridge — always inside Pol. **Same-tab navigation**, a clean top bar, real **tabs**, correctly scaled **desktop mode**, and native **split-screen** (two sites side by side, control bar below the status bar).

</td>
<td width="50%" valign="top">

### 🛠️ 28 Tools on Every Page — ابزار روی هر صفحه
Every tool works on **opened/searched pages**, not just home: translator (real Persian, RTL), **رادیو وب** with native audio playback, **«نجاتم بده»** rescue inside tools, **«این طراحی رو بردار»** design-harvest, per-site rules, code execution, and a small minimal floating **agent button**.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🧩 Extension Store + ZIP Sideload — فروشگاه افزونه
**19 researched extensions** with clear labels (works in Pol / needs native / needs worker), install · enable · disable · delete, plus **«افزونه از گوشی بیار»**: import `.user.js`, Chrome/Firefox ZIP or Pol ZIP from storage with a Persian permissions &amp; compatibility report and sandbox first run.

</td>
<td width="50%" valign="top">

### 🤖 Online Agent, Keys Server-Side — ایجنت آنلاین
The on-page agent answers **online by default** through Pol's gateway (Gemini + NVIDIA), with Persian voice. Keys live **only on the Worker** — never inside the app — and **no Cloudflare Workers AI models** are used; your own key can override in settings.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🪐 Antigravity, Stronger Inside Itself — آنتی‌گرویتی قوی‌تر
No separate section — everything lives **inside Antigravity**: **unbounded online skills** (search, fetch, persist, auto-select, create when missing), an **eye/self-correction loop** (screenshot → critique → fix → re-check), **chunked ~1 GB projects** that resume after interruption, and **quota-aware model switching** so work continues smoothly.

</td>
<td width="50%" valign="top">

### 🎮 Graphics, Worlds &amp; Custom MCP — گرافیک و ابزار کاستوم
Heavy live graphics (**Three.js · WebGL2 · WebGPU · shaders · Web Audio**) with ready components so even weak models output clean results, **live preview inside chat**, **photo-to-world** + Gaussian splat viewing, a **custom MCP builder** (describe in Persian, from link/API/ZIP, own mini-UI per tool), and **plugin auto-install + on-device test** with clear phone/desktop labels.

</td>
</tr>
</table>

### 📱 Three Builds, All Capabilities — سه نسخه، همه قابلیت‌ها

| Build | For | Size | Download |
| :--- | :--- | :---: | :--- |
| **`Pol_1.0.5_arm64-v8a.apk`** | 64-bit phones (recommended) | 223,168,984 B | [⬇️ Release 1.0.5](https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5) |
| **`Pol_1.0.5_armeabi-v7a.apk`** | Weaker phones — real 32-bit Node, offline-model and native libraries | 217,811,452 B | [⬇️ Release 1.0.5](https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5) |
| **`Pol_1.0.5_universal.apk`** | Every phone — both architectures in one file | 256,544,543 B | [⬇️ Release 1.0.5](https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5) |

<sub>All three carry **every capability** (Antigravity, browser, offline models, services), share **one signing signature**, and install over previous versions keeping your data. Compatibility note: Google's Antigravity engine ships arm64-only, so the v7a build targets weaker phones with a 64-bit kernel; on a fully 32-bit legacy CPU that engine cannot run. Full changelog: [Release 1.0.5](https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5) · checksums in `SHA256SUMS`.</sub>

<br/>

<a id="capabilities"></a>

## ✨ Every Module of the App — Crisp & Complete

<table>
<tr>
<td width="50%" valign="top">

### ☁️ 1-Click Cloudflare Bridge &amp; Split-Tunnel
Paste a Cloudflare API token to **auto-provision your own Worker in one tap** (or enter an existing Worker URL + `BRIDGE_TOKEN`), test bridge health &amp; egress live, and route traffic cleanly via **Smart Dual Split-Tunnel** — local/LAN direct, global HTTPS via local CONNECT proxy + WSS tunnel, with no system-wide VPN.

</td>
<td width="50%" valign="top">

### 🎨 Meta Muse &amp; Smart Login Assist
Open **`muse.ai`** directly inside the bridged browser with an optional **Smart Login Assistant** that fills the official form without storing passwords or requesting inbox access — handing control right back to you for OTP or CAPTCHA.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### ✨ Google Gemini In-App Browser
Access **`gemini.google.com`** through your configured bridge without a system VPN, sign in on Google's official page to keep a persistent session, and type smoothly with Pol's dedicated Android WebView **keyboard inset fix (`GeminiInsets`)**.

</td>
<td width="50%" valign="top">

### 🧠 Offline AI · 6 Ready GGUF Models
Download once, chat **100% offline on arm64/v7a CPU (`llama.cpp`)** with pause/resume, automatic **SHA-256 verification**, live **RAM &amp; storage monitor**, in-memory model retention, and streaming Markdown — featuring **Dorna 2 8B (Persian)**, **Qwen 3 14B**, **Qwen 3.5 (9B / 4B)**, **Gemma 3 12B**, and **Aya Expanse 8B**.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🌐 Antigravity + Live Web Browser Agent
Run the full **Antigravity** engine on Android (bundled Node runtime, language server, Liquid Obsidian OLED UI, FA/EN toggle). The agent opens a **live interactive browser inside chat** to view pages, click, scroll, capture snapshots, and bypass 403/404 restrictions.

</td>
<td width="50%" valign="top">

### 🔌 8-Provider Encrypted Custom API Hub
Store multiple API profiles locally with **EncryptedApiStore** across **OpenAI**, **Anthropic Native (+ Prompt Cache)**, **Google Gemini API**, **OpenRouter**, **DeepSeek**, **Codex / Astara / Fable Relay**, **Ollama / vLLM / LM Studio (LAN)**, and **Custom Endpoints** — with protocol translation and independent Direct/Cloudflare routing per provider.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🎭 Live Stage, Vibe Studio &amp; Web-to-APK Builder
Run interactive **HTML, 3D WebGL, games, books, charts &amp; audio** inline or fullscreen using **11 bundled offline libs** (`Three.js`, `Rough.js`, `Matter.js`, `ECharts`, `Mermaid`, `KaTeX`, `Tone.js`, `Paper-Morph`). Includes **6 Vibe Studio presets**, **My Creations**, PDF/PPTX/Instagram Carousel export, **on-device Web-to-APK packaging &amp; v2 signing**, and headless **WebView &amp; Visual QA (`artifact_verify`)**.

</td>
<td width="50%" valign="top">

### 🧩 26 MCP Tools · Skills Without a Ceiling · Team &amp; Watchers
Built-in **MCP Hub (`POL-AGENT-V12`)** with web search, 30-day research, YouTube, Hugging Face, **Polyfork 3D**, custom MCPs &amp; **MCP Doctor** · **1,404 built-in skills** (48 packs, 8,680 refs, lazy-loaded) **plus unbounded online skills** — Antigravity searches, fetches, persists and auto-selects the right skill for each request, and creates one when none exists · **Multi-Model Team Mode** (`TeamOrchestrator`) · scheduled **Auto Watchers (`دیدبان‌ها`)** · and **`PolGoogleRetry`** anti-dropout backoff.

</td>
</tr>
</table>

<br/>

<a id="architecture"></a>

## 🌳 Full-App Branching Architecture

Every path begins at the same launcher — cleanly isolating the full browser, bridged web services, Antigravity itself, custom APIs, and air-gapped local inference:

<br/>

<img src="./docs/assets/pol-architecture.svg" width="100%" alt="Pol 1.0.5 Complete App Branching Architecture Diagram" />

<details>
<summary><b>🔀 Compact branch tree &amp; honest platform boundaries</b></summary>

```text
Pol 1.0.5 · Unified Android Dashboard
├── ☁️ Cloudflare Bridge Setup
│   ├── 1-Click Auto-Provision Worker (CF API Token → new Worker on your account)
│   ├── Live Bridge & Egress Tester + Manual Worker URL & BRIDGE_TOKEN
│   └── Smart Dual Split-Tunnel (Local/Iran & LAN Direct · Global HTTPS via WSS Worker)
├── 🌐 Bridged Web Services
│   ├── 🎨 Meta Muse (muse.ai)      → Smart Login Assist (zero password saved)
│   └── ✨ Google Gemini             → Persistent Google session + GeminiInsets keyboard fix
├── 🌐 Full Browser (Pol's own design)
│   ├── 🔎 8 Search Engines Inside Pol → Same-tab navigation · tabs · desktop mode
│   ├── 🛠️ 28 Tools on Every Page     → Translator · رادیو وب · نجاتم بده · این طراحی رو بردار
│   ├── 🧩 Extension Store + ZIP      → 19 extensions · افزونه از گوشی بیار · sandbox first run
│   └── 🪟 Split-Screen               → Two native sites side by side · drag between panes
├── 🪐 Antigravity (stronger inside itself)
│   ├── 🌐 Live Web Browser Agent   → In-chat live view, click, snapshot, anti-403/404
│   ├── 🔌 8-Provider Encrypted API → OpenAI, Anthropic, Gemini, OpenRouter, DeepSeek, Relay, Ollama
│   ├── 🎮 Graphics & Live Preview  → Three.js · WebGL2 · WebGPU · Web Audio · photo-to-world
│   ├── 🧩 Custom MCP + 26 Tools    → Build tools in Persian · Polyfork 3D · MCP Doctor
│   ├── 🧠 Skills Without a Ceiling → 1,404 built-in + online search/fetch/persist/create
│   ├── 👁️ Eye Loop · Chunked Projects → Self-correction · ~1 GB pieces · resume anytime
│   └── 🤝 Team · Watchers · Retry  → Multi-model orchestration, scheduled alerts, PolGoogleRetry
└── 🧠 Offline AI (Air-Gapped · Zero Net)
    └── 6 GGUF Models (Dorna 2 FA · Qwen 3/3.5 · Gemma 3 · Aya 8B) → llama.cpp arm64/v7a CPU
```

<sub>Pol is not a system-wide VPN; external apps and some native flows may use separate routes, and a fixed outbound country or US IP is not guaranteed. Offline AI is text-only on arm64/v7a CPU (no offline camera/image input or GPU acceleration).</sub>

</details>

<br/>

<a id="vault"></a>

## 📊 Built-in Scale, Skills &amp; Offline Models

<img src="./docs/assets/pol-vault-bar.svg" width="100%" alt="1,404 Built-in Skills plus unbounded online skills, 8,680 Reference Files, 26 MCP + Polyfork 3D, 11 Offline Libs, 8 API Providers, 6 Offline GGUF Models" />

The **1,404 built-in skills** below are the starting vault, not the ceiling: for every request Antigravity can **search online for the relevant skill, fetch and persist it into your vault, auto-select the right ones, and create a new skill when none exists** — across every domain.

<details>
<summary><b>📚 Explore all 48 built-in skill packs &amp; 6 built-in GGUF models</b></summary>

**Offline GGUF Model Catalog (`assets/ui/model-catalog.json`):**
`Dorna 2 8B (Persian, 4.9 GB)` · `Qwen 3.5 4B (2.7 GB)` · `Aya Expanse 8B (5.1 GB)` · `Qwen 3.5 9B (5.7 GB)` · `Gemma 3 12B (7.3 GB)` · `Qwen 3 14B (9.0 GB)` — all `Q4_K_M` with resumable download &amp; SHA-256 verification.

| Skill Vault Domain | Featured Repositories &amp; Packs |
| :--- | :--- |
| **🧬 Science &amp; Knowledge (`467`)** | `anthropics/knowledge-work-plugins` (252 skills across research, finance, legal, sales), `K-Dense` scientific pack (177 skills · 1,797 refs) |
| **🎨 Design, UI &amp; Motion (`439`)** | `taste-skill`, `impeccable` (24 UI audit/polish commands), `emilkowalski/skills`, `mengto` (228), `podo/design-agent-skills` (171), `MiniMax-AI/skills`, `remotion-dev/skills`, `manim-skill` |
| **🧊 3D, Teardowns &amp; Diagrams (`174`)** | `wheresryan22/anatomy` (isometric SVG + WebGL `kit/gl.mjs`), `cathrynlavery/diagram-design` (45+ editorial SVG diagrams), `oso95/scroll-world`, `gamedev` (80 Three.js/game skills) |
| **⚙️ Engineering &amp; Context (`168`)** | `obra/superpowers` (brainstorming, TDD, debugging), `vercel-labs/agent-skills`, `Agent-Skills-for-Context-Engineering`, `pocock`, `addyosmani`, `huggingface` |
| **🛡️ Security &amp; Growth (`156`)** | `bughunter` (85 APK &amp; security skills), `coreyhaines31/marketingskills` (53 CRO, SEO &amp; copywriting skills) |

Full verified inventory: [`android/patches/v1.0.3/skills-manifest.json`](./android/patches/v1.0.3/skills-manifest.json)

</details>

<br/>

<a id="start"></a>

## 🚀 Quick Start

1. **Install** — Download **Pol 1.0.5** (`versionCode 67`, same signing signature — installs over previous versions keeping your data) from [Release 1.0.5](https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5): **`Pol_1.0.5_arm64-v8a.apk`** for 64-bit phones (recommended), **`Pol_1.0.5_armeabi-v7a.apk`** for weaker phones, or **`Pol_1.0.5_universal.apk`** for every phone. All three carry every capability.
2. **Connect Your Worker *(optional)*** — Enter a Cloudflare API token to auto-create your private Worker in one click (or deploy [`worker/`](./worker/) manually and paste its URL + key).
3. **Pick Any Path** — Browse with the **full browser**, open **Muse** or **Gemini**, jump into **Antigravity** itself, or download one of the **6 GGUF models** to chat completely offline.

<br/>

<a id="download"></a>

## 📦 Download

| Release | Package | Size | Requirements | Link |
| :---: | :---: | :---: | :--- | :---: |
| **`1.0.5`** (`vc 67`) | `app.pol.bridge` | **arm64 / v7a / universal** | Android 8–15 · all capabilities, one signature | [**⬇️ Download APKs**](https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5) |
| `1.0.4` (`vc 49`, previous) | `app.pol.bridge` | **196.3 MB** (`205,816,615` B) | Android 8–15 (API 26–35) · ARM64 | [**⬇️ Download APK**](https://github.com/imgutss/pol-cloudflare-bridge/releases/download/1.0.4/Pol-Cloudflare-Bridge-1.0.4.apk) |

<details>
<summary><b>🔒 Checksums, Security &amp; Source Transparency</b></summary>

- **SHA-256 checksums for all three 1.0.5 builds:** [`SHA256SUMS`](https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5) in Release 1.0.5
- **APK Signing Cert SHA-256 (v1 + v2 + v3):** `a3ea64725abcae0896a65018cff38eb6d42a4e4e6de2723939520d503f5faeda`
- **Security notice:** Pol is an independent project, not an official Meta, Google, or Cloudflare product. Treat any default bridge credential in the public APK as extractable; use your own Cloudflare Worker (auto-provisioned or from [`worker/`](./worker/)) for private traffic and avoid sending sensitive credentials over untrusted bridges.
- **Source status:** Patched `1.0.4` protocol sources (`PolProtocol`, `ResponsesProtocol`, `AnthropicProtocol`, `PolStreamAdapter`) live in [`android/patches/v1.0.4/`](./android/patches/v1.0.4/), alongside `1.0.3` UI/bridge assets &amp; `skills-manifest.json` in [`android/patches/v1.0.3/`](./android/patches/v1.0.3/) and [`worker/`](./worker/). A complete reproducible native APK build tree is not currently published.

</details>

---

<div align="center">

**Pol Cloudflare Bridge** · One app for Cloudflare, a full browser, Muse, Gemini, Antigravity &amp; Offline AI.

[Releases](https://github.com/imgutss/pol-cloudflare-bridge/releases) &nbsp;·&nbsp; [Changelog](./CHANGELOG.md) &nbsp;·&nbsp; [Patches (`v1.0.4`)](./android/patches/v1.0.4/) &nbsp;·&nbsp; [Security](./SECURITY.md) &nbsp;·&nbsp; [فارسی](./README_FA.md)

<sub>Built by <a href="https://github.com/imgutss">Guts · imgutss</a></sub>

</div>
