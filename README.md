<p align="center"><img src="docs/assets/guts/features-guts.jpg" width="100%" alt="Pol features"></p>
<p align="center"><img src="docs/assets/guts/hero-card.svg" width="100%" alt="Pol: one Android app for bridged access, browsing, building and offline AI"></p>
<p align="center"><a href="https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5"><img src="docs/assets/guts/download-btn.svg" width="100%" alt="Download Pol 1.0.5"></a></p>
<p align="center"><a href="README_FA.md">راهنمای فارسی</a> · <a href="https://black-swordsman-chambers-guts.vercel.app/videos#pol-videos">Video tutorials</a> · <a href="https://github.com/imgutss/pol-cloudflare-bridge/releases">Releases</a></p>
<p align="center"><a href="#connect">Connect</a> · <a href="#browse">Browse</a> · <a href="#create">Create</a> · <a href="#think">Think</a> · <a href="#download">Download</a></p>

## How it works

<p align="center"><img src="docs/assets/guts/how-it-works.svg" width="100%" alt="Direct route, bridge route and on-device AI"></p>

Pol routes each request the smart way: local and LAN sites go **direct**, global services travel through your **Cloudflare Worker bridge**, and offline models run **on your phone** — no system-wide VPN, ever. A ready-to-use bridge is built in, and you can connect your own Worker in one tap.

<a id="connect"></a>

<p align="center"><img src="docs/assets/guts/chapter-connect.svg" width="100%" alt="Connect"></p>

### <img src="docs/assets/guts/icon-bridge.svg" height="22" alt=""> One-tap Cloudflare bridge

Paste a Cloudflare API token and Pol **auto-provisions your own Worker in one tap** — or enter an existing Worker URL + <code>BRIDGE_TOKEN</code>. Test bridge health and egress live, and route traffic cleanly via **Smart Dual Split-Tunnel**: local/LAN direct, global HTTPS via local CONNECT proxy + WSS tunnel.

### <img src="docs/assets/guts/icon-muse.svg" height="22" alt=""> Meta Muse login assist

Open <code>muse.ai</code> directly inside the bridged browser. The optional **Smart Login Assistant** fills the official form without storing passwords or requesting inbox access, then hands control right back to you for OTP or CAPTCHA.

### <img src="docs/assets/guts/icon-gemini.svg" height="22" alt=""> Google Gemini inside

Access <code>gemini.google.com</code> through your bridge with no system VPN, sign in on Google's official page to keep a persistent session, and type smoothly with Pol's dedicated Android WebView keyboard handling.

<a id="browse"></a>

<p align="center"><img src="docs/assets/guts/chapter-browse.svg" width="100%" alt="Browse"></p>

### <img src="docs/assets/guts/icon-browser.svg" height="22" alt=""> A real browser <sup>new in 1.0.5</sup>

- Full-screen browser with **Pol's own design** — minimal icons, no copied UI.

- All **8 search engines**, addresses and link clicks stay **inside Pol** through the bridge.

- **Same-tab navigation**, a clean top bar, real **tabs**, correctly scaled **desktop mode**, and native **split-screen** — two sites side by side, drag between panes.

### <img src="docs/assets/guts/icon-tools.svg" height="22" alt=""> 28 page tools <sup>new in 1.0.5</sup>

Every tool works on **opened and searched pages**, not just home: translator with real Persian RTL, **Web Radio** with native audio playback, rescue guidance inside tools, design-harvest, per-site rules, code execution, and a small minimal floating **agent button**.

### <img src="docs/assets/guts/icon-extensions.svg" height="22" alt=""> Extensions + ZIP import <sup>new in 1.0.5</sup>

**19 researched extensions** with clear labels — works in Pol, needs native, needs worker — install, enable, disable, delete. Plus import from your phone: <code>.user.js</code>, Chrome/Firefox ZIP or Pol ZIP, with a Persian permissions and compatibility report and a sandbox first run.

### <img src="docs/assets/guts/icon-agent.svg" height="22" alt=""> Online page agent <sup>new in 1.0.5</sup>

The on-page agent answers **online by default** through Pol's gateway (Gemini + NVIDIA), with **Persian voice**. Keys live **only on the Worker**, never inside the app, and no Cloudflare Workers AI models are used; your own key can override in settings.

<a id="create"></a>

<p align="center"><img src="docs/assets/guts/chapter-create.svg" width="100%" alt="Create"></p>

### <img src="docs/assets/guts/icon-antigravity.svg" height="22" alt=""> Antigravity, stronger <sup>new in 1.0.5</sup>

No separate section — everything lives **inside Antigravity**: **unbounded online skills** (search, fetch, persist, auto-select, create when missing), an **eye/self-correction loop** (screenshot → critique → fix → re-check), **chunked ~1 GB projects** that resume after interruption, and **quota-aware model switching** so work continues smoothly.

### <img src="docs/assets/guts/icon-livebrowser.svg" height="22" alt=""> Live browser agent

Run the full **Antigravity** engine on Android — bundled Node runtime, language server, Liquid Obsidian OLED UI, FA/EN toggle. The agent opens a **live interactive browser inside chat** to view pages, click, scroll and capture snapshots.

### <img src="docs/assets/guts/icon-mcp.svg" height="22" alt=""> MCP, skills and team

- Built-in **MCP Hub** with web search, deep research, YouTube, Hugging Face, **Polyfork 3D**, custom MCPs and **MCP Doctor**.

- **1,497 built-in skills** (54 packs, 8,691 refs, lazy-loaded) **plus unbounded online skills** — Antigravity searches, fetches, persists and auto-selects the right skill, and creates one when none exists.

- **Multi-Model Team Mode**, scheduled **Auto Watchers**, and anti-dropout retry backoff.

### <img src="docs/assets/guts/icon-stage.svg" height="22" alt=""> Live Stage + APK maker

Run interactive **HTML, 3D WebGL, games, books, charts and audio** inline or fullscreen with **11 bundled offline libs** (Three.js, Rough.js, Matter.js, ECharts, Mermaid, KaTeX, Tone.js, Paper-Morph). Includes Vibe Studio presets, My Creations, PDF/PPTX/carousel export, **on-device Web-to-APK packaging and v2 signing**, and headless WebView visual QA.

### <img src="docs/assets/guts/icon-graphics.svg" height="22" alt=""> Graphics and MCP maker <sup>new in 1.0.5</sup>

Heavy live graphics (**Three.js · WebGL2 · WebGPU · shaders · Web Audio**) with ready components so even weak models output clean results, **live preview inside chat**, **photo-to-world** with Gaussian splat viewing, a **custom MCP builder** (describe in Persian, from link/API/ZIP, own mini-UI per tool), and **plugin auto-install with on-device test** and clear phone/desktop labels.

<a id="think"></a>

<p align="center"><img src="docs/assets/guts/chapter-think.svg" width="100%" alt="Think"></p>

### <img src="docs/assets/guts/icon-offline.svg" height="22" alt=""> Offline AI

Download once, chat **100% offline on arm64/v7a CPU** (<code>llama.cpp</code>) with pause/resume, automatic **SHA-256 verification**, live **RAM and storage monitor**, in-memory model retention and streaming Markdown — featuring **Dorna 2 8B (Persian)**, Qwen 3 14B, Qwen 3.5 (9B / 4B), Gemma 3 12B and Aya Expanse 8B.

### <img src="docs/assets/guts/icon-api.svg" height="22" alt=""> 8-provider API hub

Store multiple API profiles locally, encrypted, across **OpenAI, Anthropic Native (+ Prompt Cache), Google Gemini API, OpenRouter, DeepSeek, Codex / Astara / Fable Relay, Ollama / vLLM / LM Studio (LAN)** and **Custom Endpoints** — with protocol translation and independent Direct/Cloudflare routing per provider.

## Scale and models

<p align="center"><img src="docs/assets/guts/skills-chart.svg" width="100%" alt="1,497 skills across five domains"></p>
<p align="center"><img src="docs/assets/guts/models-chart.svg" width="100%" alt="Offline model sizes, 2.7 to 9.0 GB"></p>

**54 built-in skill packs** across Science &amp; Knowledge (467), Design, UI &amp; Motion (454), 3D &amp; Diagrams (207), Engineering (213) and Security &amp; Growth (156) — and that is only the starting vault; online skills have no ceiling.

**6 offline GGUF models**, all Q4_K_M with resumable download and SHA-256 verification: Dorna 2 8B Persian (4.9 GB) · Qwen 3.5 4B (2.7 GB) · Aya Expanse 8B (5.1 GB) · Qwen 3.5 9B (5.7 GB) · Gemma 3 12B (7.3 GB) · Qwen 3 14B (9.0 GB).

<details><summary>Featured skill repositories and packs</summary>

- **Science &amp; Knowledge** — anthropics/knowledge-work-plugins, K-Dense scientific pack

- **Design, UI &amp; Motion** — taste-skill, impeccable, emilkowalski/skills, mengto, podo/design-agent-skills, MiniMax-AI/skills, remotion-dev/skills, manim-skill

- **3D &amp; Diagrams** — wheresryan22/anatomy, cathrynlavery/diagram-design, oso95/scroll-world, gamedev

- **Engineering** — obra/superpowers, vercel-labs/agent-skills, Agent-Skills-for-Context-Engineering, pocock, addyosmani, huggingface

- **Security &amp; Growth** — bughunter, coreyhaines31/marketingskills
</details>

## 

<p align="center"><img src="docs/assets/guts/chapter-architecture.svg" width="100%" alt="Architecture"></p>
<p align="center"><img src="docs/assets/guts/architecture.svg" width="100%" alt="Pol architecture: Connect, Browse, Create, Think"></p>
<details><summary>Compact branch tree</summary>
<pre>Pol 1.0.5 · Unified Android Dashboard
├── Cloudflare Bridge Setup
│   ├── 1-Click Auto-Provision Worker
│   ├── Live Bridge &amp; Egress Tester
│   └── Smart Dual Split-Tunnel
├── Bridged Web Services
│   ├── Meta Muse → Smart Login Assist
│   └── Google Gemini → persistent session
├── Full Browser (Pol's own design)
│   ├── 8 Search Engines Inside Pol
│   ├── 28 Tools on Every Page
│   ├── Extension Store + ZIP
│   └── Split-Screen
├── Antigravity (stronger inside itself)
│   ├── Live Web Browser Agent
│   ├── 8-Provider Encrypted API
│   ├── Graphics &amp; Live Preview
│   ├── Custom MCP + Tools
│   ├── Skills Without a Ceiling
│   ├── Eye Loop · Chunked Projects
│   └── Team · Watchers · Retry
└── Offline AI (air-gapped)
    └── 6 GGUF Models → llama.cpp arm64/v7a CPU</pre></details>

## Quick start

1. **Install** — download Pol 1.0.5 for your phone below. Same signing signature, installs over previous versions keeping your data.

2. **Connect your Worker** (optional) — enter a Cloudflare API token to auto-create your private Worker in one click, or deploy <code>worker/</code> manually and paste its URL + key.

3. **Pick any path** — browse with the full browser, open Muse or Gemini, jump into Antigravity itself, or download a GGUF model to chat completely offline.

<h2 id="download">Download</h2>

**<a href="https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5">Pol_1.0.5_arm64-v8a.apk</a>** (223 MB) — 64-bit phones, recommended

**<a href="https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5">Pol_1.0.5_armeabi-v7a.apk</a>** (218 MB) — weaker phones

**<a href="https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5">Pol_1.0.5_universal.apk</a>** (257 MB) — every phone

All three carry **every capability** and share one signature. The v7a build targets weaker phones with a 64-bit kernel, which the Antigravity engine requires.

<details><summary>Checksums and transparency</summary>

SHA-256 checksums for all three 1.0.5 builds are in <code>SHA256SUMS</code> in Release 1.0.5. Protocol sources, UI/bridge assets, the skills manifest and <code>worker/</code> live in this repository.
</details>

## 

<p align="center"><img src="docs/assets/guts/chapter-video.svg" width="100%" alt="Watch and learn"></p>

**<a href="https://black-swordsman-chambers-guts.vercel.app/videos#pol-videos">Video tutorials</a>** — watch Pol in action, including the Muse login walkthrough.

**<a href="README_FA.md">راهنمای فارسی</a>** — the full Persian guide, kept separate and complete.

**English guide** — this page: every module, explained.

## Good to know

- Pol is not a system-wide VPN; it routes inside the app, cleanly and on purpose.

- Offline AI is text chat on the CPU — private, air-gapped, no network needed.

- Pol is an independent project, not an official Meta, Google or Cloudflare product.

---

<p align="center">Made by **Guts** · <a href="LICENSE">MIT license</a> · <a href="https://github.com/imgutss/pol-cloudflare-bridge/releases/tag/1.0.5">Changelog</a> · <a href="https://github.com/imgutss/pol-cloudflare-bridge/stargazers">Star</a> · <a href="CONTRIBUTING.md">Contributing</a> · <a href="SECURITY.md">Security</a></p>
