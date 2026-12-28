# ChatGPT Glass Activity Center — Design

## Intent

Replace the low-value About destination in the bottom navigation with a useful Status destination. Keep Chat and Settings. Move About information into Settings. The Status screen gives the user one place to inspect the public project's CI, releases, and basic app/device diagnostics.

## Goals

- Bottom navigation becomes Chat, Status, Settings.
- Status shows recent GitHub Actions workflow runs for `rollinkxx/chatgpt-glass-android`, including workflow name, result, branch/commit, and completion time.
- Status shows the latest public GitHub Release, release notes, version/tag, and available APK assets with an external download/open action.
- Status shows local ChatGPT WebView/network state and app/device diagnostic information that can be copied without including conversation content, cookies, authorization data, or private URLs.
- Refresh occurs when Status is opened and on explicit user request; display the last successful update time.
- Last successful data remains visible as cached/stale data when offline or rate-limited, and is clearly labeled as stale.

## Non-goals

- No GitHub account login, token, write scopes, repository mutations, or additional backend.
- No periodic background GitHub polling and no GitHub-related notifications.
- No automatic APK installation/updater in this feature.
- No conversation history, prompt, or response content in diagnostics.

## Approaches

1. **Developer Center:** show only GitHub workflow and release information. This is simple but leaves the app's About tab unused and does not provide the broader status view discussed.
2. **Activity Center (chosen):** combine workflow status, public releases, local connectivity, and safe diagnostics. This makes the replacement tab useful during both development and normal use.
3. **Remote dashboard/backend:** aggregate status through a server. Rejected because the repository is public and read-only API access is sufficient; a backend adds cost and maintenance.

## User-facing structure

- Bottom navigation: Chat | Status | Settings.
- Status: a concise app/connectivity card, recent workflow cards, latest release card, and a diagnostics/copy action.
- Settings: existing preferences and session/download controls remain; About/version/licence information moves to a section near the bottom.

## Constraints and behavior

- Use unauthenticated, read-only GitHub REST endpoints for public workflow runs and releases.
- Do not embed a GitHub token in the APK.
- Keep network work off the main thread and bound the number/size of requests.
- Handle empty history, API errors, rate limits, malformed/partial JSON, missing release assets, and offline operation without crashing.
- Never present cached values as live: label them with their original update timestamp and stale state.
- No background fetch is required; opening Status and explicit refresh are the only refresh triggers.
- Preserve existing navigation/back behavior and keep the Chat WebView instance alive while switching destinations.

## Implementation calls

- Follow the existing Kotlin + Android Views/XML architecture.
- Use a small read-only GitHub data client and typed models; keep parsing separate from UI rendering.
- Keep API base/paths fixed to GitHub's official public API and hard-code only the public repository identity, not user credentials.
- Cache only the small status/release response data required to render the screen.
- Put About details inside Settings rather than a fourth bottom-navigation item.

## Acceptance

- A user can inspect the latest workflow status and public release from Status.
- Offline/API failure retains a clearly marked last-known result or a useful empty/error state.
- Refresh does not freeze Chat or the UI.
- No token, cookie, prompt, response text, or session secret is sent to GitHub.
- Navigation and existing Chat/Settings behavior continue to pass the full test suite.
