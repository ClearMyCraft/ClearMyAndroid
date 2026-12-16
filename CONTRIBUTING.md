# Contributing to ClearMyAndroid

Thank you for helping keep **ClearMyAndroid** honest, fast, and provably offline!

## Core Principles

1. **Zero Network Permissions, Forever** — Pull requests adding `android.permission.INTERNET`, `ACCESS_NETWORK_STATE`, analytics SDKs, crash reporters, or proprietary blobs will not be merged. `ManifestPrivacyTest` runs on every commit.
2. **Trash-First & Non-Destructive Defaults** — Ambiguous items (standalone uninstalled APKs, oldest duplicate originals, personal videos, screenshots, and messaging folders) must default to `checkedByDefault = false`. All removals flow through `TrashQuarantineManager` unless the user explicitly empties Trash.
3. **Pure JVM Unit Testability** — Core scanners in `com.clearmycraft.clearmyandroid.core` depend on lightweight interfaces (`ApkMetadataReader`, `InstalledPackagesProvider`) rather than `android.content.Context` directly, so JUnit4 tests run in milliseconds without an emulator.

## Local Development

1. Install **JDK 17** and **Android SDK Platform 36** (`platforms;android-36`, `build-tools;36.0.0`).
2. Export `ANDROID_HOME` (do not commit `local.properties`).
3. Run the unit test suite and build a debug APK (release builds need a signing key, see `keystore.properties.example`):

```bash
./gradlew testDebugUnitTest assembleDebug
```

## Adding CorpseFinder App Signatures

To teach `CorpseScanner` about a shared folder left behind by an uninstalled app:

1. Open `app/src/main/java/com/clearmycraft/clearmyandroid/core/scanner/CorpseScanner.kt`.
2. Add the lowercase folder key and all official package IDs (including regional variants) to `FOLDER_SIGNATURES`.
3. Add a unit test in `CorpseScannerTest.kt` verifying both detection when uninstalled and suppression when installed.

## License

By contributing to ClearMyAndroid, you agree that your contributions will be licensed under [**GPL-3.0-or-later**](LICENSE).
