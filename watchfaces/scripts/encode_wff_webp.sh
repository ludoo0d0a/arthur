#!/usr/bin/env bash
# Encode WFF bake PNG frames → animated WebP + copy assets into face modules.
# Expects bake layout from WffAssetBakeTest:
#   <bakeRoot>/<slug>/meta.properties
#   <bakeRoot>/<slug>/p0..pN/{frames/*.png,genart_ambient.png,genart_thumb.png}
#
# Usage:
#   watchfaces/scripts/encode_wff_webp.sh <bakeRoot> [slug]
# Env:
#   WFF_FACE_ROOT  default: watchfaces (relative to repo root)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
BAKE_ROOT="${1:?bake root required (e.g. watchfaces/watchface-core/build/wff-bake)}"
SLUG_FILTER="${2:-}"
FACE_ROOT="${WFF_FACE_ROOT:-$ROOT/watchfaces}"
TEMPLATE_SHARED="$ROOT/watchfaces/wff/watchface.template.xml"
TEMPLATE_SEASONS="$ROOT/watchfaces/wff/watchface.seasons.template.xml"
HANDS_DIR="$ROOT/watchfaces/wff/hands"
PALETTE_COUNT=5

if [[ ! -f "$TEMPLATE_SHARED" ]]; then
  echo "Missing template: $TEMPLATE_SHARED" >&2
  exit 1
fi

meta_get() {
  local meta="$1" key="$2" default="${3:-}"
  local val
  val="$(grep -E "^${key}=" "$meta" | head -1 | cut -d= -f2- | tr -d '\r' | sed 's/\\#/#/g' || true)"
  if [[ -z "$val" ]]; then
    echo "$default"
  else
    echo "$val"
  fi
}

encode_webp_dir() {
  local frames="$1"
  local webp_out="$2"
  local fps="$3"
  local frame_ms="$4"
  local work
  work="$(mktemp -d "${TMPDIR:-/tmp}/wff-webp.XXXXXX")"

  if command -v cwebp >/dev/null 2>&1 && command -v webpmux >/dev/null 2>&1; then
    local args=() f i=0
    for f in "$frames"/*.png; do
      local wf="$work/$(printf '%03d' "$i").webp"
      cwebp -quiet -q 72 "$f" -o "$wf"
      args+=(-frame "$wf" "+${frame_ms}+0+0+0-b")
      i=$((i + 1))
    done
    webpmux "${args[@]}" -loop 0 -bgcolor 0,0,0,255 -o "$webp_out"
  elif command -v ffmpeg >/dev/null 2>&1 &&
    ffmpeg -hide_banner -encoders 2>/dev/null | grep libwebp >/dev/null; then
    # Note: do not use `grep -q` under `set -o pipefail` — early close SIGPIPEs ffmpeg.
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
}

encode_one() {
  local face_dir="$1"
  local slug
  slug="$(basename "$face_dir")"
  local meta="$face_dir/meta.properties"
  [[ -f "$meta" ]] || {
    echo "skip $slug (missing meta.properties)"
    return 0
  }

  local fps frame_ms
  fps="$(meta_get "$meta" fps 8)"
  frame_ms="$(meta_get "$meta" frameDurationMs 125)"

  local out_dir="$FACE_ROOT/face-$slug/src/main/res"
  local drawable="$out_dir/drawable-nodpi"
  local raw="$out_dir/raw"
  local values="$out_dir/values"
  mkdir -p "$drawable" "$raw" "$values"

  # Hand-authored faces keep their own XML and strings; refresh their previews
  # after updating the background assets.
  local hand_authored=0 pcount
  pcount="$(meta_get "$meta" paletteCount "$PALETTE_COUNT")"
  [[ -f "$FACE_ROOT/face-$slug/.hand-authored" ]] && hand_authored=1

  local p dark_work=""
  for p in $(seq 0 $((pcount - 1))); do
    local pdir="$face_dir/p$p"
    local frames="$pdir/frames"
    [[ -d "$frames" && -f "$pdir/genart_ambient.png" && -f "$pdir/genart_thumb.png" ]] || {
      echo "skip $slug p$p (missing frames/ambient/thumb)" >&2
      return 1
    }
    # Futurist Superdrive is much brighter than the other backgrounds; darken the
    # bake PNGs before encode so the HUD rectangles stay readable. Ubuntu ffmpeg
    # cannot decode animated WebP, so this must not round-trip through the muxed
    # file. Darken copies so a second encode of the same bake stays idempotent.
    if [[ "$slug" == "futurist" && "$p" == 2 && "$hand_authored" == 1 ]]; then
      dark_work="$(mktemp -d "${TMPDIR:-/tmp}/futurist-sd.XXXXXX")"
      python3 - "$pdir" "$dark_work" <<'PY'
from pathlib import Path
from PIL import Image, ImageEnhance
import sys

src = Path(sys.argv[1])
dst = Path(sys.argv[2])
factor = 0.38

def darken(im):
    if im.mode == "RGBA":
        rgb = ImageEnhance.Brightness(im.convert("RGB")).enhance(factor)
        out = rgb.convert("RGBA")
        out.putalpha(im.getchannel("A"))
        return out
    return ImageEnhance.Brightness(im.convert("RGB")).enhance(factor)

frames_src = src / "frames"
frames_dst = dst / "frames"
frames_dst.mkdir(parents=True, exist_ok=True)
pngs = sorted(frames_src.glob("*.png"))
if not pngs:
    raise SystemExit(f"missing Superdrive frames in {frames_src}")
for fp in pngs:
    darken(Image.open(fp)).save(frames_dst / fp.name)
for name in ("genart_ambient.png", "genart_thumb.png"):
    darken(Image.open(src / name)).save(dst / name, optimize=True)
PY
      pdir="$dark_work"
      frames="$pdir/frames"
    fi
    local webp_out="$drawable/genart_interactive_${p}.webp"
    echo "Encoding $slug p$p → $webp_out (fps=$fps, ${frame_ms}ms/frame)"
    encode_webp_dir "$frames" "$webp_out" "$fps" "$frame_ms"
    cp -f "$pdir/genart_ambient.png" "$drawable/genart_ambient_${p}.png"
    cp -f "$pdir/genart_thumb.png" "$drawable/genart_thumb_${p}.png"
    if [[ -n "$dark_work" ]]; then
      rm -rf "$dark_work"
      dark_work=""
    fi
  done

  if [[ "$hand_authored" == 1 ]]; then
    cp -f "$drawable/genart_thumb_0.png" "$drawable/watch_preview.png"
    python3 "$ROOT/watchfaces/scripts/option_previews.py" "$slug"
    echo "OK $slug (hand-authored: genart_*_{0..N}, watch_preview and option previews)"
    return 0
  fi

  # Legacy / picker preview names = palette 0
  cp -f "$drawable/genart_interactive_0.webp" "$drawable/genart_interactive.webp"
  cp -f "$drawable/genart_ambient_0.png" "$drawable/genart_ambient.png"
  cp -f "$drawable/genart_thumb_0.png" "$drawable/genart_thumb.png"
  cp -f "$drawable/genart_thumb_0.png" "$drawable/watch_preview.png"

  # Bundled OFL fonts → BitmapFont glyph PNGs + XML (idempotent; all faces)
  python3 "$ROOT/watchfaces/scripts/bitmap_fonts.py" >/dev/null

  # Shared analog hands
  if [[ -d "$HANDS_DIR" ]]; then
    cp -f "$HANDS_DIR"/hand_*.png "$drawable/"
  else
    echo "Missing hands dir: $HANDS_DIR" >&2
    exit 1
  fi

  local def_pal def_pos def_disp def_type
  def_pal="$(meta_get "$meta" defaultPalette 0)"
  def_pos="$(meta_get "$meta" defaultPosition 1)"
  def_disp="$(meta_get "$meta" defaultDisplay 0)"
  def_type="$(meta_get "$meta" defaultType 1)"

  local template="$TEMPLATE_SHARED"
  if [[ "$slug" == "seasons" ]]; then
    template="$TEMPLATE_SEASONS"
    if [[ ! -f "$template" ]]; then
      echo "Missing seasons template: $template" >&2
      exit 1
    fi
  fi

  local sed_args=()
  local i cc fallback
  fallback="#ffffffff #ffcccccc #ffffffff"
  # Replace high indices first so __CC_1__ cannot collide with __CC_10__.
  for i in $(seq 19 -1 0); do
    cc="$(meta_get "$meta" "clockColor$i" "$fallback")"
    sed_args+=(-e "s|__CC_${i}__|${cc}|g")
  done
  sed \
    "${sed_args[@]}" \
    -e "s|__DEFAULT_PALETTE__|${def_pal}|g" \
    -e "s|__DEFAULT_POSITION__|${def_pos}|g" \
    -e "s|__DEFAULT_DISPLAY__|${def_disp}|g" \
    -e "s|__DEFAULT_TYPE__|${def_type}|g" \
    "$template" >"$raw/watchface.xml"
  python3 "$ROOT/watchfaces/scripts/configure_wff_template.py" "$raw/watchface.xml" "$pcount"

  # Preview generation reads the freshly generated configuration and color values.
  python3 "$ROOT/watchfaces/scripts/option_previews.py" "$slug"

  # Palette + clock-color labels from bake meta → values/ + values-fr/ (see wff_editor_strings.py).
  local label0 label1 label2 label3 label4
  label0="$(meta_get "$meta" paletteLabel0 "Palette 1")"
  label1="$(meta_get "$meta" paletteLabel1 "Palette 2")"
  label2="$(meta_get "$meta" paletteLabel2 "Palette 3")"
  label3="$(meta_get "$meta" paletteLabel3 "Palette 4")"
  label4="$(meta_get "$meta" paletteLabel4 "Palette 5")"
  local strings="$values/strings.xml"
  if [[ ! -f "$strings" ]]; then
    cat >"$strings" <<EOF
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">$slug</string>
    <string name="watch_face_name">$slug</string>
</resources>
EOF
  fi

  python3 - "$ROOT/watchfaces/scripts/wff_editor_strings.py" "$out_dir" "$pcount" "$meta" \
    "$label0" "$label1" "$label2" "$label3" "$label4" <<'PY'
import importlib.util
import re
import sys
from pathlib import Path

mod_path = Path(sys.argv[1])
spec = importlib.util.spec_from_file_location("wff_editor_strings", mod_path)
mod = importlib.util.module_from_spec(spec)
assert spec.loader is not None
spec.loader.exec_module(mod)

face_res = Path(sys.argv[2])
pcount = int(sys.argv[3])
meta = Path(sys.argv[4]).read_text(encoding="utf-8")
raw_labels = sys.argv[5:10]
labels = raw_labels[:pcount]
clock_labels = []
for i in range(20):
    match = re.search(rf"^clockColorLabel{i}=(.*)$", meta, re.M)
    clock_labels.append(match.group(1).strip() if match else f"Color {i}")
mod.write_shared_face_strings(
    face_res,
    palette_labels_en=labels,
    clock_labels_en=clock_labels,
)
PY

  local sz
  sz="$(wc -c <"$drawable/genart_interactive_0.webp" | tr -d ' ')"
  echo "OK $slug webp0=${sz}B + p1..p$((pcount - 1)) + hands + watchface.xml + cfg strings"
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
