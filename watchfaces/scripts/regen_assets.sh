#!/usr/bin/env bash
# Regenerate watchface assets (all faces by default, or one with --face).
#
# Steps (in order):
#   1. bakeWffAssets             genart WebP/ambient/thumb, watch_preview, option previews,
#                                bitmap fonts, watchface.xml (hand-authored faces: genart_*_0 only)
#   2. validateWffXml           watchface.xml against the official WFF XSD
#   3. generateWatchFaceScreenshots   screenshots/watchfaces/<slug>/{interactive,ambient}.png
#   4. encode_loop_videos   screenshots/watchfaces/<slug>/loop.mp4
#   5. gen_listing_assets   Play listing texts + feature graphic (only with --listings)
#
# Usage:
#   watchfaces/scripts/regen-assets.sh                    # all faces
#   watchfaces/scripts/regen-assets.sh --face futurist    # single face
#   watchfaces/scripts/regen-assets.sh --frames 48        # faster bake (default 96)
#   watchfaces/scripts/regen-assets.sh --skip-screenshots --skip-videos
#   watchfaces/scripts/regen-assets.sh --listings
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

FACE=""
FRAMES=""
SCREENSHOTS=1
VIDEOS=1
LISTINGS=0

usage() { sed -n '2,17p' "$0" | sed 's/^# \{0,1\}//'; }

while [[ $# -gt 0 ]]; do
  case "$1" in
    -f|--face|-face) FACE="${2:?--face needs a slug}"; shift 2 ;;
    --frames) FRAMES="${2:?--frames needs a number}"; shift 2 ;;
    --skip-screenshots) SCREENSHOTS=0; shift ;;
    --skip-videos) VIDEOS=0; shift ;;
    --listings) LISTINGS=1; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Unknown option: $1" >&2; usage >&2; exit 2 ;;
  esac
done

FACE="${FACE#face-}"
if [[ -n "$FACE" && ! -d "$ROOT/watchfaces/face-$FACE" ]]; then
  echo "Unknown face '$FACE'. Available:" >&2
  ls -d watchfaces/face-*/ | sed 's|watchfaces/face-||; s|/||; s|^|  |' >&2
  exit 1
fi

GRADLE_ARGS=()
[[ -n "$FACE" ]] && GRADLE_ARGS+=("-PwffBakeSlug=$FACE")
[[ -n "$FRAMES" ]] && GRADLE_ARGS+=("-PwffBakeFrameCount=$FRAMES")

echo "==> [1/5] bakeWffAssets ${FACE:-(all faces)}"
./gradlew bakeWffAssets ${GRADLE_ARGS[@]+"${GRADLE_ARGS[@]}"}

echo "==> [2/5] validateWffXml ${FACE:-(all faces)}"
./gradlew validateWffXml ${FACE:+-PwffXmlSlug=$FACE}

if [[ "$SCREENSHOTS" == 1 ]]; then
  echo "==> [3/5] generateWatchFaceScreenshots ${FACE:-(all faces)}"
  ./gradlew generateWatchFaceScreenshots ${FACE:+-PwffBakeSlug=$FACE}
else
  echo "==> [3/5] screenshots skipped"
fi

if [[ "$VIDEOS" == 1 ]]; then
  echo "==> [4/5] loop videos ${FACE:-(all faces)}"
  watchfaces/scripts/encode_loop_videos.sh \
    "$ROOT/watchfaces/watchface-core/build/wff-bake" ${FACE:+"$FACE"}
else
  echo "==> [4/5] loop videos skipped"
fi

if [[ "$LISTINGS" == 1 ]]; then
  echo "==> [5/5] Play listing assets ${FACE:-(all faces)}"
  python3 watchfaces/scripts/gen_listing_assets.py ${FACE:+--slug "$FACE"}
else
  echo "==> [5/5] Play listing assets skipped (use --listings)"
fi

echo "Done."
