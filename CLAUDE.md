# ClearMyAndroid

Android 8.0+ storage cleaner, photo declutterer and website-notification shield. Kotlin 2, Jetpack Compose, no network permission. Part of [Clear My Craft](https://clearmycraft.com), alongside ClearMyMac, ClearMyWindows and ClearMyiPhone.

People trust this app with photos and chats they cannot get back. When speed, polish or a bigger "space found" number competes with safety, safety wins.

## Commands

```bash
./gradlew testDebugUnitTest --tests '*CorpseScannerTest'   # one test class
./gradlew testDebugUnitTest assembleDebug                  # what every pull request must pass
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.clearmycraft.clearmyandroid.debug/com.clearmycraft.clearmyandroid.MainActivity --ez demo true
```

Needs JDK 17 and Android SDK 36. `assembleRelease` fails without a signing key on purpose, see `keystore.properties.example`.

## Where things live

All under `app/src/main/java/com/clearmycraft/clearmyandroid/`:

- `core/scanner/`: what to offer, and what is selected by default.
- `core/safety/`: the Trash, exclusions, cleanup history and `LastCopyGuard`. Files leave their place only through `TrashQuarantineManager`.
- `core/platform/AndroidPlatformAdapters.kt`: the bridge to Android. Everything else in `core/` runs in plain JVM tests.
- `ui/`: `ClearMyViewModel` and the Compose screens. Keep them free of judgement.
- `docs/ARCHITECTURE.md` explains how the pieces fit.

Put a new decision in `core/` with a test. Pass in time and Android answers (`clockMs`, `InstalledPackagesProvider`) so tests can control them.

## Rules

Read these before touching the matching code:

- `.claude/rules/safety.md`: selecting, removing, compressing, the cache helper, permissions, demo mode.
- `.claude/rules/copy-and-localization.md`: any text a person can see.

## Finishing a change

- Add a line under **Unreleased** in `CHANGELOG.md` when a user would notice the change.
- Releases take their version from the Git tag. Keep the fallback in `app/build.gradle.kts` equal to the newest release.
- Take screenshots in demo mode, never from a real phone.
