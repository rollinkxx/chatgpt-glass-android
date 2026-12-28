# MobSFScan Triage — StrandHogg 2.0

**Status:** The source-manifest workaround was removed because Android Gradle Plugin 9 rejects SDK version declarations in the main manifest. The scanner finding remains under verification until a fresh scan and packaged-APK evidence are reviewed.
**Scope:** ChatGPT Glass Android CI, PR #3.

## Original finding

The earlier MobSFScan report raised `android_task_hijacking2` with target SDK 26. The project configures SDK levels in the Android Gradle Plugin DSL:

```kotlin
defaultConfig {
    minSdk = 24
    targetSdk = 37
}
```

The source manifest intentionally does not contain a `<uses-sdk>` element. Android Gradle Plugin 9 rejects `<uses-sdk android:minSdkVersion>` and `<uses-sdk android:targetSdkVersion>` in the main source manifest; those values must be configured through the Gradle DSL. The scanner's raw source-manifest parser previously treated the missing element as a fallback target SDK of 26, even though AGP packages the configured target SDK into the APK.

## Authoritative verification

The Android Gradle Plugin `defaultConfig` is authoritative for build variants. CI verifies the actual optimized release APK using `aapt dump badging` and asserts:

```text
sdkVersion:'24'
targetSdkVersion:'37'
```

The signed-release workflow repeats these assertions against the APK that will be published. This avoids relying on a source-manifest parser that cannot resolve Gradle variant configuration.

## Disposition

- Do not add `<uses-sdk>` to the source manifest; AGP 9 rejects it and the Android build fails before packaging.
- Do not suppress the MobSF rule automatically. Review the exact finding and its evidence after the next scan.
- Do not change `launchMode=singleTop` to `singleInstance` solely to quiet a scanner fallback; that would alter task/navigation behavior.
- If MobSFScan still reports target SDK 26 while the built APK reports 37, document it as a source-parser limitation and attach the APK metadata evidence for manual triage. Do not claim the finding is resolved solely from the source scan.
- Keep the packaged SDK assertions to detect drift between Gradle configuration and the APK.
- This note does not claim the entire application has no security findings. Review every new scan finding and exported-component behavior independently.
