#!/usr/bin/env bash
# Measure real TV Canvas bake metrics for shader-wave engines (#258–#283).
#
# Writes docs/shaders/tv-perf.{tsv,md} via Robolectric
# (ShaderWaveTvPerfTest) — see that class KDoc for methodology.
#
# Usage:
#   ./scripts/gen-shaders/measure-tv-perf.sh
#   SHADERWAVE_TVPERF_FRAMES=3 ./scripts/gen-shaders/measure-tv-perf.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

FRAMES="${SHADERWAVE_TVPERF_FRAMES:-3}"

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"

./gradlew :androidApp:measureShaderTvPerf \
  "-PshaderWaveTvPerfFrames=$FRAMES"

echo "Measured → docs/shaders/tv-perf.md (+ tv-perf.tsv)"
echo "Bake artifacts → androidApp/build/shaderwave-tv-perf/"
