<div align="center">

<a href="https://clearmycraft.com/clearmyandroid">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/brand/banners/clearmyandroid-hero-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/brand/banners/clearmyandroid-hero-light.png">
    <img alt="ClearMyAndroid — Free, open-source native Android phone cleaner, CorpseFinder & Space Lens in Kotlin 2 & Jetpack Compose" src="docs/brand/banners/clearmyandroid-hero-dark.png" width="100%">
  </picture>
</a>

<p>
  <a href="https://github.com/ClearMyCraft/ClearMyAndroid/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/ClearMyCraft/ClearMyAndroid/actions/workflows/ci.yml/badge.svg?style=flat-square"></a>
  <a href="https://github.com/ClearMyCraft/ClearMyAndroid/releases"><img alt="Release" src="https://img.shields.io/github/v/release/ClearMyCraft/ClearMyAndroid?include_prereleases&sort=semver&style=flat-square&color=7c5cff"></a>
  <img alt="Kotlin 2 · Android 8.0–15+" src="https://img.shields.io/badge/Kotlin%202-Android%208.0--15%2B-7F52FF?style=flat-square&logo=kotlin&logoColor=white">
  <img alt="Zero INTERNET Permission" src="https://img.shields.io/badge/privacy-zero%20INTERNET%20permission-10b981?style=flat-square">
  <a href="LICENSE"><img alt="License: GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-2563eb?style=flat-square"></a>
</p>

<p>
  <a href="https://github.com/ClearMyCraft/ClearMyAndroid/releases"><b>Download (.apk)</b></a> ·
  <a href="https://clearmycraft.com/clearmyandroid"><b>Website</b></a> ·
  <a href="docs/ARCHITECTURE.md"><b>Architecture</b></a> ·
  <a href="CONTRIBUTING.md"><b>Contributing</b></a>
</p>

</div>

**ClearMyAndroid** is a free, open-source native Android phone cleaner, uninstalled-app CorpseFinder, 3-stage SHA-256 duplicate remover, and Space Lens storage map written in **Kotlin 2** and **Jetpack Compose** (~1.6 MB signed release APK for Android 8.0–15+).

It declares **zero `android.permission.INTERNET` permission** — enforced by `ManifestPrivacyTest` on every CI run — so it is provably incapable of phoning home, serving ads, or uploading file metadata. Cleaned items move into a local **Trash Quarantine** (`.ClearMyTrash`) first for instant 1-tap restore.

<table>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/smart-care.png" alt="ClearMyAndroid Smart Care & CorpseFinder" width="100%">
      <sub><b>Smart Care &amp; CorpseFinder</b> — Orphaned APKs, uninstalled app corpses, thumbnail caches &amp; empty folder trees.</sub>
    </td>
    <td width="50%">
      <img src="docs/screenshots/declutter.png" alt="ClearMyAndroid 3-Stage SHA-256 Deduplicator" width="100%">
      <sub><b>Declutter</b> — 3-stage byte + partial + full SHA-256 duplicates (oldest original kept), 100 MB+ videos &amp; chat media.</sub>
    </td>
  </tr>
</table>

## What's Inside

- **Provable Zero-Telemetry Privacy** — Zero `INTERNET` or `ACCESS_NETWORK_STATE` in `AndroidManifest.xml`, zero Google Play Services, and `dependenciesInfo` disabled for F-Droid & reproducible sideloading.
- **Scam Push & Pop-Up Adware Shield** — Opt-in local `NotificationListenerService` that extracts per-website origins from mobile browser Web Push channels (`web:<origin>`) and tags (`p#<origin>#`) across Chrome, Samsung Internet, Edge, Brave, Opera, Vivaldi, DuckDuckGo, and Firefox — auto-silencing scareware alerts, firing native `"Unsubscribe"` intents, and jumping in 1 tap to that exact website's notification kill-switch (`ACTION_CHANNEL_NOTIFICATION_SETTINGS`). Also uncovers browser-minted **`WebAPK`** scam installs and runs an offline **Pop-Up Adware Detective** (`UsageStatsManager` wakeup timeline + `SYSTEM_ALERT_WINDOW` overlay, `USE_FULL_SCREEN_INTENT`, blank-label & launcher-less hidden APK audit).
- **Smart Care & CorpseFinder** — Classifies `.apk` / `.apks` / `.xapk` installers as *Already Installed*, *Outdated Version*, or *Standalone APK*, sweeps `.thumbnails`, `.tmp` / `.log` / `.bak` remnants & crash dumps, prunes empty folder subtrees, and cross-references `Android/media/<pkg>` & public folders against `PackageManager` to uncover uninstalled app corpses.
- **Perceptual Photo & Messaging Media Declutter** — Combines 3-stage exact `SHA-256` deduplication with on-device 64-bit perceptual **`dHash`** burst/similar photo clustering, 2D Laplacian blur detection, screenshot & screen-recording sweeps, and a **WhatsApp / Telegram / Signal Deep Media Cleaner** separating duplicate `Sent` copies and hidden `.Statuses` caches from personal received media.
- **Share-Clean EXIF Scrubber & Clipboard Link Sanitizer** — Strip GPS coordinates, camera serials, and EXIF/PNG/WebP metadata locally inside the app or directly from the Android **Share Sheet** (`ACTION_SEND`), plus sanitize `utm_*` / `fbclid` / `gclid` / `igshid` tracking tags from copied URLs.
- **Space Lens, Apps Manager & Trash Quarantine** — Drill-down hierarchical folder map of `/storage/emulated/0`, installed apps footprint manager, and `.ClearMyTrash` quarantine vault for instant 1-tap restore.

<table>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/space-lens.png" alt="ClearMyAndroid Space Lens storage map" width="100%">
      <sub><b>Space Lens</b> — Hierarchical `/storage/emulated/0` folder tree with proportional usage bars and breadcrumbs.</sub>
    </td>
    <td width="50%">
      <img src="docs/screenshots/apps-trash.png" alt="ClearMyAndroid Trash Quarantine & App Storage Manager" width="100%">
      <sub><b>Trash &amp; Apps</b> — 1-tap restore from `.ClearMyTrash` quarantine plus native app cache &amp; uninstall shortcuts.</sub>
    </td>
  </tr>
</table>

## Install

1. Download `ClearMyAndroid-<version>.apk` (or rolling [**Nightly**](https://github.com/ClearMyCraft/ClearMyAndroid/releases/tag/nightly)) from [**GitHub Releases**](https://github.com/ClearMyCraft/ClearMyAndroid/releases) and verify its digest against `SHA256SUMS.txt`.
2. Open the `.apk` on any Android 8.0–15+ phone (allow *Install unknown apps* if prompted).
3. Tap **Grant Access** (`All Files Access` on Android 11+) so Smart Care and CorpseFinder can inspect shared storage, or tap **DEMO** anytime to preview synthetic Pixel / Galaxy storage safely.

## Build from Source

Requires **JDK 17** and **Android SDK 36**:

```bash
git clone https://github.com/ClearMyCraft/ClearMyAndroid.git
cd ClearMyAndroid
./gradlew testDebugUnitTest assembleDebug assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

Launch straight into synthetic Demo Mode via `adb` (zero disk writes):

```bash
adb shell am start -n com.clearmycraft.clearmyandroid/.MainActivity --ez demo true
```

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for scanner boundaries, hashing stages, and Trash Quarantine safety invariants.

## Contributing & License

Contributions, CorpseFinder package signatures, translations, and bug reports are welcome — see [`CONTRIBUTING.md`](CONTRIBUTING.md).

Part of [**Clear My Craft**](https://clearmycraft.com) · Licensed under [**GPL-3.0-or-later**](LICENSE).
