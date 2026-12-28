# ChatGPT Glass Release and R8 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Build and publish minimized, resource-shrunk, cryptographically verified APK releases without exposing signing material.

**Architecture:** AGP's release optimization DSL enables R8. A separate tag-only workflow receives the release keystore from Actions Secrets, builds the signed APK, checks its signature, and publishes the APK plus mapping file.

**Tech Stack:** AGP 9.5.3, Gradle 9.6.0, JDK 21, R8, GitHub Actions, Android SDK Build Tools.

**Spec:** `docs/superpowers/specs/2026-12-28-chatgpt-glass-release-r8-design.md`

## Global Constraints

- Do not change AGP 9.5.3, Gradle 9.6.0, minSdk 24, or targetSdk 37.
- Do not put keystores or passwords in Git.
- Do not pass signing secrets to pull-request workflows.
- Do not add blanket keep rules.
- Keep debug builds unminified.

## Review Focus

- Missing signing secrets must fail closed before any release publication.
- A release must not be uploaded unless `apksigner verify` succeeds.
- R8 mapping output must be retained for the exact release commit.
- A missing or invalid keystore path must fail the workflow without printing secrets.
- The release optimization DSL must match the pinned AGP version.

---

### Task 1: Configure R8 for the release variant

**Files:**
- Modify: `app/build.gradle.kts`
- Create: `app/proguard-rules.pro` only if a narrow app-specific rule is required
- Modify: `.github/workflows/android-ci.yml`

**Interfaces:**
- `:app:assembleRelease` builds a minified, resource-shrunk release APK.
- Debug remains non-minified.
- CI builds both debug and release variants.

- [ ] Verify release-variant DSL for AGP 9.5.3 against official Android docs.
- [ ] Configure release optimization and minimal/narrow keep rules only when justified.
- [ ] Add `:app:assembleRelease` to the diagnostic CI build tasks.
- [ ] Run the full existing unit, lint, and instrumented suite plus the optimized release build.
- [ ] Record APK sizes and R8 mapping artifact location.

### Task 2: Add tag-only release signing and publishing

**Files:**
- Create: `.github/workflows/release.yml`
- Create: `docs/release-signing.md`
- Modify: `README.md`

**Interfaces:**
- Expected secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
- Workflow triggers on tags `v*`; it creates a GitHub Release only after signature verification.

- [ ] Validate required secrets without printing their values.
- [ ] Decode keystore only under runner temporary storage with restrictive permissions.
- [ ] Build the R8 optimized release variant using environment-based signing config.
- [ ] Verify package signature and extract certificate fingerprint.
- [ ] Publish the signed APK and matching R8 mapping file.
- [ ] Document Android/Termux key creation, base64 encoding, secret configuration, key backup, and signing-key rotation warning.

### Task 3: Final verification

- [ ] Run debug CI tests and optimized release build.
- [ ] Confirm signed workflow is syntactically valid and fails closed when secrets are not configured.
- [ ] Confirm no secret values or keystore files exist in the repository diff.
- [ ] Report release signing as prepared, not complete, until the owner configures the secrets and a signed tag build passes.
