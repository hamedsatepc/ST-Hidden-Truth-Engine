# Changelog

All notable project changes are recorded here.

## Linux Desktop 1.0.0 — 2026-12-31

### Native desktop application
- Added a Linux desktop app built with Tkinter that reuses the shared Python analysis engine.
- Added Persian and English interface controls, light/dark themes, text input safeguards, and background analysis.
- Added local SQLite investigation history capped at the latest 100 cases.
- Added human-readable TXT and versioned JSON exports with privacy notices.
- Added a local relationship view for lexical contradiction and near-duplicate candidates.
- Added optional user-triggered Wikipedia search for a selected claim or custom phrase.
- Added explicit user-assigned source assessments (supports, opposes, context); unknown sources remain unassessed.
- Added a Debian package, portable Linux archive, SVG launcher icon, and GitHub Actions packaging workflow.

### Trust, privacy, and limits
- Reuses the deterministic Python engine; no ST backend or account is required.
- Local analysis does not transmit the input. A user-triggered Wikipedia search sends only the selected query.
- Saved investigation text is stored locally in the user's XDG data directory, with a 100-case retention limit.
- Linguistic signals and graph edges remain review cues and are not truth verdicts.
- Added tests for export structure, privacy metadata, graph assessment provenance, and Wikipedia snippet cleanup.

## 1.3.0 — 2026-12-31

### Evidence intelligence graph
- Added a relationship graph that links lexical contradiction candidates and near-duplicate statements.
- Connected retrieved sources to the user-selected investigation query.
- Distinguished user-assigned supporting, opposing, and contextual labels from unassessed sources.
- Added graph nodes, edges, relationship labels, shared terms, and similarity scores to JSON exports.
- Added an in-app relationship view and unit tests for graph integrity and assessment provenance.
- Bumped the Android app to version 1.3.0 (versionCode 9).

### Trust and limitations
- Graph relationships are review cues only; lexical similarity does not establish semantic agreement or contradiction.
- Source assessment edges are explicitly marked as user-assigned, not generated truth judgments.
- PDF export is not yet implemented.
- Added explicit privacy notices to JSON and copy/share reports: extracted sentence excerpts may reproduce all of a short input.

## 1.2.0 — 2026-12-31

### Structured report export
- Added a versioned JSON report schema (schemaVersion 1.0).
- Added JSON export through Android's system document picker.
- Export includes analysis metrics, potential claims, uncertainty markers, repeated concepts, sentence-level language signals, numeric statements, possible contradictions, near-duplicate sentences, and retrieved evidence metadata.
- Includes user-assigned evidence assessments as labels, not automated verdicts.
- Excludes the original full input text from JSON exports.
- Added unit tests for JSON structure, evidence export, and privacy boundary.
- Bumped the Android app to version 1.2.0 (versionCode 8).

### Limitations
- JSON export is a structured representation of heuristic signals, not a factual verdict.
- Retrieved sources are references for human review, not proof.
- PDF export and claim-to-source graph linking are not yet implemented.

## 1.1.0 — 2026-12-31

### Investigation case management
- Added a private on-device SQLite store for saved investigation cases.
- Added a saved-cases history view with open and delete actions.
- Saved cases retain the original text locally; reopening a case reruns the deterministic analysis on-device.
- History is capped at the latest 100 records to keep local storage bounded.
- Added explicit save-case action after analysis.
- Bumped the Android app to version 1.1.0 (versionCode 7).

### Privacy and limitations
- Saved investigation text remains in the app's private local database and is not uploaded.
- Evidence discovery remains an explicit, separate user action.
- Saved-case history does not change the engine's heuristic nature or establish factual truth.

## 1.0.0 — 2026-12-30

### Android application
- Added hybrid offline analysis and user-triggered online evidence discovery.
- Added a no-key Wikipedia source search mode and optional Brave Search API integration.
- Added secure Brave API-key storage using AES-GCM backed by Android Keystore.
- Added per-claim source-search actions, result snippets, source domains, available age metadata, and external source links.
- Added retrieved source references to copied and shared reports.
- Added manual per-source assessment labels: supporting, opposing, and contextual.
- Included user-assigned assessment totals and labels in exported evidence reports.
- Added source revision timestamps where returned by Wikipedia.
- Clarified that search results are research leads and are not automatic truth verdicts.
- Added explicit user-facing disclosure that only the selected claim is sent during online search.
- Added HTTPS-only source handling and disabled automatic redirects for requests carrying the Brave API key.
- Added removal of the local Keystore key when the saved API key is cleared.
- Bumped the Android app to version 1.0.0 (versionCode 6).

### Reliability and documentation
- Optimized pairwise sentence analysis by caching token sets and polarity.
- Added parser regression tests for Brave and Wikipedia responses.
- Added report-export tests for retrieved source references and user-assigned assessments.
- Added PRIVACY.md and ARCHITECTURE.md.
- Updated the README with the hybrid research workflow and trust boundaries.

### Important limitations
- Local linguistic signals remain deterministic heuristics, not semantic proof.
- Wikipedia and Brave results are discovery references; the app does not automatically classify a claim as true or false.
- Brave Search requires the user's own API key and a provider account/plan.
- The release APK is unsigned unless the repository's private signing secrets are configured.

## 0.4.0 — 2026-12-30

### Analysis engine
- Added sentence-indexed absolute-language, causal-language, and source-attribution signals with matched terms.
- Added numeric-statement extraction and Persian/Arabic digit normalization in the report.
- Added paragraph counts and average sentence length.
- Added near-duplicate sentence candidates with sentence positions and shared terms.
- Expanded Python JSON output to expose the same new signal categories.

### Android experience
- Expanded the report dashboard with dedicated evidence-signal cards.
- Added sentence references and matched-term explanations to signal cards.
- Expanded copy/share reports with the additional signal categories.
- Bumped the Android app to version 0.4.0 (versionCode 5).

### Quality
- Added regression tests for Persian and English marker extraction, numbers, paragraph metrics, and duplicate sentences.
- Kept the analysis on-device and did not add network access or external claim verification.

## 0.3.1 — 2026-12-30

### Android
- Added Persian and English interface switching.
- Added persistent light/dark theme preference.
- Added paste, sample-text, clear, and character-limit safeguards.
- Moved analysis off the UI thread and added visible analysis state.
- Added local report copy and share actions.
- Added adaptive launcher artwork and right-to-left layout support.
- Added system safe-area insets for modern Android devices.
- Added shared-term and Jaccard-overlap details to contradiction candidates.
- Explicitly labels contradiction candidates as low-confidence review leads.

### Analysis
- Improved Arabic/Persian Unicode normalization and numeral handling.
- Preserved zero-width non-joiner compounds during tokenization.
- Improved Persian and English uncertainty cues and negation handling.
- Aligned contradiction overlap scoring between Python and Android.

### Quality and delivery
- Added Android analyzer and report formatter unit tests.
- Expanded Python regression tests for Persian and English edge cases.
- Added debug and optimized release APK workflow artifacts.
- Added optional release signing through GitHub Actions secrets.
- Added ignore rules for signing material and build outputs.
- Documented privacy boundaries, limitations, and release-signing steps.

### Limitations
- Analysis remains deterministic and rule-based.
- The app does not search external sources or independently verify facts.
- Claim extraction, uncertainty cues, repeated concepts, and contradiction candidates are heuristic signals requiring human review.
- Release APKs remain unsigned until the repository's private signing secrets are configured.
