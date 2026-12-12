# Changelog

All notable changes to **ClearMyAndroid** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0] - 2026-12-12

### Added
- **Zero-Telemetry Privacy Guarantee**: Zero `android.permission.INTERNET` or `ACCESS_NETWORK_STATE` permissions in `AndroidManifest.xml`, enforced automatically by `ManifestPrivacyTest`, with Google Play `dependenciesInfo` metadata disabled for F-Droid compatibility.
- **Smart Care Engine (`SmartCareScanner`)**: Orphaned `.apk` / `.apks` / `.xapk` installer classification (*Already Installed*, *Outdated Version*, *Standalone APK*), `.thumbnails` and `.tmp`/`.log`/`.bak`/crash-dump detection, and bottom-up cascading empty directory pruning.
- **CorpseFinder (`CorpseScanner`)**: Cross-references `Android/media/<pkg>`, `Download/<App>`, `Pictures/<App>`, `Movies/<App>`, and vendor directories against installed packages and a strict system allowlist.
- **3-Stage Exact Duplicate & Media Declutter (`MediaDeclutterScanner`)**: Exact byte size → 16 KB head+tail partial SHA-256 → full SHA-256 deduplication preserving the oldest original unchecked by default, plus `100 MB+` videos, aged screenshots, and WhatsApp / Telegram media clutter.
- **Space Lens & Apps Manager (`SpaceLensScanner`, `AppManagerScanner`)**: Proportional hierarchical folder tree of `/storage/emulated/0` with breadcrumb drill-down, plus user app sizing with 1-tap system App Info / Clear Cache and Uninstall intents.
- **Trash-First Quarantine & Exclusions (`TrashQuarantineManager`, `ExclusionStore`)**: Local `.ClearMyTrash` payload vault with JSON manifest for 1-tap restore, collision-safe recovery, permanent empty, and persistent path/package exclusions.
- **Synthetic Demo Mode (`DemoRepository`)**: Instant UI toggle and `--ez demo true` launch extra with realistic Pixel / Galaxy sample storage.
- **Aurora-Glass Jetpack Compose UI**: Material 3 dark obsidian `#090A14` canvas, section-tinted ambient aurora glow, translucent glass cards, glowing Scan orb with progress ring, and 5-tab navigation.
