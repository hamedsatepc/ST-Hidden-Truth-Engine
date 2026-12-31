#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PYTHON_BIN="${PYTHON_BIN:-python3}"
DIST_DIR="$ROOT_DIR/dist"
WORK_DIR="${TMPDIR:-/tmp}/st-hidden-truth-engine-package"
APP_NAME="st-hidden-truth-engine"

VERSION="$(PYTHONPATH="$ROOT_DIR" "$PYTHON_BIN" -c 'from linux.core import APP_VERSION; print(APP_VERSION)')"
ARCH="$(dpkg --print-architecture)"

if [[ "$ARCH" != "amd64" ]]; then
  echo "This packaging script currently targets amd64, got: $ARCH" >&2
  exit 2
fi

rm -rf "$WORK_DIR" "$DIST_DIR/$APP_NAME"
mkdir -p "$DIST_DIR"

(
  cd "$ROOT_DIR"
  "$PYTHON_BIN" -m PyInstaller \
    --noconfirm \
    --clean \
    --onefile \
    --windowed \
    --name "$APP_NAME" \
    --paths "$ROOT_DIR" \
    "$ROOT_DIR/linux/st_hidden_truth_engine.py"
)

BINARY="$DIST_DIR/$APP_NAME"
if [[ ! -x "$BINARY" ]]; then
  echo "PyInstaller did not produce the expected executable: $BINARY" >&2
  exit 3
fi

PACKAGE="$WORK_DIR/package"
install -D -m 0755 "$BINARY" "$PACKAGE/usr/bin/$APP_NAME"
install -D -m 0644 "$ROOT_DIR/linux/st-hidden-truth-engine.desktop" \
  "$PACKAGE/usr/share/applications/st-hidden-truth-engine.desktop"
install -D -m 0644 "$ROOT_DIR/linux/st-hidden-truth-engine.svg" \
  "$PACKAGE/usr/share/icons/hicolor/scalable/apps/st-hidden-truth-engine.svg"

mkdir -p "$PACKAGE/DEBIAN"
cat > "$PACKAGE/DEBIAN/control" <<CONTROL
Package: st-hidden-truth-engine
Version: $VERSION
Section: utils
Priority: optional
Architecture: $ARCH
Maintainer: ST AI <hamedsatepc@users.noreply.github.com>
Description: Local-first text investigation and evidence discovery tool
 Explore linguistic signals, possible contradictions, and relationships
 in Persian and English text. External Wikipedia search is user-triggered.
Depends: libc6, libx11-6, libxext6, libxrender1, libxtst6, libxi6, libxft2, libfontconfig1, libfreetype6
CONTROL

DEB_FILE="$DIST_DIR/${APP_NAME}_${VERSION}_${ARCH}.deb"
dpkg-deb --build --root-owner-group "$PACKAGE" "$DEB_FILE"

PORTABLE_DIR="$WORK_DIR/portable"
mkdir -p "$PORTABLE_DIR"
install -m 0755 "$BINARY" "$PORTABLE_DIR/$APP_NAME"
install -m 0644 "$ROOT_DIR/linux/st-hidden-truth-engine.desktop" "$PORTABLE_DIR/"
install -m 0644 "$ROOT_DIR/linux/st-hidden-truth-engine.svg" "$PORTABLE_DIR/"
install -m 0644 "$ROOT_DIR/linux/README-linux.md" "$PORTABLE_DIR/README.txt"
tar -C "$PORTABLE_DIR" -czf "$DIST_DIR/${APP_NAME}-linux-${ARCH}-${VERSION}.tar.gz" .

(
  cd "$DIST_DIR"
  sha256sum "${APP_NAME}_${VERSION}_${ARCH}.deb" "${APP_NAME}-linux-${ARCH}-${VERSION}.tar.gz" > SHA256SUMS
)

echo "Created:"
ls -lh "$DEB_FILE" "$DIST_DIR/${APP_NAME}-linux-${ARCH}-${VERSION}.tar.gz" "$DIST_DIR/SHA256SUMS"
