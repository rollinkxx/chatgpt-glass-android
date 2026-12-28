# ChatGPT Glass — Functional Settings and UX Optimization Design

**Status:** Approved for implementation by the project owner on 2026-12-28
**Base:** `feat/android-webview-shell`

## Intent

Replace the informational-only Settings screen with a small set of useful, persistent controls while preserving the existing login session and the approved one-WebView architecture. Improve everyday recovery and accessibility without adding a backend or changing ChatGPT's website UI.

## Goals

- Persist user preferences using private app SharedPreferences.
- Provide a switch to enable/disable haptic feedback for native navigation (default on).
- Provide a switch to keep the screen awake while the Chat destination is visible (default off).
- Provide a cache-only cleanup action that does not clear cookies or local storage.
- Provide a separate, explicitly confirmed action to clear website data/session; clearly warn that it signs the user out.
- Provide a direct shortcut to Android's Downloads screen.
- Keep one long-lived WebView; do not recreate it when moving between Chat, Settings, and About.
- Keep native controls accessible and consistent with the Obsidian/Cyan/Violet design.
- Improve manual verification coverage for lifecycle, network recovery, file download, preferences, and logout behavior.

## Non-goals

- No custom light theme in this milestone.
- No duplicate ChatGPT conversation UI or custom history browser.
- No automatic cache-clearing at startup.
- No telemetry, analytics, ads, backend, or API keys.
- No speculative WebView cache mode or renderer-priority changes without measurements.
- No automatic retry loop that could reload a user's in-progress conversation unexpectedly.

## Approaches considered

1. **Small functional native settings over the existing Activity/WebView — selected.** Adds controls that have clear behavior and can be tested without disturbing website UI or session ownership.
2. **A large preferences framework or third-party settings library.** Rejected because the app has a small settings surface and currently uses Android Views/XML with minimal dependencies.
3. **A broad redesign or WebView behavior rewrite.** Rejected because the owner has just confirmed login works; changing the core WebView lifecycle now would add regression risk without measured benefit.

## Design decisions

- Preference defaults: haptic feedback enabled; keep screen awake disabled.
- Preferences are read/written through a small `AppPreferences` abstraction.
- Keep-screen-on is active only while Chat is the selected destination and the preference is enabled. It is removed while Settings/About is visible and when the Activity is destroyed.
- Cache cleanup uses WebView cache APIs only. It must not remove cookies or website localStorage.
- Session cleanup is a separate destructive action with an explicit confirmation dialog. On confirmation it removes WebView cookies, WebStorage, history, and cache, then reloads ChatGPT at its sign-in/entry page.
- Downloads shortcut opens Android's Download Manager UI using the platform action.
- Keep the established dark glass components and add small accessible switches/buttons; no dependency is added only for settings widgets.
- Performance work is deliberately conservative: retain the single-WebView architecture, avoid duplicate instances, preserve existing pause/resume and renderer recovery behavior, and capture APK size/build evidence from optimized release output. Do not claim a memory or startup improvement without device profiling evidence.

## Acceptance criteria

1. Preference defaults are deterministic and values persist across Activity recreation/relaunch.
2. Haptic feedback follows the preference and does not affect ChatGPT web input.
3. Keep-screen-on applies only when Chat is selected and is removed on other destinations.
4. Cache-only cleanup leaves cookies/session untouched.
5. Session cleanup requires confirmation and removes website cookies/storage only after confirmation.
6. Downloads shortcut opens Android's downloads UI or displays a recoverable message if unavailable.
7. Existing WebView instance/session is retained across navigation.
8. Native controls have labels, sensible touch targets, and remain usable at different display sizes.
9. Full CI plus manual device smoke test covers the new controls.
