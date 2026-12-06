#!/usr/bin/env bash
# Generate a genart ambient loop with ACE-Step 1.5 (needs the ACE-Step API server running on :8001).
#
#   scripts/genart-music/generate-acestep.sh --slug=airbubbles
#   scripts/genart-music/generate-acestep.sh --slug=aurora --duration=120 --steps=8 --seed=7
#
# Output: ~/arthur-genart-music/acestep-<slug>.m4a (override with --out-dir / --name).
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec uv run --project "$DIR" python "$DIR/generate_acestep.py" "$@"
