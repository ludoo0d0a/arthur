#!/usr/bin/env bash
# Generate an ambient loop from a genart's music prompt, locally with MusicGen.
#
#   scripts/genart-music/generate-music.sh --slug=airbubbles
#   scripts/genart-music/generate-music.sh --slug=aurora --duration=20 --seed=7
#
# Reads the "## Prompt musique" block ("Prompt MusicGen") of docs/genart/<slug>.md and writes
# ~/arthur-genart-music/<slug>.m4a (override with --out-dir).
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec uv run --project "$DIR" python "$DIR/generate_music.py" "$@"
