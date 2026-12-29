# BloodFile

BloodFile is a compressed personal file vault for Android. The **core** is written in [Blood](https://github.com/bloodlang/blood) v0.0.26: streaming Zstandard compression, BLAKE3 content-defined chunking, and chunk-level deduplication. The **Android shell** is a thin Kotlin layer with a JNI bridge and a `DocumentsProvider` so other apps can open vault files on demand—decompressed in memory through a proxy file descriptor, with **no long-lived unpacked copies** on disk.

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│  Jetpack Compose UI (Vault + Device tabs)               │
├─────────────────────────────────────────────────────────┤
│  VaultRepository (Kotlin)                               │
├─────────────────────────────────────────────────────────┤
│  bloodfile_jni.so  ──►  libbloodfile_core.so (Blood)    │
├─────────────────────────────────────────────────────────┤
│  BloodFileDocumentsProvider (StorageManager proxy PFD)  │
└─────────────────────────────────────────────────────────┘
```

- **Vault storage** lives under the app's private `filesDir/vault` directory.
- **Import** compresses and deduplicates source files into the vault.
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

## License

MIT — see [LICENSE](LICENSE).