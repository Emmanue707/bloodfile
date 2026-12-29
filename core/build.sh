#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

export ANDROID_HOME="${ANDROID_HOME:-/workspace/android-sdk}"
export ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/27.2.12479018}"
NDK_LLVM_BIN="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
export PATH="$NDK_LLVM_BIN:${PATH:-}"
if ! command -v blood >/dev/null 2>&1; then
  if [[ -x "$HOME/.blood/blood" ]]; then
    export PATH="$HOME/.blood:$PATH"
  elif [[ -d "$HOME/.blood/bin" ]]; then
    export PATH="$HOME/.blood/bin:$PATH"
  elif [[ -d "$HOME/.blood" ]]; then
    export PATH="$HOME/.blood:$PATH"
  fi
fi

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
if command -v llvm-nm >/dev/null 2>&1; then
  llvm-nm -g --defined-only "$SO" | grep -E 'blood_vault_|blood_blake3_file' || true
else
  nm -g --defined-only "$SO" | grep -E 'blood_vault_|blood_blake3_file' || true
fi

echo "Built $SO"
echo "Header $HEADER"