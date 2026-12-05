#!/usr/bin/env bash
# Replay saved Play Console init flows (CDP into ./login.sh Chrome).
# Falls back to stable flows/_create.flow.json / flows/_declarations.flow.json
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

SLUG=""
MODE="create" # create | declarations
FLOW_OVERRIDE=""
DEBUG_PORT="${PLAY_CONSOLE_CDP_PORT:-9222}"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --slug) SLUG="${2:?}"; shift 2 ;;
    --flow) FLOW_OVERRIDE="${2:?}"; shift 2 ;;
    --declarations|--replay-declarations) MODE="declarations"; shift ;;
    --create|--app|--replay) MODE="create"; shift ;;
    -h|--help)
      cat <<'EOF'
Usage: ./replay.sh --slug <slug> [--create|--declarations] [--flow PATH]

Prereq: npm run init-config -- --slug <slug>
        ./login.sh  (leave Chrome OPEN — CDP :9222)

  (default) --create          Replay flows/<slug>.flow.json or flows/_create.flow.json
            --declarations    Replay declarations flow (slug-specific or _declarations)
            --flow PATH       Replay an explicit flow JSON

Record new flows with ./record.sh (not this script).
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

resolve_flow() {
  local kind="$1"
  if [[ -n "$FLOW_OVERRIDE" ]]; then
    echo "$FLOW_OVERRIDE"
    return
  fi
  local names=()
  if [[ "$kind" == "declarations" ]]; then
    names=("${SLUG}.declarations.flow.json" "_declarations.flow.json")
  else
    names=("${SLUG}.flow.json" "_create.flow.json")
  fi
  local name cand
  for name in "${names[@]}"; do
    for cand in "$ROOT/flows/$name" "$ROOT/recordings/$name"; do
      if [[ -f "$cand" ]]; then
        echo "$cand"
        return
      fi
    done
  done
  echo ""
}

FLOW="$(resolve_flow "$MODE")"

if [[ ! -d "$ROOT/node_modules/playwright" ]]; then
  npm install
fi

mkdir -p "$ROOT/profile" "$ROOT/recordings" "$ROOT/flows"
node "$ROOT/scripts/checklist.mjs" --slug "$SLUG"
echo

if ! curl -fsS "http://127.0.0.1:${DEBUG_PORT}/json/version" >/dev/null 2>&1; then
  echo "Chrome CDP not reachable on :${DEBUG_PORT}." >&2
  echo "Run ./login.sh, sign in, LEAVE Chrome open, then retry." >&2
  exit 1
fi
echo "CDP ok on :${DEBUG_PORT}"

if [[ -z "$FLOW" || ! -f "$FLOW" ]]; then
  if [[ "$MODE" == "declarations" ]]; then
    echo "No declarations flow for '${SLUG}' (and no flows/_declarations.flow.json)." >&2
    echo "Record one with: ./record.sh --slug ${SLUG} --declarations" >&2
  else
    echo "No create-app flow for '${SLUG}' (and no flows/_create.flow.json)." >&2
    echo "Record one with: ./record.sh --slug ${SLUG} --drive" >&2
  fi
  exit 1
fi

echo "Replaying ($MODE) $FLOW"
exec node "$ROOT/scripts/replay-flow.mjs" --slug "$SLUG" --flow "$FLOW"
