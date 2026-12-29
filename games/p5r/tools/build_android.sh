#!/usr/bin/env bash
# Android build of P5R (native execution, Gradle + Jetpack Compose Material 3 Expressive):
# cmake (NDK) -> libp5r.so + libp5rimport.so + libspirvharness.so -> Gradle assembleRelease (R8 + signing) ->
# private/p5r/apk_nce/p5r.apk.
#
# Needs Android SDK (ANDROID_HOME or ANDROID_SDK_ROOT) with platforms 35/36, NDK 28.2.13676358, build-tools 35.0.0,
# JDK 17+, Gradle 9+, cmake, ninja, Vulkan headers 1.4.357, and libspirvharness.so
# (built once via Docker: docker run --rm -v "$PWD:/src" -w /src mcr.microsoft.com/dotnet/sdk:10.0 sh games/p5r/tools/build_harness_android.sh).
#
# Signing uses P5R_KEYSTORE / P5R_KEY_ALIAS / P5R_KEYSTORE_PASSWORD / P5R_KEY_PASSWORD if set
# (else private/signkeys/android-signing.env if present, else Android debug key).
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

tp="$root/private/third_party"
if { [ -z "${JAVA_HOME:-}" ] || [ ! -x "${JAVA_HOME}/bin/java" ]; } && [ -x "$tp/jdk/bin/java" ]; then
    export JAVA_HOME="$tp/jdk"
    export PATH="$JAVA_HOME/bin:$PATH"
fi

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
if [ ! -d "$sdk/ndk/28.2.13676358" ] && [ -d "$tp/android-sdk/ndk/28.2.13676358" ]; then
    sdk="$tp/android-sdk"
fi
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
    dotnet_bin="$(command -v dotnet || true)"
    [ -n "$dotnet_bin" ] || [ ! -x "$tp/dotnet/dotnet" ] || dotnet_bin="$tp/dotnet/dotnet"
    if [ -n "$dotnet_bin" ]; then
        if [ ! -d "$tp/ryubing/src/Ryujinx.Graphics.Shader" ]; then
            echo "Fetching Ryubing shader translator into $tp/ryubing..."
            mkdir -p "$tp/ryubing"
            curl -fSL "https://codeberg.org/Software_arch/Ryubing/archive/a82350bb77.tar.gz" | tar -xz -C "$tp/ryubing" --strip-components=1
        fi
        echo "Building libspirvharness.so via NativeAOT..."
        host_tag="$(uname -s | tr '[:upper:]' '[:lower:]')-x86_64"
        mkdir -p "$(dirname "$harness")"
        DOTNET_CLI_TELEMETRY_OPTOUT=1 PATH="$(dirname "$dotnet_bin"):$ndk/toolchains/llvm/prebuilt/$host_tag/bin:$PATH" \
            "$dotnet_bin" publish "$root/tools/maxwell/spirv_harness/SpirvHarness.csproj" -c Release -r linux-bionic-arm64 \
            -p:NxBuildDir=spirv_harness_android -p:PublishAot=true -p:NativeLib=Shared -p:OutputType=Library \
            -p:DisableUnsupportedError=true -p:PublishAotUsingRuntimePack=true \
            -p:CppCompilerAndLinker=aarch64-linux-android29-clang -p:ObjCopyName=llvm-objcopy \
            -p:StripSymbols=true -o "$(dirname "$harness")/publish"
        cp "$(dirname "$harness")/publish/spirv_harness.so" "$harness"
    else
        echo "missing $harness (install .NET 10 SDK or run: docker run --rm -v \"$root:/src\" -w /src mcr.microsoft.com/dotnet/sdk:10.0 sh games/p5r/tools/build_harness_android.sh)" >&2
        exit 1
    fi
fi

export VULKAN_SDK="${VULKAN_SDK:-$tp/Vulkan-Headers-1.4.357}"
if [ ! -d "$VULKAN_SDK" ] && [ "$VULKAN_SDK" = "$tp/Vulkan-Headers-1.4.357" ]; then
    echo "Fetching Vulkan-Headers 1.4.357 into $tp..."
    mkdir -p "$tp"
    curl -fSL "https://github.com/KhronosGroup/Vulkan-Headers/archive/refs/tags/v1.4.357.tar.gz" | tar -xz -C "$tp"
fi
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

if [ -z "${P5R_KEYSTORE:-}" ]; then
    for sign_env in "$root/private/signkeys/android-signing.env" "$root/private/android-signing.env"; do
        if [ -f "$sign_env" ]; then
            # shellcheck disable=SC1090
            . "$sign_env"
            ks_dir="$(dirname "$sign_env")"
            if [ ! -f "$ks_dir/$ANDROID_KEYSTORE" ] && [ -f "$ks_dir/keystore.base64" ]; then
                base64 -d "$ks_dir/keystore.base64" > "$ks_dir/$ANDROID_KEYSTORE"
            fi
            export P5R_KEYSTORE="$ks_dir/$ANDROID_KEYSTORE"
            export P5R_KEY_ALIAS="$ANDROID_KEY_ALIAS"
            export P5R_KEYSTORE_PASSWORD="$ANDROID_STORE_PASSWORD"
            export P5R_KEY_PASSWORD="$ANDROID_KEY_PASSWORD"
            break
        fi
    done
fi

export ANDROID_HOME="$sdk"
export ANDROID_SDK_ROOT="$sdk"
gradle -p "$root/games/p5r/android" --no-daemon assembleRelease

built_apk="$root/games/p5r/android/app/build/outputs/apk/release/app-release.apk"
[ -f "$built_apk" ] || { echo "missing built APK: $built_apk" >&2; exit 1; }
cp "$built_apk" "$out/p5r.apk"
"$bt/apksigner" verify --print-certs "$out/p5r.apk"
echo "APK: $out/p5r.apk ($(du -h "$out/p5r.apk" | cut -f1))"

if [ "$install" = 1 ]; then "$sdk/platform-tools/adb" install -r "$out/p5r.apk"; fi
