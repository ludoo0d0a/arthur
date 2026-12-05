#!/usr/bin/env bash
# Record Play Console init flows (CDP into ./login.sh Chrome).
# Replay lives in ./replay.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

SLUG=""
MODE="drive"
OUT=""
DEBUG_PORT="${PLAY_CONSOLE_CDP_PORT:-9222}"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --slug) SLUG="${2:?}"; shift 2 ;;
    --out) OUT="${2:?}"; shift 2 ;;
    --drive|--capture) MODE="drive"; shift ;;
    --declarations) MODE="declarations"; shift ;;
    --codegen) MODE="codegen"; shift ;;
    # Backward-compat → replay.sh
    --replay)
      echo "note: replay moved to ./replay.sh — forwarding" >&2
      exec "$ROOT/replay.sh" --slug "$SLUG" --create
      ;;
    --replay-declarations)
      echo "note: replay moved to ./replay.sh — forwarding" >&2
      exec "$ROOT/replay.sh" --slug "$SLUG" --declarations
      ;;
    -h|--help)
      cat <<'EOF'
Usage: ./record.sh --slug <slug> [mode]

Prereq: npm run init-config -- --slug <slug>
        ./login.sh  (leave Chrome OPEN — CDP :9222)

  (default) --drive           Create app + capture flows/<slug>.flow.json
            --declarations    Fill App content + capture declarations flow
            --codegen         Manual Playwright codegen

Replay saved flows with: ./replay.sh --slug <slug> [--declarations]
Stable reusable flows live in flows/_create.flow.json / flows/_declarations.flow.json
EOF
      exit 0
      ;;
    *) echo "Unknown arg: $1" >&2; exit 2 ;;
  esac
done

if [[ -z "$SLUG" ]]; then
  echo "Missing --slug <slug>" >&2
  echo "Create a config first: npm run init-config -- --slug <slug>" >&2
  exit 2
fi

CONFIG="$ROOT/configs/${SLUG}.json"
if [[ ! -f "$CONFIG" ]]; then
  echo "Missing config: $CONFIG" >&2
  echo "Create it with: npm run init-config -- --slug ${SLUG}" >&2
  exit 1
fi

if [[ ! -d "$ROOT/node_modules/playwright" ]]; then
  npm install
fi

mkdir -p "$ROOT/profile" "$ROOT/recordings" "$ROOT/flows"
node "$ROOT/scripts/checklist.mjs" --slug "$SLUG"
echo

require_cdp() {
  if ! curl -fsS "http://127.0.0.1:${DEBUG_PORT}/json/version" >/dev/null 2>&1; then
    echo "Chrome CDP not reachable on :${DEBUG_PORT}." >&2
    echo "Run ./login.sh, sign in, LEAVE Chrome open, then retry." >&2
    exit 1
  fi
  echo "CDP ok on :${DEBUG_PORT}"
}

case "$MODE" in
  drive)
    require_cdp
    echo "Driving Console + capturing create-app flow"
    exec node "$ROOT/scripts/drive-capture.mjs" --slug "$SLUG"
    ;;
  declarations)
    require_cdp
    echo "Filling declarations + recording → flows/${SLUG}.declarations.flow.json"
    exec node "$ROOT/scripts/fill-declarations.mjs" --slug "$SLUG"
    ;;
  codegen)
    OUT="${OUT:-$ROOT/recordings/${SLUG}.codegen.spec.js}"
    exec npx playwright codegen \
      --target javascript \
      --browser chromium \
      --channel chrome \
      --user-data-dir="$ROOT/profile" \
      --output="$OUT" \
      "https://play.google.com/console/u/0/developers/8648842673731499425/app-list"
    ;;
esac
