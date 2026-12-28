# ChatGPT Glass Android WebView Shell Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a lightweight native Android shell that opens a new chatgpt.com conversation directly, wraps the unchanged official website in a secure WebView, and adds Futuristic Glass native navigation and secondary screens.

**Architecture:** One Kotlin Android app module with a single Activity, an official ChatGPT WebView retained across native screen changes, and native Chat/Settings/About destinations. ChatGPT continues to own its conversation UI, history sidebar, account, and search; the app owns only native chrome and safe WebView integration.

**Tech Stack:** Kotlin with AGP 9.5.3 built-in Kotlin, Gradle 9.6.0, JDK 21 in CI, Android Views/XML, AndroidX Activity 1.13.1, Core 1.20.0, WebKit 1.18.0, AndroidX Test JUnit 1.3.0 / Runner 1.7.0 / Espresso 3.7.0.

**Spec:** `docs/superpowers/specs/2026-12-28-chatgpt-glass-design.md`

## Global Constraints

- Application ID and namespace: `com.rollinkxx.chatgptglass`.
- `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`.
- AGP `9.5.3`; Gradle wrapper `9.6.0`; CI JDK `21`.
- Use AGP built-in Kotlin; do not apply `org.jetbrains.kotlin.android`.
- UI is Android Views/XML, not Compose.
- Chat entry URL is exactly `https://chatgpt.com/`.
- A fresh launch opens a new ChatGPT conversation; Activity recreation restores the existing WebView state.
- Do not inject CSS/JavaScript or read ChatGPT's DOM, messages, history, or account credentials.
- WebView must disable file/content access, mixed content, popups, and unneeded permissions; keep Safe Browsing enabled.
- Only trusted HTTPS first-party ChatGPT/OpenAI hosts remain in the WebView. Do not bypass TLS errors.
- Microphone permission requires both trusted origin and Android runtime consent; deny other web resources.
- CI calls `rollinkxx/android-testing-infrastructure/.github/workflows/android-test.yml@54bb39206a6302fbcbef5853c4ae7b0f1c819b4d`.
- CI runs on `ubuntu-24.04`, emulator API 35 / x86_64 / KVM, build, unit tests, lint, and instrumented tests.
- No signing secret, API credential, cookie export, or token is committed.

## Review Focus

1. **Fresh launch versus Activity recreation:** launch must open the new-chat route only on fresh process/activity creation; recreation must restore the current WebView state. Test URL selection and instrumented recreation.
2. **Host/scheme spoofing:** `chatgpt.com.evil.example`, HTTP, malformed URLs, and custom schemes must never be treated as trusted. Test exact and deceptive hostnames.
3. **Offline, TLS, and renderer failure:** show a retryable native error for main-frame network failures, cancel certificate errors, and recover from a dead renderer without crashing. Test the retry-state controller and document manual TLS/renderer checks.
4. **IME and Back handling:** the native bottom bar must not cover the web composer when the keyboard is open; Back should close the keyboard first, then navigate WebView history, then exit from the root. Test navigation state and manually verify keyboard behavior.
5. **User-granted web capabilities:** canceled file pickers must return null; only a trusted ChatGPT origin may request audio capture, after Android permission is granted. Test permission policy and picker cancellation handling.

---

### Task 1: Bootstrap the Android project and test URL/navigation policy

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `gradle/libs.versions.toml`
- Create: `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`, and the official Gradle wrapper JAR
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/ChatEntryPoint.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/WebNavigationPolicy.kt`
- Test: `app/src/test/kotlin/com/rollinkxx/chatgptglass/web/ChatEntryPointTest.kt`
- Test: `app/src/test/kotlin/com/rollinkxx/chatgptglass/web/WebNavigationPolicyTest.kt`

**Interfaces:**
- `ChatEntryPoint.NEW_CHAT_URL: String` is exactly `https://chatgpt.com/`.
- `WebNavigationPolicy.classify(url: String?): NavigationDecision` returns `INTERNAL`, `EXTERNAL`, or `BLOCK`; `INTERNAL` requires HTTPS and an exact approved host or a dot-delimited subdomain of an approved first-party domain.

- [ ] **Step 1: Create the minimal Gradle project and test harness** with the pinned toolchain and AndroidX dependencies.
- [ ] **Step 2: Write `ChatEntryPointTest` and `WebNavigationPolicyTest`**. Assert the exact new-chat URL, accept HTTPS ChatGPT/OpenAI first-party hosts, classify an ordinary HTTPS website as external, and block HTTP, null, malformed, custom-scheme, and suffix-spoofed hosts.
- [ ] **Step 3: Run the focused tests and confirm the missing policy types fail compilation** before implementing them.
  - Run: `./gradlew :app:testDebugUnitTest --tests '*ChatEntryPointTest' --tests '*WebNavigationPolicyTest'`
  - Expected: FAIL because `ChatEntryPoint`, `WebNavigationPolicy`, and `NavigationDecision` have not been implemented.
- [ ] **Step 4: Implement the small URL entry point and host/scheme policy** with normalized URI parsing and dot-delimited domain matching.
- [ ] **Step 5: Run the focused unit tests again.**
  - Run: `./gradlew :app:testDebugUnitTest --tests '*ChatEntryPointTest' --tests '*WebNavigationPolicyTest'`
  - Expected: PASS, including deceptive-host and invalid-scheme cases.
- [ ] **Step 6: Commit Task 1** with message `test: add safe ChatGPT navigation policy` followed by `feat: bootstrap Android project and navigation policy` as separate test-first commits.

### Task 2: Build the native Futuristic Glass shell and bottom navigation

**Files:**
- Create: `app/src/main/res/layout/activity_main.xml`
- Create: `app/src/main/res/drawable/bg_glass_surface.xml`
- Create: `app/src/main/res/drawable/bg_nav_selected.xml`
- Create: `app/src/main/res/drawable/ic_chat.xml`, `ic_settings.xml`, `ic_info.xml`, and an original app icon vector
- Create: `app/src/main/res/values/colors.xml`, `strings.xml`, `dimens.xml`, `themes.xml`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/ui/NativeDestination.kt`
- Create: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/MainActivityNavigationTest.kt`

**Interfaces:**
- `NativeDestination` has `CHAT`, `SETTINGS`, and `ABOUT`.
- `MainActivity` owns one WebView instance and one native content container; changing destinations must not construct a second WebView or clear its cookies.
- The selected bottom-navigation item exposes an accessibility label and selected state.

- [ ] **Step 1: Write `MainActivityNavigationTest`** for the default Chat destination, the three selectable native destinations, and retaining the same WebView instance when returning from Settings/About.
- [ ] **Step 2: Run the instrumented test and confirm it fails** because the Activity and destination controls do not exist yet.
  - Run: `./gradlew :app:connectedDebugAndroidTest`
  - Expected: FAIL to compile or resolve the missing Activity/test target.
- [ ] **Step 3: Implement the XML shell and native bottom navigation** using Obsidian `#101116`, Cyan `#22D3EE`, Violet `#8B5CF6`, translucent surfaces, and restrained glow.
- [ ] **Step 4: Run the instrumented navigation tests.**
  - Run: `./gradlew :app:connectedDebugAndroidTest`
  - Expected: PASS; all three destinations switch and the Chat WebView instance is retained.
- [ ] **Step 5: Commit Task 2** as `feat: add Futuristic Glass native navigation shell`.

### Task 3: Implement the secure ChatGPT WebView, session lifecycle, and loading/error states

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/ChatWebViewFactory.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/ChatWebViewClient.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/ChatWebChromeClient.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/WebErrorState.kt`
- Create: `app/src/main/res/drawable/ic_retry.xml`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Test: `app/src/test/kotlin/com/rollinkxx/chatgptglass/web/WebErrorStateTest.kt`
- Test: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/web/ChatWebViewConfigurationTest.kt`
- Test: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/web/ChatWebViewLifecycleTest.kt`

**Interfaces:**
- `ChatWebViewFactory.create(context, callbacks): WebView` creates a configured WebView without attaching JavaScript bridges.
- `WebErrorState` models loading, ready, recoverable main-frame failure, and SSL failure; SSL failures are always canceled, never bypassed.
- `MainActivity` loads `ChatEntryPoint.NEW_CHAT_URL` only when no saved WebView state is available; otherwise it restores the prior WebView history/state.

- [ ] **Step 1: Write `WebErrorStateTest` and WebView configuration/lifecycle instrumentation tests**. Assert secure settings, internal/external navigation classification, first-launch URL, and restoration after Activity recreation.
- [ ] **Step 2: Run the focused tests to verify they fail** against the missing implementation.
  - Run: `./gradlew :app:testDebugUnitTest --tests '*WebErrorStateTest' :app:connectedDebugAndroidTest`
  - Expected: FAIL due to missing state/configuration implementation.
- [ ] **Step 3: Implement WebView setup**: JavaScript and DOM storage enabled for the official site; file/content access disabled; mixed content disabled; popup support disabled; safe browsing enabled when supported; no JS bridge; standard WebView cookie persistence.
- [ ] **Step 4: Implement trusted-host navigation**: allow only approved ChatGPT/OpenAI HTTPS hosts in the WebView; open ordinary external HTTPS links through Android; block invalid/custom schemes; never bypass TLS errors.
- [ ] **Step 5: Implement loading progress, main-frame network error/retry, and renderer-process recovery** without resetting to a new conversation unless the Activity is freshly launched.
- [ ] **Step 6: Run unit and instrumented tests.**
  - Run: `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest`
  - Expected: PASS; Activity recreation preserves the WebView route and policy tests reject unsafe navigation.
- [ ] **Step 7: Commit Task 3** as `feat: add secure ChatGPT WebView and lifecycle handling`.

### Task 4: Add uploads, microphone consent, Back/IME handling, Settings and About screens

**Files:**
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/WebPermissionPolicy.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/web/FileUploadCoordinator.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/ui/SettingsViewFactory.kt`
- Create: `app/src/main/kotlin/com/rollinkxx/chatgptglass/ui/AboutViewFactory.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/kotlin/com/rollinkxx/chatgptglass/MainActivity.kt`
- Test: `app/src/test/kotlin/com/rollinkxx/chatgptglass/web/WebPermissionPolicyTest.kt`
- Test: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/web/FileUploadCancellationTest.kt`
- Test: `app/src/androidTest/kotlin/com/rollinkxx/chatgptglass/BackNavigationTest.kt`

**Interfaces:**
- `WebPermissionPolicy` allows only audio capture from the trusted ChatGPT origin; camera, geolocation, notifications, and all unknown resources are denied.
- `FileUploadCoordinator` completes a pending file chooser exactly once; cancel returns `null`.
- Native Settings and About views do not alter the ChatGPT website DOM or account state.

- [ ] **Step 1: Write permission-policy, picker-cancel, and Back-navigation tests** covering trusted/untrusted origins, unsupported resources, cancellation, IME, WebView history, and root exit.
- [ ] **Step 2: Run tests and verify they fail** because the policy/coordinator and native secondary screens are absent.
  - Run: `./gradlew :app:testDebugUnitTest --tests '*WebPermissionPolicyTest' :app:connectedDebugAndroidTest`
  - Expected: FAIL due to missing policy/coordinator and UI.
- [ ] **Step 3: Implement Android document-picker integration** for WebView file inputs and ensure cancellation or Activity teardown resolves the pending callback safely.
- [ ] **Step 4: Implement microphone permission flow**: check the HTTPS origin against the trusted policy, request Android `RECORD_AUDIO` at runtime only when needed, grant only `RESOURCE_AUDIO_CAPTURE` after user consent, and deny unknown resources.
- [ ] **Step 5: Implement Back order and keyboard insets**: hide native bottom navigation while IME is visible; Back closes IME first, then WebView history, then follows Android's normal root behavior.
- [ ] **Step 6: Implement native Settings and About screens** with matching color tokens, clear accessibility labels, a concise independent-app disclaimer, and no account/credential controls.
- [ ] **Step 7: Run unit and instrumented tests.**
  - Run: `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest`
  - Expected: PASS; denied/canceled capabilities do not crash or hang callbacks.
- [ ] **Step 8: Commit Task 4** as `feat: support uploads permissions and native secondary screens`.

### Task 5: Add reusable Android CI, project documentation, and final verification

**Files:**
- Create: `.github/workflows/android-ci.yml`
- Create: `README.md`
- Create: `docs/testing/manual-smoke-test.md`
- Modify if needed: `app/build.gradle.kts`, tests, or WebView policy files only to resolve verified failures.

**Interfaces:**
- Pull requests and manual `workflow_dispatch` call the pinned reusable workflow.
- The workflow builds `:app:assembleDebug`, runs `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:connectedDebugAndroidTest`, then publishes the debug APK and evidence.
- README describes the app as an independent wrapper and documents the WebView/authentication limitations honestly.

- [ ] **Step 1: Add a manual smoke-test checklist** for fresh launch, sign-in routes, official history/sidebar, external links, upload, microphone consent, keyboard/Back, offline recovery, rotation, and relaunch.
- [ ] **Step 2: Add the reusable CI caller workflow** for `pull_request` and `workflow_dispatch`, pinning the infrastructure full commit SHA exactly.
- [ ] **Step 3: Add README** documenting design, architecture, build/test commands, CI artifacts, app limitations, and no-credential policy.
- [ ] **Step 4: Run local/available verification.**
  - Run: `./gradlew clean :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`
  - Expected: BUILD SUCCESSFUL with all unit tests passing and no lint errors.
- [ ] **Step 5: Open a pull request against `main`** so the reusable KVM emulator workflow runs. Do not merge until its build, unit tests, lint, and instrumented test results have been inspected.
- [ ] **Step 6: Inspect the workflow run, test reports, KVM probe, and APK artifact.** If any step fails, use systematic debugging, add a regression test first, and rerun the full affected checks.
- [ ] **Step 7: Request a whole-branch code review** and resolve all Critical/Important findings before reporting the implementation milestone.
- [ ] **Step 8: Commit any verified fixes** and verify the PR's latest workflow run is green.
- [ ] **Step 9: Report exact branch, PR, commit, CI run, test counts, APK artifact, and any unverified authentication/device limitations.** Do not claim release signing; that is outside this initial milestone.

---

## Execution Notes

- Use one feature branch: `feat/android-webview-shell`; do not commit implementation changes directly to `main`.
- Follow TDD for every behavior change: write the assertion, run it and observe failure, implement the smallest change, rerun and observe success.
- If a Gradle task fails unexpectedly, invoke systematic-debugging before changing code.
- The actual reusable workflow YAML and its pinned SHA are authoritative; do not assume README-only claims about steps that are absent from that YAML.
- No independent reviewer subagent is exposed by this connector, so the implementer must perform a structured self-review and clearly disclose that an independent automated subagent review was unavailable.
