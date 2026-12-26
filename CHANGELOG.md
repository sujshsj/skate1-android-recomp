# Changelog

All notable changes to the **Skate 1 Android ARM64** static recompilation port (`org.rexglue.skate1`).

## v2.2 (`versionCode 13`) — 2026-12-26
**Pinpoint `perf.log` GPU/Presenter Telemetry (Driven by Real-Device `v2.1` Logs)**
- **Real-Device `v2.1` `perf.log` Analysis (`Xiaomi 25057RN09I` / `Adreno 619` / System driver `0762.40`):**
  - Confirmed **fullscreen low-res fix works** (`SurfaceView bounds=2340x1080 buffer=1040x480`), **Schema v5 fixed prefs** (`present=fifo_relaxed`, `log_level=error`), and **XXH3-128 descriptor reuse works** (`hit=30.7%`, saving `10,211` `vkUpdateDescriptorSets` calls).
  - Identified that the device **still ran System Vulkan** (`VulkanDriver: SYSTEM libvulkan.so`, not Mesa Turnip) and `FIFO` fallback (`mode=2`).
  - Measured `43.5 fps` early boot → `8.6–11.1 fps` menu (`rec=93.5ms`, `fb=359` flat, `imm=0`, `85` resolves/3s) → **`0.9–1.0 fps`** loading (`rec=992–1137ms`, `HWUI GpuCompleted=927.7ms`), with **`232` resolves / 3s (`96` `narrow-gates` fallbacks)** and **`48` immediate clear passes / 3s (`def=0`)**.
- **`VulkanPresenter` Wait vs. CPU Record Split (`vulkan_presenter.cpp`):** Splits `pre=` (pre-acquire fence wait), `await=` (`guest_output_image_paint_refs`, intermediate, and swapchain `AwaitSubmissionCompletion`), and pure CPU `rec=`, plus prints supported present mode bitmask `modes=0x%x` in `Swapchain:`.
- **`VulkanRenderTargetCache` Diagnostic Breakdown (`render_target_cache.{h,cpp}`):** Adds `dumps=` (`DumpRenderTargets` calls), `tr_skip=tr0/tr1/both` (why `vulkan_deferred_resolve_clears` skipped deferring), and `RT ng: sh= sc= arr= msaa= doc= last(sh= d= a= m= ss= sf= df=)` for exact `narrow-gates` parameters.
- **`VulkanCommandProcessor` 3-Second `CP:` Telemetry (`command_processor.{h,cpp}`):** Logs `gfps`, `swaps`, `draws`, `subs`, `rpass`, `bar`, and blocking `vkWaitForFences` time/count every 3 seconds to `perf.log` to measure guest FPS vs. displayed `Present` FPS directly.
- **Signing & Verification:** Same v2 certificate (`SHA-256: 6fa36360166f1ff1fce969251f3f9f3d1e23fa1886f55bb12c4f22c09a3cd162`), `Skate_1-android.apk` (`29.9 MB`, `31,363,420` B), `Skate_1-android-v2.2.zip` (`29.5 MB`, `30,953,315` B, APK + `INSTALL_GUIDE.txt` + `SHA256SUMS.txt`). Real-device Turnip + `v2.2` telemetry run pending.

## v2.1 (`versionCode 12`) — 2026-12-26
**Custom GPU Driver Manager (`libadrenotools` / Turnip), GitHub Downloader & `perf.log`**
- **Rootless Custom Adreno GPU Driver Support (`bylaws/libadrenotools @ 8fae8ce`)**: Integrated `libadrenotools` + `libhook_impl.so`, `libmain_hook.so`, `libfile_redirect_hook.so`, `libgsl_alloc_hook.so` (~51 KB stripped) into `arm64-v8a` and wired `adrenotools_open_libvulkan()` inside `vulkan_instance.cpp` with automatic fallback to system `libvulkan.so` if a custom driver fails to open or lacks `vkGetInstanceProcAddr`.
- **In-App `GPU DRIVER` Manager & GitHub Turnip Downloader (`GpuDriverManager.java`)**: Added a **`GPU: System`** button in `LauncherActivity.java` with **DOWNLOAD FROM GITHUB** (live release fetcher for **`K11MCH1/AdrenoToolsDrivers`** and **`MrPurple666/purple-turnip`**, tagging `★ A6xx/619` builds + download progress bar), **IMPORT .ZIP** (`ACTION_OPEN_DOCUMENT` with zip-slip protection), safe internal-storage unpacking (`getFilesDir()/drivers/`), delete controls, and `System Default` reset. Added `INTERNET` permission solely for GitHub driver downloads.
- **Boot-Failure Safety Guard & Orientation Lock (`GameActivity.java`)**: Tracks `gpu_driver_boot_pending` until the first frame renders (`fps > 0.1`); if a custom driver crashes or black-screens, reopening the launcher prompts a 1-tap switch back to **System Vulkan**. Locked `GameActivity` to `sensorLandscape`.
- **Optional `AdrenoTools Turbo Clocks` Toggle**: Added `vulkan_adrenotools_turbo` (`adrenotools_set_turbo`, `OFF` by default) in Settings (`44` total options).
- **Schema v5 Auto-Migration (`AppSettings.java`)**: Uploaded phone log (`skate1_log_1798296287490-d92zrk.txt`) showed the device was still on **`v1.9`** with **`present=mailbox`** (known to stall Adreno 619 with `QueueBuffer time out avg=407ms, max=1671ms`) and **`log_level=warning`** (flushing 850+ synchronous `[NtCreateFile] FAILED` writes during loading). Schema v5 resets `mailbox` → `fifo_relaxed` and `warning`/`info` → `error`.
- **Persistent `logs/perf.log` (`android_perf_log.h`)**: Exported `rex_android_perf_log()` across `librexruntime.so` and `librexgpu-xenos.so` so `VulkanDriver`, `VulkanDevice`, `Swapchain`, `Present` FPS/`avg_ms`, `RT resolve`, and `Desc reuse` telemetry survive app restarts and always appear in **EXPORT LOGS** (`=== perf.log ===`).
- **Signing & Verification**: Same v2 certificate (`SHA-256: 6fa36360166f1ff1fce969251f3f9f3d1e23fa1886f55bb12c4f22c09a3cd162`). Verified all 8 `.so` libs, `init_hook_param`, `rex_android_perf_log` import/export, `INTERNET` permission, `classes.dex` strings, APK (`29.9 MB`), and ZIP CRC (`29.5 MB`). Real-device Turnip & FPS test pending on Xiaomi `25057RN09I` (Adreno 619).

## v2.0 (`versionCode 11`) — 2026-12-26
**XXH3-128 Texture Descriptor Reuse, Overlap-Only Barriers & Thermal Stability**
- **Per-Frame Texture Descriptor Set Reuse (`--vulkan_reuse_transient_texture_descriptors=true`)**: Resolved the upstream `TODO(Triang3l): Reuse texture and sampler bindings if not changed` in `command_processor.cpp`. Each draw hashes `(is_vertex, texture_count, sampler_count, imageViews, samplers)` using 128-bit `XXH3_128bits` (collision-proof across the frame) and reuses matching descriptor sets either in place (skipping allocation, `vkUpdateDescriptorSets`, and `vkCmdBindDescriptorSets`) or from the per-frame reuse cache (`texture_transient_descriptor_set_reuse_cache_`, cleared on frame open and `ClearTransientDescriptorPools()` and populated strictly after `vkUpdateDescriptorSets` succeeds).
- **Texture Binding Generation Fast Path**: Added `texture_bindings_generation()` to `TextureCache` (`cache.h` / `cache.cpp`) and `texture_bindings_unchanged_this_draw_` in `VulkanCommandProcessor` so consecutive draws with identical shaders, samplers, and binding generation skip image-view gathering and hashing altogether.
- **Overlap-Only Scaled Resolve Write Barriers (`--vulkan_scaled_resolve_write_barrier_overlap_only=true`)**: Added destination-range overlap checking in `VulkanTextureCache::UseScaledResolveBufferForWrite()` to skip redundant consecutive buffer memory barriers when scaled resolve regions do not overlap.
- **Reduced Pipeline Creation Log Overhead**: Lowered per-pipeline creation logs in `pipeline_cache.cpp` from `REXGPU_INFO` to `REXGPU_DEBUG`.
- **Optional Sustained Performance Mode**: Added `Sustained Perf Mode` toggle (`Window.setSustainedPerformanceMode`, `OFF` by default) in `GameActivity.java` / `SettingsDialogHelper.java` to reduce thermal throttling drops during long play sessions.
- **3-Second `RexPerf` Descriptor Telemetry**: Added `Desc reuse: fast=... curr=... cache=... alloc=... (hit=...%, frame_sets=...)` logging in `command_processor.cpp` (visible in **EXPORT LOGS**) plus `desc_reuse`/`overlap_bar`/`sustained` flags in the log export header.
- **Schema v4 Auto-Migration**: `AppSettings.java` (`SCHEMA_VER = 4`) upgrades existing installs in place with the new fast paths ON (`ULTRA 60 FPS` and `BALANCED`) while preserving game files, saves, and `v1.9` audio settings.
- **Signing & Verification**: Signed with the same v2 certificate (`SHA-256: 6fa36360166f1ff1fce969251f3f9f3d1e23fa1886f55bb12c4f22c09a3cd162`) for seamless in-place updates. `librexgpu-xenos.so` (`4.4 MB` stripped), `Skate_1-android.apk` (`29.9 MB`), and `Skate_1-android-v2.0.zip` (`29.5 MB`) built and verified cleanly; real-device FPS/audio/scaling re-test on Xiaomi `25057RN09I` (Adreno 619) still pending.

## v1.9 (`versionCode 10`) — 2026-12-25
**Full-Screen Low-Res Scaling Fix, Audio Crackle Fixes & Pro Console UI**
- **Full-Screen Low-Resolution Fix (`GameActivity.java`)**: Diagnosed `v1.8` phone log showing `vri size:2340x1080` while `SDLSurface` shrank to `surfaceView size:1040x480` in the top-left corner because `SDLActivity` added `mSurface` with default `WRAP_CONTENT` params before `holder.setFixedSize()`. Added `FullScreenSDLSurface.onMeasure()` + explicit `RelativeLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)` so `480p`, `540p`, and `720p` stretch cleanly fullscreen via hardware display scaling.
- **Audio Crackle & Stutter Fixes (`sdl_audio_driver.cpp`, `audio_system.cpp`, `xma_decoder.cpp`)**:
  - Added `audio_device_sample_frames` CVar (default `1024` on Android, configurable `Auto`/`1024`/`2048`/`4096`) passed via `SDL_HINT_AUDIO_DEVICE_SAMPLE_FRAMES` to prevent AAudio low-latency burst underruns.
  - Bumped `audio_maxqframes` default from `8` → `16` (configurable `8`/`16`/`24`/`32`).
  - Added `audio_realtime_credit_pacing` (`kMaxBankedFrames = 64.0`), `frames_available_cv_` bounded wait (up to 15 ms before splicing silence), mutex unlock before `SDL_PutAudioStreamData()`, and 32-sample anti-click fade-out/fade-in ramps on underrun transitions.
  - Added `audio_worker_thread_priority=1` (`kAboveNormal`), raised XMA decoder worker to `kAboveNormal`, switched XMA idle sleep to `2 ms` polling, and wrapped guest audio callbacks / inline XMA kicks with FPSCR masking.
  - Added `audio_stats` CVar and init-time `RexPerf` audio endpoint log (`dev_ch`, `dev_hz`, `dev_frames`, `req_frames`).
- **Pro Console UI & Controls Redesign**:
  - **`TouchPadView.java`**: Smoked-glass layered bezels, 8-way Flick-It compass notches + dynamic deflection vector line, jewel Xbox 360 A/B/X/Y domes with top specular highlight, unified rounded-cross D-Pad, tapered shoulder triggers/bumpers with active accent bar (still zero per-frame allocations).
  - **`LauncherActivity.java`**: Centered dark console card, `READY TO PLAY` / `SETUP NEEDED` status pill, `v1.9` badge, quick `AUDIO: ON/OFF` toggle alongside `RES`/`FPS`/`PAD`/`SETTINGS`, and rose-accent `IG: @yoru.no.soul` button.
  - **`SettingsDialogHelper.java`**: Dark rounded console sheet, active preset highlight, green/slate ON/OFF pills, section dividers, and dedicated **AUDIO · CRACKLE & STUTTER FIX** section.
  - **`GameActivity.java`**: Monospaced dot FPS pill (`● 58 FPS · 17.2ms · 540p`).
- **Diagnostics**: Added a dedicated filtered `logcat` section (`RexPerf`, `GameActivity`, `TouchPadView`, `AAudio`, `AudioTrack`, `SDL`, `vulkan`, `Surface`) to **EXPORT LOGS** so MIUI `InsetsSource` spam no longer pushes out `RexPerf` timing lines. Split `kind-or-64bpp` RT resolve fallback reason in `render_target_cache.cpp` into `rt-depth-on-color`, `rt-color-on-depth`, and `rt-64bpp`.
- *Verification status:* ARM64 `librexruntime.so` and `librexgpu-xenos.so` rebuilt cleanly with zero errors; `v1.9` APK signed with exact same v2 key (`6fa36360166f1ff1fce969251f3f9f3d1e23fa1886f55bb12c4f22c09a3cd162`) and ZIP CRC verified. Needs real-device test on Xiaomi `25057RN09I` / Adreno 619 to confirm audio smoothness, fullscreen scaling, and exact FPS / `rt-*` fallback breakdown.

## v1.8 (`versionCode 9`) — 2026-12-25
**In-App Instagram Feedback Button**
- Added an **`IG: @yoru.no.soul`** feedback button beside **EXPORT LOGS** in `LauncherActivity.java` (opens the Instagram app directly or falls back to the browser) so players can easily DM errors, black screens, crashes, or `RexPerf` logs.
- Added a subtle feedback hint line under launcher directory paths (`Feedback / errors / black screen: Instagram @yoru.no.soul`).
- Signed with the same v2 release certificate (`SHA-256: 6fa36360166f1ff1fce969251f3f9f3d1e23fa1886f55bb12c4f22c09a3cd162`) for seamless in-place updates without losing imported game files or saves.
- Native `arm64-v8a` libraries (`libmain.so`, `librexruntime.so`, `librexgpu-xenos.so`, `libc++_shared.so`) remain identical to `v1.7` (no native code changes; real-device FPS re-test of v1.7 optimizations still pending).

## v1.7 (`versionCode 8`) — 2026-12-24
**Mobile GPU Fast Paths, Paced VSync & HWUI Contention Fix**
- Diagnosed v1.6 Xiaomi `25057RN09I` (Adreno 619, `540p`) log showing `QueueBuffer time out (count=60, avg=407ms, max=1671ms)`, `HWUI Davey! 1340–3211ms`, `Choreographer Skipped 235 frames`, `MIUIScout ANR 6855ms`, and `TouchPadView$2` appearing 41×.
- **Direct Fast32 Resolve (`--vulkan_direct_resolve_fast32=true`)**: Replaced the no-op `TryResolveCopyDirectly` stub in `render_target_cache.cpp` with a real single-dispatch compute shader reading host render targets directly (supports 1x/2x/4x MSAA owners for 32bpp color & D24S8 depth).
- **Deferred Resolve Clears (`--vulkan_deferred_resolve_clears=true`)**: Defers resolve clears into the next guest render pass (`CmdVkClearAttachments`) instead of opening a dedicated clear render pass per resolve.
- **Shader Bounds Check Toggle (`--vulkan_robust_buffer_access=false`)**: Added CVar in `vulkan_device.cpp` (`OFF` in `ULTRA 60 FPS` and `BALANCED`, `ON` in `QUALITY`).
- **Draw Fast Paths**: Added `--vulkan_skip_inert_no_pixel_draws` and `--vulkan_reuse_unchanged_draw_bindings` in `command_processor.cpp`.
- **Barrier Bugfix**: Fixed `VulkanSharedMemory::Usage::kComputeWrite` using `VK_ACCESS_SHADER_READ_BIT` instead of `VK_ACCESS_SHADER_WRITE_BIT` in `shared_memory.cpp`.
- **VBlank Burst Cap & FIFO Relaxed Default**: Capped catch-up ticks in `graphics_system.cpp` (previously `vsync=false` ran at 1000 Hz with uncapped bursts) and switched `ULTRA 60 FPS` / `BALANCED` defaults to `fifo_relaxed` (`--vsync=true`) with a one-time v1.7 prefs migration.
- **FPS Badge Isolation**: Removed the periodic `invalidate()` ticker from `TouchPadView.java` and moved the live FPS pill to a dedicated `WRAP_CONTENT` `TextView` in `GameActivity.java` (500 ms updates; `TouchPadView` only mounts when pad is enabled).
- **Explicit 60 Hz Display Mode**: Added `preferredDisplayModeId` selection in `GameActivity.java` matching the panel's native resolution at 60 Hz for Xiaomi HyperOS.
- **`RexPerf` Telemetry**: Added lightweight 3-second Android `logcat` summaries (active even with `log_level=error`) for swapchain mode, frame timing breakdown (`total/max/acq/rec/sub/prs`), direct resolve hits/fallbacks, and deferred clear stats.
- Verified via Linux `llvmpipe` smoke test (`skate1_008.log`: 0 errors, 17 pipelines, `Direct fast 32bpp resolve pipeline created`, `robustBufferAccess disabled`, `mode=3`). Real Adreno 619 FPS still to be re-tested on device.

## v1.6 (`versionCode 7`) — 2026-12-24
**Live FPS HUD, Full Settings Menu & 310 Missing `blr` Stubs**
- Fixed v1.5 phone abort at 151 s (`Call to invalid or unregistered function at 0x8242B3E0`) by adding 310 standalone `blr` stubs to `skate1_config.toml` (`sub_8242B3E0` verified in `libmain.so`).
- Fixed `set_affinity_mask` in `threading_posix.cpp` to use cached `android_tid_` and guard against `State::kFinished`.
- Added lock-free live FPS + frame-time JNI (`nativeGetFps`, `nativeGetFrameMs`) in `vulkan_presenter.cpp`.
- Added `AppSettings.java` and `SettingsDialogHelper.java` with 3 presets (`ULTRA 60 FPS`, `BALANCED`, `QUALITY`) and 30 real CVar/overlay options, plus quick toggles on `LauncherActivity.java`.

## v1.5 (`versionCode 6`) — 2026-12-24
**Xbox 360 Touch Controls & Resolution Scaling**
- Upgraded `TouchPadView.java` and `touchpad.txt` with always-visible Left Stick (`MOVE`), Right Stick (`FLICK-IT` + floating fallback), colored A/B/X/Y, D-Pad, LT/LB/L3/RT/RB/R3, BACK/START, and `OP`/`HIDE`/`PAD` pills (zero per-frame allocations).
- Added `SurfaceHolder.setFixedSize()` resolution presets (`480p`, `540p`, `720p`, `native`) in `GameActivity.java`.
- Tuned `args.txt` for Adreno 619 (`--gamma_render_target_as_unorm16=false`, `--native_2x_msaa=false`, `--anisotropic_override=0`, `--occlusion_query_enable=false`, `--vulkan_dynamic_rendering=false`, `--texture_cache_memory_limit_hard=512`).

## v1.4 (`versionCode 5`) — 2026-12-24
**First Full Boot on Real Hardware (Deadlock & Audio Fixes)**
- Fixed black-screen heap-lock deadlock by setting `non_argument_as_local = false` in `skate1_config.toml`.
- Added `0x825EED88`, `0x82BEB570`/`0x82BEB578`, ~143 `bctr`-preceded vtable entries (plus 2 `[[switch_tables]]`), and 191 `lis+addi`/`.rdata` callback functions.
- Fixed v1.3 shutdown `SIGABRT` (`invalid pthread_t` in `QueueUserCallback`) via cached `android_tid_` in `threading_posix.cpp`.
- Added silent audio fallback pacing loop in `sdl_audio_driver.cpp`.
- Confirmed booting with zero crashes on Xiaomi `25057RN09I` / Adreno 619.

## v1.0 – v1.3
**Bring-up, Android Runtime Fixes & Log Export**
- Fixed codegen CRT/thunk gaps, `memfd_create` fallback, W^X `PROT_EXEC` stripping, `SetPriority`, `MAP_FIXED_NOREPLACE`, and ARM64 exception handler.
- Fixed Adreno 619 `Graphics presentation setup failed: C0000001` by making `VK_EXT_debug_utils` optional in `vulkan_instance.cpp`.
- Added `REX_CRASH_LOG`, fixed `log_dir`, and added `EXPORT LOGS` button saving logs to `Download/skate1_log_<ts>.txt`.
