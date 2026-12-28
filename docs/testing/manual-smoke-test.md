# ChatGPT Glass — Manual Smoke Test

Use this checklist on a real Android device after the CI build is green. Do not mark identity-provider compatibility as verified until the full login flow has been exercised on the device.

## Launch and ChatGPT session

- [ ] Install the debug APK and launch from the app icon.
- [ ] Confirm ChatGPT opens directly without a dashboard or native welcome screen.
- [ ] Sign in using email and password; confirm the ChatGPT landing page is visible.
- [ ] Send a test message and confirm a response renders.
- [ ] Close and relaunch the app; confirm the WebView-managed ChatGPT session remains available.
- [ ] Tap the launcher icon again while the app is at the top of its task; confirm a new ChatGPT home/new-chat page is opened.
- [ ] Open Android Recents and return to the existing task; confirm the current page is retained rather than reset.

## ChatGPT website features

- [ ] Open the official ChatGPT history sidebar.
- [ ] Use the website's conversation search.
- [ ] Open an existing conversation and send a test message.
- [ ] Confirm the native navigation does not cover the web composer.
- [ ] Switch to Settings and About, then return to Chat; confirm the same WebView page/session remains.

## Android navigation and layout

- [ ] Rotate the device during a conversation; confirm the active page is restored.
- [ ] Open the keyboard; confirm the native bottom navigation hides and does not cover the composer.
- [ ] Press Back while the keyboard is open; confirm the keyboard closes first.
- [ ] Press Back in Chat with web history; confirm WebView navigates backward.
- [ ] Press Back from Settings or About; confirm the app returns to Chat.
- [ ] Press Back at the root page; confirm Android handles the normal Activity exit behavior.
- [ ] Confirm text contrast, tap targets, and navigation labels are readable at the device's display size.

## Navigation and security

- [ ] Open a normal HTTPS external link; confirm Android's external handler opens it.
- [ ] Confirm HTTP URLs, custom schemes, malformed URLs, credential-style URLs, and suffix-spoofed hosts are not loaded inside the trusted WebView.
- [ ] Confirm certificate/TLS errors are canceled and there is no option to proceed through an invalid certificate.
- [ ] Confirm Safe Browsing remains enabled on Android System WebView versions that support it.

## Native downloads, settings, and session management

- [ ] Download a real file from ChatGPT; confirm Download Manager displays progress and a completion notification.
- [ ] Open Android Downloads from Settings and open the downloaded file.
- [ ] Confirm an insecure HTTP or malformed download URL is rejected; verify no Cookie or Authorization header is copied into download requests.
- [ ] Toggle navigation haptics off and confirm the preference persists after app relaunch.
- [ ] Toggle keep-screen-on on; confirm it applies only while Chat is selected and is removed on Settings/About and when the app is backgrounded.
- [ ] Use cache-only cleanup and verify the ChatGPT session remains signed in.
- [ ] Open the clear-session action; cancel the confirmation and verify the session remains signed in.
- [ ] Confirm the clear-session action; verify ChatGPT asks for login again and app preferences remain intact.

## Files and microphone

- [ ] Use ChatGPT's file upload control and select one file from Android's document picker.
- [ ] Open the picker again and cancel; confirm the page remains responsive and no pending chooser is left behind.
- [ ] Verify audio capture prompts for Android microphone permission only when requested by a trusted ChatGPT/OpenAI origin.
- [ ] Deny microphone permission; confirm audio capture is denied without crashing.
- [ ] Grant microphone permission; confirm the site can use the requested audio capture.
- [ ] Confirm camera, geolocation, and unknown web resources are denied.

## Recovery

- [ ] Disable network access, reload ChatGPT, and confirm a recoverable native error appears.
- [ ] Restore network access and retry; confirm the website loads.
- [ ] Confirm renderer-process recovery does not crash the Activity.
- [ ] Force-stop the app and relaunch; confirm a fresh ChatGPT landing page is loaded.

## Account-specific login verification record

| Provider / method | Result | Notes |
| --- | --- | --- |
| Email / password | Pending | Test with an account authorized by the owner. |
| Google sign-in | Pending | Embedded user-agent restrictions may require browser handoff. |
| Apple / other provider | Pending | Verify only when the provider is offered for the account. |


## R8 release verification

- [ ] Build `:app:assembleRelease` and confirm the release APK is smaller than the debug APK; record exact byte sizes from the same commit.
- [ ] Confirm `app/build/outputs/mapping/release/mapping.txt` exists and is archived with that release.
- [ ] Install and exercise the R8-minified release build: login, send messages, native navigation, downloads, microphone consent, and settings.
- [ ] Confirm `apksigner verify --verbose --print-certs` succeeds on the signed release APK.
