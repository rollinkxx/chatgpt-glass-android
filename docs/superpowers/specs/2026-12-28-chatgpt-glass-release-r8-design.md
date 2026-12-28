# ChatGPT Glass — Release, Signing, and R8 Design

**Status:** Approved for implementation by the project owner on 2026-12-28
**Base:** `feat/android-webview-shell`
**Product:** Independent Android shell for chatgpt.com

## Intent

Prepare a reproducible, minimized, signed Android release without placing signing credentials in source control. Keep debug builds suitable for CI and device diagnostics while applying R8 code/resource optimization to release builds.

## Goals

- Enable R8 shrinking, obfuscation, and optimization for the release variant.
- Enable resource shrinking together with code optimization.
- Build the minified release variant in CI so regressions are caught before publication.
- Keep generated mapping files as release diagnostics and upload them with the release.
- Sign releases only from a dedicated tag-triggered workflow using repository Actions Secrets.
- Verify the APK signature before creating a GitHub Release.
- Never commit the keystore, passwords, signing configuration values, or signing material.

## Non-goals

- No Play Store publication or Play App Signing enrollment.
- No signing-key generation or export from a shared/ephemeral CI runner.
- No R8 keep-all rules or broad package keep rules.
- No signing secrets passed to pull-request test jobs.

## Approaches considered

1. **AGP 9.5 R8 optimization DSL + tag-only signing workflow — selected.** It uses the current AGP release-optimization API, tests the minified release variant in CI, and only exposes signing secrets in a dedicated publication workflow. This offers the best separation between ordinary CI and release credentials.
2. **Legacy `isMinifyEnabled` / `isShrinkResources` DSL.** It remains compatible but is the older configuration style; the project already uses AGP 9.5.3, so the current optimization DSL is preferred.
3. **Generate a fresh key on each CI run or commit a keystore.** Rejected because key loss breaks future in-place updates and committing or exposing the key compromises app identity.

## Design decisions

- AGP remains pinned at 9.5.3 and Gradle wrapper remains pinned at 9.6.0.
- The release variant uses the AGP 9.3+ `optimization { enable = true }` DSL. This enables R8 code and resource optimization.
- Use only narrowly scoped keep rules if an actual R8 warning or runtime test demonstrates a reflection/JNI requirement. No broad rules are added preemptively.
- Preserve the R8 mapping file as a CI/release artifact for de-obfuscating crash traces.
- The release workflow expects these repository Actions Secrets:
  - `ANDROID_KEYSTORE_BASE64`
  - `ANDROID_KEYSTORE_PASSWORD`
  - `ANDROID_KEY_ALIAS`
  - `ANDROID_KEY_PASSWORD`
- The workflow decodes the keystore into the runner temporary directory, runs the minified release build, verifies the resulting APK with Android's `apksigner`, and creates a GitHub Release for `v*` tags.
- The unsigned minified release build can run in ordinary PR CI without release secrets. A signed release cannot be produced until the owner configures the signing secrets.

## Acceptance criteria

1. `:app:assembleRelease` succeeds with R8 and resource shrinking enabled.
2. Debug build configuration remains unminified for diagnosability.
3. Release APK contains the optimized manifest/resources and R8 mapping output is produced.
4. CI runs debug tests and builds the minified release variant.
5. Tag release workflow fails closed when any signing secret is missing.
6. Tag release workflow verifies APK signature before publishing.
7. No signing secret or keystore is committed or printed to logs.
8. Documentation explains safe signing-key creation and secret configuration.
