#!/usr/bin/env bash
# Delete local and remote git branches that are already merged into the base branch.
#
#   ./cleanup-merged-branches.sh            # dry run: only lists what would go
#   ./cleanup-merged-branches.sh --apply    # delete for real
#
# Env overrides:
#   REMOTE=origin   remote name            (default: origin)
#   BASE=main       base branch, compared as $REMOTE/$BASE (default: main)
#   YES=1           skip the confirmation prompt in --apply (for agents)
#
# A branch counts as merged when its tip is an ancestor of $REMOTE/$BASE,
# i.e. `git for-each-ref --merged`. Squash-merged branches are NOT ancestors
# and are therefore left alone on purpose (see SKILL.md).
#
# Never touched: the base branch, refs/remotes/*/HEAD, branches checked out in
# a git worktree, and heads of OPEN pull requests (when gh is available).
set -euo pipefail

APPLY=0
for arg in "$@"; do
  case "$arg" in
    --apply) APPLY=1 ;;
    -h|--help) sed -n '2,15p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "unknown argument: $arg" >&2; exit 2 ;;
  esac
done

REMOTE="${REMOTE:-origin}"
BASE="${BASE:-main}"

cd "$(git rev-parse --show-toplevel)"

if ! git rev-parse --verify --quiet "refs/remotes/$REMOTE/$BASE" >/dev/null; then
  echo "error: refs/remotes/$REMOTE/$BASE not found; run 'git fetch $REMOTE' first" >&2
  exit 1
fi

echo "repo:   $(git rev-parse --show-toplevel)"
echo "base:   $REMOTE/$BASE ($(git rev-parse --short "refs/remotes/$REMOTE/$BASE"))"
echo "mode:   $([ "$APPLY" -eq 1 ] && echo DELETE || echo 'dry run (pass --apply to delete)')"
echo

git fetch --prune "$REMOTE" >/dev/null 2>&1 || echo "warn: 'git fetch $REMOTE' failed, using existing refs" >&2

BASE_REF="refs/remotes/$REMOTE/$BASE"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

# Branches attached to a worktree: deleting those breaks the worktree.
git worktree list --porcelain | sed -n 's|^branch refs/heads/||p' > "$TMP/worktrees"

# Heads of open PRs: merged into a *different* base is possible, and deleting
# the head of a live PR breaks it.
: > "$TMP/openprs"
if command -v gh >/dev/null 2>&1; then
  gh pr list --state open --limit 200 --json headRefName --jq '.[].headRefName' \
    >> "$TMP/openprs" 2>/dev/null || true
fi

skip_reason() { # $1 = short branch name
  if [ "$1" = "$BASE" ]; then echo "base branch"; return 0; fi
  if grep -Fxq -- "$1" "$TMP/worktrees"; then echo "checked out in a worktree"; return 0; fi
  if grep -Fxq -- "$1" "$TMP/openprs"; then echo "head of an open PR"; return 0; fi
  return 1
}

# ---------------------------------------------------------------- local refs
LOCAL_DELETE=""
LOCAL_SKIP=""
while IFS= read -r b; do
  [ -n "$b" ] || continue
  if reason="$(skip_reason "$b")"; then
    LOCAL_SKIP="$LOCAL_SKIP$b	$reason
"
  else
    LOCAL_DELETE="$LOCAL_DELETE$b
"
  fi
done <<EOF
$(git for-each-ref --merged "$BASE_REF" --format='%(refname)' refs/heads | sed 's|^refs/heads/||')
EOF

# --------------------------------------------------------------- remote refs
REMOTE_DELETE=""
REMOTE_SKIP=""
while IFS= read -r b; do
  [ -n "$b" ] || continue
  [ "$b" = "HEAD" ] && continue
  [ "$b" = "$BASE" ] && continue
  if reason="$(skip_reason "$b")"; then
    REMOTE_SKIP="$REMOTE_SKIP$b	$reason
"
  else
    REMOTE_DELETE="$REMOTE_DELETE$b
"
  fi
done <<EOF
$(git for-each-ref --merged "$BASE_REF" --format='%(refname)' "refs/remotes/$REMOTE" | sed "s|^refs/remotes/$REMOTE/||")
EOF

count() { printf '%s' "$1" | grep -c . || true; }

echo "local branches merged into $REMOTE/$BASE:   $(count "$LOCAL_DELETE") to delete, $(count "$LOCAL_SKIP") kept"
echo "remote branches merged into $REMOTE/$BASE:  $(count "$REMOTE_DELETE") to delete, $(count "$REMOTE_SKIP") kept"
echo

if [ -n "$LOCAL_SKIP" ]; then
  printf 'kept local branches:\n%s\n' "$LOCAL_SKIP" | sed '/^$/d' | sed 's/^/  /'
  echo
fi
if [ -n "$REMOTE_SKIP" ]; then
  printf 'kept remote branches:\n%s\n' "$REMOTE_SKIP" | sed '/^$/d' | sed 's/^/  /'
  echo
fi

if [ -z "$LOCAL_DELETE" ] && [ -z "$REMOTE_DELETE" ]; then
  echo "nothing to delete."
  exit 0
fi

if [ "$APPLY" -eq 0 ]; then
  [ -n "$REMOTE_DELETE" ] && printf 'would delete remote:\n%s' "$REMOTE_DELETE" | sed '/^$/d' | sed 's/^/  /'
  [ -n "$LOCAL_DELETE" ] && printf 'would delete local:\n%s' "$LOCAL_DELETE" | sed '/^$/d' | sed 's/^/  /'
  echo
  echo "re-run with --apply to delete."
  exit 0
fi

if [ "${YES:-0}" != "1" ]; then
  if [ -t 0 ]; then
    printf 'delete %s local and %s remote branches? [y/N] ' "$(count "$LOCAL_DELETE")" "$(count "$REMOTE_DELETE")"
    read -r answer
    case "$answer" in y|Y|yes|YES) ;; *) echo "aborted."; exit 1 ;; esac
  else
    echo "refusing to delete without confirmation: pass YES=1 (non-interactive)" >&2
    exit 1
  fi
fi

# Remote: batch once, fall back to one-by-one so a single refused ref does not
# abort the whole cleanup (branch protection, already-deleted races, ...).
failed_remote=0
if [ -n "$REMOTE_DELETE" ]; then
  echo "deleting remote branches..."
  batch=""
  flush() {
    [ -n "$batch" ] || return 0
    # shellcheck disable=SC2086
    if ! git push --quiet "$REMOTE" --delete $batch; then
      for ref in $batch; do
        git push --quiet "$REMOTE" --delete "$ref" || { echo "  FAILED $ref" >&2; failed_remote=$((failed_remote + 1)); }
      done
    fi
    batch=""
  }
  while IFS= read -r b; do
    [ -n "$b" ] || continue
    batch="$batch $b"
    n=$(printf '%s\n' $batch | wc -l | tr -d ' ')
    [ "$n" -ge 25 ] && flush
  done <<EOF
$(printf '%s' "$REMOTE_DELETE")
EOF
  flush
fi

# Local: verify ancestry again, then drop the ref directly so odd names such as
# a local branch literally called "origin/main" cannot be mis-parsed.
if [ -n "$LOCAL_DELETE" ]; then
  echo "deleting local branches..."
  while IFS= read -r b; do
    [ -n "$b" ] || continue
    if git merge-base --is-ancestor "refs/heads/$b" "$BASE_REF"; then
      git update-ref -d "refs/heads/$b" && echo "  deleted $b"
    else
      echo "  SKIPPED $b (no longer merged)" >&2
    fi
  done <<EOF
$(printf '%s' "$LOCAL_DELETE")
EOF
fi

git fetch --prune "$REMOTE" >/dev/null 2>&1 || true

echo
echo "done: $(count "$LOCAL_DELETE") local refs removed, remote failures: $failed_remote"
[ "$failed_remote" -eq 0 ]
