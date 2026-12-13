#!/usr/bin/env bash
# Android build of P5R (native execution, Gradle + Jetpack Compose Material 3 Expressive):
# cmake (NDK) -> libp5r.so + libp5rimport.so + libspirvharness.so -> Gradle assembleRelease (R8 + signing) ->
# private/p5r/apk_nce/p5r.apk.
#
# Needs Android SDK (ANDROID_HOME or ANDROID_SDK_ROOT) with platforms 35/36, NDK 28.2.13676358, build-tools 35.0.0,
# JDK 17+, Gradle 9+, cmake, ninja, Vulkan headers 1.4.357, and libspirvharness.so
# (built once via Docker: docker run --rm -v "$PWD:/src" -w /src mcr.microsoft.com/dotnet/sdk:10.0 sh games/p5r/tools/build_harness_android.sh).
#
# Signing uses P5R_KEYSTORE / P5R_KEY_ALIAS / P5R_KEYSTORE_PASSWORD / P5R_KEY_PASSWORD if set (else Android debug key).
# Usage: build_android.sh [--install]
set -euo pipefail

root="$(cd "$(dirname "$0")/../../.." && pwd)"
install=0
while [ $# -gt 0 ]; do
    case "$1" in
        --install) install=1; shift ;;
        -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
        *) echo "unknown argument: $1" >&2; exit 2 ;;
    esac
done

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
ndk="$sdk/ndk/28.2.13676358"
bt="$sdk/build-tools/35.0.0"
for p in "$ndk" "$bt"; do [ -e "$p" ] || { echo "missing $p" >&2; exit 1; }; done

priv="$root/private/p5r"
diag="${NX_DIAGNOSTICS:-0}"
case "$diag" in
    1|on|ON|true|TRUE) diag=ON ;;
    *) diag=OFF ;;
esac
echo "Diagnostics: NX_DIAGNOSTICS=$diag"

build="$priv/ba_nce"
out="$priv/apk_nce"
jnilibs="$priv/jniLibs/arm64-v8a"
harness="$root/private/build/spirv_harness_android/libspirvharness.so"
if [ ! -f "$harness" ]; then
    echo "missing $harness" >&2
    echo "build it once: docker run --rm -v \"$root:/src\" -w /src mcr.microsoft.com/dotnet/sdk:10.0 sh games/p5r/tools/build_harness_android.sh" >&2
    exit 1
fi

export VULKAN_SDK="${VULKAN_SDK:-$root/private/third_party/Vulkan-Headers-1.4.357}"
if [ ! -d "$VULKAN_SDK/Include" ] && [ -d "$VULKAN_SDK/include" ]; then
    vulkan_stage="$priv/vulkan-sdk"
    mkdir -p "$vulkan_stage"
    ln -sfn "$VULKAN_SDK/include" "$vulkan_stage/Include"
    export VULKAN_SDK="$vulkan_stage"
fi

configure=0
[ -f "$build/build.ninja" ] || configure=1
if [ -f "$build/CMakeCache.txt" ] && ! grep -q "^NX_DIAGNOSTICS:BOOL=$diag$" "$build/CMakeCache.txt"; then
    configure=1
fi
if [ "$configure" = 1 ]; then
    cmake -S "$root" -B "$build" -G Ninja -DCMAKE_BUILD_TYPE=Release \
        -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
        -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-29 -DANDROID_STL=c++_static \
        -DNX_GAME=p5r -DNX_NCE=ON -DNX_DIAGNOSTICS=$diag
fi
cmake --build "$build" --target p5r p5rimport

host="$(uname -s | tr '[:upper:]' '[:lower:]')-x86_64"
llvm="$ndk/toolchains/llvm/prebuilt/$host/bin"
[ -d "$llvm" ] || { echo "missing NDK toolchain $llvm" >&2; exit 1; }

rm -rf "$jnilibs" "$out"
mkdir -p "$jnilibs" "$out"
"$llvm/llvm-strip" --strip-unneeded -o "$jnilibs/libp5r.so" "$build/libp5r.so"
"$llvm/llvm-strip" --strip-unneeded -o "$jnilibs/libp5rimport.so" "$build/libp5rimport.so"
"$llvm/llvm-strip" --strip-unneeded -o "$jnilibs/libspirvharness.so" "$harness"
for hook in libhook_impl.so libmain_hook.so libfile_redirect_hook.so libgsl_alloc_hook.so; do
    if [ -f "$build/adrenotools/src/hook/$hook" ]; then
        "$llvm/llvm-strip" --strip-unneeded -o "$jnilibs/$hook" "$build/adrenotools/src/hook/$hook"
    fi
done

export ANDROID_HOME="$sdk"
export ANDROID_SDK_ROOT="$sdk"
gradle -p "$root/games/p5r/android" --no-daemon assembleRelease

built_apk="$root/games/p5r/android/app/build/outputs/apk/release/app-release.apk"
[ -f "$built_apk" ] || { echo "missing built APK: $built_apk" >&2; exit 1; }
cp "$built_apk" "$out/p5r.apk"
"$bt/apksigner" verify --print-certs "$out/p5r.apk"
echo "APK: $out/p5r.apk ($(du -h "$out/p5r.apk" | cut -f1))"

if [ "$install" = 1 ]; then "$sdk/platform-tools/adb" install -r "$out/p5r.apk"; fi
