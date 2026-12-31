# ST Hidden Truth Engine

ST Hidden Truth Engine is a hybrid text-investigation and evidence-discovery toolkit. It combines private, on-device linguistic analysis with user-triggered retrieval of external source references. It does **not** automatically determine objective truth or label claims true or false.

## Android app

The native Android app is built with Kotlin and Jetpack Compose. Its current feature set (1.3.0):

- Persian and English interface, with the selected language and light/dark theme remembered locally.
- Text-only input with a 30,000-character limit, paste, sample text, and clear actions.
- On-device analysis on a background dispatcher. No account or network connection is required for the local analysis stage.
- Optional online source discovery from extracted claims: Wikipedia search without an API key, or Brave Search API with a user-supplied key.
- Online search is explicitly user-triggered from an individual claim. Only the selected claim or custom phrase is sent to the configured provider, not the entire document.
- Search result cards show source title, domain, snippet, available update/publication date and link. Results can be opened in a browser and included in copied/shared reports.
- Users can manually annotate each opened source as supporting, opposing, or contextual, and include those user-assigned assessments and totals in their report.
- Brave API credentials are encrypted locally with an AES-GCM key held by Android Keystore; the plaintext key is not stored in repository files or preferences.
- Word, sentence, paragraph, and average sentence-length statistics.
- Heuristic claim extraction and sentence-indexed uncertainty markers.
- Sentence-indexed absolute-language, causal-language, and source-attribution signals with the exact matched terms.
- Numeric-statement extraction, including normalized Persian/Arabic digits.
- Conservative contradiction candidates plus near-duplicate sentence detection, both with shared-term evidence.
- Expanded copy/share reports that preserve sentence context without appending the original full input.
- Copy and share report actions. Reports do not append a separate full-input block, but extracted sentence excerpts may reproduce part or all of a short input; a privacy notice is included before sharing.
- Save investigation cases to a private on-device SQLite history, reopen them for re-analysis, or delete them. The latest 100 cases are retained.
- Export a versioned structured JSON report, including extracted signals and retrieved sources with user-assigned assessments. JSON has no dedicated full-input field, but sentence excerpts in extracted signals may reproduce part or all of a short input; review the file before sharing.
- Build an investigation relationship graph from extracted statement pairs and sources retrieved for the currently selected query.
- Distinguish lexical contradiction candidates, near-duplicate statements, user-assessed source relationships, and unassessed sources.
- Include graph nodes, edges, shared terms, and similarity scores in JSON exports; relationship labels remain review cues rather than truth verdicts.
- Adaptive launcher icon and right-to-left layout support.

The local analysis engine is deterministic, rule-based, and fully on-device. It supports common Persian/Arabic character normalization, Arabic Yeh/Kaf variants, Persian/Arabic digit normalization, and ZWNJ-aware tokenization. Each signal links back to a sentence and matched phrase. Similarity and language markers are review cues only; they do not provide full semantic understanding. Online search is a separate, explicit action.


## Linux desktop application

A native desktop client is available for Linux Mint, Ubuntu, and compatible Debian-based distributions. It uses the same Python analysis engine as the CLI and does not require Java, Android SDK, or a backend.

Features include:
- Persian/English interface with light and dark themes.
- Offline text analysis, potential-claim extraction, language signals, numeric statements, contradiction candidates, and near-duplicate detection.
- Local SQLite investigation history (latest 100 cases).
- Versioned JSON and plain-text report export.
- A relationship view for candidate statement pairs and user-assessed source links.
- Optional Wikipedia search, initiated manually for one selected claim or custom phrase.

Download the `st-hidden-truth-engine-linux-amd64` artifact from **Actions → Linux Desktop Build → workflow run → Artifacts**. It contains a Debian installer, a portable executable archive, and SHA-256 checksums.

Install the Debian package on Linux Mint or Ubuntu:

```bash
cd ~/Downloads
sudo apt install ./st-hidden-truth-engine_*_amd64.deb
```

Then launch **ST Hidden Truth Engine** from the application menu or run `st-hidden-truth-engine`. Full source-build instructions are in [linux/README-linux.md](linux/README-linux.md).

Saved Linux cases are stored at `~/.local/share/st-hidden-truth-engine/history.sqlite3`. Local analysis does not upload the input. Wikipedia search sends only the selected phrase when the user explicitly starts a search. The Linux app does not currently include the Android Brave Search integration.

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

## Investigation history

Saved cases are stored only in the app's private local SQLite database. Each case retains the original input text and creation time. The app keeps the latest 100 cases; opening a case reruns local analysis. Saved text is not uploaded as part of saving or reopening a case.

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

- Offline analysis processes the complete input locally and does not transmit it to an ST backend. A separate online search sends only the selected query to Wikipedia or Brave when the user explicitly taps a source-search action.
- Search providers return discovery results and snippets, not proof. The app does not automatically evaluate whether a source supports or refutes a claim.
- Wikipedia coverage can be incomplete. Brave Search requires an API key and a provider account/plan; availability and quotas are controlled by Brave.
- When online search is used, the selected claim or custom phrase is disclosed to the configured third-party provider. Do not search confidential text unless you accept that disclosure.
- The app does not identify authors, authenticate sources, or independently verify factual claims.
- Absolute-language markers do not prove deception; causal phrases do not prove causation; source-attribution phrases do not prove a cited source is real or reliable.
- Numeric extraction identifies values but does not check arithmetic, units, dates, or whether the values are accurate.
- Contradiction candidates use lexical overlap and opposite negation cues. Near-duplicate detection uses token-set similarity. Both can produce false positives and miss relevant relationships.
- Claim extraction and repeated concepts remain heuristic text signals, not semantic understanding.
- Treat every output as a lead for human review, never as proof.

## Project structure

- engine/: Python text-analysis package.
- android/: native Kotlin/Jetpack Compose Android application and tests.
- linux/: native Tkinter desktop app, Debian packaging, launcher, and Linux documentation.
- frontend/: static browser interface.
- tests/: Python regression tests.
- .github/workflows/: automated tests, analysis, Pages deployment, Android APK builds, and Linux desktop packaging.
