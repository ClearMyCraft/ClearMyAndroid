<div align="center">

<a href="https://clearmycraft.com/clearmyandroid">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/brand/banners/clearmyandroid-hero-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/brand/banners/clearmyandroid-hero-light.png">
    <img alt="ClearMyAndroid — Free, open-source native Android phone cleaner, Scam Push Shield & Space Lens in Kotlin 2 & Jetpack Compose" src="docs/brand/banners/clearmyandroid-hero-dark.png" width="100%">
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

**ClearMyAndroid** is a free, open-source native Android phone cleaner, scam web-push & pop-up adware shield, perceptual photo declutterer, and Space Lens storage analyzer written in **Kotlin 2** and **Jetpack Compose** (~1.7 MB signed release APK for Android 8.0–15+).

It declares **zero `android.permission.INTERNET` permission** — enforced automatically by `ManifestPrivacyTest` on every CI build — so it cannot phone home, serve ads, or upload file metadata. Cleaned items move into a local **Trash Quarantine** (`.ClearMyTrash`) first with clear *"Why this is safe"* explanations and 1-tap restore.

<table>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/smart-care.png" alt="ClearMyAndroid Smart Care & CorpseFinder" width="100%">
      <sub><b>Care &amp; CorpseFinder</b> — Orphaned APKs, uninstalled app corpses, expired <code>.trashed</code> orphans &amp; safety reasons.</sub>
    </td>
    <td width="50%">
      <img src="docs/screenshots/shield.png" alt="ClearMyAndroid Scam Push & Pop-Up Shield" width="100%">
      <sub><b>Scam Push &amp; Pop-Up Shield</b> — Browser scareware push silencer, WebAPK scanner, pop-up timeline &amp; EXIF/URL privacy lab.</sub>
    </td>
  </tr>
</table>

## What's Inside

- **Provable Zero-Telemetry Privacy** — Zero `INTERNET` or `ACCESS_NETWORK_STATE` in `AndroidManifest.xml`, zero proprietary SDKs, and `dependenciesInfo` disabled for F-Droid & reproducible sideloading.
- **Scam Push & Pop-Up Shield** — Parses browser web-push notifications (`Chrome`, `Samsung Internet`, `Edge`, `Brave`, `Firefox`, `Opera`, `Vivaldi`, `DuckDuckGo`, `Kiwi`) to extract exact website origins, auto-silence fake-virus scareware, invoke 1-tap browser **Unsubscribe** or **Channel Kill-Switch**, remove sneaky `WebAPK` / fake PWA wrappers, and unmask mystery pop-up adware via a 30-minute foreground timeline + blank-label / hidden-icon / `SYSTEM_ALERT_WINDOW` audit.
- **Smart Care & CorpseFinder** — Classifies `.apk` / `.apks` / `.xapk` installers, cross-references `Android/media/<pkg>` and vendor directories against installed packages, sweeps `.thumbnails` and logs, and prunes bottom-up empty directory trees.
- **Perceptual Photo, Messaging & Media Squeezer Declutter** — 3-stage exact SHA-256 duplicates, 64-bit `dHash` burst clustering (preserving the sharpest shot), 2D Laplacian blur detector, deep WhatsApp / Telegram cleaner isolating `Sent` duplicates and hidden `.Statuses` without touching received personal photos, and reversible 80% **Media Squeezer** backed up to `.ClearMyTrash`.
- **Privacy EXIF Scrubber & Clipboard Sanitizer** — Losslessly strips GPS coordinates, camera serials, EXIF, XMP, and IPTC chunks from JPEG/PNG/WebP in-app or via Android's Share Sheet (*"Share Clean (Strip EXIF)"*), plus 1-tap URL tracker stripping (`utm_*`, `fbclid`, `gclid`, `igshid`, `si`).
- **Space Lens, `"Other"` Explainer & Growth Trends** — Proportional `/storage/emulated/0` tree with breadcrumbs, plain-language `"Other / System"` breakdown, Android `.trashed-*` MediaStore expiry bug detector, and *"What Grew Since Last Scan"* deltas.
- **Unused Apps (60+ Days), Opt-In Cache Helper, Schedule & Widget** — Surfaces apps unused 60+ days for Android 15 archiving or uninstall, opt-in experimental `Clear cache` helper protected by 6-language `CacheLabelSafetyGuard` (plus `moe.shizuku.privileged.api` detection), Daily/Weekly read-only `JobScheduler` preview alerts, Home-Screen AppWidget, and Cleanup History with `.txt` log export.
- **6-Language Native Offline Localization & Live Switcher** — Complete native Android resource translations for **English** (`en`), **Español** (`es`), **Deutsch** (`de`), **Français** (`fr`), **日本語** (`ja`), and **简体中文** (`zh-rCN`), wired with Android 13+ Per-App Language Preferences (`locales_config.xml`) and an instant zero-restart Jetpack Compose Language Switcher (`AppLocalizer` + `LocaleStore`).

<table>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/declutter.png" alt="ClearMyAndroid Declutter & Media Squeezer" width="100%">
      <sub><b>Declutter</b> — SHA-256 duplicates, 64-bit <code>dHash</code> bursts, WhatsApp <code>Sent</code>/<code>.Statuses</code> &amp; reversible Media Squeezer.</sub>
    </td>
    <td width="50%">
      <img src="docs/screenshots/space-lens.png" alt="ClearMyAndroid Space Lens & Other Storage Explainer" width="100%">
      <sub><b>Space Lens</b> — Folder tree, plain-language <i>"Other &amp; System"</i> explainer, bug detector &amp; growth trends.</sub>
    </td>
  </tr>
</table>

## Install & Build from Source

Download `ClearMyAndroid-<version>.apk` from [**GitHub Releases**](https://github.com/ClearMyCraft/ClearMyAndroid/releases) (verify against `SHA256SUMS.txt`), or build locally with **JDK 17** and **Android SDK 36**:

```bash
git clone https://github.com/ClearMyCraft/ClearMyAndroid.git
cd ClearMyAndroid
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
# Optional: launch straight into synthetic Demo Mode (zero disk writes)
adb shell am start -n com.clearmycraft.clearmyandroid.debug/com.clearmycraft.clearmyandroid.MainActivity --ez demo true
```

Signed release builds (`assembleRelease`, `bundleRelease`) need your own keystore: copy [`keystore.properties.example`](keystore.properties.example) to `keystore.properties` (gitignored) or set the `ANDROID_KEYSTORE_*` / `ANDROID_KEY_*` environment variables. Without them the release build stops with an error; it never falls back to a shared key.

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) and [`CONTRIBUTING.md`](CONTRIBUTING.md) · Part of [**Clear My Craft**](https://clearmycraft.com) · Licensed under [**GPL-3.0-or-later**](LICENSE).
