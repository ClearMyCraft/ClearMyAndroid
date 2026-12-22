---
paths:
  - "app/src/**"
---

# Safety rules

The family-wide standard is [SAFETY.md](https://github.com/ClearMyCraft/.github/blob/main/SAFETY.md). This is how it applies on Android.

## Preselecting

An item may be selected before the person has looked at it only when Android or an app rebuilds it without them noticing.

- Never preselect leftovers of uninstalled apps, sent chat files, stickers, backups, blurry photos, screenshots, large videos or anything in `Documents`. A photo taken inside WhatsApp exists only in its `Sent` folder.
- Similar is not the same: preselect a similar photo only when it matches the best one and was taken within seconds of it.
- A file name or date proves little. The date of a `.trashed-` file is when the photo was taken; its expiry is in the name.
- No answer is not a "no". When Android returns no app list, or the app sees only part of the storage, offer nothing that depends on it.

## Removing

- Ask first, and say where the items go.
- Move files only through `TrashQuarantineManager`. A copy must be complete and recorded before the original goes.
- Check `ExclusionStore.protects` for anything offered or removed. `isExcluded` is only for walking through folders.
- Run every selection through `LastCopyGuard`.
- Uninstalling the app deletes its Trash. Say so wherever the Trash is explained.

## Compressing photos

Write the new file first, then move the original to the Trash. Keep rotation, date and location. Never write over another file, and never work on a copy while claiming to save space.

## Cache helper

It runs only in a session the person started, only in the app that shows App info, and ends by itself when it stalls. Never loosen `CacheLabelSafetyGuard`: a missed button is fine, a wrong one is not.

## Privacy

- No network permission, ever. No analytics, crash reporting or closed-source libraries. `ManifestPrivacyTest` checks the manifest.
- No backups: file names and website history stay on the phone.

## Demo mode

Demo mode must not read or change the phone. Every new action in `ClearMyViewModel` needs a demo branch.

Every rule above that a JVM test can check has one. Add one when you add a rule.
