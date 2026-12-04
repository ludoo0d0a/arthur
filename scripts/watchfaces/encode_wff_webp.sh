#!/usr/bin/env bash
# Encode WFF bake PNG frames → animated WebP + copy assets into face modules.
# Usage:
#   scripts/watchfaces/encode_wff_webp.sh <bakeRoot> [slug]
# Env:
#   WFF_FACE_ROOT  default: watchfaces (relative to repo root)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
BAKE_ROOT="${1:?bake root required (e.g. watchfaces/watchface-core/build/wff-bake)}"
SLUG_FILTER="${2:-}"
FACE_ROOT="${WFF_FACE_ROOT:-$ROOT/watchfaces}"
TEMPLATE="$ROOT/watchfaces/wff/watchface.template.xml"

if [[ ! -f "$TEMPLATE" ]]; then
  echo "Missing template: $TEMPLATE" >&2
  exit 1
fi

encode_one() {
  local face_dir="$1"
  local slug
  slug="$(basename "$face_dir")"
  local meta="$face_dir/meta.properties"
  local frames="$face_dir/frames"
  [[ -f "$meta" && -d "$frames" ]] || {
    echo "skip $slug (missing meta/frames)"
    return 0
  }

  # shellcheck disable=SC1090
  local fps=8 frame_ms=125
  fps="$(grep -E '^fps=' "$meta" | cut -d= -f2- | tr -d '\r' || echo 8)"
  frame_ms="$(grep -E '^frameDurationMs=' "$meta" | cut -d= -f2- | tr -d '\r' || echo 125)"
  local clock_i clock_a
  # Strip optional Properties-style escapes (\# → #).
  clock_i="$(grep -E '^clockInteractive=' "$meta" | cut -d= -f2- | tr -d '\r' | sed 's/\\#/#/g')"
  clock_a="$(grep -E '^clockAmbient=' "$meta" | cut -d= -f2- | tr -d '\r' | sed 's/\\#/#/g')"

  local out_dir="$FACE_ROOT/face-$slug/src/main/res"
  local drawable="$out_dir/drawable-nodpi"
  local raw="$out_dir/raw"
  mkdir -p "$drawable" "$raw"

  local webp_out="$drawable/genart_interactive.webp"
  local work
  work="$(mktemp -d "${TMPDIR:-/tmp}/wff-webp.XXXXXX")"

  echo "Encoding $slug → $webp_out (fps=$fps, ${frame_ms}ms/frame)"

  if command -v cwebp >/dev/null 2>&1 && command -v webpmux >/dev/null 2>&1; then
    local args=()
    local f i=0
    for f in "$frames"/*.png; do
      local wf="$work/$(printf '%03d' "$i").webp"
      cwebp -quiet -q 72 "$f" -o "$wf"
      args+=(-frame "$wf" "+${frame_ms}+0+0+0-b")
      i=$((i + 1))
    done
    webpmux "${args[@]}" -loop 0 -bgcolor 0,0,0,255 -o "$webp_out"
  elif command -v ffmpeg >/dev/null 2>&1 && ffmpeg -hide_banner -encoders 2>/dev/null | grep -q libwebp; then
    ffmpeg -y -hide_banner -loglevel error \
      -framerate "$fps" \
      -i "$frames/%03d.png" \
      -vf "scale=360:360:flags=lanczos" \
      -c:v libwebp -lossless 0 -compression_level 4 -quality 72 \
      -loop 0 \
      -an \
      "$webp_out"
  else
    rm -rf "$work"
    echo "Need cwebp+webpmux (preferred) or ffmpeg with libwebp on PATH" >&2
    exit 1
  fi
  rm -rf "$work"

  cp -f "$face_dir/genart_ambient.png" "$drawable/genart_ambient.png"
  cp -f "$face_dir/genart_thumb.png" "$drawable/genart_thumb.png"
  cp -f "$face_dir/genart_thumb.png" "$drawable/watch_preview.png"

  sed \
    -e "s|__CLOCK_INTERACTIVE__|${clock_i}|g" \
    -e "s|__CLOCK_AMBIENT__|${clock_a}|g" \
    "$TEMPLATE" >"$raw/watchface.xml"

  local sz
  sz="$(wc -c <"$webp_out" | tr -d ' ')"
  echo "OK $slug webp=${sz}B ambient+thumb+watchface.xml"
}

shopt -s nullglob
faces=()
if [[ -n "$SLUG_FILTER" ]]; then
  faces=("$BAKE_ROOT/$SLUG_FILTER")
else
  for d in "$BAKE_ROOT"/*; do
    [[ -d "$d" ]] && faces+=("$d")
  done
fi

if [[ ${#faces[@]} -eq 0 ]]; then
  echo "No face bake dirs under $BAKE_ROOT" >&2
  exit 1
fi

for d in "${faces[@]}"; do
  encode_one "$d"
done
