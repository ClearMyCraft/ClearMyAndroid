# ClearMyAndroid Architecture

ClearMyAndroid is structured as a single-module native Kotlin 2 + Jetpack Compose Android application (`minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`) with a strict boundary between pure JVM core engines and Android framework adapters.

## Package Layout

```text
com.clearmycraft.clearmyandroid
├── core/
│   ├── model/        Immutable domain models (CleanupItem, SpaceNode, QuarantineEntry, ScanSnapshot)
│   ├── scanner/      Pure-JVM storage engines (SmartCare, CorpseFinder, MediaDeclutter, SpaceLens, Apps)
│   ├── safety/       TrashQuarantineManager (.ClearMyTrash + manifest.json) & ExclusionStore
│   ├── demo/         Synthetic Pixel / Galaxy dataset for zero-disk-touch Demo Mode
│   ├── platform/     Android PackageManager, StatFs, Environment & system Settings intents
│   └── util/         ByteFormatter and zero-dependency RFC-8259 MiniJson codec
├── ui/
│   ├── theme/        Obsidian #090A14 Material 3 color schemes & section-tinted Aurora palettes
│   ├── components/   AuroraBackdrop, GlassCard, GradientByteHero, ScanOrbButton, usage bars
│   ├── screens/      5-tab Jetpack Compose mobile shell & Exclusions dialog
│   └── ClearMyViewModel.kt
└── MainActivity.kt   Edge-to-edge activity, runtime storage permission launchers & --ez demo extra
```

## Privacy & Security Invariants

- **Zero Network Capability**: `AndroidManifest.xml` omits `INTERNET`, `ACCESS_NETWORK_STATE`, and `ACCESS_WIFI_STATE`. The Android kernel blocks socket creation at the UID level, and `ManifestPrivacyTest` parses the manifest XML on every CI build to prevent regressions.
- **F-Droid Readiness**: `dependenciesInfo { includeInApk = false; includeInBundle = false }` strips Google's encrypted dependency metadata block, and no proprietary Play Services libraries are linked.

## Core Scanner Pipeline

1. **`SmartCareScanner`**:
   - Reads `.apk` archives via `ApkMetadataReader` (`PackageManager.getPackageArchiveInfo`) and compares `longVersionCode` against installed packages to distinguish *Already Installed* (`checked`), *Outdated Version* (`checked`), and *Standalone APK* (`unchecked`).
   - Sweeps `.thumbnails`, `.tmp`, `.temp`, `.log`, `.bak`, `.old`, and `.dmp` / `.hprof` crash dumps while skipping `Android/data`, `Android/obb`, and `.ClearMyTrash`.
   - Performs bottom-up post-order empty folder evaluation so cascading empty trees collapse into a single top-most prunable item, never touching `DCIM/Camera` or standard top-level Android directories (`Movies`, `Pictures`, `Download`, etc.).
2. **`CorpseScanner` (CorpseFinder)**:
   - Audits reverse-domain folders under `Android/media/<pkg>` and known vendor/app folders across shared directories against `PackageManager.getInstalledPackages`, a system package prefix allowlist (`com.android.*`, `com.google.android.gms`, OEM packages), and `ExclusionStore`.
3. **`MediaDeclutterScanner`**:
   - **Stage 1**: Buckets files by exact byte length (`O(N)` `stat` calls, zero file reads for unique sizes).
   - **Stage 2**: Hashes file size + first `16 KB` + last `16 KB` with SHA-256 via `RandomAccessFile` seeks, discarding non-colliding files without reading multi-gigabyte video bodies.
   - **Stage 3**: Streams full `64 KB`-buffered SHA-256 digests across Stage 2 collisions, sorting matches chronologically so the oldest original is always marked `Original (Kept)` (`checkedByDefault = false`).
4. **`TrashQuarantineManager`**:
   - Atomically relocates cleaned files and directories into `context.getExternalFilesDir(".ClearMyTrash")/payloads/` (falling back to recursive copy-then-delete across mount boundaries) and records original paths in `manifest.json`.
   - On restore, if a newer file already occupies the original path, ClearMyAndroid writes `<name>.restored-<id>.<ext>` rather than overwriting user data.
