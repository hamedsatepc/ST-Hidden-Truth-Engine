# ST Hidden Truth Engine

ST Hidden Truth Engine is a text-investigation toolkit. It extracts review cues from supplied text; it does **not** determine objective truth or verify claims against outside sources.

## Android app

The native Android app is built with Kotlin and Jetpack Compose. Its current feature set (0.4.0):

- Persian and English interface, with the selected language and light/dark theme remembered locally.
- Text-only input with a 30,000-character limit, paste, sample text, and clear actions.
- On-device analysis on a background dispatcher; no account, server, or network permission is required for analysis.
- Word, sentence, paragraph, and average sentence-length statistics.
- Heuristic claim extraction and sentence-indexed uncertainty markers.
- Sentence-indexed absolute-language, causal-language, and source-attribution signals with the exact matched terms.
- Numeric-statement extraction, including normalized Persian/Arabic digits.
- Conservative contradiction candidates plus near-duplicate sentence detection, both with shared-term evidence.
- Expanded copy/share reports that preserve sentence context without appending the original full input.
- Copy and share report actions. The exported summary includes extracted signals, not the full original input.
- Adaptive launcher icon and right-to-left layout support.

The Android analysis engine is deterministic, rule-based, and fully on-device. It supports common Persian/Arabic character normalization, Arabic Yeh/Kaf variants, Persian/Arabic digit normalization, and ZWNJ-aware tokenization. Each new signal links back to a sentence and matched phrase. Similarity and language markers are review cues only; they do not provide full semantic understanding.

## Build and test Android

Requirements: JDK 17, Android SDK (platform 35), Android Gradle Plugin 8.7.3, and Gradle 8.9.

```bash
cd android
gradle testDebugUnitTest
gradle assembleDebug
gradle assembleRelease
```

The GitHub Actions workflow runs Android unit tests before packaging both debug and release APKs. Download the artifacts from **Actions → Android APK build → workflow run → Artifacts**.

- **st-hidden-truth-engine-debug-apk** is signed with the Android debug key and is intended for immediate testing.
- **st-hidden-truth-engine-release-apk** is optimized with R8. It is signed only when the repository signing secrets below are configured; without them, it is an unsigned release build and cannot be installed directly.

## Configure secure release signing

**Never commit a keystore, password, or signing key to this repository.** Create a release key locally and keep a protected backup. Loss of this key can prevent future updates from being accepted as updates to the same installed app.

Example key creation (run locally and keep the resulting file private):

```bash
keytool -genkeypair -v \\
  -keystore st-hidden-truth-release.jks \\
  -alias st-hidden-truth \\
  -keyalg RSA -keysize 4096 -validity 10000
```

Convert the keystore to a single-line Base64 value on Linux:

```bash
base64 -w 0 st-hidden-truth-release.jks
```

In GitHub, open **Settings → Secrets and variables → Actions → New repository secret** and add:

- **ANDROID_KEYSTORE_BASE64**: the Base64 output above.
- **ANDROID_KEYSTORE_PASSWORD**: the keystore password.
- **ANDROID_KEY_ALIAS**: st-hidden-truth (or the alias you selected).
- **ANDROID_KEY_PASSWORD**: the key password.

The workflow decodes the key only into the temporary GitHub runner directory, validates the alias, and passes its path to Gradle. The keystore is not written to the repository or included in artifacts.

## Python analysis engine

Install dependencies and run the CLI:

```bash
python -m pip install -r requirements.txt
python -m engine.analyzer --text "Paste a text to analyze here" --output report.json
```

Or use a UTF-8 file:

```bash
python -m engine.analyzer --input input.txt --output report.json
```

The Python workflow can also create a downloadable JSON analysis artifact through GitHub Actions.

## Web interface

The frontend is in the frontend directory. It currently provides a browser-side preliminary analysis. GitHub Pages must be enabled in repository **Settings → Pages**, with **GitHub Actions** selected as the build source, before its deployment workflow can publish the site.

## Scope, privacy, and limitations

- The Android analyzer processes text locally. It does not transmit the input to a backend.
- The current Android app does not search the web, retrieve external evidence, identify authors, or independently verify factual claims.
- Absolute-language markers do not prove deception; causal phrases do not prove causation; source-attribution phrases do not prove a cited source is real or reliable.
- Numeric extraction identifies values but does not check arithmetic, units, dates, or whether the values are accurate.
- Contradiction candidates use lexical overlap and opposite negation cues. Near-duplicate detection uses token-set similarity. Both can produce false positives and miss relevant relationships.
- Claim extraction and repeated concepts remain heuristic text signals, not semantic understanding.
- Treat every output as a lead for human review, never as proof.

## Project structure

- engine/: Python text-analysis package.
- android/: native Kotlin/Jetpack Compose Android application and tests.
- frontend/: static browser interface.
- tests/: Python regression tests.
- .github/workflows/: automated tests, analysis, Pages deployment, and Android APK builds.
