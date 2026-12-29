# BloodFile

![Powered by Blood](https://img.shields.io/badge/Powered%20by-Blood%20v0.0.26-crimson)
![Android](https://img.shields.io/badge/Android-arm64--v8a%20(API%2028%2B)-3DDC84?logo=android&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

BloodFile is a compressed personal file vault and **File Manager+** style browser for Android (**v0.3.0**). The **core** is written in [Blood](https://github.com/anomalyco/blood) v0.0.26: streaming Zstandard compression, BLAKE3 content-defined chunking, chunk-level deduplication, and a native `blood_blake3_file` API for streaming whole-file BLAKE3 hashes. The **Android shell** is Kotlin + Jetpack Compose with a JNI bridge and a `DocumentsProvider` so other apps can open vault files on demand—decompressed in memory through a proxy file descriptor, with **no long-lived unpacked copies** on disk.

**v0.3.0 highlights (no ads, no premium upsells):**

- Material 3 home grid with Compressed Vault, category shortcuts, Storage Analysis, and Recycle Bin
- Live storage scanning with category breakdown, large-file list, cache cleanup, and duplicate detection (size grouping + Blood BLAKE3 hashing)
- Slide-out navigation drawer with vault/storage stats
- Soft-delete Recycle Bin with JSON manifest, restore, and permanent delete

> **Note:** Blood is new enough that GitHub Linguist does not index `.blood` files yet; the language bar may under-report Blood. The `core/` tree is 100% Blood.

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│  Jetpack Compose UI (File Manager+ navigation)          │
├─────────────────────────────────────────────────────────┤
│  VaultRepository (Kotlin)                               │
├─────────────────────────────────────────────────────────┤
│  bloodfile_jni.so  ──►  libbloodfile_core.so (Blood)    │
├─────────────────────────────────────────────────────────┤
│  BloodFileDocumentsProvider (StorageManager proxy PFD)  │
└─────────────────────────────────────────────────────────┘
```

- **Vault storage** lives under the app's private `filesDir/vault` directory.
- **Import** compresses and deduplicates source files into the vault (lossless by default).
- **Smart Shrink** (optional, off by default): on import, photos may be re-encoded to WebP and videos to HEVC/H.264 when that yields a smaller file; otherwise the original is kept.
- **Open / read / write** via `content://com.waghitech.bloodfile.documents/...` streams through the core; `flush` on release drops temporary decode state.

## Build — Blood core

Requires Blood v0.0.26 and the Android NDK (`aarch64-linux-android`).

```bash
cd core
./build.sh
```

This runs `blood check`, `blood test`, `blood lint`, emits `include/bloodfile_core.h`, and copies `libbloodfile_core.so` to `android/app/src/main/jniLibs/arm64-v8a/`.

## Build — Android APK

```bash
source /workspace/android-sdk/env.sh
export ANDROID_NDK_HOME=/workspace/android-sdk/ndk/27.2.12479018
cd android
./gradlew assembleRelease
```

Optional release signing (otherwise the release APK is signed with the debug key):

- `BLOODFILE_KEYSTORE_PATH`
- `BLOODFILE_KEYSTORE_PASSWORD`
- `BLOODFILE_KEY_ALIAS`
- `BLOODFILE_KEY_PASSWORD`

CI can decode `BLOODFILE_KEYSTORE_BASE64` into a keystore path before `assembleRelease`. Forks without these secrets still build with the debug signing fallback.

## License

MIT — see [LICENSE](LICENSE).