#!/usr/bin/env bash
# Open real Google Chrome with the shared persistent profile for a normal sign-in.
# Playwright must attach via CDP (see drive-capture) — do not sign in inside Playwright.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
PROFILE="$ROOT/profile"
URL="https://play.google.com/console/"
DEBUG_PORT="${PLAY_CONSOLE_CDP_PORT:-9222}"

case "${1:-}" in
  -h|--help)
    cat <<'EOF'
Usage: ./login.sh [console-url]

Opens real Google Chrome with ./profile and remote debugging
(port PLAY_CONSOLE_CDP_PORT, default 9222) so drive/record can attach
without a second Google sign-in.

Sign in (+ 2FA). Leave Chrome OPEN, then in another terminal:
  npm run init-config -- --slug <slug>   # once per face
  ./record.sh --slug <slug> --drive
EOF
    exit 0
    ;;
  "")
    ;;
  *)
    URL="$1"
    ;;
esac

mkdir -p "$PROFILE"

find_chrome() {
  if [[ -n "${CHROME_BIN:-}" && -x "${CHROME_BIN}" ]]; then
    echo "$CHROME_BIN"
    return
  fi
  case "$(uname -s)" in
    Darwin)
      local mac="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
      if [[ -x "$mac" ]]; then
        echo "$mac"
        return
      fi
      ;;
    Linux)
      for c in google-chrome-stable google-chrome chromium-browser chromium; do
        if command -v "$c" >/dev/null 2>&1; then
          command -v "$c"
          return
        fi
      done
      ;;
  esac
  return 1
}

CHROME="$(find_chrome || true)"
if [[ -z "$CHROME" ]]; then
  echo "Google Chrome not found. Install Chrome or set CHROME_BIN=/path/to/chrome" >&2
  exit 1
fi

# Kill prior debug Chrome on this profile/port if leftover lock
if curl -fsS "http://127.0.0.1:${DEBUG_PORT}/json/version" >/dev/null 2>&1; then
  echo "CDP already live on :${DEBUG_PORT} — reuse that Chrome (leave it open)."
  echo "Drive with: ./record.sh --slug <slug> --drive"
  exit 0
fi

echo "=== Real Chrome login + CDP :${DEBUG_PORT} ==="
echo "profile: $PROFILE"
echo "chrome:  $CHROME"
echo "url:     $URL"
echo
echo "1) Sign in if needed until Play Console loads"
echo "2) LEAVE this Chrome window OPEN"
echo "3) Run: ./record.sh --slug <slug> --drive"
echo

exec "$CHROME" \
  --user-data-dir="$PROFILE" \
  --remote-debugging-port="$DEBUG_PORT" \
  --remote-debugging-address=127.0.0.1 \
  --no-first-run \
  --no-default-browser-check \
  --new-window \
  "$URL"
