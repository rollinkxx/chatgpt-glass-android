# ChatGPT Glass — Release Signing

ChatGPT Glass releases are built with R8 code shrinking, resource shrinking, and APK signature verification.

## Required repository Actions Secrets

Create these under **Settings → Secrets and variables → Actions → Repository secrets**:

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded contents of the PKCS12 keystore |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | `chatgptglassrelease` |
| `ANDROID_KEY_PASSWORD` | Private-key password |

The release workflow does not run for pull requests. It only runs when a `v*` tag is pushed. It validates that every secret is present, decodes the keystore under `$RUNNER_TEMP` with restrictive file permissions, builds the optimized release APK, verifies the APK with Android `apksigner`, and then publishes the APK and matching R8 mapping file.

## Encode a signing key locally

Use a long random password and keep the generated keystore in secure offline storage. Do not commit it.

The generated ChatGPT Glass signing package supplied separately contains the keystore, alias, random password, and copy-ready Base64 Actions Secret. Do not put that package into this repository or share it publicly.

For a new key generated locally, encode it without line breaks:

```bash
base64 -w 0 chatgpt-glass-release.p12
```

On Android/Termux, if `base64 -w 0` is not supported, use:

```bash
base64 chatgpt-glass-release.p12 | tr -d '\\n'
```

## Publish

After all four secrets exist, tag a verified commit with a semantic version such as `v1.0.1` and push the tag. The workflow creates a release only after signature verification succeeds.

Keep the original keystore and passwords in at least two secure offline backups. If the signing key is lost, future updates may no longer be installable over the existing app. Do not rotate it casually.

## R8 mapping

Every published release includes the matching `mapping.txt`. Keep it with the exact release evidence; it is required to de-obfuscate stack traces from that build.


## Android versioning

Release tags must use strict `vMAJOR.MINOR.PATCH` format, for example `v1.0.1`. The release workflow derives a monotonic Android `versionCode` as `1,000,000 + MAJOR * 1,000,000 + MINOR * 1,000 + PATCH`, after validating each component. Keep tags increasing so Android accepts each APK as an in-place update.
