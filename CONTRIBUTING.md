# Contributing

Thanks for helping improve **Skate 1 Android Port**!

## Legal Rule (Strict)
Never post, link, or upload copyrighted game assets (`default.xex`, Xbox 360 ISOs, extracted textures/audio, or generated C++ dumps from `generated/`). Pull requests or issues containing copyrighted game files will be closed and removed.

## Ways to Help
1. **Device Compatibility Reports** — Use the [Device Compatibility Report](https://github.com/sujshsj/skate1-android-recomp/issues/new?template=device_report.yml) template to share your phone model, SoC/GPU, preset, observed FPS, and `RexPerf` summary.
2. **Bug Reports with `RexPerf` Logs** — Tap **EXPORT LOGS** on the launcher and attach `Download/skate1_log_*.txt` when opening a [Bug Report](https://github.com/sujshsj/skate1-android-recomp/issues/new?template=bug_report.yml).
3. **Config & Runtime Fixes** — Missing `skate1_config.toml` function boundaries/stubs, `patches/rexglue-android.patch` improvements, and Android Java UI fixes are welcome via Pull Request.
4. **Quick Feedback via Instagram** — Hitting an error, crash, or black screen? Tap **EXPORT LOGS** and DM [@yoru.no.soul](https://www.instagram.com/yoru.no.soul/) on Instagram with your phone model and issue details.

## Before Opening a PR
- Keep `android/rex.properties`, keystores (`*.jks`), `generated/`, `assets/default.xex`, and build artifacts out of Git.
- Clearly note what you tested (Linux `llvmpipe` vs physical Android device + GPU model).
