#!/usr/bin/env bash
# Capture live frame stats for Arthur genart on a real Android TV box via adb.
#
# Prerequisites:
#   - TV and host on the same network (or USB)
#   - Arthur fullDebug installed: ./gradlew :androidApp:installFullDebug
#   - Ambient / Dream running with a genart artwork
#
# Usage:
#   ./scripts/gen-shaders/measure-tv-device-fps.sh
#   TV_SERIAL=<adb-serial> ./scripts/gen-shaders/measure-tv-device-fps.sh
#   WAIT_SECONDS=15 ./scripts/gen-shaders/measure-tv-device-fps.sh
set -euo pipefail

PKG="${PKG:-fr.geoking.arthur}"
WAIT_SECONDS="${WAIT_SECONDS:-12}"
ADB=(adb)
if [[ -n "${TV_SERIAL:-}" ]]; then
  ADB=(adb -s "$TV_SERIAL")
fi

echo "Devices:"
"${ADB[@]}" devices -l
echo
echo "Resetting gfxinfo for $PKG …"
"${ADB[@]}" shell dumpsys gfxinfo "$PKG" reset >/dev/null || true
echo "Collecting for ${WAIT_SECONDS}s — keep ambient genart on screen …"
sleep "$WAIT_SECONDS"
echo
echo "===== dumpsys gfxinfo $PKG ====="
"${ADB[@]}" shell dumpsys gfxinfo "$PKG" || true
echo
echo "Tip: look for 'Janky frames', 'Percentile 50/90/95/99', and HISTOGRAM."
echo "Paste p50/p95 ms into docs/shaders/tv-perf.md (device section) and catalog."
