# ChatGPT Glass — Native Downloads Design

**Status:** Approved for implementation by the project owner on 2026-12-28
**Base:** `feat/android-webview-shell`

## Intent

Make files exposed by the official ChatGPT website downloadable through Android's native Download Manager, with visible progress/completion notifications and predictable storage in the public Downloads collection.

## Goals

- Handle WebView download callbacks through Android's native DownloadManager.
- Accept only absolute HTTPS URLs with a valid host, no embedded credentials, and no non-standard port.
- Sanitize the suggested filename so it cannot escape the Downloads directory or contain control characters/path separators.
- Preserve the WebView user-agent when useful, but do not copy WebView cookies, authorization headers, or session tokens into DownloadManager requests.
- Use Android's public Downloads directory and completion notification.
- Request legacy external-storage permission only on API 24–28; do not request it on API 29+.
- Provide understandable user feedback for rejected links, permission denial, and enqueue errors.

## Non-goals

- No scraping of ChatGPT's DOM or conversation data.
- No cookie/token export or forwarding to a download host.
- No custom HTTP stack, hidden background service, or custom cloud storage.
- No support for insecure HTTP downloads.

## Approaches considered

1. **WebView DownloadListener + Android DownloadManager — selected.** Uses the platform download service and notification handling, supports public Downloads storage, and avoids building a parallel downloader.
2. **Open every download URL in the external browser.** Rejected as the primary flow because it loses the in-app download affordance and may not preserve user-visible download context.
3. **Custom HTTP client with WebView cookie forwarding.** Rejected because copying authenticated cookies to arbitrary or redirected download hosts creates an avoidable credential-leak risk.

## Design decisions

- `DownloadRequestPolicy` is a pure Kotlin policy component that validates URL scheme/host/port/user-info and sanitizes a basename.
- `ChatWebViewFactory` attaches a DownloadListener through a callback interface. `MainActivity` owns permission handling and DownloadManager enqueue.
- URLs must be HTTPS, have a host, contain no user-info, and use no explicit port other than 443.
- The request forwards only a bounded, line-break-free User-Agent. It never forwards Cookie, Authorization, or WebView session headers.
- Files are written into `Environment.DIRECTORY_DOWNLOADS`; DownloadManager posts its standard completed notification.
- `WRITE_EXTERNAL_STORAGE` is declared with `maxSdkVersion=28` and requested at runtime only on Android 9 and earlier.
- A device smoke test must verify a real ChatGPT-generated file link. If that endpoint requires the WebView session cookie, do not weaken the no-cookie rule without a separate, host-bound security design.

## Acceptance criteria

1. HTTPS URLs are accepted and unsafe/malformed/non-HTTPS URLs are rejected by unit tests.
2. Filenames are safe basenames with no slash, backslash, control character, or traversal component.
3. WebView download callbacks enqueue DownloadManager requests and show a user notification.
4. User-Agent is bounded and line-break-free; no cookie or authorization header is copied.
5. API 24–28 requests runtime write permission; API 29+ does not.
6. Permission denial and DownloadManager errors do not crash the Activity.
7. Manual smoke testing verifies a real downloaded file is visible in Android Downloads and opens successfully.
