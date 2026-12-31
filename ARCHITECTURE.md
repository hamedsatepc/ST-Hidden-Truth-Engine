# Architecture — ST Hidden Truth Engine 1.3.0

## Android application

The Android app is a native Kotlin / Jetpack Compose application.

### Local analysis path

1. User enters or pastes up to 30,000 characters.
2. TruthAnalyzer normalizes Unicode and Persian/Arabic variants.
3. The text is split into sentences and tokens.
4. Deterministic detectors extract claims, uncertainty language, absolute language, causal phrasing, source-attribution wording, numeric statements, repeated concepts, near-duplicate sentences, and low-confidence contradiction candidates.
5. The result is rendered with sentence context and can be copied or shared.

This path is local and does not invoke network services.

### Evidence discovery path

Evidence search is a separate user action attached to an extracted claim or a custom phrase typed by the user.

- WikipediaSearchClient provides a no-key search path.
- BraveSearchClient provides broader web search when the user configures their own Brave API key.
- EncryptedSecretStore uses AES-GCM backed by Android Keystore for local API-key storage.
- EvidenceSource standardizes titles, links, snippets, domains, provider names, and available publication metadata.
- Users can manually mark each source as supporting, opposing, or contextual; these labels are user assessments, not automated judgments.
- ReportFormatter can append retrieved references and the user's assessment counts to a user-requested export.

The app displays discovery results and does not infer a truth verdict from search ranking or snippets.

## Investigation history

The Android app stores saved cases in a private SQLite database. Each record contains a user-defined or automatically derived title, the original text, and a creation timestamp. The latest 100 records are retained. Opening a case reloads its text and reruns the local analyzer; the database is never used as a remote sync service.

## Investigation relationship graph

InvestigationGraphBuilder creates a local, deterministic graph from the current analysis report and the sources explicitly retrieved for the selected query.

- Statement nodes represent extracted potential claims and statements referenced by contradiction or near-duplicate candidates.
- Local edges represent possible lexical contradictions or near-duplicate wording and include shared terms and similarity scores where available.
- Source nodes represent retrieved evidence references.
- Source edges use only the user's explicit assessment (supports, opposes, context); sources without a manual label remain unassessed.
- The graph is rendered in the Android report and serialized in JSON exports.

The graph does not infer that a source proves a claim. It does not semantically determine whether statements agree, conflict, or refer to the same event. Every relationship is a review aid and must be checked against the full source.

## Python engine

The Python package in engine/ mirrors the deterministic signal extraction for CLI and JSON report workflows. It is not currently used as a remote service by the Android app.

## Frontend

The static frontend is an independent preliminary browser-side analysis demo. It is not the Android online evidence-search interface.

## Security and operations

- Android network access is used only for the explicit external search path.
- All network endpoints use HTTPS.
- The full source document is not sent to search providers; only the exact claim or custom query submitted by the user is.
- Search API keys are user-owned, locally encrypted, and excluded from Git.
- No ST backend, user account, or telemetry service is required.
- Debug APKs are for testing. Production updates should always be signed with the same privately controlled release keystore.


## Structured JSON report export

The Android app serializes an analysis report using a versioned JSON schema and can also create a plain-text copy/share report. Both formats contain extracted heuristic signals, sentence excerpts, possible contradiction and similarity candidates, and (when requested) metadata for sources explicitly retrieved by the user. Source assessments are represented as user-assigned labels. Neither format appends a separate full-input block. However, retained sentence excerpts may reproduce part or all of a short input. Both reports include a privacy notice explaining this; users should review the content before sharing. For JSON, the user chooses the destination through Android's system document picker.


## Linux desktop application

The Linux desktop client is a native Tkinter application that runs locally without a service process.

- `linux/st_hidden_truth_engine.py` provides the desktop UI, background analysis execution, local case history, source search controls, and report actions.
- `linux/core.py` exposes the explicit Wikipedia search helper, JSON/text report formatting, and investigation relationship graph serialization.
- The UI imports `engine.analyzer.analyze`; it does not maintain a separate analysis implementation.
- SQLite stores only cases explicitly saved by the user. The latest 100 records are retained under the user's XDG data directory.
- A user-triggered Wikipedia request sends only the chosen claim or custom search phrase. No network request is made by the local analysis path.
- PyInstaller builds a self-contained executable, which is packaged as a Debian `.deb` and portable `.tar.gz` archive by GitHub Actions.

The desktop graph distinguishes lexical candidate relationships from user-assigned source assessments. Missing assessments remain unassessed. Neither the graph nor search snippets constitute factual verification.
