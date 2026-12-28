# ChatGPT Glass Answer Notifications Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show one privacy-safe Android notification when ChatGPT finishes an answer while ChatGPT Glass is in the background.

**Architecture:** Observe ChatGPT's live DOM from the existing WebView using a dedicated MutationObserver. Send only a validated generation event through an origin-restricted AndroidX WebMessageListener. A pure Kotlin coordinator enforces state transitions, app visibility, preference, permission, and deduplication before a notifier posts a generic Android notification.

**Tech Stack:** Kotlin, Android WebView, AndroidX WebKit 1.18.0, AndroidX Core NotificationCompat, Android notification APIs, JUnit, Android instrumentation tests.

**Spec:** `docs/superpowers/specs/2026-12-28-chatgpt-glass-answer-notifications-design.md`

## Global Constraints

- Only ChatGPT answer-completion events are in scope; no GitHub/CI/release notifications.
- Only exact origin `https://chatgpt.com` and top-frame events are trusted.
- Never use an unrestricted `addJavascriptInterface` bridge.
- Never transfer or persist prompt text, response text, cookies, authorization data, or private page URLs.
- No notification while the Activity is visible; notify only on a confirmed started → finished transition while backgrounded.
- No foreground service, FCM, server, or background polling.
- Android 13+ requires `POST_NOTIFICATIONS`; denial must not break ChatGPT.
- No completion guarantee after force-stop, process death, or OS suspension.
- If current ChatGPT DOM markers cannot be validated, do not enable unreliable notification behavior.

## Review Focus

- ChatGPT DOM changes or localization: detector must fail closed and produce no false completion event.
- Page reload/navigation while a response is active: reset monitor state without announcing completion.
- Duplicate mutations/events: emit at most one notification per generation.
- Untrusted origin, subframe, malformed message, or oversized identifier: reject before reaching the notifier.
- Permission/channel denial or Activity becoming visible during completion: suppress gracefully without crashing.

---

### Task 1: Validate and specify ChatGPT generation markers

**Files:**
- Create: `docs/testing/chatgpt-answer-notification-dom-contract.md`
- Test fixtures: `app/src/test/resources/chatgpt-dom/` (sanitized structural fixtures only; no account or conversation text).

**Interfaces:**
- DOM contract documents the confirmed selectors/attributes for generation-start and generation-finished signals, their observed stability, and the fail-closed behavior.
- No production monitor code may be written until this contract is backed by inspection of the current ChatGPT page on a real WebView/device.

- [ ] **Step 1: Inspect the current ChatGPT WebView** while sending a test prompt, streaming an answer, and after completion; record only structural marker names/roles, not conversation content.
- [ ] **Step 2: Capture sanitized structural fixtures** for idle, generating, completed, reload, and interrupted states.
- [ ] **Step 3: Review the DOM contract** against all fixtures; require an unambiguous start-to-finish transition. If no stable contract exists, stop feature implementation and report the blocker rather than guessing.
- [ ] **Step 4: Commit the DOM contract and fixtures** without cookies, account identifiers, prompt text, response text, or sensitive URLs.

### Task 2: Implement a pure generation-state detector

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/notifications/GenerationEvent.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/notifications/GenerationStateDetector.kt`
- Test: `app/src/test/kotlin/com/rollinkxx/chatgptglass/notifications/GenerationStateDetectorTest.kt`

**Interfaces:**
- `GenerationEvent` is a sealed type for `Started(generationId: String)` and `Finished(generationId: String)`.
- `GenerationStateDetector.onEvent(event: GenerationEvent): String?` accepts only a matching started → finished transition and returns that generation ID once; all ignored or duplicate events return `null`.
- `GenerationStateDetector.reset()` clears transient state on navigation, reload, renderer recovery, or invalid monitor state.

- [ ] **Step 1: Write failing tests** for valid completion, completion without start, mismatched IDs, duplicate finish, repeated start, reset during generation, reload, and bounded identifier validation.
- [ ] **Step 2: Run** `:app:testDebugUnitTest --tests '*GenerationStateDetectorTest'` and verify the tests fail before implementation.
- [ ] **Step 3: Implement the small pure Kotlin state machine** with bounded opaque IDs and fail-closed transitions.
- [ ] **Step 4: Run the detector tests** and confirm every transition and deduplication assertion passes.

### Task 3: Add the restricted WebView monitor and bridge

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/notifications/ChatCompletionMonitor.kt`
- Create: `app/src/main/assets/chat_completion_monitor.js`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Test: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/notifications/ChatCompletionMonitorTest.kt` using a WebView and sanitized DOM fixtures.

**Interfaces:**
- `ChatCompletionMonitor.attach(webView: WebView, onEvent: (GenerationEvent) -> Unit): Boolean` registers one origin-restricted WebMessageListener before the first navigation and returns false when unsupported.
- `ChatCompletionMonitor.installObserver(webView: WebView)` injects the approved MutationObserver after the main-frame page finishes loading.
- WebMessageListener is registered for exact `https://chatgpt.com`; subframes and malformed payloads are ignored.
- If `WEB_MESSAGE_LISTENER` is unsupported, monitor installation fails closed and exposes an unavailable state; no insecure bridge fallback.

- [ ] **Step 1: Write bridge validation tests** for trusted main frame, wrong origin, subframe, malformed JSON, unknown event, and oversized ID.
- [ ] **Step 2: Run focused tests** and confirm bridge validation rejects invalid input.
- [ ] **Step 3: Implement the MutationObserver** from the approved DOM contract; it sends event names and opaque IDs only, never text.
- [ ] **Step 4: Register WebMessageListener before the first navigation, then inject the observer after each main-frame page finish; make injection idempotent across SPA updates/reloads.**
- [ ] **Step 5: Run all bridge/fixture tests** and WebView instrumentation tests, including unsupported-feature behavior.

### Task 4: Add notification preference, permission, channel, and coordinator

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/notifications/AnswerNotificationCoordinator.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/notifications/AnswerNotifier.kt`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/settings/AppPreferences.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Test: coordinator unit tests and permission/channel instrumentation tests.

**Interfaces:**
- `AnswerNotificationCoordinator.onConfirmedCompletion(generationId: String, appVisible: Boolean, notificationsEnabled: Boolean, permissionGranted: Boolean)` calls the notifier only once for a validated completion while not visible and when both preference and permission allow it. `MainActivity` calls it only when `GenerationStateDetector.onEvent(Finished)` returns a non-null ID.
- `AnswerNotifier.showCompletionNotification()` posts channel `answer_completion` with generic title/body and a PendingIntent that returns to Chat.
- Preference `answerNotificationsEnabled` defaults to enabled; Android permission denial or channel disablement is reported in Settings without disabling Chat.

- [ ] **Step 1: Write failing coordinator tests** for background completion, foreground suppression, disabled preference, denied permission, duplicate event, and completion during visibility transition.
- [ ] **Step 2: Run focused tests** and verify the new behavior fails before implementation.
- [ ] **Step 3: Implement preference, notification channel, Android 13+ permission handling, and generic notification content.**
- [ ] **Step 4: Ensure notification PendingIntent opens Chat without invoking the launcher path that loads a new conversation.**
- [ ] **Step 5: Run coordinator and permission/channel instrumentation tests.**

### Task 5: Integrate lifecycle, WebView reload/recovery, and Settings

**Files:**
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: Settings instrumentation tests.

**Interfaces:**
- Activity visibility is true from `onStart()` through visible lifecycle and false after `onStop()`.
- Every new page installation, reload, navigation away from Chat, and renderer recovery resets/re-establishes monitor state safely.
- Settings exposes one answer-notifications toggle and the OS notification-permission status/action.

- [ ] **Step 1: Write instrumentation tests** for lifecycle visibility, Chat → Settings → Chat, WebView reload, renderer recovery, permission-denied state, and preference persistence.
- [ ] **Step 2: Run the focused tests** and confirm the expected new assertions fail before integration.
- [ ] **Step 3: Wire monitor events through `GenerationStateDetector` into the coordinator** and Activity lifecycle visibility; reset transient detector state on page navigation/reload/renderer recovery.
- [ ] **Step 4: Add the notification setting and a route to Android app notification settings** when permission/channel is disabled; route notification taps to Chat without invoking the launcher path that opens a new conversation.
- [ ] **Step 5: Run all notification, navigation, and Settings instrumentation tests.**

### Task 6: Real-device validation and full verification

**Files:**
- Modify: `docs/testing/manual-smoke-test.md`
- Create: `docs/testing/chatgpt-answer-notification-validation.md`

- [ ] **Step 1: Run** `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:connectedDebugAndroidTest`.
- [ ] **Step 2: Run CI** on the feature branch and inspect every check and artifact.
- [ ] **Step 3: On a physical Android device, verify** answer completes in foreground (no notification), answer completes after switching apps, answer completes while screen locked, duplicate mutation suppression, permission denied, channel disabled, page reload/interrupted generation, and tap-to-return behavior.
- [ ] **Step 4: Repeat after clearing WebView/site cache and confirm no stale completion event is emitted.**
- [ ] **Step 5: Review the final diff** for bridge exposure, data leakage, notification spam, and unsupported WebView behavior.
- [ ] **Step 6: Commit the verified notification feature separately from the Activity Center project.**
