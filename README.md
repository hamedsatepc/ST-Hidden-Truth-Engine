# ST Hidden Truth Engine

An intelligent, multi-domain engine designed to uncover hidden truths, analyze evidence, detect contradictions, and discover meaningful connections in text.

## Current MVP

- Text-only input.
- Transparent, preliminary browser-side analysis.
- Python command-line analysis engine.
- GitHub Actions workflow for reproducible analysis and downloadable JSON reports.
- Explicit uncertainty: the engine identifies textual signals, not objective truth.

## Run locally

```bash
python -m pip install -r requirements.txt
python -m engine.analyzer --text "Paste a text to analyze here" --output report.json
```

## GitHub Actions

Open **Actions → Analyze Text → Run workflow**, paste text into the input, and download the generated report from the workflow run's artifacts.

## GitHub Pages

Enable **Settings → Pages → Deploy from a branch → main → /frontend** (if GitHub Pages does not offer a folder selection for this layout, use the included deployment workflow instead).

## Scope and limitations

This tool does not verify claims against external sources. It extracts claims, flags possible uncertainty and internal inconsistencies, and surfaces repeated concepts. Treat results as leads for further investigation, not proof.
