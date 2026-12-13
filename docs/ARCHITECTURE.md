# ClearMyAndroid Architecture

ClearMyAndroid is a single-module native Kotlin 2 + Jetpack Compose Android application (`minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`) with a strict boundary between pure-JVM core engines and Android framework services.

## Package Layout

```text
com.clearmycraft.clearmyandroid
├── core/
│   ├── automation/   CacheLabelSafetyGuard, CacheAutomationCoordinator, PreviewScheduleStore
│   ├── demo/         Synthetic showcase dataset for zero-disk-write Demo Mode
│   ├── model/        Immutable domain models & "Why this is safe" default explanations
│   ├── platform/     Android PackageManager, UsageStats, StatFs, FileProvider & Settings intents
│   ├── privacy/      Lossless JPEG/PNG/WebP PrivacyScrubber, ClipboardSanitizer, MediaSqueezer
│   ├── safety/       TrashQuarantineManager (.ClearMyTrash), CleanupHistoryStore, ExclusionStore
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
2. **Trash-First & Reversible Operations**: File removals and `MediaSqueezer` photo compressions move untouched originals into `.ClearMyTrash/payloads/` with a JSON path manifest first, enabling 1-tap restore from both Trash and Cleanup History.
3. **Read-Only Background Scheduling**: `ScanSchedulerJobService` uses platform `JobScheduler` (zero Play Services) to compute reclaimable previews and low-storage alerts without ever deleting files unattended.
4. **Hard-Blocked Accessibility Guard**: `CacheAutomationAccessibilityService` immediately returns with `0%` CPU unless an explicit user-triggered session is active, and `CacheLabelSafetyGuard` hard-rejects any label containing `data`, `storage`, `manage`, `uninstall`, `reset`, or `force`.
