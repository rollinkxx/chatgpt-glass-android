# ChatGPT Glass v1.1 — Activity, Diagnostics, and Screen Privacy

**Status:** Approved for implementation by the project owner on 2026-12-28.
**Base:** `main` at `e3d3694c8956ddcf124612a3156eba06a28e7a92`
**Target release:** `v1.1.0`

## Intent

Add useful native capabilities to ChatGPT Glass without pretending the WebView exposes private ChatGPT internals. Users should be able to understand real application/device state, review a privacy-safe record of native app events, share a diagnostic report, and hide the app from screenshots and recent-app previews when desired.

## Goals

- Record verifiable native application events with timestamps and a bounded local history.
- Provide a shareable diagnostic report based on Android APIs, WebView callbacks, and app build metadata.
- Display truthful Android network validation and WebView lifecycle state in the About tab.
- Add an optional screen privacy setting backed by Android's `FLAG_SECURE`.
- Preserve the existing ChatGPT WebView, login session, three-tab navigation, upload/download behavior, and current recovery flow.
- Add automated tests for event serialization, storage bounds/persistence, report formatting, and preference persistence.

## Non-goals and explicit capability limits

- Do not detect ChatGPT's final model answer or internal tool state (Web Search, Python, Deep Research, Agent, Codex) from the website page. The current app has no supported event source for those states.
- Do not scrape the ChatGPT DOM, inject JavaScript, inspect conversation text, or intercept credentials/cookies.
- Do not add an OpenAI API key, backend, telemetry, analytics, ads, or new paid service.
- Do not automatically reload a conversation after network recovery.
- Do not replace Android Download Manager or duplicate its download notifications.
- Do not add biometric authentication or a new third-party dependency in this release.

## Approaches considered

1. **Native event history + Android diagnostics + optional screen protection (selected).** All displayed states have explicit Android, WebView callback, build, or app-event sources; no backend or API credentials are required.
2. **OpenAI API-powered activity monitor.** Rejected for this release because the existing product uses the user's ChatGPT website session, not API requests; it would be a separate product/billing/authentication architecture.
3. **Read ChatGPT's private WebView DOM.** Rejected because it is undocumented, fragile, risks user content, and conflicts with the existing security design.

## Architecture and data sources

- Activity history is stored locally in private app SharedPreferences. The log is capped at 100 entries and records only fixed event categories, timestamps, and safe explanatory text.
- Event sources are concrete callbacks/actions owned by ChatGPT Glass: WebView page start/finish, main-frame network/TLS errors, renderer recovery, successful DownloadManager enqueue, permission decisions, cache cleanup, and explicit session cleanup.
- The activity log must never store the page URL, conversation content, filenames, cookies, tokens, or request headers.
- Android network state is derived from `ConnectivityManager` and `NetworkCapabilities`. `NET_CAPABILITY_VALIDATED` means Android validated general internet connectivity; it does not prove chatgpt.com itself is reachable.
- WebView state is derived only from existing `WebViewClient` callbacks and the app's `WebErrorState`.
- WebView provider version is read using `WebView.getCurrentWebViewPackage()` where supported; older API levels report it as unavailable.
- Diagnostic reports include app version, Android release/API level, Android-validated connectivity state, WebView provider version, app-observed WebView state, microphone permission state, and capture timestamp. They exclude conversation URLs and user content.
- Screen privacy is an opt-in preference (default off) implemented with `WindowManager.LayoutParams.FLAG_SECURE`. Enabling it prevents screenshots and secure-window previews/recordings; disabling it restores normal Android behavior.

## UX

- **Chat:** keep the official ChatGPT site unchanged; preserve the existing retry and download affordances.
- **Pengaturan:** add actions to view/clear local activity history and share a diagnostic report; add a screen privacy switch.
- **Tentang:** show concise live diagnostics (Android internet validation, WebView load state/provider, app version) and offer diagnostic report sharing.
- Every unavailable source must be labeled unavailable/unknown rather than inferred.

## Acceptance criteria

1. Event history persists across Activity recreation and app relaunch, is ordered newest-first, and retains no more than 100 entries.
2. Serialization safely handles delimiters, percent characters, newlines, and Unicode.
3. An invalid/corrupt event record is skipped without crashing history display.
4. Only the enumerated native events are recorded; no conversation text, full URLs, filenames, headers, or credentials are included.
5. The diagnostic report uses injected snapshot values and never includes a URL path/query or ChatGPT content.
6. Android internet status differentiates no active network, internet not validated, validated internet, and unavailable/unknown API data.
7. WebView state reflects the app's actual callbacks; it must not claim model generation/tool progress.
8. Screen privacy defaults off, persists, and correctly adds/removes `FLAG_SECURE` on resume and when toggled.
9. Existing tests and CI checks remain enabled; no assertions or checks are weakened.
10. A signed, R8-optimized `v1.1.0` APK is published only after PR CI and release workflow succeed and signature verification passes.

## Platform constraints

- Application ID: `com.rollinkxx.chatgptglass`.
- Minimum SDK 24, compile/target SDK 37.
- Kotlin + Android Views/XML; retain one long-lived WebView.
- No new dependencies.
- Never bypass TLS validation or weaken URL/download trust policies.
