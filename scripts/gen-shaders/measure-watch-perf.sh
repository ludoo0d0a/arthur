#!/usr/bin/env bash
# Measure real Wear/WFF bake metrics for shader-wave engines (#258–#283).
#
# Writes docs/shaders/watch-perf.{tsv,md} via Robolectric
# (ShaderWaveWatchPerfTest) — see that class KDoc for methodology.
#
# Usage:
#   ./scripts/gen-shaders/measure-watch-perf.sh
#   SHADERWAVE_PERF_FRAMES=10 SHADERWAVE_PERF_SIZE=360 ./scripts/gen-shaders/measure-watch-perf.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

FRAMES="${SHADERWAVE_PERF_FRAMES:-10}"
SIZE="${SHADERWAVE_PERF_SIZE:-360}"

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"

./gradlew :watchfaces:watchface-core:measureShaderWatchPerf \
  "-PshaderWavePerfFrames=$FRAMES" \
  "-PshaderWavePerfSize=$SIZE"

echo "Measured → docs/shaders/watch-perf.md (+ watch-perf.tsv)"
echo "Bake artifacts → watchfaces/watchface-core/build/shaderwave-watch-perf/"
