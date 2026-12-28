# ChatGPT Glass v1.1 Native Utility Features Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ship a signed v1.1.0 APK with privacy-safe native event history, verifiable diagnostics, and optional screen protection.

**Architecture:** Add a small local activity-history store and a pure diagnostic-report formatter; connect them to existing WebView callbacks and native app actions. Keep the current single-WebView, three-tab architecture and use Android platform APIs only.

**Tech Stack:** Kotlin, Android Views/XML, SharedPreferences, ConnectivityManager, NetworkCapabilities, WebView callbacks, AndroidJUnit4, JUnit.

**Spec:** `docs/superpowers/specs/2026-12-28-chatgpt-glass-v1.1-activity-diagnostics-design.md`

## Global Constraints

- Min SDK 24; compile/target SDK 37.
- Preserve the existing ChatGPT website session and one long-lived WebView.
- Do not read/inject ChatGPT DOM or store conversation contents, page URLs, filenames, cookies, tokens, or request headers.
- Do not add external dependencies, backend services, telemetry, or API keys.
- Do not weaken current HTTPS/TLS, WebView, upload, download, or CI checks.

## Review Focus

- Malformed history rows: codec must reject malformed data and the repository must skip corrupt rows without crashing.
- Event retention: storage remains bounded to 100 records after repeated events and timestamp collisions.
- Sensitive data: neither user content nor URLs/filenames/request credentials are accepted by event APIs.
- Android connectivity ambiguity: distinguish validated, unvalidated, disconnected, and unknown rather than calling any connected network “working internet”.
- Lifecycle consistency: screen privacy flag remains correct after resume, destination changes, and preference changes.

---

### Task 1: Local activity history

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/activity/ActivityHistory.kt`
- Create: `app/src/test/kotlin/com/rollinkxx/chatgptglass/activity/ActivityHistoryCodecTest.kt`
- Create: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/activity/ActivityHistoryRepositoryTest.kt`

**Interfaces:**
- `ActivityLogEntry(timestampMillis: Long, category: ActivityCategory, title: String, detail: String)`
- `ActivityCategory` contains only fixed native app event types.
- `ActivityHistoryRepository(Context)`: `record(category, title, detail)`, `recent(limit)`, and `clear()`.
- `ActivityHistoryCodec.encode/decode` is pure Kotlin and safely escapes fields.

- [ ] Write unit tests for round-trip escaping, Unicode, malformed records, and unknown categories.
- [ ] Run the focused unit tests and verify the missing codec fails for the expected reason.
- [ ] Implement codec and repository with a hard 100-entry cap; use collision-safe keys.
- [ ] Add instrumented tests for persistence, newest-first ordering, retention, and clearing.
- [ ] Run focused unit and instrumented tests.

### Task 2: Diagnostic snapshot and report

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/diagnostics/DiagnosticReport.kt`
- Create: `app/src/test/kotlin/com/rollinkxx/chatgptglass/diagnostics/DiagnosticReportFormatterTest.kt`

**Interfaces:**
- `DiagnosticSnapshot` carries only app version, Android release/API, network state, WebView provider, WebView state, microphone permission state, and capture time.
- `DiagnosticReportFormatter.format(snapshot)` returns plain text without page URL or conversation content.

- [ ] Write tests for all state labels and report privacy exclusions.
- [ ] Run focused tests and verify expected RED failures.
- [ ] Implement the immutable snapshot and formatter.
- [ ] Run focused tests.

### Task 3: Event sources and diagnostics collection

**Files:**
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/settings/AppPreferences.kt`

- [ ] Add privacy preference tests first; verify new preference behavior fails before implementation.
- [ ] Record only approved native events from WebView lifecycle/error callbacks, renderer recovery, download enqueue, permission outcomes, and explicit maintenance actions.
- [ ] Build diagnostics from ConnectivityManager/NetworkCapabilities, WebView provider metadata, WebErrorState, BuildConfig, Build, and runtime permission APIs.
- [ ] Ensure network validation does not claim chatgpt.com reachability and WebView state does not claim model/tool progress.
- [ ] Run existing and new unit/instrumented tests.

### Task 4: Useful native UI

**Files:**
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/MainActivityNavigationTest.kt`
- Modify: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/settings/AppPreferencesTest.kt`

- [ ] Add a screen privacy switch backed by `FLAG_SECURE`, default off, and test persistence/flag behavior.
- [ ] Add activity history viewer and clear action in Settings.
- [ ] Add diagnostic report share action in Settings and About.
- [ ] Show real-time native network/WebView diagnostics in About, with explicit unknown/unavailable states.
- [ ] Add UI tests for the new controls and preserve all three existing destinations and WebView instance.
- [ ] Run full unit tests, lint, and instrumented CI suite.

### Task 5: Review, merge, and release

**Files:** no additional application files unless review or CI reveals a necessary fix.

- [ ] Review complete diff against the spec and resolve all critical/important findings.
- [ ] Verify pull-request CI is green, including unit tests, lint, and emulator tests; do not cancel or disable failing checks.
- [ ] Merge the approved release PR with merge title `[release] v1.1.0`.
- [ ] Verify the main-branch release workflow builds the R8 APK, passes signed-emulator smoke testing, verifies the release certificate, and publishes v1.1.0 assets.
- [ ] Verify the GitHub Release contains `app-release.apk`, signature verification, packaged SDK evidence, and SHA-256 evidence.
