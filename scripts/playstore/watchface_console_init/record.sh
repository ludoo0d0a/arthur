#!/usr/bin/env bash
# Play Console init recorder / replay (CDP into ./login.sh Chrome).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

SLUG="seasons"
MODE="replay"
OUT=""
DEBUG_PORT="${PLAY_CONSOLE_CDP_PORT:-9222}"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --slug) SLUG="${2:?}"; shift 2 ;;
    --out) OUT="${2:?}"; shift 2 ;;
    --drive|--capture) MODE="drive"; shift ;;
    --declarations) MODE="declarations"; shift ;;
    --replay-declarations) MODE="replay-declarations"; shift ;;
    --codegen) MODE="codegen"; shift ;;
    --replay) MODE="replay"; shift ;;
    -h|--help)
      cat <<'EOF'
Usage: ./record.sh [--slug seasons] [mode]

Prereq: ./login.sh  (leave Chrome OPEN — CDP :9222)

  (default) --replay                 Replay flows/<slug>.flow.json (create app)
            --drive                  Create app + capture flow
            --declarations           Fill App content declarations + record flow
            --replay-declarations    Replay flows/<slug>.declarations.flow.json
            --codegen                Manual Playwright codegen
EOF
      exit 0
      ;;
    *) echo "Unknown arg: $1" >&2; exit 2 ;;
  esac
done

CONFIG="$ROOT/configs/${SLUG}.json"
FLOW=""
for cand in "$ROOT/flows/${SLUG}.flow.json" "$ROOT/recordings/${SLUG}.flow.json"; do
  if [[ -f "$cand" ]]; then FLOW="$cand"; break; fi
done
DECL_FLOW=""
for cand in "$ROOT/flows/${SLUG}.declarations.flow.json" "$ROOT/recordings/${SLUG}.declarations.flow.json"; do
  if [[ -f "$cand" ]]; then DECL_FLOW="$cand"; break; fi
done
if [[ ! -f "$CONFIG" ]]; then
  echo "Missing config: $CONFIG" >&2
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
  replay)
    require_cdp
    if [[ -z "${FLOW}" || ! -f "$FLOW" ]]; then
      echo "No create-app flow — capturing with --drive…"
      exec node "$ROOT/scripts/drive-capture.mjs" --slug "$SLUG"
    fi
    echo "Replaying $FLOW"
    exec node "$ROOT/scripts/replay-flow.mjs" --slug "$SLUG"
    ;;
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
  replay-declarations)
    require_cdp
    if [[ -z "${DECL_FLOW}" || ! -f "$DECL_FLOW" ]]; then
      echo "No declarations flow yet — running fill+record…"
      exec node "$ROOT/scripts/fill-declarations.mjs" --slug "$SLUG"
    fi
    echo "Replaying declarations $DECL_FLOW"
    exec node "$ROOT/scripts/replay-flow.mjs" --slug "$SLUG" --flow "$DECL_FLOW"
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
