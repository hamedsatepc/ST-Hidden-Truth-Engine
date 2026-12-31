# ST Hidden Truth Engine — Linux Desktop

Native Linux desktop application for Linux Mint, Ubuntu, and compatible Debian-based distributions.

## Install the Debian package

Download the latest `st-hidden-truth-engine_*_amd64.deb` artifact from the GitHub Actions workflow, then run:

```bash
cd ~/Downloads
sudo apt install ./st-hidden-truth-engine_*_amd64.deb
```

Launch **ST Hidden Truth Engine** from the application menu, or run:

```bash
st-hidden-truth-engine
```

## Portable build

Extract the `st-hidden-truth-engine-linux-amd64-*.tar.gz` archive and run:

```bash
chmod +x st-hidden-truth-engine
./st-hidden-truth-engine
```

## Build from source

Requirements: Python 3.10+, PySide6 (Qt 6), PyInstaller, and dpkg-deb.

On Linux Mint / Ubuntu:

```bash
sudo apt update
sudo apt install python3 python3-venv dpkg-dev
python3 -m venv .venv
. .venv/bin/activate
python -m pip install --upgrade pip pyinstaller PySide6
bash linux/package_deb.sh
```

The generated Debian package and portable archive are written to `dist/`.

For development without packaging:

```bash
python3 -m linux.qt_app
```

## Features

- Offline Persian and English text analysis using the shared Python engine.
- Word, sentence, paragraph, and average sentence-length metrics.
- Potential claims, uncertainty, absolute-language, causal, and source-attribution signals.
- Numeric statements, repeated concepts, possible contradictions, and near-duplicate candidates.
- Relationship graph export, including explicit user-assigned source assessments.
- Optional Wikipedia search, initiated by the user for one selected phrase.
- Local investigation history stored in SQLite (latest 100 cases).
- Versioned JSON and human-readable text report export.
- Native Qt interface with connected Persian letters, full right-to-left layout, and Persian/English controls.

## Local data and privacy

Saved cases are stored in:

`~/.local/share/st-hidden-truth-engine/history.sqlite3`

The app does not upload text during local analysis. Wikipedia search is a separate, optional action and sends only the selected phrase to Wikipedia. Retrieved excerpts and source snippets may appear in exported reports. An excerpt can reproduce all of a short input; review reports before sharing.

## Important limitations

The engine is deterministic and rule-based. It does not authenticate publishers, independently verify facts, or automatically classify claims as true or false. Similarity and contradiction relationships are candidates for human review, not semantic proof. Wikipedia results are discovery references, not proof.
