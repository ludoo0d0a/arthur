#!/usr/bin/env bash
# Evaluate WFF memory footprint with Google's play-validations tool.
# https://github.com/google/watchface/tree/main/play-validations
# https://developer.android.com/training/wearables/wff/memory-usage
#
# Usage:
#   watchfaces/scripts/memory_footprint.sh [<apk-or-aab> ...]
#   watchfaces/scripts/memory_footprint.sh --slug aurora
#   watchfaces/scripts/memory_footprint.sh --all
#
# Env:
#   WFF_MEMORY_JAR     Override path to memory-footprint.jar
#   WFF_TOOLS_DIR      Cache dir (default: watchfaces/.tools)
#   WFF_SCHEMA_VERSION Schema override (default: read from manifest; usually 2)
#   WFF_AMBIENT_MB     Ambient limit (default: 10)
#   WFF_ACTIVE_MB      Active limit (default: 100)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
TOOLS_DIR="${WFF_TOOLS_DIR:-$ROOT/watchfaces/.tools}"
REPO_DIR="$TOOLS_DIR/google-watchface"
PLAY_VAL="$REPO_DIR/play-validations"
JAR_CACHED="$TOOLS_DIR/memory-footprint.jar"
JAR="${WFF_MEMORY_JAR:-}"
AMBIENT_MB="${WFF_AMBIENT_MB:-10}"
ACTIVE_MB="${WFF_ACTIVE_MB:-100}"
SCHEMA_VERSION="${WFF_SCHEMA_VERSION:-}"

# Use the project's Gradle wrapper (same version, same GRADLE_USER_HOME cache) instead of
# the upstream pinned one, so CI restores a single Gradle distribution + dependency cache.
sync_wrapper() {
  local dir="$1"
  mkdir -p "$dir/gradle/wrapper"
  cp -f "$ROOT/gradlew" "$dir/gradlew"
  cp -f "$ROOT/gradle/wrapper/gradle-wrapper.jar" "$ROOT/gradle/wrapper/gradle-wrapper.properties" "$dir/gradle/wrapper/"
  chmod +x "$dir/gradlew"
}

ensure_jar() {
  if [[ -n "$JAR" && -f "$JAR" ]]; then
    return 0
  fi
  if [[ -f "$JAR_CACHED" ]]; then
    JAR="$JAR_CACHED"
    return 0
  fi

  mkdir -p "$TOOLS_DIR"
  if [[ ! -d "$REPO_DIR/.git" ]]; then
    echo "Cloning google/watchface (sparse: play-validations + WFF XSD)…"
    rm -rf "$REPO_DIR"
    git clone --depth 1 --filter=blob:none --sparse \
      https://github.com/google/watchface.git "$REPO_DIR"
    (
      cd "$REPO_DIR"
      git sparse-checkout set \
        play-validations \
        third_party/wff/gradle \
        third_party/wff/specification/validator \
        third_party/wff/specification/documents
    )
  fi

  echo "Building memory-footprint.jar…"
  sync_wrapper "$PLAY_VAL"
  (
    cd "$PLAY_VAL"
    ./gradlew :memory-footprint:executable-jar -q \
      -Dmemory-footprint.git_hash="$(git -C "$REPO_DIR" rev-parse --short HEAD)"
  )
  local built="$PLAY_VAL/memory-footprint/build/libs/memory-footprint.jar"
  if [[ ! -f "$built" ]]; then
    echo "Missing built jar: $built" >&2
    exit 1
  fi
  cp -f "$built" "$JAR_CACHED"
  JAR="$JAR_CACHED"
  echo "Cached jar → $JAR_CACHED"
}

resolve_slug_apk() {
  local slug="$1"
  local release="$ROOT/watchfaces/face-$slug/build/outputs/apk/release"
  local aab="$ROOT/watchfaces/face-$slug/build/outputs/bundle/release"
  local f
  for dir in "$release"; do
    if [[ -d "$dir" ]]; then
      f="$(find "$dir" -maxdepth 1 -name '*.apk' | head -1 || true)"
      if [[ -n "$f" ]]; then
        echo "$f"
        return 0
      fi
    fi
  done
  if [[ -d "$aab" ]]; then
    f="$(find "$aab" -maxdepth 1 -name '*.aab' | head -1 || true)"
    if [[ -n "$f" ]]; then
      echo "$f"
      return 0
    fi
  fi
  return 1
}

ALL_SLUGS=(aurora nebula fireflies silk seasons futurist)

packages=()
mode=""
while [[ $# -gt 0 ]]; do
  case "$1" in
    --all)
      mode=all
      shift
      ;;
    --slug)
      mode=slug
      slug="$2"
      shift 2
      ;;
    --build-tools)
      # CI warm-up: build/cache the memory-footprint jar only.
      ensure_jar
      echo "Memory jar ready: $JAR"
      exit 0
      ;;
    --help|-h)
      sed -n '2,20p' "$0"
      exit 0
      ;;
    *)
      packages+=("$1")
      shift
      ;;
  esac
done

if [[ "$mode" == "all" ]]; then
  for s in "${ALL_SLUGS[@]}"; do
    if p="$(resolve_slug_apk "$s")"; then
      packages+=("$p")
    else
      echo "Missing APK/AAB for $s — run: ./gradlew :watchfaces:face-$s:assembleRelease" >&2
      exit 1
    fi
  done
elif [[ "$mode" == "slug" ]]; then
  if p="$(resolve_slug_apk "$slug")"; then
    packages+=("$p")
  else
    echo "Missing APK/AAB for $slug — run: ./gradlew :watchfaces:face-$slug:assembleRelease" >&2
    exit 1
  fi
fi

if [[ ${#packages[@]} -eq 0 ]]; then
  echo "No packages given. Use --all, --slug <slug>, or pass .apk/.aab paths." >&2
  exit 2
fi

ensure_jar

failed=0
for pkg in "${packages[@]}"; do
  if [[ ! -f "$pkg" ]]; then
    echo "Missing package: $pkg" >&2
    failed=1
    continue
  fi
  echo ""
  echo "═══ $(basename "$pkg") ═══"
  args=(
    -jar "$JAR"
    --watch-face "$pkg"
    --ambient-limit-mb "$AMBIENT_MB"
    --active-limit-mb "$ACTIVE_MB"
    --estimate-optimization
    --verbose
  )
  if [[ -n "$SCHEMA_VERSION" ]]; then
    args+=(--schema-version "$SCHEMA_VERSION")
  fi
  set +e
  java "${args[@]}"
  rc=$?
  set -e
  if [[ $rc -ne 0 ]]; then
    echo "FAILED ($rc): $pkg" >&2
    failed=1
  fi
done

if [[ $failed -ne 0 ]]; then
  exit 1
fi
echo ""
echo "All packages passed memory footprint limits (ambient ≤${AMBIENT_MB}MB, active ≤${ACTIVE_MB}MB)."
