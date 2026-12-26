# Skate 1 Android Port — Xbox 360 Static Recompilation (ARM64 APK)

[![Download APK v2.2](https://img.shields.io/badge/Download%20APK-v2.2%20(29.9%20MB)-7AC943?style=for-the-badge&logo=android&logoColor=white)](https://drive.google.com/file/d/1l2poMvlOJRJJAHJ6ht6Y_byN_xd_dz9v/view?usp=drivesdk)
[![Download ZIP v2.2](https://img.shields.io/badge/Download%20ZIP-Bundle%20(29.5%20MB)-2D7D9A?style=for-the-badge&logo=files&logoColor=white)](https://drive.google.com/file/d/12r2eJS2Ka-EE77myuB_cgiawpvtfEuS7/view?usp=drivesdk)
[![Website](https://img.shields.io/badge/Download%20Page-GitHub%20Pages-24292F?style=for-the-badge&logo=github)](https://sujshsj.github.io/skate1-android-recomp/)

[![Platform](https://img.shields.io/badge/Platform-Android%20ARM64%20(arm64--v8a)-3DDC84?logo=android&logoColor=white)](https://developer.android.com/ndk)
[![Graphics](https://img.shields.io/badge/Graphics-Vulkan%201.1%2B%20(Adreno%206xx%2B)-AC162C?logo=vulkan&logoColor=white)](https://www.vulkan.org/)
[![Engine](https://img.shields.io/badge/Recompiler-ReXGlue%20v0.10.0-4B8BBE)](https://github.com/GenryTheFox0/rexglue-android)
[![License](https://img.shields.io/badge/License-BSD--3--Clause-blue.svg)](./LICENSE)
[![Instagram](https://img.shields.io/badge/Feedback%20%2F%20DM-%40yoru.no.soul-E4405F?logo=instagram&logoColor=white)](https://www.instagram.com/yoru.no.soul/)

**Skate 1 Android Port** — a native **Android ARM64 (`arm64-v8a`) static recompilation port** of **Skate (2007, Xbox 360, PAL)** powered by **Vulkan** and [`ReXGlue`](https://github.com/GenryTheFox0/rexglue-android) (`270de89`). Includes redesigned Xbox 360 Flick-It touch controls, fullscreen resolution scaling (`480p`/`540p`/`720p`/`1080p`), AAudio crackle/stutter fixes, live FPS dot badge, dark console settings UI (44 options), **custom Turnip GPU Driver Manager (`libadrenotools` + in-app GitHub downloader)**, XXH3-128 texture descriptor reuse, pinpoint `perf.log` telemetry, and a built-in `IG: @yoru.no.soul` feedback button.

> **Legal Notice:** This repository, APK, and ZIP contain **zero** copyrighted game assets, executables (`default.xex`), extracted ISO files, or generated game C++ code. You must supply your own legally dumped copy of **Skate 1 (PAL, Title ID `45410813`, Media ID `1F6E4912`)** to build or play.

---

## Quick Download & Install (Skate 1 APK v2.2)

| Download | Size | SHA-256 |
| --- | --- | --- |
| **[Download `Skate_1-android.apk` (Google Drive)](https://drive.google.com/file/d/1l2poMvlOJRJJAHJ6ht6Y_byN_xd_dz9v/view?usp=drivesdk)** | `29.9 MB` (`31,363,420` bytes) | `2bb1bfc4408d2ca1b875c78ebbdd35cebc86b8b48af1678f944f530e5ebcb8cf` |
| **[Download `Skate_1-android-v2.2.zip` (APK + Install Guide + SHA-256)](https://drive.google.com/file/d/12r2eJS2Ka-EE77myuB_cgiawpvtfEuS7/view?usp=drivesdk)** | `29.5 MB` (`30,953,315` bytes) | `0db2e36c427af4436d213416d83c9d72920ec90e3b371aa60db56551f5796d68` |
| **[Download Page (GitHub Pages)](https://sujshsj.github.io/skate1-android-recomp/)** | Clean web download & FAQ | [GitHub Release `v2.2`](https://github.com/sujshsj/skate1-android-recomp/releases/latest) |

**3-Step Setup:**
1. Download & install `Skate_1-android.apk` (Android 11+ / ARM64 / Vulkan required). If updating from `v1.0–v2.0`, **install over it without uninstalling** to keep your game data.
2. Extract your own **Skate 1 (PAL, `45410813`)** Xbox 360 ISO into a folder containing `default.xex`.
3. Open **Skate 1** → tap **INSTALL GAME** → pick that folder → tap **SETTINGS → ULTRA 60 FPS** (`540p` fullscreen + `2048` audio buffer) → tap **PLAY**.

---

## Documentation & Guides

Full searchable documentation is hosted on **[sujshsj.github.io/skate1-android-recomp](https://sujshsj.github.io/skate1-android-recomp/)**:

| Guide | What It Covers |
| --- | --- |
| **[Install Guide](https://sujshsj.github.io/skate1-android-recomp/install.html)** | APK/ZIP setup, PAL `45410813` / `1F6E4912` dump verification, updating without data loss |
| **[60 FPS Settings](https://sujshsj.github.io/skate1-android-recomp/settings.html)** | `ULTRA 60 FPS`, `BALANCED`, `QUALITY`, audio crackle fixes, Vulkan CVars & `args.txt` |
| **[Controls & Gamepad](https://sujshsj.github.io/skate1-android-recomp/controls.html)** | Redesigned Xbox 360 Flick-It touch layout, 8-way compass, Bluetooth & USB pads |
| **[Troubleshooting & `RexPerf`](https://sujshsj.github.io/skate1-android-recomp/troubleshooting.html)** | Black screen, low-res scaling, audio crackling, HyperOS 120 Hz pacing, log export |
| **[Recompilation vs Emulator](https://sujshsj.github.io/skate1-android-recomp/recompilation-vs-emulator.html)** | How native static recompilation differs from XenDroid, aX360e, and Xenia on Android |
| **[Changelog](https://sujshsj.github.io/skate1-android-recomp/changelog.html)** | Release history from initial Android boot through `v2.2` pinpoint `perf.log` telemetry, Turnip GPU Driver Manager, & descriptor reuse |

Want to report a bug or share device FPS results? See [`CONTRIBUTING.md`](./CONTRIBUTING.md), open a **[Bug Report](./.github/ISSUE_TEMPLATE/bug_report.yml)**, or submit a **[Device Performance Report](./.github/ISSUE_TEMPLATE/device_report.yml)**.

---

## Table of Contents

- [Documentation & Guides](#documentation--guides)
- [Target Title & Requirements](#target-title--requirements)
- [Status & Verification Matrix](#status--verification-matrix)
- [Key Features](#key-features)
- [Architecture](#architecture)
- [On-Screen Xbox 360 Controls](#on-screen-xbox-360-controls)
- [Settings & Presets](#settings--presets)
- [v1.7 Mobile GPU & Pacing Optimizations](#v17-mobile-gpu--pacing-optimizations)
- [Installation (Prebuilt APK + Your Game Dump)](#installation-prebuilt-apk--your-game-dump)
- [Building from Source](#building-from-source)
- [Debugging & Log Export (`RexPerf`)](#debugging--log-export-rexperf)
- [FAQ](#faq)
- [Repository Layout](#repository-layout)
- [Credits & License](#credits--license)

---

## Target Title & Requirements

| Field | Value |
| --- | --- |
| **Game** | Skate (*Skate 1*, EA Black Box) |
| **Region / IDs** | PAL — Title ID `45410813`, Media ID `1F6E4912` |
| **Android Package** | `org.rexglue.skate1` (`minSdk 30` / Android 11+, `targetSdk 35`) |
| **ABI** | `arm64-v8a` (`-O3 -march=armv8.2-a -mtune=cortex-a76`) |
| **Graphics API** | Vulkan 1.1+ (`android.hardware.vulkan.version` `0x401000`) |
| **Storage** | ~3.3 GB extracted game folder (copied into app external files) |
| **Tested Phone** | Xiaomi `25057RN09I` — Snapdragon 6 Gen 3 (`blair`), Adreno 619 (`API 1.3.128`, driver `0762.40`), 8 GB RAM, Android 16 (SDK 36), `2340×1080` 120 Hz |

---

## Status & Verification Matrix

| Area | Status | Notes |
| --- | --- | --- |
| Boot & Rendering (Vulkan `fbo`) | Working on phone | Boots past EA/intro into menus & skater creation on Adreno 619 (zero crashes in v1.5–v1.6 logs after adding 310 missing `blr` stubs incl. `0x8242B3E0`). |
| Audio | Working (with fallback) | SDL3/AAudio 48 kHz 6-channel output, plus silent pacing fallback loop to prevent guest audio deadlocks when no device opens. |
| On-Screen Xbox 360 Controls | Working | Always-visible Left Stick (`MOVE`), Right Stick (`FLICK-IT` + floating fallback), colored A/B/X/Y, D-Pad, LT/LB/L3/RT/RB/R3, BACK/START, opacity/HIDE/PAD pills. |
| Physical Gamepad Support | Supported | Via SDL3 (`auto` mode hides touch pad when a physical gamepad connects; `on` keeps touch pad visible). |
| In-App Settings & Presets | Working | 3 one-tap presets (`ULTRA 60 FPS`, `BALANCED`, `QUALITY`) and 44 real CVar/overlay settings + in-app Turnip GPU Driver Manager persisted in `SharedPreferences`. |
| Performance / Lag (v2.2) | Telemetry live; Turnip test pending | Real-device `v2.1` `perf.log` (Xiaomi `25057RN09I` / Adreno 619 / System driver `0762.40`) confirmed fullscreen scaling (`2340x1080 -> 1040x480`), Schema v5 (`fifo_relaxed` / `error`), and XXH3-128 descriptor reuse (`hit=30.7%`, saving `10,211` writes). Menu ran `8.6–11.1 fps` (`rec=93.5ms`, `fb=359` flat) while loading dropped to `0.9–1.0 fps` (`96` `narrow-gates` fallbacks + `48` immediate clears per 3s, `def=0`, `HWUI GpuCompleted=927.7ms`). `v2.2` splits `pre`/`await`/`rec` and logs `modes=0x…`, `dumps`, `tr_skip`, `RT ng:`, and `CP:` guest FPS; Mesa Turnip test is pending. |

---

## Key Features

- **Native ARM64 Static Recompilation** — PowerPC instructions recompiled ahead-of-time to C++23 and compiled with Clang/NDK `-O3 -march=armv8.2-a -mtune=cortex-a76`.
- **713 Explicit Function Definitions & 2 Switch Tables** in [`skate1_config.toml`](./skate1_config.toml):
  - 6 `.CRT$XCA..XCZ` static-initializer hash functions called from `_initterm` (`sub_82E01F40`)
  - 47 MSVC multiple-inheritance `this`-adjustor thunks
  - 145+ `bctr`-preceded vtable entries (plus inline jump tables at `0x822BF1FC` and `0x828B48DC`)
  - 191 `lis+addi` / `.rdata` callback functions
  - 310 standalone `blr` stubs (including `0x8242B3E0`)
  - ABI-safe register localization (`ctr`, `xer`, `cr`, `reserved`, `non_volatile` as locals; `non_argument_as_local = false` to prevent a heap-lock deadlock)
- **Android Mobile GPU Optimizations** ([`patches/rexglue-android.patch`](./patches/rexglue-android.patch)):
  - `vulkan_direct_resolve_fast32` — single compute dispatch reading host render targets directly (replaces the upstream stub that still ran full RT dump → EDRAM buffer → copy)
  - `vulkan_deferred_resolve_clears` — defers resolve clears into the next guest render pass (`vkCmdClearAttachments`), cutting TBDR render-pass churn on Adreno 619
  - `vulkan_robust_buffer_access` — toggleable bounds checking on shader buffer accesses (`false` in `ULTRA 60 FPS` and `BALANCED`)
  - `vulkan_skip_inert_no_pixel_draws`, `vulkan_reuse_unchanged_draw_bindings`, **`vulkan_reuse_transient_texture_descriptors` (XXH3-128 + generation fast path)**, & **`vulkan_scaled_resolve_write_barrier_overlap_only`**
  - Fixed `VulkanSharedMemory` `kComputeWrite` barrier mask (`VK_ACCESS_SHADER_READ_BIT` → `VK_ACCESS_SHADER_WRITE_BIT`)
  - VBlank catch-up burst cap in `GraphicsSystem`
- **Dedicated Lightweight FPS Badge** — Rendered in a tiny `WRAP_CONTENT` `TextView` in [`GameActivity.java`](./android/app/src/main/java/org/rexglue/app/GameActivity.java) backed by lock-free `vkQueuePresentKHR` atomics in `vulkan_presenter.cpp`, so updates never invalidate the full-screen `2340×1080` `TouchPadView` overlay.
- **Explicit 60 Hz Display Mode Selection** — Chooses a matching `Display.Mode` ID to help Xiaomi HyperOS drop from 120 Hz to 60 Hz.
- **One-Tap Log Export** — `EXPORT LOGS` writes runtime logs, `crash.log`, and `logcat` (including `RexPerf` timing lines) directly to `Download/skate1_log_<timestamp>.txt`.

---

## Architecture

```mermaid
flowchart LR
    XEX["Skate 1 PAL<br/>default.xex (user dump)"] --> REX["ReXGlue v0.10.0<br/>+ skate1_config.toml"]
    REX --> GEN["Generated C++23<br/>(not in repo)"]
    GEN --> LIBMAIN["libmain.so<br/>(ARM64 -O3)"]
    PATCH["patches/rexglue-android.patch<br/>(36 files, +2323/-262)"] --> SDK["rexglue-android<br/>@ 270de89"]
    SDK --> RT["librexruntime.so<br/>librexgpu-xenos.so"]
    JAVA["android/ Java Shell<br/>Launcher, Settings, GameActivity, TouchPadView"] --> APK["Skate_1-android.apk<br/>(arm64-v8a, v2 signed)"]
    LIBMAIN --> APK
    RT --> APK
```

---

## On-Screen Xbox 360 Controls

Configured via [`android/app/src/main/assets/touchpad.txt`](./android/app/src/main/assets/touchpad.txt) and drawn in [`TouchPadView.java`](./android/app/src/main/java/org/rexglue/app/TouchPadView.java) (zero per-frame allocations, zero blur shadows):

| Button / Stick | Skate 1 Action |
| --- | --- |
| **Left Stick** | Move / Steer |
| **Right Stick (FLICK)** | Flick-It tricks (ollie, flips, shuvits) — also supports floating swipe anywhere on the right half |
| **A** | Push R |
| **X** | Push L |
| **B** | Brake |
| **Y** | Challenge |
| **LT / RT** | Grab L / Grab R |
| **LB / RB** | Session Marker / Gesture |
| **L3 / R3** | Camera / Trick |
| **BACK / START** | Map / Pause |
| **Top Pills** | Opacity (`88%` / `58%` / `34%`), `HIDE` / `PAD` toggle |

---

## Settings & Presets

Managed in [`AppSettings.java`](./android/app/src/main/java/org/rexglue/app/AppSettings.java) and [`SettingsDialogHelper.java`](./android/app/src/main/java/org/rexglue/app/SettingsDialogHelper.java), with defaults mirrored in [`android/app/src/main/assets/args.txt`](./android/app/src/main/assets/args.txt):

| Setting | `ULTRA 60 FPS` (default) | `BALANCED` | `QUALITY` |
| --- | --- | --- | --- |
| Resolution Scale (`setFixedSize`) | `540p` | `720p` | `native` (1080p) |
| Present Mode / VSync | `fifo_relaxed` (`vsync=true`) | `fifo_relaxed` (`vsync=true`) | `fifo` (`vsync=true`) |
| Refresh Target | `60 Hz` | `60 Hz` | `60 Hz` |
| Direct Fast32 Resolve | `ON` | `ON` | `ON` |
| Deferred Resolve Clears | `ON` | `ON` | `OFF` |
| Shader Bounds Checks (`robustBufferAccess`) | `OFF` | `OFF` | `ON` |
| Skip Inert No-PS Draws | `ON` | `ON` | `OFF` |
| Reuse Unchanged Bindings | `ON` | `ON` | `OFF` |
| Reuse Texture Descriptors (`XXH3-128`) | `ON` | `ON` | `OFF` |
| Overlap-Only Resolve Barriers | `ON` | `ON` | `OFF` |
| Sustained Perf Mode | `OFF` | `OFF` | `OFF` |
| AdrenoTools Turbo Clocks | `OFF` | `OFF` | `OFF` |
| 64-bit Gamma RT (`unorm16`) | `OFF` | `OFF` | `ON` |
| Native 2x MSAA | `OFF` | `OFF` | `ON` |
| Anisotropic Filtering | `OFF` | `OFF` | `4x` |
| Occlusion Queries | `OFF` | `OFF` | `ON` |
| Texture Cache (Hard) | `384 MB` | `512 MB` | `768 MB` |
| Shader Compile Threads | `2` | `2` | `3` |
| Clear Memory Page State | `OFF` | `OFF` | `ON` |
| Log Level | `error` | `error` | `warning` |

Users can also place manual flag overrides in `Android/data/org.rexglue.skate1/files/args.txt`.

---

## v1.7 Mobile GPU & Pacing Optimizations

Analysis of the v1.6 phone log (`Xiaomi 25057RN09I`, Adreno 619, `540p`) identified four concrete bottlenecks:

1. **EDRAM Resolve Round Trip** — upstream `direct_host_resolve=true` in `render_target_cache.cpp` was a stub that still executed `DumpRenderTargets()` → EDRAM buffer → copy, plus a separate render pass for every resolve clear. v1.7 ports real `vulkan_direct_resolve_fast32` + `vulkan_deferred_resolve_clears`.
2. **Shader Bounds Checking & Draw Overhead** — `robustBufferAccess` was unconditionally enabled on all shader buffer accesses. v1.7 adds `vulkan_robust_buffer_access`, `vulkan_skip_inert_no_pixel_draws`, `vulkan_reuse_unchanged_draw_bindings`, and fixes the `kComputeWrite` barrier mask.
3. **1000 Hz VBlank Bursting & Unpaced `MAILBOX`** — `vsync=false` drove the guest VBlank thread at `guest_tick_frequency / 1000` with an uncapped catch-up loop, saturating the single Adreno 619 queue and triggering `QueueBuffer time out (avg=407ms, max=1671ms)`. v1.7 caps catch-up ticks and defaults to `fifo_relaxed` (`vsync=true`).
4. **Full-Screen HWUI Overlay Redraws** — `TouchPadView$2` (appearing 41× in `MIUIScout ANR`) invalidated the entire `2340×1080` transparent overlay every 350 ms. v1.7 isolates the FPS badge into a tiny `WRAP_CONTENT` `TextView`.
5. **Per-Draw Texture Descriptor Churn (v2.0)** — upstream `command_processor.cpp` allocated and called `vkUpdateDescriptorSets()` on every draw (`TODO(Triang3l): Reuse texture and sampler bindings if not changed`). v2.0 adds a collision-proof 128-bit `XXH3_128bits` per-frame reuse cache + `texture_bindings_generation` fast path, overlap-only consecutive scaled resolve write barriers, lowered pipeline creation logs to `DEBUG`, optional `Sustained Perf Mode`, and 3-second `RexPerf: Desc reuse:` hit-rate telemetry.

---

## Installation (Prebuilt APK + Your Game Dump)

1. Install `Skate_1-android.apk` (if updating from an older build signed with the same key, **update directly without uninstalling** to keep your game data).
2. Extract your own **Skate 1 (PAL, `45410813`)** Xbox 360 ISO to a folder on your phone containing `default.xex`.
3. Open **Skate 1** → tap **INSTALL THE GAME** and select that folder (the launcher copies the files into `Android/data/org.rexglue.skate1/files/game`).
4. Tap **SETTINGS** → pick **ULTRA 60 FPS** (recommended for Adreno 619 / Snapdragon 6 Gen 3) or **BALANCED**, then tap **PLAY**.

---

## Building from Source

See [`BUILDING.md`](./BUILDING.md) for the full step-by-step reproducible guide covering:
- Cloning `GenryTheFox0/rexglue-android` at `270de89` and applying [`patches/rexglue-android.patch`](./patches/rexglue-android.patch)
- Running ReXGlue codegen with [`skate1_manifest.toml`](./skate1_manifest.toml) and [`skate1_config.toml`](./skate1_config.toml)
- Cross-compiling `librexruntime.so`, `librexgpu-xenos.so`, and `libmain.so` for `arm64-v8a`
- Stripping, configuring `android/rex.properties` from [`rex.properties.example`](./android/rex.properties.example), and building a signed release APK

---

## Debugging & Log Export (`RexPerf`)

Even with `log_level=error`, v1.7 logs lightweight periodic diagnostics to Android `logcat` under the **`RexPerf`** tag every ~3 seconds:

```text
RexPerf: Swapchain: 1170x540 mode=3 minImg=3 fmt=37
RexPerf: Present: 30.2 fps | 1170x540 mode=3 ui=0/90 | avg_ms: total=12.40 max=34.1 acq=8.10 rec=0.35 sub=1.80 prs=2.15
RexPerf: RT resolve: attempt=180 ok=120 fb=60 (last_fb=rt-depth-on-color) | def_clear: def=90 pass=85 standalone=5 imm=0
RexPerf: Desc reuse: fast=4120 curr=640 cache=1890 alloc=215 (hit=96.9%, frame_sets=48)
```

Tap **EXPORT LOGS** on the launcher to save `crash.log`, **persistent `perf.log` (survives restarts)**, runtime logs, and `logcat` to `Download/skate1_log_<timestamp>.txt`.

**Getting an error, black screen, or lag?** Send feedback via **[GitHub Issues](./.github/ISSUE_TEMPLATE/bug_report.yml)** or DM **[@yoru.no.soul](https://www.instagram.com/yoru.no.soul/)** on Instagram with your phone model, preset, and exported log file.

---

## FAQ

**Is Skate 1 playable on Android?**  
Yes — this is a native `arm64-v8a` static recompilation port of **Skate (2007, Xbox 360, PAL)** using Vulkan. It boots into menus, skater creation, and gameplay on Snapdragon 6 Gen 3 / Adreno 619 (Android 16). v2.2 adds pinpoint `perf.log` GPU/presenter telemetry (`pre`/`await`/`rec`, `RT ng:`, `tr_skip`, `CP:` guest FPS) on top of v2.1 Turnip GPU Driver Manager (`libadrenotools`) and v1.7–v2.0 optimizations (real-device Turnip test pending).

**Does the APK include Skate 1 game files?**  
No. The `29.9 MB` APK contains only the recompiled engine, launcher, settings, and touch controls. You must extract your own legally dumped **Skate 1 (PAL, Title ID `45410813`)** folder containing `default.xex`.

**What are the minimum phone requirements?**  
Android 11+ (API 30+), 64-bit ARM (`arm64-v8a`), Vulkan 1.1+ GPU (Adreno 6xx/7xx recommended), ~4 GB free storage (3.3 GB for extracted game files + shader cache), and 6–8 GB RAM recommended.

**How do I reduce lag on Snapdragon / Adreno 619?**  
Open **SETTINGS** in the launcher and tap **ULTRA 60 FPS** (`540p`, `FIFO Relaxed`, `Direct Fast32 Resolve`, `Deferred Resolve Clears`, `Shader Bounds Checks OFF`, `Skip Inert Draws`, `Reuse Unchanged Bindings`).

**How do I update without losing my game files or saves?**  
Install the new `Skate_1-android.apk` **directly over the existing app** without uninstalling (all builds share the same v2 signing key).

**Does it support Bluetooth / USB controllers?**  
Yes — SDL3 handles physical Xbox / PlayStation / Bluetooth gamepads. In `SETTINGS → On-Screen Xbox Pad`, you can turn touch controls `OFF` whenever using a physical controller.

---

## Repository Layout

```text
├── CMakeLists.txt
├── CMakePresets.json
├── skate1_manifest.toml          # ReXGlue project manifest (45410813)
├── skate1_config.toml            # 713 explicit functions/stubs, 2 switch tables, codegen flags
├── src/
│   ├── main.cpp                  # REX_DEFINE_APP entry point
│   └── skate1_app.h              # Skate1App subclass of rex::ReXApp
├── patches/
│   └── rexglue-android.patch     # Unified diff vs GenryTheFox0/rexglue-android @ 270de89
├── android/
│   ├── rex.properties.example    # Sanitized signing & SDL3 path template
│   └── app/src/main/
│       ├── AndroidManifest.xml
│       ├── assets/
│       │   ├── args.txt          # Default CVars for Adreno 619
│       │   └── touchpad.txt      # Skate 1 Xbox 360 action labels
│       └── java/org/rexglue/app/
│           ├── AppSettings.java
│           ├── GameActivity.java
│           ├── GameImport.java
│           ├── LauncherActivity.java
│           ├── SettingsDialogHelper.java
│           └── TouchPadView.java
├── BUILDING.md
├── CHANGELOG.md
└── LICENSE
```

---

## Credits & License

- **[ReXGlue / `rexglue-android`](https://github.com/GenryTheFox0/rexglue-android)** by Tom Clay, GenryTheFox0, and contributors — static recompilation framework and Android Vulkan shell.
- **[Xenia](https://xenia.jp)** by Ben Vanik and contributors — Xbox 360 GPU/kernel/audio emulation foundations.
- **`rexglue-skate3-android`** reference fork — inspiration/source for `vulkan_direct_resolve_fast32`, `vulkan_deferred_resolve_clears`, `vulkan_robust_buffer_access`, `vulkan_skip_inert_no_pixel_draws`, and `vulkan_reuse_unchanged_draw_bindings`.
- **[SDL3](https://libsdl.org/)** — Android activity/surface/audio/gamepad integration.
- *Skate* is a trademark of Electronic Arts Inc. This project is an independent, non-commercial fan port and is not affiliated with or endorsed by EA or Microsoft.

Released under the [BSD-3-Clause License](./LICENSE).
