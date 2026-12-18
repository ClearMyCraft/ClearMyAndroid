## Summary

<!-- Briefly describe what this PR changes and why. Link related issues (e.g. "Closes #12"). -->

## Testing

- [ ] `./gradlew testDebugUnitTest assembleDebug` passes
- [ ] `ManifestPrivacyTest` passes (zero network permissions)
- [ ] Verified in demo mode or on an Android device running Android ___

## Screenshots

<!-- For UI changes, add before/after screenshots taken in demo mode. -->

## Safety Checklist

- [ ] Zero `INTERNET` or `ACCESS_NETWORK_STATE` permissions added
- [ ] Removals move through `.ClearMyTrash` Quarantine first, and ambiguous items default to unselected
- [ ] `CacheLabelSafetyGuard` protections remain intact
- [ ] `CHANGELOG.md` updated under **Unreleased** (if user-facing)
- [ ] I agree to license my contribution under GPL-3.0-or-later
