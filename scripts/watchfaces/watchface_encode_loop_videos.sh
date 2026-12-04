#!/usr/bin/env bash
# Encode WFF bake PNG frames → MP4 for animation / loop review.
# Usage:
#   scripts/watchfaces/watchface_encode_loop_videos.sh [bakeRoot] [slug]
# Defaults:
#   bakeRoot = watchfaces/watchface-core/build/wff-bake
#   output   = screenshots/watchfaces/<slug>/loop.mp4
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
BAKE_ROOT="${1:-$ROOT/watchfaces/watchface-core/build/wff-bake}"
SLUG_FILTER="${2:-}"
OUT_ROOT="${WFF_LOOP_VIDEO_DIR:-$ROOT/screenshots/watchfaces}"

if [[ ! -d "$BAKE_ROOT" ]]; then
  echo "Missing bake root: $BAKE_ROOT (run ./gradlew bakeWffFramePngs first)" >&2
  exit 1
fi

if ! command -v ffmpeg >/dev/null 2>&1; then
  echo "ffmpeg required on PATH" >&2
  exit 1
fi

encode_one() {
  local face_dir="$1"
  local slug
  slug="$(basename "$face_dir")"
  # Prefer palette-0 layout (p0/frames); fall back to legacy frames/.
  local frames="$face_dir/p0/frames"
  if [[ ! -d "$frames" ]]; then
    frames="$face_dir/frames"
  fi
  local meta="$face_dir/meta.properties"
  [[ -d "$frames" ]] || {
    echo "skip $slug (no frames/ or p0/frames/)"
    return 0
  }
  if ! ls "$frames"/001.png >/dev/null 2>&1 && ! ls "$frames"/000.png >/dev/null 2>&1; then
    echo "skip $slug (empty frames/)"
    return 0
  fi

  local fps=8
  if [[ -f "$meta" ]]; then
    fps="$(awk -F= '/^fps=/{print $2; exit}' "$meta")"
    fps="${fps:-8}"
  fi

  local dest_dir="$OUT_ROOT/$slug"
  mkdir -p "$dest_dir"
  local dest="$dest_dir/loop.mp4"

  # Prefer 000.png sequence (WFF bake); fall back to frame_000.png if needed.
  local pattern
  if [[ -f "$frames/000.png" ]]; then
    pattern="$frames/%03d.png"
  else
    pattern="$frames/frame_%03d.png"
  fi

  ffmpeg -y -hide_banner -loglevel error \
    -framerate "$fps" -i "$pattern" \
    -c:v libx264 -pix_fmt yuv420p -movflags +faststart \
    "$dest"
  echo "OK $slug → $dest ($(du -h "$dest" | awk '{print $1}'), ${fps}fps)"
}

shopt -s nullglob
if [[ -n "$SLUG_FILTER" ]]; then
  encode_one "$BAKE_ROOT/$SLUG_FILTER"
else
  for d in "$BAKE_ROOT"/*/; do
    [[ -d "$d" ]] || continue
    encode_one "$d"
  done
fi
