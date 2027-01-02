#!/usr/bin/env bash
set -euo pipefail

# Build Rust JNI shared libraries (.so) for Android 15+ (API 35+)
# Includes mandatory 16 KB ELF page-size alignment for Android 15+ devices.
# Targets: arm64-v8a (modern physical phones) & x86_64 (Android 15+ emulators)

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
JNI_OUT="$SCRIPT_DIR/../app/src/main/jniLibs"

mkdir -p "$JNI_OUT"
cd "$SCRIPT_DIR"

export RUSTFLAGS="${RUSTFLAGS:-} -C link-arg=-Wl,-z,max-page-size=16384"

cargo ndk \
  --platform 35 \
  -t arm64-v8a \
  -t x86_64 \
  -o "$JNI_OUT" \
  build --release

echo "Built 16KB-aligned Android 15+ libtgradish_jni.so into $JNI_OUT"
