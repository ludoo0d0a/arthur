#!/usr/bin/env bash
# Validate watchface.xml against the official Watch Face Format XSD using the
# WFF validator JAR from google/watchface (third_party/wff/specification/validator).
# https://github.com/google/watchface/tree/main/third_party/wff
#
# Usage:
#   watchfaces/scripts/wff-validate.sh                    # all face-* watchface.xml
#   watchfaces/scripts/wff-validate.sh --all
#   watchfaces/scripts/wff-validate.sh --slug aurora
#   watchfaces/scripts/wff-validate.sh path/to/watchface.xml [...]
#
# Env:
#   WFF_VALIDATOR_JAR    Override path to wff-validator.jar
#   WFF_TOOLS_DIR        Cache dir (default: watchfaces/.tools)
#   WFF_FORMAT_VERSION   Force a format version for every file
#   WFF_DEFAULT_VERSION  Version when no manifest property (default: 5)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
TOOLS_DIR="${WFF_TOOLS_DIR:-$ROOT/watchfaces/.tools}"
REPO_DIR="$TOOLS_DIR/google-watchface"
WFF_DIR="$REPO_DIR/third_party/wff"
JAR_CACHED="$TOOLS_DIR/wff-validator.jar"
JAR="${WFF_VALIDATOR_JAR:-}"
FORMAT_VERSION="${WFF_FORMAT_VERSION:-}"
DEFAULT_VERSION="${WFF_DEFAULT_VERSION:-5}"
MAX_VERSION=5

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
    echo "Cloning google/watchface (sparse: validator + XSD)…" >&2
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
  elif [[ ! -f "$WFF_DIR/gradle/wrapper/gradle-wrapper.jar" ]]; then
    # Older sparse checkout (memory_footprint.sh) did not include the wrapper.
    echo "Enabling WFF gradle wrapper in sparse checkout…" >&2
    ( cd "$REPO_DIR" && git sparse-checkout add third_party/wff/gradle )
  fi

  echo "Building wff-validator.jar…" >&2
  sync_wrapper "$WFF_DIR"
  (
    cd "$WFF_DIR"
    ./gradlew :specification:validator:executable-jar -q
  )
  local built="$WFF_DIR/specification/validator/build/libs/wff-validator.jar"
  if [[ ! -f "$built" ]]; then
    echo "Missing built jar: $built" >&2
    exit 1
  fi
  cp -f "$built" "$JAR_CACHED"
  JAR="$JAR_CACHED"
  echo "Cached jar → $JAR_CACHED" >&2
}

list_faces() {
  local d
  for d in "$ROOT"/watchfaces/face-*; do
    [[ -f "$d/src/main/res/raw/watchface.xml" ]] || continue
    basename "$d" | sed 's/^face-//'
  done
}

manifest_version() {
  local xml="$1"
  local main manifest version
  main="$(cd "$(dirname "$xml")/../.." && pwd)"
  manifest="$main/AndroidManifest.xml"
  [[ -f "$manifest" ]] || return 0
  # Property and value can be on separate lines (`<property>` block).
  version="$(
    tr '\n' ' ' <"$manifest" |
      sed -n 's/.*name="com\.google\.wear\.watchface\.format\.version"[^>]*android:value="\([0-9][0-9]*\)".*/\1/p'
  )"
  printf '%s' "$version"
}

version_for() {
  local xml="$1"
  if [[ -n "$FORMAT_VERSION" ]]; then
    printf '%s' "$FORMAT_VERSION"
    return 0
  fi
  local v
  v="$(manifest_version "$xml")"
  printf '%s' "${v:-$DEFAULT_VERSION}"
}

usage() { sed -n '2,16p' "$0" | sed 's/^# \{0,1\}//'; }

xmls=()
mode=""
while [[ $# -gt 0 ]]; do
  case "$1" in
    --all)
      mode=all
      shift
      ;;
    --slug)
      mode=slug
      slug="${2:?--slug needs a slug}"
      shift 2
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    --build-tools)
      # CI warm-up: build/cache the validator jar only (no XML checked).
      ensure_jar
      echo "Validator jar ready: $JAR"
      exit 0
      ;;
    --*)
      echo "Unknown option: $1" >&2
      usage >&2
      exit 2
      ;;
    *)
      xmls+=("$1")
      shift
      ;;
  esac
done

if [[ "$mode" == "all" ]]; then
  for s in $(list_faces); do
    xmls+=("$ROOT/watchfaces/face-$s/src/main/res/raw/watchface.xml")
  done
elif [[ "$mode" == "slug" ]]; then
  xml="$ROOT/watchfaces/face-$slug/src/main/res/raw/watchface.xml"
  if [[ ! -f "$xml" ]]; then
    echo "Missing watchface.xml for '$slug' (expected $xml)" >&2
    exit 1
  fi
  xmls+=("$xml")
fi

if [[ ${#xmls[@]} -eq 0 ]]; then
  echo "No XML files given. Use --all, --slug <slug>, or pass .xml paths." >&2
  exit 2
fi

ensure_jar

failed=0
passed=0
for xml in "${xmls[@]}"; do
  if [[ ! -f "$xml" ]]; then
    echo "Missing XML: $xml" >&2
    failed=1
    continue
  fi

  version="$(version_for "$xml")"
  echo ""
  echo "═══ $xml (WFF v$version) ═══"

  if ! [[ "$version" =~ ^[0-9]+$ ]] || ((version < 1 || version > MAX_VERSION)); then
    echo "Unsupported format version '$version' (validator supports 1..$MAX_VERSION)" >&2
    failed=1
    continue
  fi

  # --stop-on-fail makes the JVM exit 1 on an invalid document; the validator
  # otherwise exits 0 even when a file fails.
  set +e
  java -jar "$JAR" "$version" --stop-on-fail "$xml"
  rc=$?
  set -e

  if [[ $rc -ne 0 ]]; then
    echo "FAILED ($rc): $xml" >&2
    failed=1
  else
    passed=$((passed + 1))
  fi
done

echo ""
if [[ $failed -ne 0 ]]; then
  echo "WFF XML validation failed ($passed passed)." >&2
  exit 1
fi
echo "All ${passed} watchface.xml file(s) are valid Watch Face Format XML."
