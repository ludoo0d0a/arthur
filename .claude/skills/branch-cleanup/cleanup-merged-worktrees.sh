#!/usr/bin/env bash
# Remove git worktrees whose branch is already merged into the base branch.
#
#   ./cleanup-merged-worktrees.sh            # dry run: lists what would go
#   ./cleanup-merged-worktrees.sh --apply    # remove for real
#   ./cleanup-merged-worktrees.sh --all [--force] [--apply]
#
# Flags:
#   --all     also remove worktrees whose branch is NOT merged (branch is kept)
#   --force   remove worktrees that still have uncommitted changes (--all only)
#
# Env overrides:
#   REMOTE=origin   remote name            (default: origin)
#   BASE=main       base branch, compared as $REMOTE/$BASE (default: main)
#   YES=1           skip the confirmation prompt in --apply (for agents)
#
# Branches are NOT deleted here; run cleanup-merged-branches.sh afterwards to
# drop the freed merged refs. With --all, unmerged branches survive on their own.
set -euo pipefail

APPLY=0
ALL=0
FORCE=0
for arg in "$@"; do
  case "$arg" in
    --apply) APPLY=1 ;;
    --all) ALL=1 ;;
    --force) FORCE=1 ;;
    -h|--help) sed -n '2,16p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "unknown argument: $arg" >&2; exit 2 ;;
  esac
done

if [ "$FORCE" -eq 1 ] && [ "$ALL" -ne 1 ] && [ "$APPLY" -eq 1 ]; then
  echo "error: --force only makes sense with --all" >&2
  exit 2
fi

REMOTE="${REMOTE:-origin}"
BASE="${BASE:-main}"

ROOT="$(git rev-parse --show-toplevel)"
cd "$ROOT"

BASE_REF="refs/remotes/$REMOTE/$BASE"
if ! git rev-parse --verify --quiet "$BASE_REF" >/dev/null; then
  echo "error: $BASE_REF not found; run 'git fetch $REMOTE' first" >&2
  exit 1
fi

echo "repo:  $ROOT"
echo "base:  $REMOTE/$BASE ($(git rev-parse --short "$BASE_REF"))"
echo "mode:  $([ "$APPLY" -eq 1 ] && echo REMOVE || echo 'dry run (pass --apply to remove)')$([ "$ALL" -eq 1 ] && echo ' [all branches]')$([ "$FORCE" -eq 1 ] && echo ' [force]')"
echo

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

# branch<TAB>path, one worktree per record. The main checkout is included and
# filtered below by branch name.
git worktree list --porcelain | awk '
  { if ($0 ~ /^worktree /) { p = substr($0, 10); b = "" }
    else if ($0 ~ /^branch refs\/heads\//) { b = substr($0, 19) }
    else if ($0 == "" && b != "") { print b "\t" p; b = "" } }
  END { if (b != "") print b "\t" p }' > "$TMP/all"

REMOVE="$TMP/remove"; KEEP="$TMP/keep"
: > "$REMOVE"; : > "$KEEP"

while IFS=$'\t' read -r b p; do
  [ -n "${b:-}" ] || continue
  if [ "$b" = "$BASE" ] || [ "$p" = "$ROOT" ]; then
    printf '%s\tmain checkout\n' "$b" >> "$KEEP"; continue
  fi
  if [ "$ALL" -ne 1 ] && ! git merge-base --is-ancestor "refs/heads/$b" "$BASE_REF" 2>/dev/null; then
    printf '%s\tbranch not merged into %s\n' "$b" "$BASE" >> "$KEEP"; continue
  fi
  dirty="$(git -C "$p" status --porcelain 2>/dev/null | grep -c . || true)"
  if [ "${dirty:-0}" -gt 0 ] && [ "$FORCE" -ne 1 ]; then
    printf '%s\t%d uncommitted change(s)\n' "$b" "$dirty" >> "$KEEP"; continue
  fi
  printf '%s\t%s\n' "$b" "$p" >> "$REMOVE"
done < "$TMP/all"

count() { grep -c . "$1" 2>/dev/null || true; }

echo "worktrees to remove: $(count "$REMOVE")"
echo "worktrees to keep:   $(count "$KEEP")"
echo

if [ -s "$KEEP" ]; then
  echo "kept:"
  while IFS=$'\t' read -r b why; do printf '  %-55s %s\n' "$b" "$why"; done < "$KEEP"
  echo
fi

if [ ! -s "$REMOVE" ]; then
  echo "nothing to remove."
  exit 0
fi

if [ "$APPLY" -eq 0 ]; then
  echo "would remove:"
  while IFS=$'\t' read -r b p; do printf '  %-55s %s\n' "$b" "$p"; done < "$REMOVE"
  echo
  echo "re-run with --apply to remove."
  exit 0
fi

if [ "${YES:-0}" != "1" ]; then
  if [ -t 0 ]; then
    printf 'remove %s worktrees? [y/N] ' "$(count "$REMOVE")"
    read -r answer
    case "$answer" in y|Y|yes|YES) ;; *) echo "aborted."; exit 1 ;; esac
  else
    echo "refusing to remove without confirmation: pass YES=1 (non-interactive)" >&2
    exit 1
  fi
fi

failed=0
while IFS=$'\t' read -r b p; do
  force_flag=""
  [ "$FORCE" -eq 1 ] && force_flag="--force"
  # shellcheck disable=SC2086
  if git worktree remove $force_flag -- "$p"; then
    echo "  removed $b ($p)"
  else
    echo "  FAILED $b ($p)" >&2
    failed=$((failed + 1))
  fi
done < "$REMOVE"

git worktree prune
echo
echo "done: $(count "$REMOVE") worktrees removed, failures: $failed"
echo "next: .claude/skills/branch-cleanup/cleanup-merged-branches.sh --apply"
[ "$failed" -eq 0 ]
