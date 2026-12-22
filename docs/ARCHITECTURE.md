# ClearMyAndroid Architecture

ClearMyAndroid is a single-module native Kotlin 2 + Jetpack Compose Android application (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`) with a strict boundary between pure-JVM core engines and Android framework services.

## Package Layout

```text
com.clearmycraft.clearmyandroid
├── core/
│   ├── automation/   CacheLabelSafetyGuard, CacheAutomationCoordinator, PreviewScheduleStore
│   ├── demo/         Synthetic showcase dataset for zero-disk-write Demo Mode
│   ├── model/        Immutable domain models & "Why this is safe" default explanations
│   ├── platform/     Android PackageManager, UsageStats, StatFs, FileProvider & Settings intents
│   ├── privacy/      Lossless JPEG/PNG/WebP PrivacyScrubber, ClipboardSanitizer, MediaSqueezer
│   ├── safety/       TrashQuarantineManager (.ClearMyTrash), CleanupHistoryStore, ExclusionStore,
│   │                 LastCopyGuard
│   ├── scanner/      SmartCare, CorpseFinder, MediaDeclutter, MessagingCleaner, PerceptualHasher,
│   │                 SpaceLens, SystemStorageExplainer, StorageTrendStore, AppManager
│   ├── shield/       BrowserPushScanner, PushAuditStore, PushActionBridge, WebApkScanner,
│   │                 AdwareDetectiveScanner
│   └── util/         ByteFormatter and zero-dependency RFC-8259 MiniJson codec
├── localization/     AppLocalizer, AppStrings, LocaleStore & 6-language live state re-localization
├── service/          PushShieldService, ScanSchedulerJobService, CacheAutomationAccessibilityService
├── widget/           ClearMyAppWidgetProvider (dark-glass Home-Screen RemoteViews widget)
├── ui/               Material 3 #090A14 Aurora-Glass Compose UI & ClearMyViewModel
├── MainActivity.kt
└── ShareCleanActivity.kt
```

## Privacy & Safety Invariants

1. **Zero Network Capability**: `AndroidManifest.xml` omits `INTERNET`, `ACCESS_NETWORK_STATE`, and `ACCESS_WIFI_STATE`. The Linux/Android kernel denies socket creation at the UID level, and `ManifestPrivacyTest` enforces this on every CI run.
2. **Trash first**: The app asks, then moves files into `.ClearMyTrash/payloads/` and writes their original path to a JSON manifest. When a move has to be a copy, the original is deleted only after the copy is complete and recorded. A payload without a manifest entry is listed again as recovered. The Trash lives in the app's external files folder, which Android deletes on uninstall.
3. **Read-Only Background Scheduling**: `ScanSchedulerJobService` uses platform `JobScheduler` (zero Play Services) to compute reclaimable previews and low-storage alerts without ever deleting files unattended.
4. **Hard-Blocked Accessibility Guard**: `CacheAutomationAccessibilityService` immediately returns with `0%` CPU unless an explicit user-triggered session is active, and `CacheLabelSafetyGuard` rejects any label containing `data`, `storage`, `manage`, `uninstall`, `reset`, or `force`. A session ends after 20 seconds without progress.
5. **Nothing leaves the phone**: `allowBackup` is off and `data_extraction_rules.xml` leaves every folder out of cloud backups and phone-to-phone transfers.
6. **Defaults assume the worst**: Items that may hold the only copy of something are never preselected, `LastCopyGuard` keeps one copy of every duplicate, and an unanswered question to Android (no app list, no file access) means the item is not offered.
