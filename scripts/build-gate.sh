#!/usr/bin/env bash
# Path-aware local build gate.
#
# Runs the smallest Gradle build that covers what actually changed:
#   - only watchfaces/**      -> assemble the touched face modules (no :androidApp)
#   - shared engine / app     -> full :androidApp:assembleFullDebug (as before)
#   - docs / assets / CI only -> nothing
#
# "Shared" = genart-engine, shared, fractal, androidApp, composeApp, Gradle
# build config (gradle/, settings.gradle.kts, root build.gradle.kts, …).
# A change there can break the phone app and the WFF baker, so it forces the
# full build. Watch Face Format faces are resource-only AABs: they never link
# against genart-engine, so a watchface-only change does not need the app build.
#
# Usage:
#   scripts/build-gate.sh                 # working tree vs HEAD (staged+unstaged+untracked)
#   scripts/build-gate.sh --base origin/main
#   scripts/build-gate.sh --full          # force :androidApp:assembleFullDebug
#   scripts/build-gate.sh --watchfaces    # force watchface-only build
#   scripts/build-gate.sh --dry-run       # print the decision + tasks, run nothing
#   scripts/build-gate.sh --no-validate   # skip WFF XSD validation on XML changes
#   scripts/build-gate.sh --quiet         # only errors + summary
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

BASE="HEAD"
MODE="auto"
DRY_RUN=0
VALIDATE=1
QUIET=0

usage() { sed -n '2,22p' "$0" | sed 's/^# \{0,1\}//'; }

while [[ $# -gt 0 ]]; do
  case "$1" in
    --base) BASE="${2:?--base needs a git rev}"; shift 2 ;;
    --base=*) BASE="${1#*=}"; shift ;;
    --full) MODE="full"; shift ;;
    --watchfaces) MODE="watchfaces"; shift ;;
    --dry-run) DRY_RUN=1; shift ;;
    --no-validate) VALIDATE=0; shift ;;
    --quiet|-q) QUIET=1; shift ;;
    --help|-h) usage; exit 0 ;;
    *) echo "Unknown option: $1" >&2; usage >&2; exit 2 ;;
  esac
done

say() { [[ "$QUIET" == 1 ]] || printf '%s\n' "$*"; }

# --- JDK 21 ---------------------------------------------------------------
# Gradle/Kotlin DSL must not run on an ambient JDK 25 (see jdk21 skill).
is_jdk21() { [[ -x "$1/bin/java" ]] && "$1/bin/java" -version 2>&1 | grep -q 'version "21'; }

resolve_java_home() {
  if [[ -n "${JAVA_HOME:-}" ]] && is_jdk21 "$JAVA_HOME"; then
    printf '%s' "$JAVA_HOME"
    return 0
  fi
  local candidate
  for candidate in \
    "$(mise where java 2>/dev/null || true)" \
    "$HOME/.local/share/mise/installs/java/21" \
    "$HOME/.local/share/mise/installs/java/21.0.2" \
    "$(/usr/libexec/java_home -v 21 2>/dev/null || true)"; do
    [[ -n "$candidate" ]] && is_jdk21 "$candidate" && { printf '%s' "$candidate"; return 0; }
  done
  return 1
}

# --- changed files --------------------------------------------------------
files=()
if [[ "$BASE" == "HEAD" ]]; then
  if git rev-parse --verify HEAD >/dev/null 2>&1; then
    while IFS= read -r f; do files+=("$f"); done \
      < <(git diff --name-only HEAD)
  else
    while IFS= read -r f; do files+=("$f"); done < <(git ls-files)
  fi
else
  while IFS= read -r f; do files+=("$f"); done \
    < <(git diff --name-only "$BASE"...HEAD)
fi
while IFS= read -r f; do files+=("$f"); done \
  < <(git ls-files --others --exclude-standard)

# --- classify -------------------------------------------------------------
shared=0        # phone app / shared engine / build config -> full build
watch=0         # watchface sources touched
engine=0        # shared genart engine / build config -> also compile the WFF baker
watchface_all=0 # touched watchface-wide file (core, wff, gradle, scripts)
baker=0         # WFF baker sources changed -> compile :watchfaces:watchface-core
face_list=""
xml_touched=0
unknown=()

add_face() {
  case " $face_list " in
    *" $1 "*) ;;
    *) face_list="${face_list:+$face_list }$1" ;;
  esac
}

for f in ${files[@]+"${files[@]}"}; do
  # Code directories are classified first: a .md inside them is still a
  # non-build change, but anything else there is a real build input.
  case "$f" in
    androidApp/*|shared/*|fractal/*|composeApp/*)
      case "$f" in
        *.md) ;;
        *) shared=1 ;;
      esac
      ;;
    genart-engine/*)
      shared=1
      engine=1
      ;;
    gradle/*|settings.gradle.kts|build.gradle.kts|gradle.properties|buildSrc/*|tools-stubs/*)
      shared=1
      engine=1
      ;;
    # Watchface-only sources.
    watchfaces/*)
      case "$f" in
        *.md) ;;
        # Play / bake tooling under watchfaces/scripts (no AAB compile).
        watchfaces/scripts/*) ;;
        *)
          watch=1
          case "$f" in
            watchfaces/watchface-core/*) baker=1; watchface_all=1 ;;
            watchfaces/face-*/*)
              slug="${f#watchfaces/face-}"
              add_face "${slug%%/*}"
              case "$f" in
                watchfaces/face-*/src/main/res/raw/watchface.xml) xml_touched=1 ;;
              esac
              ;;
            watchfaces/wff/*.xml) xml_touched=1; watchface_all=1 ;;
            *) watchface_all=1 ;;
          esac
          ;;
      esac
      ;;
    # Non-build: docs, listings, screenshots, CI, tooling scripts, IDE config.
    docs/*|doc/*|.github/*|website/*|assets/*|screenshots/*|maestro/*|playstore/*|http/*|scripts/*|.agents/*|.claude/*|.cursor/*|.vscode/*|.idea/*|.firebase/*|.wrangler/*)
      ;;
    *.md|*.png|*.jpg|*.jpeg|*.webp|*.gif|*.svg|*.mp4|*.txt|.gitignore|.gitattributes|LICENSE*|local.properties|release.keystore)
      ;;
    *)
      shared=1; unknown+=("$f") ;;
  esac
done

all_faces() {
  local d
  for d in "$ROOT"/watchfaces/face-*/; do
    [[ -d "$d" ]] && basename "$d" | sed 's/^face-//'
  done
}

if [[ "$MODE" == "auto" ]]; then
  if [[ "$shared" == 1 ]]; then
    MODE="full"
  elif [[ "$watch" == 1 ]]; then
    MODE="watchfaces"
  else
    MODE="none"
  fi
fi

faces=()
populate=0
[[ "$MODE" == "watchfaces" ]] && populate=1
[[ "$MODE" == "full" && "$watch" == 1 ]] && populate=1
if [[ "$populate" == 1 ]]; then
  if [[ -n "$face_list" && "$watchface_all" == 0 ]]; then
    for s in $face_list; do faces+=("$s"); done
  else
    while IFS= read -r s; do [[ -n "$s" ]] && faces+=("$s"); done < <(all_faces)
  fi
fi

tasks=()
case "$MODE" in
  none)
    say "==> build gate: nothing to build (${#files[@]} changed file(s): docs/assets/CI only)"
    exit 0
    ;;
  full)
    MODE_LABEL="full (app / shared code changed)"
    tasks+=(":androidApp:assembleFullDebug")
    # The WFF baker is the other consumer of the shared genart engine.
    [[ "$engine" == 1 ]] && tasks+=(":watchfaces:watchface-core:compileReleaseKotlin")
    for s in ${faces[@]+"${faces[@]}"}; do
      tasks+=(":watchfaces:face-$s:assembleRelease")
    done
    ;;
  watchfaces)
    MODE_LABEL="watchfaces only"
    for s in ${faces[@]+"${faces[@]}"}; do
      tasks+=(":watchfaces:face-$s:assembleRelease")
    done
    [[ "$baker" == 1 ]] && tasks+=(":watchfaces:watchface-core:compileReleaseKotlin")
    ;;
esac

if [[ ${#tasks[@]} -eq 0 ]]; then
  echo "ERROR: watchface mode selected but no face module was found." >&2
  exit 1
fi

# --- report ---------------------------------------------------------------
say "==> build gate"
say "    changed:  ${#files[@]} file(s) vs ${BASE}"
say "    mode:     ${MODE_LABEL:-$MODE}"
if [[ ${#faces[@]} -gt 0 ]]; then
  say "    faces:    ${faces[*]}"
fi
if [[ ${#unknown[@]} -gt 0 ]]; then
  say "    note:     unclassified path(s) forced the full build:"
  for u in "${unknown[@]}"; do say "              $u"; done
fi
if [[ ${#tasks[@]} -gt 0 ]]; then
  say "    tasks:    ${tasks[*]}"
fi
if [[ "$VALIDATE" == 1 && "$xml_touched" == 1 && "$MODE" != "none" ]]; then
  if [[ ${#faces[@]} -eq 1 && "$watchface_all" == 0 ]]; then
    say "    validate: watchfaces/scripts/wff-validate.sh --slug ${faces[0]}"
  else
    say "    validate: watchfaces/scripts/wff-validate.sh --all"
  fi
fi

if [[ "$DRY_RUN" == 1 ]]; then
  say "==> dry run: nothing executed"
  exit 0
fi

if ! JAVA21="$(resolve_java_home)"; then
  echo "ERROR: JDK 21 not found (JAVA_HOME, mise, /usr/libexec/java_home). See the jdk21 skill." >&2
  exit 1
fi
export JAVA_HOME="$JAVA21"
export PATH="$JAVA_HOME/bin:$PATH"

say ""
say "==> ./gradlew ${tasks[*]}"
./gradlew "${tasks[@]}" --console=plain || exit $?

if [[ "$VALIDATE" == 1 && "$xml_touched" == 1 ]]; then
  say ""
  if [[ ${#faces[@]} -eq 1 && "$watchface_all" == 0 ]]; then
    say "==> watchfaces/scripts/wff-validate.sh --slug ${faces[0]}"
    watchfaces/scripts/wff-validate.sh --slug "${faces[0]}" || exit $?
  else
    say "==> watchfaces/scripts/wff-validate.sh --all"
    watchfaces/scripts/wff-validate.sh --all || exit $?
  fi
fi

say ""
if [[ ${#faces[@]} -gt 0 ]]; then
  say "==> build gate OK ($MODE_LABEL: ${faces[*]})"
else
  say "==> build gate OK ($MODE_LABEL)"
fi
