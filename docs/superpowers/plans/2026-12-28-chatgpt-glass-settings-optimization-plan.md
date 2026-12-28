# ChatGPT Glass Settings and UX Optimization Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Replace static settings content with useful persisted controls, safe cleanup actions, and conservative WebView UX hardening.

**Architecture:** Store only app preferences in SharedPreferences. Apply haptic and keep-screen-on preferences at native navigation/lifecycle boundaries. Keep cache-only cleanup separate from destructive web-session cleanup. Preserve one WebView instance.

**Tech Stack:** Kotlin, Android Views, SharedPreferences, Android WebView/WebStorage, AndroidX Activity, AndroidX Test.

**Spec:** `docs/superpowers/specs/2026-12-28-chatgpt-glass-settings-optimization-design.md`

## Global Constraints

- No third-party preference library.
- Default haptic feedback on; keep screen awake off.
- Cache cleanup must not clear cookies/local storage.
- Session deletion must be separately confirmed and clearly state it signs out.
- Preserve the official website UI and single-WebView architecture.

## Review Focus

- Preference defaults and persistence across Activity recreation.
- Keep-screen-on flag must not remain set outside Chat destination.
- Cache-only cleanup must not remove authentication/session data.
- Session cleanup must not run before explicit confirmation.
- Android Downloads shortcut and Settings controls must handle unavailable system activities.

---

### Task 1: Add persisted app preferences

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/settings/AppPreferences.kt`
- Create: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/settings/AppPreferencesTest.kt`

**Interfaces:**
- `hapticFeedbackEnabled` defaults to `true`.
- `keepScreenOnEnabled` defaults to `false`.

- [ ] Add tests for defaults and persistence.
- [ ] Verify expected failing test behavior.
- [ ] Implement small SharedPreferences wrapper and verify pass.

### Task 2: Implement Settings actions and lifecycle application

**Files:**
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Reuse: existing glass drawables and native screen factory methods.

**Interfaces:**
- Native Settings contains two switches and three actions: open downloads, clear cache, clear website session.
- Haptic feedback is applied only to native navigation controls.
- Keep-screen-on applies only while Chat is visible.
- Cache action calls WebView cache cleanup without clearing cookies or WebStorage.
- Session deletion is confirmed with a warning before cookies, WebStorage, history, and cache are removed.

- [ ] Add instrumented tests for preference behavior and destructive-session confirmation.
- [ ] Implement accessible Settings controls using Android Views.
- [ ] Ensure download screen action handles ActivityNotFoundException.
- [ ] Verify the single WebView instance survives Settings/About navigation.

### Task 3: Conservative performance and accessibility pass

**Files:**
- Modify only where evidence supports a need in `MainActivity.kt`, XML layout, or manual checklist.
- Modify: `docs/testing/manual-smoke-test.md`

- [ ] Verify current single-WebView lifecycle and no unintended reload on Settings/About.
- [ ] Audit native control labels, selected states, tap targets, and keyboard insets.
- [ ] Record optimized APK size and compare with the debug artifact; do not claim runtime performance gains without device profiling.
- [ ] Add manual tests for haptics, keep-screen-on, cache preservation, explicit logout, download shortcut, and real downloads.
- [ ] Run the full test/lint/build pipeline.
