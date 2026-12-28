# ChatGPT Glass Native Downloads Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Download files exposed by ChatGPT through Android Download Manager with safe URL and filename handling.

**Architecture:** Keep download policy pure and testable. WebView only reports its download callback; Activity validates it, obtains legacy storage permission if required, and enqueues a native DownloadManager request without copying authentication cookies.

**Tech Stack:** Kotlin, Android WebView DownloadListener, Android DownloadManager, AndroidX Activity Result API, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-28-chatgpt-glass-downloads-design.md`

## Global Constraints

- Only HTTPS downloads with valid hosts, no user-info, and no non-standard ports.
- Never forward Cookie or Authorization headers.
- Keep DownloadManager destination in public Downloads.
- Legacy write permission only applies through API 28.

## Review Focus

- URL authority tricks, HTTP, custom schemes, credentials, and non-standard ports.
- Path traversal, control characters, and slash injection in suggested filenames.
- Long or malformed User-Agent values.
- Permission denial and DownloadManager service unavailable.
- Activity recreation while a permission request is pending.

---

### Task 1: Add pure download policy and tests

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/DownloadRequestPolicy.kt`
- Create: `app/src/test/kotlin/com/rollinkxx/chatgptglass/web/DownloadRequestPolicyTest.kt`

**Interfaces:**
- `DownloadRequestPolicy.isAllowedUrl(url: String?): Boolean`
- `DownloadRequestPolicy.sanitizeFileName(candidate: String?, fallback: String = "download"): String`
- `DownloadRequestPolicy.sanitizeUserAgent(value: String?): String?`

- [ ] Add tests for HTTPS allow, unsafe URL reject, filename traversal/special characters, filename length, and User-Agent CR/LF.
- [ ] Run the focused unit tests and observe expected failures before implementation.
- [ ] Implement the minimal policy and verify focused tests pass.

### Task 2: Connect WebView callback to DownloadManager

**Files:**
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/ChatWebViewCallbacks.kt` (the callback interface currently resides in `ChatWebViewFactory.kt`)
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/ChatWebViewFactory.kt`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/res/values/strings.xml`
- Create/modify: instrumented download tests as appropriate.

**Interfaces:**
- WebView callback transports URL, user-agent, content-disposition, MIME type, and content length to Activity.
- Activity enqueues DownloadManager only after URL policy passes and any required legacy permission is granted.

- [ ] Add tests for download callback wiring and permission policy.
- [ ] Implement DownloadManager request creation, safe filename handling, bounded User-Agent, completion notifications, and failure feedback.
- [ ] Add runtime storage permission flow only on API 24–28.
- [ ] Verify build, lint, unit, and instrumented tests.
- [ ] Add real-device smoke test steps for downloading and opening a ChatGPT-generated file.

### Task 3: Verification

- [ ] Run all unit, lint, and instrumented tests.
- [ ] Verify request code never forwards cookies or auth headers.
- [ ] Verify actual downloaded file appears in Android Downloads after owner device test.
