#!/usr/bin/env bash
# Replay Play Console init (CDP into ./login.sh Chrome).
# Default: full pipeline (create → declarations → store-settings → paid-app → listing),
# skipping stages already done. See flows/_pipeline.json.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

SLUG=""
MODE="full" # full | create | declarations | store-settings | paid-app | listing
FLOW_OVERRIDE=""
DEBUG_PORT="${PLAY_CONSOLE_CDP_PORT:-9222}"
EXTRA_ARGS=()

while [[ $# -gt 0 ]]; do
  case "$1" in
    --slug) SLUG="${2:?}"; shift 2 ;;
    --flow) FLOW_OVERRIDE="${2:?}"; shift 2 ;;
    --full|--all|--pipeline) MODE="full"; shift ;;
    --create|--app) MODE="create"; shift ;;
    --declarations|--replay-declarations) MODE="declarations"; shift ;;
    --store-settings) MODE="store-settings"; shift ;;
    --paid-app|--pricing) MODE="paid-app"; shift ;;
    --listing) MODE="listing"; shift ;;
    --force|--no-skip) EXTRA_ARGS+=(--force); shift ;;
    --from) EXTRA_ARGS+=(--from "${2:?}"); shift 2 ;;
    --only) EXTRA_ARGS+=(--only "${2:?}"); shift 2 ;;
    -h|--help)
      cat <<'EOF'
Usage: ./replay.sh --slug <slug> [options]

Prereq: npm run init-config -- --slug <slug>
        ./login.sh  (leave Chrome OPEN — CDP :9222)

Default: full pipeline (skips stages already done):
  create → declarations → store-settings → paid-app → listing (API)

  --full                 Full pipeline (default)
  --create               Create-app flow only
  --declarations         Pending declarations only (Attention requise + Commencer)
  --store-settings       Store settings flow only
  --paid-app             Paid pricing flow only
  --listing              Listing API only
  --force                Do not skip completed stages
  --from <stageId>       Start pipeline at stage (create|declarations|…)
  --only <stageId>       Run a single pipeline stage
  --flow PATH            Explicit flow JSON (single-flow modes)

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

if [[ ! -d "$ROOT/node_modules/playwright" ]]; then
  npm install
fi

mkdir -p "$ROOT/profile" "$ROOT/recordings" "$ROOT/flows"

if ! curl -fsS "http://127.0.0.1:${DEBUG_PORT}/json/version" >/dev/null 2>&1; then
  echo "Chrome CDP not reachable on :${DEBUG_PORT}." >&2
  echo "Run ./login.sh, sign in, LEAVE Chrome open, then retry." >&2
  exit 1
fi

if [[ "$MODE" == "full" ]]; then
  echo "Replaying full pipeline for ${SLUG}"
  exec node "$ROOT/scripts/replay-pipeline.mjs" --slug "$SLUG" "${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"}"
fi

if [[ "$MODE" == "listing" ]]; then
  echo "Replaying listing API for ${SLUG}"
  exec node "$ROOT/scripts/listing-via-api.mjs" --slug "$SLUG"
fi

# Declarations: live overview — only « Commencer la déclaration » / Attention requise
if [[ "$MODE" == "declarations" ]]; then
  echo "Replaying pending declarations for ${SLUG} (Commencer only)"
  exec node "$ROOT/scripts/fill-declarations.mjs" --slug "$SLUG" --pending-only
fi

FLOW_ARGS=(--slug "$SLUG" --kind "$MODE")
if [[ -n "$FLOW_OVERRIDE" ]]; then
  FLOW_ARGS+=(--flow "$FLOW_OVERRIDE")
fi

echo "Replaying ($MODE) for ${SLUG}"
exec node "$ROOT/scripts/replay-flow.mjs" "${FLOW_ARGS[@]}"
