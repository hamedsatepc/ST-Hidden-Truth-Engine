# Privacy and data handling

ST Hidden Truth Engine has no ST-hosted backend, account system, telemetry pipeline, or advertising SDK.

## Offline analysis

The local analyzer processes text on the Android device. The complete input is not uploaded for local analysis. Analysis can be run without an internet connection.

## Explicit online source search

Online search is optional and is never started automatically. When a user taps Search sources for this claim, the selected claim or custom phrase is sent to the configured provider:

- **Wikipedia**: a query is sent to the selected language's Wikipedia search API. No API key is required.
- **Brave Search API**: the selected query is sent to Brave using the user's own API key.

The app does not send the full original document to either search provider. Only the exact query selected or typed for the search action is sent. Search providers operate their own services and may process queries under their respective terms and privacy policies. Users should not submit confidential or sensitive text to online search unless they accept this disclosure.

## API key storage

The Brave API key is encrypted using AES-GCM with a key generated in Android Keystore. The encrypted value is stored in the app's private preferences. The plaintext key is not written to logs or source code. The key is necessarily decrypted in the app process when a request is made, so a rooted or otherwise compromised device can expose it through runtime inspection. Use only a personal, appropriately limited search key; never put a shared or privileged developer key in the APK. Android app backup is disabled so the encrypted preference is not copied through the app's normal backup mechanism.

Removing the key from Settings deletes its stored encrypted value. Uninstalling the app removes its private app data; Android Keystore manages the corresponding app key lifecycle.

## Reports and sharing

Copying or sharing a report is initiated by the user. If online search results have been retrieved, the report can include their titles, domains, snippets, and URLs. The report does not append a separate full-input block, but sentence excerpts retained for extracted signals may reproduce part or all of a short input. The app displays a privacy notice in the report; users should review the content before sharing. The app does not silently upload or share reports.

## Limits

Search result ranking, snippets, and source availability are controlled by the external provider. A search result is not proof that a claim is true or false. Users should open the full source, inspect its author and date, and seek independent corroboration.


## Saved investigation cases (Android 1.1.0)

When a user explicitly saves an investigation, the original text and a title/timestamp are stored in the app's private local SQLite database. The latest 100 cases are retained. Cases are available only within the installed app's private storage and are not synchronized to an ST backend. Deleting a case removes that record from the local database. Uninstalling the app or clearing its app data may remove the local history.


## JSON report export (Android 1.2.0)

JSON exports are initiated by the user and written to a destination selected through Android's system document picker. The export contains extracted analysis signals and, when present, metadata for sources explicitly retrieved by the user. The JSON schema has no dedicated field containing the complete original input. However, sentence-level excerpts retained in extracted signals (such as numeric statements, claims, or candidate pairs) may reproduce part or all of a short input. The JSON includes a privacy notice explaining this; review the exported file before sharing it. The user is responsible for the destination and subsequent handling of the exported file. User-assigned source assessments are exported as labels and are not represented as automated truth verdicts.


## Linux desktop application

The Linux desktop client has no account system, telemetry, ST backend, or automatic network activity during local analysis.

- The supplied text is analyzed locally by the shared Python engine.
- Saving a case is explicit. Saved text is stored in a local SQLite database at `~/.local/share/st-hidden-truth-engine/history.sqlite3`; the latest 100 cases are retained.
- Wikipedia search is optional and user-triggered. Only the exact selected claim or custom phrase is sent to the chosen Wikipedia language edition.
- Retrieved titles, snippets, links, and user-assigned assessments can be included in exported reports.
- Exports do not add a separate full-input field, but extracted sentence excerpts may reproduce all of a short input. Review exported files before sharing.
- Source assessments are user annotations, not automated judgments about factual accuracy.
