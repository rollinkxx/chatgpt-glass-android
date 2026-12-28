# ChatGPT Glass — Design Specification

**Status:** Approved by the project owner on 2026-12-28  
**Repository:** https://github.com/rollinkxx/chatgpt-glass-android  
**Product type:** Independent Android application shell for chatgpt.com

## Intent

Build a lightweight native Android application that opens a new ChatGPT conversation directly while presenting native app chrome in a premium Futuristic Glass style. The purpose is to provide a more polished Android experience without replacing ChatGPT's own conversation engine, account system, history, or website interface.

The app is an independent wrapper. It is not an OpenAI product and must not imply affiliation or endorsement.

## Goals

- Open `https://chatgpt.com/` directly on a fresh app launch; do not show a dashboard first.
- Preserve WebView cookies and the normal website sign-in session between launches.
- Preserve the in-progress page state across Android Activity recreation such as rotation.
- Use a native bottom navigation for Chat, Settings, and About.
- Keep conversation history and its search inside the official ChatGPT website sidebar.
- Apply the approved native visual system: Obsidian `#101116`, Cyan `#22D3EE`, Violet `#8B5CF6`, dark translucent glass surfaces, subtle borders and restrained glow.
- Keep the app lightweight and avoid an independent backend, API key, or OpenAI API billing.
- Handle network errors, navigation, Android Back, keyboard insets, file selection, and supported web permissions without crashing or silently weakening security.
- Build, test, lint, and run instrumented tests through the user's reusable Android CI workflow.

## Non-goals

- Rebuilding ChatGPT's conversation UI or replacing its composer.
- Reading, scraping, exporting, or synchronizing ChatGPT conversation history from the page DOM.
- Injecting JavaScript/CSS into chatgpt.com to restyle its private UI.
- Calling the OpenAI API or storing OpenAI credentials in the application.
- Automated trading, analytics, telemetry, ads, or a custom cloud service.
- Guaranteeing that every external identity provider permits authentication inside an embedded WebView.

## Approved approaches

1. **Native Android shell + official ChatGPT WebView — selected.** The app owns its splash/entry behavior, native top-level navigation, settings, about screen, loading/error affordances, and visual treatment. ChatGPT owns the web conversation, account, history sidebar, and search. This preserves the user's existing ChatGPT account and website capabilities without API billing.
2. **Fully native conversation client using the OpenAI API — rejected.** It would allow complete UI control but would require a separate API integration and billing path, and would not simply use the user's ChatGPT website session or existing website history.
3. **Restyling ChatGPT's private web UI through injected DOM scripts — rejected.** This is coupled to undocumented website internals, can break after site updates, and risks interfering with authentication and accessibility.

## User-approved product decisions

- Product name: ChatGPT Glass.
- Platform: native Android application.
- Web destination: `chatgpt.com`.
- New conversation: a fresh Activity launch navigates to the ChatGPT home/new-chat route. Activity recreation restores saved WebView state rather than resetting the current conversation.
- Initial screen: ChatGPT directly; no dashboard.
- Layout: hybrid navigation. The bottom navigation is native. The history/search sidebar remains the one provided by the official ChatGPT website.
- Native destinations: Chat, Settings, About.
- Chat content: keep the official ChatGPT page unchanged inside WebView.
- Visual direction: Futuristic Glass.
- Palette: Obsidian `#101116`, Cyan `#22D3EE`, Violet `#8B5CF6`.
- Default presentation: dark.
- Work must use relevant account-installed skills and record verification evidence before any completion claim.

## Architecture

- One Android application module named `app`.
- Kotlin for application logic; Android Views/XML for the native shell.
- A single Activity owns the native bottom navigation and a screen container. The Chat destination owns one long-lived WebView; switching to Settings/About must not recreate or clear its cookies.
- A WebView policy component decides which HTTPS hosts remain in the WebView and which external URLs are sent to Android's external handler.
- WebView configuration enables JavaScript and DOM storage because the ChatGPT website requires modern web functionality, while disabling local file/content access, mixed content, pop-up windows, and JavaScript bridges.
- Safe Browsing remains enabled where supported.
- First-party website cookies are retained with Android WebView's normal cookie store. No cookie/token scraping, spoofed user agent, or credential interception is permitted.
- Use the system document picker for user-selected uploads. Handle microphone permission only when the website requests audio capture and the request is from an approved ChatGPT origin; deny all other web resources by default.
- External links are opened using a validated HTTPS Intent. Do not intercept or bypass TLS errors.
- Native Settings and About screens use the same approved color tokens and accessible controls.

## Build and platform constraints

- Application ID and namespace: `com.rollinkxx.chatgptglass`.
- Minimum SDK: API 24 (Android 7.0).
- Compile SDK and target SDK: API 37.
- Android Gradle Plugin: 9.5.3.
- Gradle wrapper: 9.6.0.
- JDK in CI: 21 (the reusable workflow's supported default); AGP's documented minimum JDK is lower.
- AGP 9 built-in Kotlin support is used; do not also apply `org.jetbrains.kotlin.android`.
- Android Views/XML, not Jetpack Compose.
- Emulator CI: Ubuntu 24.04, x86_64, API 35, KVM acceleration.
- Reusable workflow is pinned to commit `54bb39206a6302fbcbef5853c4ae7b0f1c819b4d` from `rollinkxx/android-testing-infrastructure`.

## Security and authentication caveats

- Only HTTPS content from the explicit ChatGPT/OpenAI first-party host policy is eligible to remain in the WebView. Other links open externally.
- JavaScript is enabled only because it is required by the trusted ChatGPT website; no `addJavascriptInterface` bridge is exposed to page content.
- Disable WebView file access, content access, universal file-URL access, mixed content, and automatic JavaScript popups.
- Keep Safe Browsing enabled.
- Never proceed through certificate errors.
- Do not store account passwords, access tokens, or session cookies outside WebView's managed storage.
- Google and other identity-provider policies can restrict authentication in embedded user agents. Test the actual supported login paths; do not claim provider compatibility until verified. A browser handoff may not share its authenticated cookie store with WebView.

## Acceptance criteria

1. A new app launch displays chatgpt.com without an intermediate dashboard.
2. The official ChatGPT history sidebar and search remain accessible and unchanged.
3. Native bottom navigation switches among Chat, Settings, and About; returning to Chat retains its WebView session.
4. Activity recreation does not unnecessarily navigate away from an in-progress conversation.
5. The new native UI follows the approved palette and dark glass treatment, with readable contrast and accessibility labels.
6. A non-HTTPS, malformed, or non-approved external URL cannot be silently loaded inside the trusted WebView.
7. File upload uses Android's picker and handles cancellation safely.
8. Microphone access is granted only after an Android runtime permission and a trusted-origin web request; unknown resources are denied.
9. Network/TLS/render-process errors show a recoverable state; no TLS bypass is added.
10. Unit tests, lint, and Android instrumented tests run in the reusable CI workflow; the workflow uploads APK and test evidence.
11. A debug APK is produced by CI. Release signing is not part of this initial foundation milestone; signing configuration can be added in a later release milestone without committing secrets.

## References used for implementation decisions

- Android WebView guide: https://developer.android.com/develop/ui/views/layout/webapps/webview
- Android WebView management and Safe Browsing: https://developer.android.com/develop/ui/views/layout/webapps/managing-webview
- AGP 9.5 release notes and compatibility: https://developer.android.com/build/releases/agp-9-5-0-release-notes
- Android built-in Kotlin migration guide: https://developer.android.com/build/migrate-to-built-in-kotlin
- AndroidX stable versions: https://developer.android.com/jetpack/androidx/versions
- AndroidX WebKit release notes: https://developer.android.com/jetpack/androidx/releases/webkit
- AndroidX Test release notes: https://developer.android.com/jetpack/androidx/releases/test
- Google OAuth native-app guidance: https://developers.google.com/identity/protocols/oauth2/native-app
