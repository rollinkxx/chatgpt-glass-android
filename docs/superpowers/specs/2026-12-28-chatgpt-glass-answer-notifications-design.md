# ChatGPT Glass — ChatGPT Answer Notifications Design

## Intent

Notify the user when ChatGPT has finished generating an answer while ChatGPT Glass is no longer visible (for example, after switching apps or locking the screen). The behavior should resemble the official ChatGPT app's completion notification.

## Goals

- Observe a real assistant-generation transition from started to finished in the existing ChatGPT WebView.
- Show one Android notification for a completed answer only when ChatGPT Glass is in the background.
- Use generic notification text such as "ChatGPT selesai menjawab"; do not include prompt or answer content.
- Tapping the notification returns to the existing Chat destination/conversation when the Activity/WebView process is still alive.
- Provide a Settings toggle for answer-completion notifications.
- Request Android 13+ notification permission with a clear explanation; continue functioning normally if permission is denied.
- Do not rely on a remote server or third-party message transport.

## Non-goals

- No notification when a response completes while the app is visible.
- No GitHub CI, workflow, release, or other developer-activity notifications.
- No notification for historical answers, page-load completion, partial output, or uncertain state.
- No promise of notification after force-stop, process death, WebView destruction, or OS background execution suspension.
- No foreground service, Firebase Cloud Messaging, GitHub token, or server-side account integration.
- No transmission or persistence of prompt/answer text.

## Approaches

1. **Local WebView observation (chosen):** a narrowly scoped JavaScript MutationObserver detects a validated start-to-finish transition and reports a small event through AndroidX WebKit's origin-restricted WebMessageListener. This fits the existing WebView-only architecture and needs no server.
2. **Remote push service:** would need a trusted backend and a way to associate ChatGPT generation events with a user session. This is not available to the app and adds unnecessary infrastructure.
3. **Periodic WorkManager polling:** cannot reliably observe an active WebView response and could delay notices; rejected for this use case.

## Behavior

- Track a generation state only after an observed user-request/assistant-generation start.
- Notify only on the corresponding transition to a confirmed finished state while the app is backgrounded.
- Suppress notification while the Chat destination is visible.
- Deduplicate by assistant-turn/generation identity; repeated DOM mutations cannot produce repeated notices.
- After reload, navigation, ambiguous selectors, or monitor recovery, return to an unknown/idle state; never infer that an old response just finished.
- Keep notification text generic and do not pass DOM text to native code.
- Notification tap returns to Chat without accidentally starting a new chat.

## Security and platform constraints

- Use AndroidX WebKit `WebViewCompat.addWebMessageListener`, guarded by `WebViewFeature.WEB_MESSAGE_LISTENER` support.
- Allow only the exact trusted top-level origin `https://chatgpt.com`; reject subframe messages and malformed/unexpected payloads.
- Do not add a broad `addJavascriptInterface` bridge.
- The JavaScript monitor sends only event type and opaque generation/turn identifier; no text or URL.
- Use a dedicated notification channel and `POST_NOTIFICATIONS` runtime permission on Android 13+.
- Do not use a foreground service or continuous network polling.
- Android may defer or suspend background WebView execution and may kill the app process. Therefore this local approach is best-effort while the app remains alive; force-stopped/process-killed cases are explicitly unsupported.

## Unresolved implementation evidence

- The exact DOM markers/selectors that reliably represent generation start and completion must be confirmed against the current live ChatGPT WebView. Do not guess selectors or silently fall back to text scraping.
- If no stable completion marker can be validated, do not ship unreliable notifications. Keep the feature disabled with a clear diagnostic until the detection contract is established.

## Implementation calls

- Keep DOM observation in a dedicated monitor component, independent from notification rendering.
- Keep native event validation and generation/deduplication state in pure Kotlin components suitable for unit tests.
- Keep permission, channel creation, and notification presentation in a dedicated notifier.
- Track foreground visibility with the single Activity lifecycle; only emit notifications when the Activity is stopped/backgrounded.
- Store only the notification preference. Keep generation/deduplication state in memory; do not persist generation IDs or message content.

## Acceptance

- Confirmed completion while backgrounded produces one generic notification.
- Completion while visible produces none.
- Partial/streaming output, idle page load, reload, and duplicate mutations produce none.
- Untrusted origin, subframe event, malformed payload, and unsupported WebMessageListener cannot trigger a notification.
- Permission denied, channel disabled, and app foreground states fail gracefully.
- Tapping notification returns to Chat without starting a new conversation.
- A physical-device smoke test validates current ChatGPT DOM behavior with app backgrounded and screen locked.
