# MobSFScan Triage — StrandHogg 2.0

**Status:** Source manifest now declares the same SDK levels as the Gradle configuration; latest MobSFScan must confirm that the finding is resolved.
**Scope:** ChatGPT Glass Android CI, PR #3.

## Original finding

The earlier MobSFScan report raised `android_task_hijacking2` with target SDK 26. The project originally omitted `<uses-sdk>` from the source manifest and relied on the Android Gradle Plugin DSL:

```kotlin
defaultConfig {
    minSdk = 24
    targetSdk = 37
}
```

The scanner's raw manifest parser read the missing `<uses-sdk>` element as a fallback target SDK of 26, even though the APK produced by AGP contained target SDK 37. The prior CI run confirmed the packaged APK reported `targetSdkVersion:'37'`.

## Current source and packaged checks

The main manifest now declares:

```xml
<uses-sdk
    android:minSdkVersion="24"
    android:targetSdkVersion="37" />
```

The module Gradle DSL remains authoritative for variants and must stay synchronized. PR CI now inspects the minified release APK using `aapt dump badging` and asserts both:

```text
sdkVersion:'24'
targetSdkVersion:'37'
```

## Disposition

- Do not suppress the MobSF rule.
- Do not change `launchMode=singleTop` to `singleInstance` solely to quiet a source scan; that would alter task/navigation behavior.
- The current PR's MobSFScan result is the acceptance evidence. Until that result completes, this is a remediation under verification—not a confirmed resolved finding.
- Keep the packaged APK SDK assertions to prevent drift between the source manifest and Gradle configuration.
- Re-evaluate the finding if the source scanner still reports target SDK 26, the APK assertion fails, or target SDK is lowered below 29.

This note does not claim the entire application has no security findings. Review every new scan finding and exported-component behavior independently.
