package org.rexglue.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Map;

// Centralized settings backed by SharedPreferences and mapped 1:1 to real ReXGlue CVars
// and Android runtime/overlay controls.
public final class AppSettings {

    public static final String PREFS = "skate1_prefs";
    private static final String KEY_SCHEMA_VER = "schema_ver";
    private static final int SCHEMA_VER = 5;  // v2.1: custom GPU driver + mailbox/log_level fix + perf.log
    public static final String KEY_ACTIVE_PRESET = "active_preset";    // "ultra60", "balanced", "quality", "custom"

    // Presets: "ultra60", "balanced", "quality"
    public static final String KEY_RES = "res_preset";                 // "480p", "540p", "720p", "native"
    public static final String KEY_PRESENT = "present_mode";           // "fifo_relaxed", "fifo", "mailbox", "immediate"
    public static final String KEY_REFRESH = "refresh_hz";             // "60", "90", "120", "auto"
    public static final String KEY_GAMMA16 = "gamma_unorm16";          // bool
    public static final String KEY_MSAA = "native_2x_msaa";            // bool
    public static final String KEY_ANISO = "aniso_override";           // "0", "1", "2", "3", "4"
    public static final String KEY_OCCLUSION = "occlusion_query";      // bool
    public static final String KEY_DYN_RENDER = "dynamic_rendering";   // bool
    public static final String KEY_PRE_CLEAR = "present_clear";        // bool
    public static final String KEY_ASYNC_SHADERS = "async_shaders";    // bool
    public static final String KEY_SKIP_INCOMPLETE = "skip_incomplete";// bool
    public static final String KEY_TEX_CACHE = "tex_cache_mb";         // "384", "512", "768"
    public static final String KEY_SNORM16_FULL = "snorm16_full";      // bool
    public static final String KEY_DIRECT_RESOLVE = "direct_resolve";  // bool

    // v1.7 - v2.1 Mobile GPU Fast Paths
    public static final String KEY_DIRECT_FAST32 = "direct_fast32";        // bool
    public static final String KEY_DEFERRED_CLEARS = "deferred_clears";    // bool
    public static final String KEY_ROBUST_BUF = "robust_buffer_access";    // bool
    public static final String KEY_SKIP_INERT = "skip_inert_draws";        // bool
    public static final String KEY_REUSE_BINDINGS = "reuse_draw_bindings"; // bool
    public static final String KEY_REUSE_TEX_DESC = "reuse_tex_desc";      // bool (v2.0)
    public static final String KEY_OVERLAP_BARRIER = "scaled_resolve_overlap_barrier"; // bool (v2.0)
    public static final String KEY_SUSTAINED_PERF = "sustained_perf";      // bool (v2.0)
    public static final String KEY_ADRENO_TURBO = "adreno_turbo";          // bool (v2.1)

    // CPU / Memory / Stability
    public static final String KEY_SHADER_THREADS = "shader_threads";  // "1", "2", "3", "4"
    public static final String KEY_READBACK_MEM = "readback_memexport";// bool
    public static final String KEY_CLEAR_PAGE = "clear_page_state";    // bool
    public static final String KEY_IGNORE_AFFINITY = "ignore_affinity";// bool
    public static final String KEY_IGNORE_PRIO = "ignore_priority";    // bool
    public static final String KEY_SAFE_CALL = "safe_call_nonfatal";   // bool
    public static final String KEY_LOG_LEVEL = "log_level";            // "error", "warning", "info"

    // Audio (v1.9 crackle/underrun fixes)
    public static final String KEY_AUDIO_MUTE = "audio_mute";          // bool
    public static final String KEY_AUDIO_FRAMES = "audio_dev_frames";  // "0", "1024", "2048", "4096"
    public static final String KEY_AUDIO_QUEUE = "audio_maxqframes";   // "8", "16", "24", "32"
    public static final String KEY_AUDIO_PACE = "audio_rt_pace";       // bool
    public static final String KEY_AUDIO_STATS = "audio_stats";        // bool

    // FPS Counter
    public static final String KEY_SHOW_FPS = "show_fps";              // bool
    public static final String KEY_FPS_POS = "fps_pos";                // "left", "right"

    // Xbox 360 Touch Controls
    public static final String KEY_TOUCH = "touch_controls";           // "on", "off"
    public static final String KEY_FLICK_SENS = "flick_sens";          // "0.8", "1.0", "1.25", "1.5"
    public static final String KEY_OPACITY_IDX = "pad_opacity_idx";    // 0 (88%), 1 (58%), 2 (34%)
    public static final String KEY_PAD_SCALE = "pad_scale";            // "0.85", "1.0", "1.15"
    public static final String KEY_HAPTICS = "pad_haptics";            // bool
    public static final String KEY_LABELS = "pad_labels";              // bool

    private AppSettings() {}

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void ensureDefaults(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.contains(KEY_RES)) {
            applyPreset(c, "ultra60");
        } else {
            int ver = p.getInt(KEY_SCHEMA_VER, 1);
            if (ver < SCHEMA_VER) {
                SharedPreferences.Editor e = p.edit();
                if (ver < 2) {
                    if ("mailbox".equals(p.getString(KEY_PRESENT, "mailbox"))) {
                        e.putString(KEY_PRESENT, "fifo_relaxed");
                    }
                    e.putBoolean(KEY_DIRECT_FAST32, true);
                    e.putBoolean(KEY_DEFERRED_CLEARS, true);
                    e.putBoolean(KEY_ROBUST_BUF, false);
                    e.putBoolean(KEY_SKIP_INERT, true);
                    e.putBoolean(KEY_REUSE_BINDINGS, true);
                }
                if (ver < 3) {
                    e.putString(KEY_AUDIO_FRAMES, "1024");
                    e.putString(KEY_AUDIO_QUEUE, "16");
                    e.putBoolean(KEY_AUDIO_PACE, true);
                    e.putBoolean(KEY_AUDIO_STATS, false);
                }
                if (ver < 4) {
                    e.putBoolean(KEY_REUSE_TEX_DESC, true);
                    e.putBoolean(KEY_OVERLAP_BARRIER, true);
                    e.putBoolean(KEY_SUSTAINED_PERF, false);
                }
                if (ver < 5) {
                    // Phone log showed v1.9 running present=mailbox + warning file logging (850+ NtCreateFile writes)
                    if ("mailbox".equals(p.getString(KEY_PRESENT, "fifo_relaxed"))) {
                        e.putString(KEY_PRESENT, "fifo_relaxed");
                    }
                    String lv = p.getString(KEY_LOG_LEVEL, "error");
                    if ("warning".equals(lv) || "info".equals(lv)) {
                        e.putString(KEY_LOG_LEVEL, "error");
                    }
                    e.putBoolean(KEY_ADRENO_TURBO, false);
                }
                e.putInt(KEY_SCHEMA_VER, SCHEMA_VER);
                e.apply();
            }
        }
    }

    public static void applyPreset(Context c, String preset) {
        SharedPreferences.Editor e = prefs(c).edit();
        e.putString(KEY_ACTIVE_PRESET, preset);
        if ("ultra60".equals(preset)) {
            e.putString(KEY_RES, "540p");
            e.putString(KEY_PRESENT, "fifo_relaxed");
            e.putString(KEY_REFRESH, "60");
            e.putBoolean(KEY_GAMMA16, false);
            e.putBoolean(KEY_MSAA, false);
            e.putString(KEY_ANISO, "0");
            e.putBoolean(KEY_OCCLUSION, false);
            e.putBoolean(KEY_DYN_RENDER, false);
            e.putBoolean(KEY_PRE_CLEAR, false);
            e.putBoolean(KEY_ASYNC_SHADERS, true);
            e.putBoolean(KEY_SKIP_INCOMPLETE, true);
            e.putString(KEY_TEX_CACHE, "384");
            e.putBoolean(KEY_SNORM16_FULL, false);
            e.putBoolean(KEY_DIRECT_RESOLVE, true);
            e.putBoolean(KEY_DIRECT_FAST32, true);
            e.putBoolean(KEY_DEFERRED_CLEARS, true);
            e.putBoolean(KEY_ROBUST_BUF, false);
            e.putBoolean(KEY_SKIP_INERT, true);
            e.putBoolean(KEY_REUSE_BINDINGS, true);
            e.putBoolean(KEY_REUSE_TEX_DESC, true);
            e.putBoolean(KEY_OVERLAP_BARRIER, true);
            e.putBoolean(KEY_SUSTAINED_PERF, false);
            e.putString(KEY_SHADER_THREADS, "2");
            e.putBoolean(KEY_READBACK_MEM, false);
            e.putBoolean(KEY_CLEAR_PAGE, false);
            e.putBoolean(KEY_IGNORE_AFFINITY, true);
            e.putBoolean(KEY_IGNORE_PRIO, true);
            e.putBoolean(KEY_SAFE_CALL, false);
            e.putString(KEY_LOG_LEVEL, "error");
            e.putBoolean(KEY_AUDIO_MUTE, false);
            e.putString(KEY_AUDIO_FRAMES, "2048");
            e.putString(KEY_AUDIO_QUEUE, "24");
            e.putBoolean(KEY_AUDIO_PACE, true);
            e.putBoolean(KEY_AUDIO_STATS, false);
        } else if ("quality".equals(preset)) {
            e.putString(KEY_RES, "native");
            e.putString(KEY_PRESENT, "fifo");
            e.putString(KEY_REFRESH, "60");
            e.putBoolean(KEY_GAMMA16, true);
            e.putBoolean(KEY_MSAA, true);
            e.putString(KEY_ANISO, "3");
            e.putBoolean(KEY_OCCLUSION, true);
            e.putBoolean(KEY_DYN_RENDER, false);
            e.putBoolean(KEY_PRE_CLEAR, false);
            e.putBoolean(KEY_ASYNC_SHADERS, true);
            e.putBoolean(KEY_SKIP_INCOMPLETE, true);
            e.putString(KEY_TEX_CACHE, "768");
            e.putBoolean(KEY_SNORM16_FULL, true);
            e.putBoolean(KEY_DIRECT_RESOLVE, true);
            e.putBoolean(KEY_DIRECT_FAST32, true);
            e.putBoolean(KEY_DEFERRED_CLEARS, false);
            e.putBoolean(KEY_ROBUST_BUF, true);
            e.putBoolean(KEY_SKIP_INERT, false);
            e.putBoolean(KEY_REUSE_BINDINGS, false);
            e.putBoolean(KEY_REUSE_TEX_DESC, false);
            e.putBoolean(KEY_OVERLAP_BARRIER, false);
            e.putBoolean(KEY_SUSTAINED_PERF, false);
            e.putString(KEY_SHADER_THREADS, "3");
            e.putBoolean(KEY_READBACK_MEM, false);
            e.putBoolean(KEY_CLEAR_PAGE, true);
            e.putBoolean(KEY_IGNORE_AFFINITY, true);
            e.putBoolean(KEY_IGNORE_PRIO, true);
            e.putBoolean(KEY_SAFE_CALL, false);
            e.putString(KEY_LOG_LEVEL, "warning");
            e.putBoolean(KEY_AUDIO_MUTE, false);
            e.putString(KEY_AUDIO_FRAMES, "1024");
            e.putString(KEY_AUDIO_QUEUE, "16");
            e.putBoolean(KEY_AUDIO_PACE, true);
            e.putBoolean(KEY_AUDIO_STATS, false);
        } else {
            // balanced
            e.putString(KEY_RES, "720p");
            e.putString(KEY_PRESENT, "fifo_relaxed");
            e.putString(KEY_REFRESH, "60");
            e.putBoolean(KEY_GAMMA16, false);
            e.putBoolean(KEY_MSAA, false);
            e.putString(KEY_ANISO, "0");
            e.putBoolean(KEY_OCCLUSION, false);
            e.putBoolean(KEY_DYN_RENDER, false);
            e.putBoolean(KEY_PRE_CLEAR, false);
            e.putBoolean(KEY_ASYNC_SHADERS, true);
            e.putBoolean(KEY_SKIP_INCOMPLETE, true);
            e.putString(KEY_TEX_CACHE, "512");
            e.putBoolean(KEY_SNORM16_FULL, false);
            e.putBoolean(KEY_DIRECT_RESOLVE, true);
            e.putBoolean(KEY_DIRECT_FAST32, true);
            e.putBoolean(KEY_DEFERRED_CLEARS, true);
            e.putBoolean(KEY_ROBUST_BUF, false);
            e.putBoolean(KEY_SKIP_INERT, true);
            e.putBoolean(KEY_REUSE_BINDINGS, true);
            e.putBoolean(KEY_REUSE_TEX_DESC, true);
            e.putBoolean(KEY_OVERLAP_BARRIER, true);
            e.putBoolean(KEY_SUSTAINED_PERF, false);
            e.putString(KEY_SHADER_THREADS, "2");
            e.putBoolean(KEY_READBACK_MEM, false);
            e.putBoolean(KEY_CLEAR_PAGE, false);
            e.putBoolean(KEY_IGNORE_AFFINITY, true);
            e.putBoolean(KEY_IGNORE_PRIO, true);
            e.putBoolean(KEY_SAFE_CALL, false);
            e.putString(KEY_LOG_LEVEL, "error");
            e.putBoolean(KEY_AUDIO_MUTE, false);
            e.putString(KEY_AUDIO_FRAMES, "1024");
            e.putString(KEY_AUDIO_QUEUE, "16");
            e.putBoolean(KEY_AUDIO_PACE, true);
            e.putBoolean(KEY_AUDIO_STATS, false);
        }
        e.putInt(KEY_SCHEMA_VER, SCHEMA_VER);
        // Keep FPS counter & Xbox controls ON by default when applying preset
        if (!prefs(c).contains(KEY_SHOW_FPS)) e.putBoolean(KEY_SHOW_FPS, true);
        if (!prefs(c).contains(KEY_FPS_POS)) e.putString(KEY_FPS_POS, "left");
        if (!prefs(c).contains(KEY_TOUCH)) e.putString(KEY_TOUCH, "on");
        if (!prefs(c).contains(KEY_FLICK_SENS)) e.putString(KEY_FLICK_SENS, "1.0");
        if (!prefs(c).contains(KEY_OPACITY_IDX)) e.putInt(KEY_OPACITY_IDX, 0);
        if (!prefs(c).contains(KEY_PAD_SCALE)) e.putString(KEY_PAD_SCALE, "1.0");
        if (!prefs(c).contains(KEY_HAPTICS)) e.putBoolean(KEY_HAPTICS, true);
        if (!prefs(c).contains(KEY_LABELS)) e.putBoolean(KEY_LABELS, true);
        e.apply();
    }

    public static void resetAll(Context c) {
        prefs(c).edit().clear().apply();
        applyPreset(c, "ultra60");
    }

    private static void put(Map<String, String> out, String key, String val) {
        out.put("--" + key, "--" + key + "=" + val);
    }

    public static void applyToArgs(Context c, Map<String, String> args) {
        SharedPreferences p = prefs(c);
        put(args, "gpu_plugin", "xenos");
        put(args, "render_target_path_vulkan", "fbo");
        put(args, "vulkan_sparse_shared_memory", "false");
        put(args, "readback_resolve", "none");
        put(args, "vulkan_readback_resolve", "false");
        put(args, "vulkan_log_debug_messages", "false");

        String present = p.getString(KEY_PRESENT, "fifo_relaxed");
        if ("immediate".equals(present)) {
            put(args, "vsync", "false");
            put(args, "vulkan_allow_present_mode_immediate", "true");
            put(args, "vulkan_allow_present_mode_mailbox", "false");
            put(args, "vulkan_allow_present_mode_fifo_relaxed", "false");
        } else if ("fifo".equals(present)) {
            put(args, "vsync", "true");
            put(args, "vulkan_allow_present_mode_immediate", "false");
            put(args, "vulkan_allow_present_mode_mailbox", "false");
            put(args, "vulkan_allow_present_mode_fifo_relaxed", "false");
        } else if ("mailbox".equals(present)) {
            put(args, "vsync", "true");
            put(args, "vulkan_allow_present_mode_immediate", "false");
            put(args, "vulkan_allow_present_mode_mailbox", "true");
            put(args, "vulkan_allow_present_mode_fifo_relaxed", "true");
        } else {
            // fifo_relaxed: 60Hz paced vblank (no 1000Hz storm, no HWUI starvation) + late frames flip immediately
            put(args, "vsync", "true");
            put(args, "vulkan_allow_present_mode_immediate", "false");
            put(args, "vulkan_allow_present_mode_mailbox", "false");
            put(args, "vulkan_allow_present_mode_fifo_relaxed", "true");
        }

        put(args, "gamma_render_target_as_unorm16", String.valueOf(p.getBoolean(KEY_GAMMA16, false)));
        put(args, "native_2x_msaa", String.valueOf(p.getBoolean(KEY_MSAA, false)));
        put(args, "anisotropic_override", p.getString(KEY_ANISO, "0"));
        put(args, "occlusion_query_enable", String.valueOf(p.getBoolean(KEY_OCCLUSION, false)));
        put(args, "vulkan_dynamic_rendering", String.valueOf(p.getBoolean(KEY_DYN_RENDER, false)));
        put(args, "present_render_pass_clear", String.valueOf(p.getBoolean(KEY_PRE_CLEAR, false)));
        put(args, "async_shader_compilation", String.valueOf(p.getBoolean(KEY_ASYNC_SHADERS, true)));
        put(args, "vulkan_async_skip_incomplete_frames", String.valueOf(p.getBoolean(KEY_SKIP_INCOMPLETE, true)));
        put(args, "snorm16_render_target_full_range", String.valueOf(p.getBoolean(KEY_SNORM16_FULL, false)));
        put(args, "direct_host_resolve", String.valueOf(p.getBoolean(KEY_DIRECT_RESOLVE, true)));

        // v1.7 - v2.0 Mobile GPU Fast Paths
        put(args, "vulkan_direct_resolve_fast32", String.valueOf(p.getBoolean(KEY_DIRECT_FAST32, true)));
        put(args, "vulkan_deferred_resolve_clears", String.valueOf(p.getBoolean(KEY_DEFERRED_CLEARS, true)));
        put(args, "vulkan_robust_buffer_access", String.valueOf(p.getBoolean(KEY_ROBUST_BUF, false)));
        put(args, "vulkan_skip_inert_no_pixel_draws", String.valueOf(p.getBoolean(KEY_SKIP_INERT, true)));
        put(args, "vulkan_reuse_unchanged_draw_bindings", String.valueOf(p.getBoolean(KEY_REUSE_BINDINGS, true)));
        put(args, "vulkan_reuse_transient_texture_descriptors", String.valueOf(p.getBoolean(KEY_REUSE_TEX_DESC, true)));
        put(args, "vulkan_scaled_resolve_write_barrier_overlap_only", String.valueOf(p.getBoolean(KEY_OVERLAP_BARRIER, true)));
        put(args, "vulkan_adrenotools_turbo", String.valueOf(p.getBoolean(KEY_ADRENO_TURBO, false)));
        put(args, "perf_log_path", new java.io.File(GameActivity.logsDir(c), "perf.log").getAbsolutePath());

        // Rootless custom Adreno Vulkan driver (libadrenotools)
        GpuDriverManager.InstalledDriver drv = GpuDriverManager.activeDriver(c);
        if (drv != null) {
            put(args, "vulkan_custom_driver_dir", drv.dir.getAbsolutePath() + "/");
            put(args, "vulkan_custom_driver_name", drv.libraryName);
            put(args, "vulkan_adrenotools_hook_dir", c.getApplicationInfo().nativeLibraryDir);
        } else {
            put(args, "vulkan_custom_driver_dir", "");
            put(args, "vulkan_custom_driver_name", "");
            put(args, "vulkan_adrenotools_hook_dir", "");
        }

        String hardMb = p.getString(KEY_TEX_CACHE, "512");
        int hard = Integer.parseInt(hardMb);
        int soft = Math.max(128, hard / 2);
        put(args, "texture_cache_memory_limit_soft", String.valueOf(soft));
        put(args, "texture_cache_memory_limit_hard", String.valueOf(hard));
        put(args, "texture_cache_memory_limit_soft_lifetime", "15");

        put(args, "vulkan_pipeline_creation_threads", p.getString(KEY_SHADER_THREADS, "2"));
        boolean rb = p.getBoolean(KEY_READBACK_MEM, false);
        put(args, "readback_memexport", String.valueOf(rb));
        put(args, "vulkan_readback_memexport", String.valueOf(rb));
        put(args, "clear_memory_page_state", String.valueOf(p.getBoolean(KEY_CLEAR_PAGE, false)));
        put(args, "ignore_thread_affinities", String.valueOf(p.getBoolean(KEY_IGNORE_AFFINITY, true)));
        put(args, "ignore_thread_priorities", String.valueOf(p.getBoolean(KEY_IGNORE_PRIO, true)));
        put(args, "invalid_call_nonfatal", String.valueOf(p.getBoolean(KEY_SAFE_CALL, false)));
        put(args, "log_level", p.getString(KEY_LOG_LEVEL, "error"));
        put(args, "audio_mute", String.valueOf(p.getBoolean(KEY_AUDIO_MUTE, false)));
        put(args, "audio_device_sample_frames", p.getString(KEY_AUDIO_FRAMES, "1024"));
        put(args, "audio_maxqframes", p.getString(KEY_AUDIO_QUEUE, "16"));
        put(args, "audio_realtime_credit_pacing", String.valueOf(p.getBoolean(KEY_AUDIO_PACE, true)));
        put(args, "audio_stats", String.valueOf(p.getBoolean(KEY_AUDIO_STATS, false)));
        put(args, "audio_worker_thread_priority", "1");
    }
}
