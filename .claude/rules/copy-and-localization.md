---
paths:
  - "app/src/main/res/values*/**"
  - "app/src/main/java/com/clearmycraft/clearmyandroid/localization/**"
  - "app/src/main/java/com/clearmycraft/clearmyandroid/ui/**"
  - "app/src/main/java/com/clearmycraft/clearmyandroid/core/demo/**"
  - "README.md"
---

# Text and localization

- Every visible string is in `res/values/strings.xml` and its five translations: `es`, `de`, `fr`, `ja`, `zh-rCN`. Strings read through `AppStrings` also need their English text in `DEFAULT_ENGLISH_MAP`, which the JVM tests use. A test compares keys and placeholders.
- Write what happens to the person's things, in plain words. "Leftovers of an app you removed" beats "verified corpse"; "moved to the Trash" beats "quarantined".
- Moving files to the Trash does not free space until it is emptied, so say "moved".
- Say when a number is an estimate.
- Alarm is not a feature. Call a website a scam only for a reason the app can show.
- Buttons name the action ("Move to Trash"), never "OK".
- Mark machine-written translations in the pull request so a native speaker can check them.
- Give icon-only buttons a `contentDescription`, keep touch targets at 48 dp, and respect "Remove animations".
