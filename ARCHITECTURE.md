# Architecture — ST Hidden Truth Engine 1.2.0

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

The Android app serializes an analysis report using a versioned JSON schema. The export contains aggregate metrics, extracted heuristic signals, possible contradiction and similarity candidates, and metadata for sources explicitly retrieved by the user. Source assessments are represented as user-assigned labels. The original complete input text is intentionally excluded from this export. The user chooses the destination through Android's system document picker.
