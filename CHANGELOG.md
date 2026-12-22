# Changelog

All notable changes to **ClearMyAndroid** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.4.0] - 2026-12-22

### Added
- The app asks before it moves items to the Trash and before it deletes a single Trash item for good.
- The buttons that stop a website's notifications are now recognized in all six languages, not only English.

### Changed
- **Uninstalling the app deletes its Trash.** The Trash tab now says so, and Android asks before it removes the data.
- Leftover folders of uninstalled apps, sent chat files, stickers and GIFs, and backup files (`.bak`, `.old`) are no longer selected for you: they can hold the only copy of something.
- Similar photos are selected only when they were taken within ten seconds of the sharpest one.
- Sizes that Android does not reveal, such as private app caches, are now marked as estimates.
- Android backups are off, so the Trash, file names and website history stay on the phone.

### Fixed
- Portrait photos no longer end up lying on their side after compression, and they keep their date, camera and location.
- Compressing a photo from the photo picker compressed a copy and left the original in place. It now works on the original or says that it cannot reach it.
- A photo you deleted recently could be treated as long expired and moved out of Android's own trash.
- Without access to all files, folders with documents could look empty and be offered for removal.
- If you select a large video whose duplicates are selected too, one copy now always stays.
- An excluded folder inside a larger item now protects that item.
- Trash items are listed again if their index is damaged, and very long file names can be moved to the Trash.
- The cache helper stops after 20 seconds without progress and presses only controls whose whole text says "Clear cache".
- Demo mode no longer changes your saved exclusions or compresses real photos.

## [0.3.0] - 2026-12-18

### Added
- **Accessibility pass (TalkBack & Remove animations)** — Added tab, radio-button, and single-target switch semantics across Vault, Shield, Space Lens, and cleanup cards, announced the scan orb as a button, and paused the halo animation when *Remove animations* is enabled.

### Changed
- **Targets Android 16 (API 36)** to meet Google Play requirements for new apps and updates.

## [0.2.2] - 2026-12-18

### Security
- **Removed the public fallback signing key.** Versions 0.1.0 to 0.2.1 and the nightly builds were signed with a keystore whose password was published in this repository, so anyone could sign an APK that Android would accept as an update. Releases are now signed only with a private key held in repository secrets, and a release build without one fails. Because the key changed, Android cannot install this release over 0.2.1 or older: uninstall the old version first. Uninstalling also deletes the app's Trash, so restore anything you want to keep and export Cleanup History before you do.

### Changed
- Rewrote `README.md` and `CONTRIBUTING.md` for clarity and readability.
- Added GitHub issue templates, pull request template, release-notes categories, and Dependabot configuration.

## [0.2.1] - 2026-12-13

### Added
- **100% Whole-App Dynamic Localization (`AppStrings`, `CleanupItemSpec`)**: Expanded all 6 offline language tables (`values`, `values-es`, `values-de`, `values-fr`, `values-ja`, `values-zh-rCN`) to 480+ parity-verified keys covering every scanner badge, subtitle, `"Why safe"` explanation, `SystemStorageExplainer` bucket and `.trashed-*` bug alert, `AdwareDetectiveScanner` risk reason, `BrowserPushScanner` / `WebApkScanner` heuristic reason, `ShareCleanActivity` toast/chooser, EXIF field label, scheduled notification, plain-text `.txt` cleanup history export, and instant zero-rescan `ClearMyViewModel` re-localization on language switch.

## [0.2.0] - 2026-12-12

### Added
- **6-Language Native Android Localization & Live In-App Switcher (`AppLocalizer`, `LocaleStore`, `locales_config.xml`)**: Complete idiomatic resource sets for English (`values`), Español (`values-es`), Deutsch (`values-de`), Français (`values-fr`), 日本語 (`values-ja`), and 简体中文 (`values-zh-rCN`), Android 13+ Per-App Language Preferences (`android:localeConfig="@xml/locales_config"`), instant zero-restart Jetpack Compose language switching across Android 8–16, localized Home-Screen AppWidget text, and 6-language allow/deny `CacheLabelSafetyGuard` protection.
- **Scam Push & Pop-Up Shield (`PushShieldService`, `BrowserPushScanner`, `WebApkScanner`, `AdwareDetectiveScanner`)**: Local browser web-push origin extraction (`web:` channels, `p#`/`n#` tags, subText), offline scareware & captcha-trap heuristic scoring, auto-silence toggle, 1-tap native browser Unsubscribe & Channel Kill-Switch, sneaky `WebAPK` / fake PWA scanner, and 30-minute foreground mystery pop-up timeline + blank-label / hidden-launcher / `SYSTEM_ALERT_WINDOW` adware audit.
- **Messaging Media Deep Cleaner (`MessagingCleanerScanner`)**: Separates WhatsApp, WhatsApp Business, Telegram, and Signal `Sent` copies, hidden `.Statuses` caches, stickers/GIFs, voice notes, and large chat videos while leaving received personal photos untouched.
- **Perceptual Photo Declutter & Reversible Media Squeezer (`PerceptualHasher`, `MediaSqueezer`)**: 64-bit `dHash` burst photo clustering keeping the sharpest shot, 2D Laplacian variance blur detection, screen recording categorization, and reversible 80% lossy photo compression backed up to `.ClearMyTrash`.
- **Lossless EXIF / GPS Scrubber & Clipboard Sanitizer (`PrivacyScrubber`, `ClipboardSanitizer`, `ShareCleanActivity`)**: Strips EXIF, GPS, XMP, and IPTC metadata losslessly from JPEG/PNG/WebP containers in-app or via Android's `ACTION_SEND` Share Sheet (*"Share Clean (Strip EXIF)"*), plus 1-tap tracking parameter removal (`utm_*`, `fbclid`, `gclid`, `igshid`, `si`).
- **`"Other / System"` Storage Explainer, Bug Detector & Trends (`SystemStorageExplainer`, `StorageTrendStore`)**: Plain-language breakdown of unmapped phone storage, lingering 30+ day `.trashed-*` MediaStore orphan detector, and *"What Grew Since Last Scan"* folder growth deltas.
- **Scheduled Read-Only Preview Scans, Home-Screen Widget, History & Unused Apps**: Pure platform `JobScheduler` Daily/Weekly read-only preview alerts with configurable low-storage thresholds (`5 GB` / `10 GB` / `20 GB`), `ClearMyAppWidgetProvider` dark-glass widget, `CleanupHistoryStore` with 1-tap session restore and `.txt` log export, *"Why this is safe"* item explanations, 60+ day unused app finder, and opt-in experimental Accessibility cache clearing guarded by `CacheLabelSafetyGuard` + `moe.shizuku.privileged.api` detection.

## [0.1.0] - 2026-12-12

### Added
- Initial open-source release with zero `android.permission.INTERNET`, Smart Care, CorpseFinder, 3-stage SHA-256 duplicate finder, Space Lens, App Storage Manager, `.ClearMyTrash` quarantine, Exclusions, and Demo Mode.
