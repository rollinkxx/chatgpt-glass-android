# ChatGPT Glass Activity Center Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the About bottom-navigation destination with a read-only Activity Center for GitHub CI, releases, connectivity, and safe diagnostics.

**Architecture:** Keep the current single-Activity Kotlin + Views/XML design. Add a small asynchronous public-GitHub client with typed response models and bounded local caching; render results in the existing secondary-screen host. Move About/version details into Settings.

**Tech Stack:** Kotlin, Android Views/XML, AndroidX Core, Android platform `org.json`, GitHub public REST API, JUnit, Android instrumentation tests.

**Spec:** `docs/superpowers/specs/2026-12-28-chatgpt-glass-activity-center-design.md`

## Global Constraints

- Bottom navigation order is Chat, Status, Settings.
- GitHub access is public, read-only, and unauthenticated; never ship a GitHub token.
- Refresh only when Status opens or the user explicitly refreshes.
- All network work runs off the main thread and is bounded.
- Cached data always carries its original timestamp and a stale indicator after a fetch failure.
- Diagnostics must exclude conversation text, cookies, authorization headers, and private/session-bearing URLs.
- Do not remove or weaken existing tests.

## Review Focus

- Offline or rate-limited GitHub API: keep last-known results and mark them stale.
- Empty workflow/release history: render a deliberate empty state, not a parser/UI crash.
- Partial/malformed API JSON or a missing APK asset: skip invalid entries and keep the screen usable.
- Slow responses or repeated refresh: avoid main-thread work and overlapping/unbounded requests.
- Chat WebView state during tab changes: preserve the same WebView instance and existing Back behavior.

---

### Task 1: Replace About navigation with Status and relocate About

**Files:**
- Modify: `app/src/main/res/layout/activity_main.xml`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/ui/NativeDestination.kt`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Test: existing navigation instrumentation tests; add focused navigation test if needed.

**Interfaces:**
- `NativeDestination` exposes `CHAT`, `STATUS`, and `SETTINGS`.
- `MainActivity.createSecondaryScreen(STATUS)` renders the Activity Center.
- About content remains accessible from Settings.

- [ ] **Step 1: Add failing navigation assertions** that Status is selectable, About is no longer a bottom-navigation destination, and selecting Settings still works.
- [ ] **Step 2: Run the focused instrumentation test** with `:app:connectedDebugAndroidTest`; confirm the new Status assertion fails before implementation.
- [ ] **Step 3: Update navigation resources and IDs** from About to Status, preserve three equal-width destinations, and move About/version/licence content into Settings.
- [ ] **Step 4: Run navigation/settings instrumentation tests** and confirm switching Chat → Status → Settings preserves the same WebView instance.

### Task 2: Add typed GitHub workflow and release data client

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/status/GitHubStatusClient.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/status/GitHubStatusModels.kt`
- Create: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/status/GitHubStatusParserTest.kt`
- Modify: `app/src/main/AndroidManifest.xml` only if the existing INTERNET permission is not retained.

**Interfaces:**
- `GitHubStatusClient.fetchStatus(): GitHubStatusSnapshot` performs bounded retrieval for recent workflow runs and releases; `StatusRepository` invokes it only on its dedicated I/O executor.
- `GitHubStatusSnapshot` contains workflow runs, latest release, fetch timestamp, and per-source result/error state.
- Parser functions accept JSON text and return typed results without depending on Android Views.

- [ ] **Step 1: Write parser tests** for a successful run, queued/in-progress run, failed run, empty list, missing fields, malformed JSON, missing release assets, and timestamp parsing.
- [ ] **Step 2: Run `:app:connectedDebugAndroidTest`** and confirm the new parser assertions fail before implementation; use Android's real `org.json` runtime instead of local JVM stubs.
- [ ] **Step 3: Implement a read-only client** for the public repository's GitHub Actions runs and Releases endpoints; cap response size/timeouts and never attach credentials.
- [ ] **Step 4: Run the parser instrumentation tests**; ensure a failure for one endpoint does not erase a successful result from the other endpoint.

### Task 3: Cache snapshots and render Activity Center states

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/status/StatusRepository.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/status/StatusCache.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/status/ActivityCenterView.kt`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Test: unit tests for cache freshness and instrumentation tests for loading/error/empty states.

**Interfaces:**
- `StatusRepository.load(forceRefresh: Boolean, callback: (StatusLoadResult) -> Unit)` returns fresh data or a cached snapshot with freshness metadata.
- `ActivityCenterView.render(result: StatusLoadResult)` renders loading, fresh, stale, empty, and partial states.
- Explicit refresh must not start a second concurrent fetch while one is active.

- [ ] **Step 1: Write cache-state tests** for fresh cache, stale cache after network error, no cache plus error, and partial success.
- [ ] **Step 2: Run the focused tests** and confirm they fail before the repository/cache implementation exists.
- [ ] **Step 3: Implement bounded cache and asynchronous repository** with a clear last-updated timestamp and stale indicator.
- [ ] **Step 4: Implement the Status cards** for connectivity, recent workflow runs, latest release/APK links, and loading/error/empty states.
- [ ] **Step 5: Run unit and instrumentation tests**; assert Status rendering does not block the main thread or recreate the Chat WebView.

### Task 4: Add safe local diagnostics and move About content

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/status/DiagnosticsSnapshot.kt`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Test: `app/src/test/kotlin/com/rollinkxx/chatgptglass/status/DiagnosticsSnapshotTest.kt`

**Interfaces:**
- `DiagnosticsSnapshot.create(context, webState: ChatConnectionState): DiagnosticsSnapshot` contains only app version, Android version/API, WebView package/version when available, and coarse connection state. Define `ChatConnectionState` as a closed enum in the same file.
- `DiagnosticsSnapshot.toShareText(): String` emits a copyable report without page URL, account identity, cookies, headers, prompt, or response content.

- [ ] **Step 1: Write diagnostics privacy tests** asserting prohibited fields and URL-like session values are absent.
- [ ] **Step 2: Run `:app:testDebugUnitTest --tests '*DiagnosticsSnapshotTest'`** and confirm failure before implementation.
- [ ] **Step 3: Implement the allowlisted diagnostics snapshot** and copy-to-clipboard action.
- [ ] **Step 4: Verify About/version/licence content is reachable from Settings** and diagnostics are copyable.

### Task 5: Full verification and release handoff

**Files:**
- Modify: `docs/testing/manual-smoke-test.md`
- Modify: `README.md` if user-facing tab descriptions have changed.

- [ ] **Step 1: Run** `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:connectedDebugAndroidTest`.
- [ ] **Step 2: Run the repository's reusable Android CI workflow** on the feature branch and inspect every job/result.
- [ ] **Step 3: Perform manual checks** for fresh data, offline stale data, GitHub rate-limit response, empty release history, APK asset opening, copy diagnostics, and Chat WebView preservation.
- [ ] **Step 4: Review the complete diff** for token/credential leakage, main-thread networking, unbounded API responses, or weakened tests.
- [ ] **Step 5: Commit the verified Activity Center changes** separately from ChatGPT answer-notification work.
