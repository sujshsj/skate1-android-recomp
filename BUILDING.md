# Building Skate 1 Android ARM64 from Source

> You must provide your own legally dumped **Skate 1 (PAL, Title ID `45410813`, Media ID `1F6E4912`)** ISO. No game assets or generated source files are distributed in this repository.

## Prerequisites

- Linux (x86_64) recommended (Ubuntu 24.04 tested)
- `git`, `cmake` (>= 3.25), `ninja`, `python3`, `clang` / `lld` / `llvm-strip` (LLVM 20)
- **Android NDK r27+** & **Android SDK Platform 35 / Build-Tools 35.0.0**
- **JDK 17 or 21** (for Gradle)
- Extracted **Skate 1 (PAL)** Xbox 360 directory containing `default.xex`

## 1. Clone & Patch `rexglue-android`

```bash
git clone --recursive https://github.com/GenryTheFox0/rexglue-android.git
cd rexglue-android
git checkout 270de89
git apply /path/to/skate1-android-recomp/patches/rexglue-android.patch
# Required for v2.1+ custom Adreno/Turnip Vulkan driver loading:
git clone --recurse-submodules https://github.com/bylaws/libadrenotools.git thirdparty/libadrenotools
git -C thirdparty/libadrenotools checkout 8fae8ce254dfc1344527e05301e43f37dea2df80
```

## 2. Build the Host ReXGlue Codegen Tool (Linux x86_64)

```bash
cmake -S . -B build-host -G Ninja -DCMAKE_BUILD_TYPE=Release
cmake --build build-host --target rexglue -j$(nproc)
```

## 3. Generate C++ Source from Your Own `default.xex`

Place your extracted `default.xex` at `skate1-android-recomp/assets/default.xex`, then run:

```bash
cd /path/to/skate1-android-recomp
/path/to/rexglue-android/build-host/rexglue codegen skate1_manifest.toml
```

This creates `generated/default/` (already gitignored — never commit it) using the 713 explicit function definitions, 2 switch tables, and ABI-safe register-localization flags in `skate1_config.toml`.

## 4. Cross-Compile for Android ARM64 (`arm64-v8a`)

Configure with your Android NDK toolchain targeting API 30+:

```bash
cmake -S . -B build-android-arm64 -G Ninja \
  -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a \
  -DANDROID_PLATFORM=android-30 \
  -DCMAKE_BUILD_TYPE=Release \
  -DCMAKE_CXX_FLAGS_RELEASE="-O3 -march=armv8.2-a -mtune=cortex-a76 -DNDEBUG -g0"

cmake --build build-android-arm64 --target rexruntime rexgpu-xenos skate1 -j$(nproc)
```

This produces:
- `rexglue-android/out/android-arm64/librexruntime.so`
- `rexglue-android/out/android-arm64/librexgpu-xenos.so`
- `build-android-arm64/libmain.so`
- `$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so`

## 5. Stage & Strip Native Libraries

```bash
DST=/path/to/skate1-android-recomp/android/app/jniLibs/arm64-v8a
mkdir -p "$DST"
cp /path/to/rexglue-android/out/android-arm64/librexruntime.so "$DST/"
cp /path/to/rexglue-android/out/android-arm64/librexgpu-xenos.so "$DST/"
cp build-android-arm64/libmain.so "$DST/"
cp "$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so" "$DST/"

llvm-strip --strip-unneeded "$DST/librexruntime.so" "$DST/librexgpu-xenos.so" "$DST/libmain.so"
```

## 6. Configure Signing & Build the Signed APK

Create your own release keystore once (keep it safe so future updates install over old builds without losing game data):

```bash
keytool -genkeypair -v -keystore my-release.jks -alias rexglue -keyalg RSA -keysize 2048 -validity 10000
```

Copy `android/rex.properties.example` to `android/rex.properties` and set:
- `sdlJava` → `/path/to/rexglue-android/thirdparty/sdl3/android-project/app/src/main/java`
- `keystore`, `keystorePassword`, `keyAlias` → your own keystore values

Then build and verify:

```bash
cd android
./gradlew assembleRelease

$ANDROID_HOME/build-tools/35.0.0/apksigner verify --verbose app/build/outputs/apk/release/app-release.apk
$ANDROID_HOME/build-tools/35.0.0/aapt2 dump badging app/build/outputs/apk/release/app-release.apk | head -n 5
```

## Optional: Linux `llvmpipe` Diagnostic Build

You can verify codegen/Vulkan changes on headless Linux before deploying to a phone:

```bash
cmake -S . -B build-linux-diag -G Ninja -DCMAKE_BUILD_TYPE=RelWithDebInfo
cmake --build build-linux-diag --target rexgpu-xenos skate1 -j$(nproc)

LD_LIBRARY_PATH=/path/to/rexglue-android/out/linux-amd64 \
  xvfb-run -a -s "-screen 0 1280x720x24" \
  ./build-linux-diag/skate1 \
  --game_data_root="/path/to/extracted/Skate 1" \
  --gpu_plugin=xenos \
  --direct_host_resolve=true \
  --vulkan_direct_resolve_fast32=true \
  --vulkan_deferred_resolve_clears=true \
  --vulkan_robust_buffer_access=false \
  --vulkan_skip_inert_no_pixel_draws=true \
  --vulkan_reuse_unchanged_draw_bindings=true \
  --vsync=true \
  --vulkan_allow_present_mode_fifo_relaxed=true \
  --log_level=info
```
