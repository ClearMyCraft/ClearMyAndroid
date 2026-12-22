<div align="center">

<a href="https://clearmycraft.com/clearmyandroid">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/brand/banners/clearmyandroid-hero-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/brand/banners/clearmyandroid-hero-light.png">
    <img alt="ClearMyAndroid — Free, open-source Android cleaner, scam push shield & Space Lens" src="docs/brand/banners/clearmyandroid-hero-dark.png" width="100%">
  </picture>
</a>

<p>
  <a href="https://github.com/ClearMyCraft/ClearMyAndroid/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/ClearMyCraft/ClearMyAndroid/actions/workflows/ci.yml/badge.svg?style=flat-square"></a>
  <a href="https://github.com/ClearMyCraft/ClearMyAndroid/releases"><img alt="Release" src="https://img.shields.io/github/v/release/ClearMyCraft/ClearMyAndroid?include_prereleases&sort=semver&style=flat-square&color=7c5cff"></a>
  <img alt="Kotlin 2 · Android 8.0–16" src="https://img.shields.io/badge/Kotlin%202-Android%208.0--16-7F52FF?style=flat-square&logo=kotlin&logoColor=white">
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

**ClearMyAndroid** is a free, open-source Android storage cleaner, scam push-notification & pop-up shield, photo declutterer, and Space Lens drive map written natively in Kotlin and Jetpack Compose (~1.7 MB APK for Android 8.0–16).

- **Provably offline** — Declares zero `INTERNET` or network permissions (checked automatically on every CI build). It literally cannot phone home, show ads, or upload data.
- **Nothing hidden** — Every item shows its path and why it is listed, and the app asks before it moves anything.
- **Trash first** — Cleaned files and the originals of compressed photos move to the app's own Trash, where one tap restores them. Uninstalling the app deletes that Trash, so restore what you want to keep first.
- **6 languages** — Switch live between English, Spanish, German, French, Japanese, and Simplified Chinese.

<table>
  <tr>
    <td width="25%">
      <img src="docs/screenshots/smart-care.png" alt="ClearMyAndroid Care tab" width="100%">
      <sub><b>Care</b> — Orphaned APKs, uninstalled app leftovers, and safety reasons.</sub>
    </td>
    <td width="25%">
      <img src="docs/screenshots/shield.png" alt="ClearMyAndroid Shield tab" width="100%">
      <sub><b>Shield</b> — Browser scareware push silencer, pop-up detective, and EXIF scrubber.</sub>
    </td>
    <td width="25%">
      <img src="docs/screenshots/declutter.png" alt="ClearMyAndroid Declutter tab" width="100%">
      <sub><b>Declutter</b> — Duplicate &amp; burst photos, messaging cleanup, and Media Squeezer.</sub>
    </td>
    <td width="25%">
      <img src="docs/screenshots/space-lens.png" alt="ClearMyAndroid Space Lens tab" width="100%">
      <sub><b>Space Lens</b> — Folder map, "Other" storage explainer, and growth trends.</sub>
    </td>
  </tr>
</table>

## What It Does

- **Care & CorpseFinder** — Finds leftover installer APKs, orphaned folders from uninstalled apps, thumbnail caches, logs, and empty directory trees.
- **Scam Push & Pop-Up Shield** — Identifies which website is sending fake-virus browser push notifications (across Chrome, Samsung Internet, Edge, Brave, Firefox, and more), gives 1-tap unsubscribe or mute actions, spots sneaky fake-app WebAPKs, and helps unmask mystery full-screen pop-up adware.
- **Photo, Messaging & Media Declutter** — Finds exact duplicates, similar burst photos (keeping the sharpest shot unselected), and blurry photos; lists files you sent in WhatsApp or Telegram and expired status stories, and leaves received photos alone; and compresses large photos while keeping the original in the Trash.
- **Privacy EXIF & Link Cleaner** — Strips GPS location and camera metadata from photos in-app or via Android's Share menu (*"Share Clean (Strip EXIF)"*), and cleans tracking parameters from copied links.
- **Space Lens & "Other" Explainer** — Visual storage tree for internal storage, plain-English breakdown of Android's "Other / System" bucket, detection of stuck expired `.trashed` files, and "What Grew Since Last Scan" deltas.
- **Unused Apps, Optional Cache Helper & Widget** — Highlights apps unused for 60+ days, offers an opt-in Accessibility cache helper guarded against touching "Clear data" across all 6 languages, plus optional read-only scheduled preview alerts, a home-screen widget, and Cleanup History export.

## Install

1. Download the latest `ClearMyAndroid-<version>.apk` (or rolling [**Nightly**](https://github.com/ClearMyCraft/ClearMyAndroid/releases/tag/nightly)) from [**GitHub Releases**](https://github.com/ClearMyCraft/ClearMyAndroid/releases).
2. *(Optional)* Verify the download against `SHA256SUMS.txt`.
3. Open the `.apk` on your Android device to install (enable "Install unknown apps" for your browser or file manager if prompted).

## Build from Source

Requires **JDK 17** and **Android SDK 36**:

```bash
git clone https://github.com/ClearMyCraft/ClearMyAndroid.git
cd ClearMyAndroid
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To launch straight into synthetic Demo Mode (no real disk writes):

```bash
adb shell am start -n com.clearmycraft.clearmyandroid.debug/com.clearmycraft.clearmyandroid.MainActivity --ez demo true
```

Signed release builds (`assembleRelease`, `bundleRelease`) require your own keystore: copy [`keystore.properties.example`](keystore.properties.example) to `keystore.properties` (gitignored) or set the `ANDROID_KEYSTORE_*` / `ANDROID_KEY_*` environment variables. Without them, release builds fail rather than falling back to a shared key.

## Documentation & Community

- [Architecture & privacy invariants](docs/ARCHITECTURE.md)
- [Contributing](CONTRIBUTING.md) · [Issues](https://github.com/ClearMyCraft/ClearMyAndroid/issues)
- **Clear My Craft family:** [Mac](https://github.com/ClearMyCraft/ClearMyMac) · [Windows](https://github.com/ClearMyCraft/ClearMyWindows) · [iPhone](https://github.com/ClearMyCraft/ClearMyiPhone) · [Android](https://github.com/ClearMyCraft/ClearMyAndroid) · [clearmycraft.com](https://clearmycraft.com)

Licensed under [**GPL-3.0-or-later**](LICENSE).
