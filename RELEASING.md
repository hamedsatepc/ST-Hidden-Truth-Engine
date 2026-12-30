# Android release checklist

## Before a release

1. Confirm the Android `versionName` and increment `versionCode` in `android/app/build.gradle.kts`.
2. Run Python tests and Android unit tests.
3. Build both debug and release APKs through the **Android APK build** GitHub Actions workflow.
4. Verify the debug APK signature and, when signing is configured, verify the release APK signature.
5. Review the SHA-256 checksum artifact and archive the tested release files.

## Production signing

A production release must be signed with a stable private keystore. Do not use the ephemeral CI debug key for distribution.

Create a private key locally and keep a protected backup. Configure these GitHub repository Actions secrets:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

The workflow writes the decoded keystore only to the temporary runner directory, checks the alias, and passes its location to Gradle. The keystore is not committed to this repository or uploaded as an artifact.

**Never rotate or replace the release keystore casually.** Android updates to an installed application must use a signing identity compatible with the one already installed.

## Artifact meanings

- `st-hidden-truth-engine-debug-apk`: signed with the CI debug key; suitable for development testing only.
- `st-hidden-truth-engine-release-apk`: optimized release APK. It is installable only when the private release signing secrets are configured.
- `st-hidden-truth-engine-checksums`: SHA-256 checksums for both APK outputs.

## Online search configuration

The app defaults to Wikipedia search and does not require an API key for that mode. Brave Search is optional and uses the individual user's own API key. Never hard-code a developer-owned or shared Brave key into the APK, source tree, CI artifacts, or public repository.
