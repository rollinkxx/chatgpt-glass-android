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

The release workflow never runs from pull-request events. It supports three paths:

- A `v*` tag push builds, verifies, and publishes a public GitHub Release. The tag must point to a commit already merged into `main`.
- A deliberate merge to `main` whose commit title starts with `[release] vMAJOR.MINOR.PATCH` also builds, verifies, creates that tag at the merged commit, and publishes the public GitHub Release. The marker is required; ordinary merges to `main` do not publish.
- A manual run from **Actions → Signed Android Release → Run workflow** validates signing without publishing by default. Choose the `main` branch and enter a strict semantic version such as `v1.0.0`. Manual runs are validation-only and never publish a public release. The resulting signed APK is retained as a repository Actions artifact for 14 days, alongside its signature verification output and SHA-256 checksums. Repository artifact access follows GitHub's access controls; this does not make the APK a secret or replace secure keystore handling.

Both paths validate that every secret is present, decode the keystore under `$RUNNER_TEMP` with restrictive file permissions, build the optimized release APK, verify its certificate using Android `apksigner`, and archive the matching R8 mapping file as a separate diagnostic artifact. The workflow also compares the APK certificate fingerprint with the previously generated release certificate so an accidentally replaced keystore fails closed.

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

After all four secrets exist, either push a semantic-version tag (for example `v1.0.1`) that points to a verified commit already merged into `main`, or use the explicit `[release] v1.0.1` commit-title marker when merging the release PR. The workflow creates the GitHub Release only after signature, certificate fingerprint, R8 mapping, and packaged SDK metadata verification succeed.

Keep the original keystore and passwords in at least two secure offline backups. If the signing key is lost, future updates may no longer be installable over the existing app. Do not rotate it casually.

## R8 mapping

Every published release includes the matching `mapping.txt`. Keep it with the exact release evidence; it is required to de-obfuscate stack traces from that build.


## Android versioning

Release tags must use strict `vMAJOR.MINOR.PATCH` format, for example `v1.0.1`. The release workflow derives a monotonic Android `versionCode` as `1,000,000 + MAJOR * 1,000,000 + MINOR * 1,000 + PATCH`, after validating each component. Keep tags increasing so Android accepts each APK as an in-place update.
