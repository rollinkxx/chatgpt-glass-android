# ChatGPT Glass for Android

An independent native Android shell for [chatgpt.com](https://chatgpt.com/), built with Kotlin, Android Views, and Android WebView.

> **Unofficial application.** ChatGPT and OpenAI are trademarks of their respective owners. This project is not affiliated with, endorsed by, or sponsored by OpenAI.

## Product direction

ChatGPT Glass uses a premium Futuristic Glass visual system around the official ChatGPT website.

| Token | Value |
| --- | --- |
| Obsidian background | `#101116` |
| Cyan accent | `#22D3EE` |
| Violet accent | `#8B5CF6` |

The native Android shell provides:
- Direct ChatGPT entry without a dashboard.
- Native bottom navigation for Chat, Settings, and About.
- A persistent WebView instance while switching between native destinations.
- Native loading, retry, and connection-error surfaces.
- Native Download Manager integration for HTTPS file downloads.
- Persistent haptic and keep-screen-on settings, cache-only cleanup, and a separately confirmed website-session reset.
- A restrained dark glass visual treatment.

The official ChatGPT website continues to own the message composer, conversation interface, account, history sidebar, and history search. These website components are intentionally not modified.

## Architecture

- **Language:** Kotlin with Android Gradle Plugin 9 built-in Kotlin support.
- **Native UI:** Android Views/XML (no Compose).
- **Web content:** a single Android WebView loading `https://chatgpt.com/`.
- **Session:** normal WebView-managed cookies and website storage; credentials and tokens are never extracted or stored by this app.
- **Navigation policy:** only HTTPS ChatGPT/OpenAI first-party domains are embedded. Ordinary HTTPS destinations open in the system handler. HTTP, custom schemes, malformed URLs, suffix-spoofed hosts, and ambiguous credential URLs are blocked.
- **Permissions:** file selection uses Android's document picker. Audio capture is the only web permission considered, and it requires a trusted HTTPS origin plus Android runtime microphone consent.
- **No service dependency:** no custom backend, API key, or OpenAI API billing is used.

## Important authentication limitation

Some identity providers restrict authentication in embedded WebViews. When a login method redirects to an external browser, the browser and the app's WebView may not share the same cookie store. Do not assume every sign-in provider works inside this wrapper. The actual login paths must be smoke-tested on a device.

The app does not intercept passwords, session cookies, access tokens, or page DOM. It does not inject CSS or JavaScript into ChatGPT's private interface.

## Release optimization

The release variant enables the AGP 9.5 R8 optimization DSL. This enables code shrinking, obfuscation, and resource shrinking together. Debug builds remain unminified for easier diagnosis.

Build an optimized unsigned release candidate and retain its R8 mapping file:

```bash
./gradlew :app:assembleRelease
```

The optimized APK is written to `app/build/outputs/apk/release/app-release-unsigned.apk` when release signing secrets are not configured. The matching R8 mapping file is written to `app/build/outputs/mapping/release/mapping.txt`.

For signed publishing, configure the four Actions Secrets described in [release signing](docs/release-signing.md), then either push a verified `v*` tag or merge the approved release PR with a commit title starting `[release] vMAJOR.MINOR.PATCH`. Ordinary merges do not publish. The release workflow verifies the certificate fingerprint and packaged SDK metadata before creating a GitHub Release.

## Build locally

Requirements:
- JDK 21.
- Android SDK platform 37 and Android SDK Build Tools 36.0.0 or a compatible version selected by Android Gradle Plugin.
- Android SDK Platform Tools for device installation.

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

Run unit tests and lint:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

Run Android instrumented tests on a connected device or emulator:

```bash
./gradlew :app:connectedDebugAndroidTest
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Continuous integration

Pull requests targeting `main`, pushes to `main`, and manual workflow dispatch use the reusable workflow from [android-testing-infrastructure](https://github.com/rollinkxx/android-testing-infrastructure).

The workflow is pinned to the full infrastructure commit SHA:

`54bb39206a6302fbcbef5853c4ae7b0f1c819b4d`

The pipeline runs the Gradle build, JVM unit tests, lint, and KVM-accelerated API 35 x86_64 emulator instrumentation. It uploads the APK and test evidence as workflow artifacts.

## Signing and release security

Signing keys, passwords, and Base64 keystore data must never be committed. The signed release workflow reads these values only from GitHub Actions Secrets, decodes the keystore into the runner's temporary directory, and verifies the resulting APK with `apksigner`.

Keep a secure offline backup of the keystore, its password, and the matching R8 mapping file for every published version. Losing the signing key can prevent future in-place updates. See [release signing](docs/release-signing.md).

## Project documents

- [Approved design specification](docs/superpowers/specs/2026-12-28-chatgpt-glass-design.md)
- [Release, signing, and R8 specification](docs/superpowers/specs/2026-12-28-chatgpt-glass-release-r8-design.md)
- [Downloads specification](docs/superpowers/specs/2026-12-28-chatgpt-glass-downloads-design.md)
- [Functional settings specification](docs/superpowers/specs/2026-12-28-chatgpt-glass-settings-optimization-design.md)
- [Release signing instructions](docs/release-signing.md)
- [Manual smoke-test checklist](docs/testing/manual-smoke-test.md)
