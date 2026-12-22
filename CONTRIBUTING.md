# Contributing to ClearMyAndroid

Thanks for helping keep **ClearMyAndroid** honest, fast, and provably offline! Bug reports, CorpseFinder app signatures, translations, docs, and Kotlin pull requests are welcome.

## Local Setup

Requirements: **JDK 17** and **Android SDK Platform 36** (`platforms;android-36`, `build-tools;36.0.0`). Export `ANDROID_HOME` and do not commit `local.properties`.

```bash
git clone https://github.com/ClearMyCraft/ClearMyAndroid.git
cd ClearMyAndroid

# Run unit tests and build a debug APK
./gradlew testDebugUnitTest assembleDebug
```

Release builds (`assembleRelease`, `bundleRelease`) require your own signing key — see [`keystore.properties.example`](keystore.properties.example).

To preview changes on a connected device or emulator with synthetic demo data:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.clearmycraft.clearmyandroid.debug/com.clearmycraft.clearmyandroid.MainActivity --ez demo true
```

## Adding CorpseFinder App Signatures

To teach `CorpseScanner` about a leftover folder left behind by an uninstalled app:

1. Open `app/src/main/java/com/clearmycraft/clearmyandroid/core/scanner/CorpseScanner.kt`.
2. Add the lowercase folder key and all official package IDs (including regional variants) to `FOLDER_SIGNATURES`.
3. Add a unit test in `CorpseScannerTest.kt` verifying it is listed when uninstalled, stays silent when installed, and is never preselected.

## Safety Rules

Every PR must follow these rules:

1. **Zero network permissions, forever.** Never add `INTERNET`, `ACCESS_NETWORK_STATE`, analytics SDKs, crash reporters, or proprietary blobs. `ManifestPrivacyTest` enforces this on every commit.
2. **Trash first and careful defaults.** Preselect only what Android or an app rebuilds by itself. Leftover app folders, sent chat files, backups, standalone APKs, screenshots and personal media stay unselected. The app asks first, and every removal goes through `TrashQuarantineManager` unless the person empties the Trash.
3. **Hard-guarded Accessibility cache helper.** Never weaken `CacheLabelSafetyGuard` — it must never tap "Clear data", "Manage space", "Uninstall", or "Force stop".
4. **Keep core logic JVM-testable.** Core scanners under `core/` should depend on small interfaces rather than `Context` directly so unit tests run fast without an emulator.

More detail for people and AI assistants is in [`CLAUDE.md`](CLAUDE.md) and [`.claude/rules/`](.claude/rules).

## Pull Requests

1. Fork the repo and branch from `main`.
2. Make sure `./gradlew testDebugUnitTest assembleDebug` passes.
3. Add a line under **Unreleased** in `CHANGELOG.md` for user-facing changes.
4. Follow our [Code of Conduct](https://github.com/ClearMyCraft/.github/blob/main/CODE_OF_CONDUCT.md).

## License

ClearMyAndroid is licensed under [**GPL-3.0-or-later**](LICENSE). By submitting a contribution, you agree to license it under the same terms.
