# Changelog

All notable changes to the **Skate 1 Android ARM64** static recompilation port (`org.rexglue.skate1`).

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
