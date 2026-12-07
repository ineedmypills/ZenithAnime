#!/usr/bin/env bash
set -euo pipefail

# ─────────────────────────────────────────────────────────────────────────────
# Zenith.App — Headless Screen Matrix Screenshot Generator
# Renders all screens x all themes x all device form factors into PNGs.
# ─────────────────────────────────────────────────────────────────────────────

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "${ROOT_DIR}"

OUT_DIR="${ROOT_DIR}/build/screenshots"
SCREENS=""
THEMES=""
DEVICES=""
LOCALES=""
MINIFY="false"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --out)
            OUT_DIR="$2"
            shift 2
            ;;
        --screens)
            SCREENS="$2"
            shift 2
            ;;
        --themes)
            THEMES="$2"
            shift 2
            ;;
        --devices)
            DEVICES="$2"
            shift 2
            ;;
        --locales)
            LOCALES="$2"
            shift 2
            ;;
        --minify)
            MINIFY="true"
            shift
            ;;
        -h|--help)
            cat <<EOF
Usage: $(basename "$0") [options]

Options:
  --out <dir>       Output directory (default: build/screenshots)
  --screens <csv>   Comma-separated screens: home,search,bookmarks,details,settings,onboarding,player_controls,player_episodes
  --themes <csv>    Comma-separated themes: zenith-dark,zenith-amoled,zenith-light,expressive-dark,expressive-amoled,expressive-light,standard-dark,standard-light
  --devices <csv>   Comma-separated devices: phone,foldable,tablet,desktop
  --locales <csv>   Comma-separated locales: en,ru (optional; nests output under <locale>/<theme>/<device>/<screen>.png)
  --minify          Render simplified, anonymized screenshots (mock titles + softened details)
EOF
            exit 0
            ;;
        *)
            echo "Unknown option: $1" >&2
            exit 1
            ;;
    esac
done

export ZENITH_CAPTURE_SCREENSHOTS="true"
export ZENITH_SCREENSHOTS_DIR="${OUT_DIR}"
export ZENITH_SCREENSHOT_SCREENS="${SCREENS}"
export ZENITH_SCREENSHOT_THEMES="${THEMES}"
export ZENITH_SCREENSHOT_DEVICES="${DEVICES}"
export ZENITH_SCREENSHOT_LOCALES="${LOCALES}"
export ZENITH_SCREENSHOT_MINIFY="${MINIFY}"

echo "============================================================"
echo "  ZENITH.APP — SCREEN MATRIX SCREENSHOT GENERATOR"
echo "  Output: ${OUT_DIR}"
echo "============================================================"

GRADLE_CMD=(./gradlew :desktopApp:test --tests "com.pilldev.zenith.desktop.test.ScreenMatrixScreenshotTest" --rerun-tasks --console=plain --no-scan)

if command -v xvfb-run >/dev/null 2>&1; then
    xvfb-run -a "${GRADLE_CMD[@]}"
else
    "${GRADLE_CMD[@]}"
fi

PNG_COUNT=$(find "${OUT_DIR}" -type f -name "*.png" | wc -l)
echo "============================================================"
echo "  Done! Generated ${PNG_COUNT} screenshots in: ${OUT_DIR}"
echo "============================================================"
