#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

export PATH="/home/box/.blood/bin:/workspace/android-sdk/ndk/27.2.12479018/toolchains/llvm/prebuilt/linux-x86_64/bin:${PATH:-}"
export ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-/workspace/android-sdk/ndk/27.2.12479018}"
export ANDROID_HOME="${ANDROID_HOME:-/workspace/android-sdk}"

HEADER="$ROOT/include/bloodfile_core.h"
SO="$ROOT/../android/app/src/main/jniLibs/arm64-v8a/libbloodfile_core.so"
mkdir -p "$(dirname "$HEADER")" "$(dirname "$SO")"

rm -rf "$ROOT/../build"

blood check
blood test
blood lint

blood build . \
  --release \
  --emit cdylib \
  --emit-header "$HEADER" \
  --target aarch64-linux-android \
  -o "$SO"

file "$SO"
nm -g --defined-only "$SO" | rg 'blood_vault_' || true

echo "Built $SO"
echo "Header $HEADER"