# MobSFScan Triage — StrandHogg 2.0

**Status:** Source-scan false-positive candidate; verified against the packaged APK metadata.
**Scope:** ChatGPT Glass Android CI, PR #2.

## Observed finding

MobSFScan reports `android_task_hijacking2` on `app/src/main/AndroidManifest.xml`, severity 9.0, and describes the app as having target SDK 26. The source manifest does not declare a `<uses-sdk>` element because the Android Gradle Plugin project uses the module DSL as the source of truth:

```kotlin
defaultConfig {
    minSdk = 24
    targetSdk = 37
}
```

The scanner's manifest parser reads targetSdkVersion from the raw `<uses-sdk>` element. When it is absent, it falls back to 26. Its task-hijacking rule then evaluates the exported launcher activity against that fallback value.

## Verification against the actual build

The Android CI diagnostic job runs:

```bash
aapt dump badging app/build/outputs/apk/debug/app-debug.apk
```

It asserts that the packaged APK reports:

```text
targetSdkVersion:'37'
```

In CI run 52226483500 for PR #2 head `ac223cc355d43f9fb23b363cc4c6d0275768937b`, the packaged APK metadata check passed and the MobSFScan report still reported target SDK 26 on the raw source manifest. This demonstrates the scanner/parser discrepancy rather than an effective APK target SDK of 26.

## Disposition

- Do not suppress the MobSF rule.
- Do not change `launchMode=singleTop` to `singleInstance` merely to silence the source scan. That would change task and navigation behavior without addressing the underlying metadata discrepancy.
- Keep the CI assertion against the packaged APK's effective target SDK.
- Re-evaluate the finding if the APK metadata assertion ever fails, if the target SDK is lowered below 29, or if the scanner begins analyzing the merged/packaged manifest.

This note is a documented triage, not a claim that the entire application has no security findings. Continue reviewing all other scan findings and the runtime behavior of exported components.
