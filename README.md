# ST Hidden Truth Engine

An intelligent, multi-domain engine designed to uncover hidden truths, analyze evidence, detect contradictions, and discover meaningful connections in text.

## Current MVP

- Text-only input.
- Transparent, preliminary browser-side analysis.
- Python command-line analysis engine.
- Potential-claim extraction using explicit linguistic markers.
- Conservative internal contradiction-candidate detection based on lexical overlap and opposite negation.
- GitHub Actions workflow for reproducible analysis and downloadable JSON reports.
- Native Android app built with Kotlin and Jetpack Compose, with an integrated offline Kotlin analysis engine.
- Android analysis currently reports word/sentence counts, heuristic potential claims, uncertainty terms, repeated concepts, and conservative lexical contradiction candidates.
- Automated Android debug APK build workflow; release signing and broader language-aware validation are still pending.
- Explicit uncertainty: the engine identifies textual signals, not objective truth.

## Run locally

```bash
python -m pip install -r requirements.txt
python -m engine.analyzer --text "Paste a text to analyze here" --output report.json
```

The JSON report includes potential claims, uncertainty markers, repeated concepts, and contradiction candidates. A contradiction candidate is only a review lead: lexical similarity and negation are not enough to prove that two statements logically conflict.

## GitHub Actions

Open **Actions → Analyze Text → Run workflow**, paste text into the input, and download the generated report from the workflow run's artifacts.

## Web interface

The frontend is in `frontend/`. GitHub Pages must be enabled for the repository before its deployment workflow can publish the site. If the workflow reports that no Pages site exists, enable Pages in repository Settings → Pages and select GitHub Actions as the build source.

## Android target

The planned final deliverable is a standalone Android application distributed as a signed release APK. The native app now runs a preliminary Kotlin analysis engine entirely on-device without a network connection. Next milestones are improving linguistic accuracy, adding automated Android unit tests, device testing, release signing, and a production-ready APK.

## Scope and limitations

This tool does not verify claims against external sources or establish objective truth. Current contradiction detection is a conservative lexical heuristic and may produce false positives or miss genuine contradictions. Treat results as leads for further investigation, not proof.
