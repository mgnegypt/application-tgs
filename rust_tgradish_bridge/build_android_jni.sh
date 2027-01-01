#!/usr/bin/env bash
set -euo pipefail

# Build Rust JNI shared libraries (.so) for Android arm64-v8a & armeabi-v7a
# Prerequisites:
#   rustup target add aarch64-linux-android armv7-linux-androideabi
#   cargo install cargo-ndk
#   Android NDK installed (ANDROID_NDK_HOME set)

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
JNI_OUT="$SCRIPT_DIR/../app/src/main/jniLibs"

mkdir -p "$JNI_OUT"
cd "$SCRIPT_DIR"

cargo ndk \
  -t arm64-v8a \
  -t armeabi-v7a \
  -o "$JNI_OUT" \
  build --release

echo "Built libtgradish_jni.so into $JNI_OUT"
