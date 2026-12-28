# ChatGPT Glass — Manual Smoke Test

Use this checklist on a real Android device after the CI build is green. Do not mark identity-provider compatibility as verified until the full login flow has been exercised on the device.

## Launch and ChatGPT session

- [ ] Install the debug APK and launch from the app icon.
- [ ] Confirm ChatGPT opens directly without a dashboard or native welcome screen.
- [ ] Sign in using the available account methods.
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
