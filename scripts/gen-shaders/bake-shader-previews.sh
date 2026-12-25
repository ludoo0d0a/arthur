#!/usr/bin/env bash
# Bake still previews for the shader catalog (docs/shaders/previews/).
#
# Usage:
#   ./scripts/gen-shaders/bake-shader-previews.sh
#   ./scripts/gen-shaders/bake-shader-previews.sh domainwarpfbm,curlnoisewash
#   GENART_SCREENSHOT_SIZE=480 ./scripts/gen-shaders/bake-shader-previews.sh
#
# Default engines: catalog numbers 258–283 (shader wave). Override with args or
# -PgenartScreenshotEngines when calling Gradle directly:
#   ./gradlew :androidApp:generateShaderCatalogPreviews
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

SIZE="${GENART_SCREENSHOT_SIZE:-480}"
ENGINES="${1:-}"
OUT="docs/shaders/previews"
mkdir -p "$OUT"

ARGS=(
  :androidApp:generateShaderCatalogPreviews
  "-PgenartScreenshotSize=$SIZE"
  "-PgenartScreenshotSlugNames=true"
)

if [[ -n "$ENGINES" ]]; then
  ARGS+=("-PgenartScreenshotEngines=$ENGINES")
fi

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"
./gradlew "${ARGS[@]}"

# Prefer slug WebP in docs; drop numbered PNG duplicates.
rm -f "$OUT"/\#*.png

convert_webp() {
  python3 - <<'PY'
import sys
from pathlib import Path
try:
    from PIL import Image
except ImportError:
    # user-site fallback (Cloud Agent images often install here)
    import site
    from pathlib import Path as P
    user = P.home() / ".local/lib"
    for p in user.glob("python*/site-packages"):
        sys.path.insert(0, str(p))
    from PIL import Image

out = Path("docs/shaders/previews")
count = 0
for f in sorted(out.glob("*.png")):
    if f.name.startswith("#"):
        f.unlink(missing_ok=True)
        continue
    im = Image.open(f).convert("RGB")
    if max(im.size) > 384:
        im = im.resize((384, 384), Image.Resampling.LANCZOS)
    webp = f.with_suffix(".webp")
    im.save(webp, "WEBP", quality=82, method=6)
    f.unlink()
    count += 1
print(f"Converted {count} slug PNG → 384px WebP")
PY
}

if convert_webp; then
  :
else
  echo "warn: Pillow not available — left PNG slug previews in $OUT" >&2
fi

COUNT=$(find "$OUT" -maxdepth 1 -type f \( -name '*.webp' -o -name '*.png' \) ! -name '#*' | wc -l | tr -d ' ')
echo "Shader catalog previews → $OUT (slug assets=$COUNT)"
