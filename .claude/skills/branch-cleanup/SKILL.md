---
name: branch-cleanup
description: Use when asked to clean up, prune, or delete git branches already merged into main, to find stale local/remote branches, or when branch lists in `git branch -a` have grown noisy. Deletes only merged branches and never ones in a worktree or an open PR.
---

# Branch cleanup (merged into main)

Delete local and remote branches whose work is already in `main`. Never delete
a branch that still carries unmerged work.

## Run it

Branches first, then worktrees, then branches again — removing a worktree frees
its branch, which the first pass had to skip:

```bash
.claude/skills/branch-cleanup/cleanup-merged-branches.sh            # dry run
.claude/skills/branch-cleanup/cleanup-merged-branches.sh --apply    # delete merged refs
.claude/skills/branch-cleanup/cleanup-merged-worktrees.sh           # dry run
.claude/skills/branch-cleanup/cleanup-merged-worktrees.sh --apply   # remove merged worktrees
.claude/skills/branch-cleanup/cleanup-merged-branches.sh --apply    # drop the freed branches
```

Non-interactive (agents, CI): prefix each call with `YES=1`.

Overrides: `REMOTE=origin BASE=main`. Both scripts fetch/prune first and print
what they keep, and why, before anything is removed.

`cleanup-merged-worktrees.sh` removes only worktrees whose branch is merged
**and** whose working tree is clean; it never deletes branches itself. Removing
a worktree deletes its directory, so check the dry run before `--apply`. If a
worktree is dirty, commit or discard there first.

`--all` removes worktrees of unmerged branches too (the branch survives, only
the checkout directory goes). `--force` is only valid with `--all` and is the
only way to remove a worktree that still has uncommitted changes — confirm that
with the user before using it, because those changes are then gone.

## What counts as "merged"

`git for-each-ref --merged refs/remotes/origin/main` — the branch tip is an
ancestor of `origin/main`. That is the only safe automated test: the branch's
commits are literally in `main`, so deleting the ref loses nothing.

Use the **full** ref (`refs/remotes/origin/main`), never the short `origin/main`.
A local branch named `origin/main` makes git print
`warning: refname 'origin/main' is ambiguous` and silently resolves to the stale
local branch, which produces a wrong merged list. If the script reports a local
branch called `origin/main`, delete it: it shadows the remote-tracking ref.

### Squash merges are not "merged"

A branch merged through GitHub's *Squash and merge* is not an ancestor and will
be kept. Decide case by case:

```bash
git log --oneline origin/main..<branch>          # commits not in main
git cherry -v origin/main <branch>               # '+' = patch not upstream
git diff --quiet origin/main...<branch>          # empty = no net change left
```

- `git cherry` reporting no `+` lines → every patch is upstream, safe to delete
  (`git branch -D <branch>` after a final look).
- Empty `git diff origin/main...<branch>` → the branch's content is already in
  `main`, safe to delete.
- Anything else → keep it, or open a PR first. Do not bulk-delete these.

## Safety rules

The script skips, and you must skip:

1. the base branch (`main`) and `refs/remotes/*/HEAD`;
2. any branch checked out in a `git worktree` — `git branch -d` refuses, and
   deleting the remote would strip the worktree's upstream. Run
   `cleanup-merged-worktrees.sh --apply` first, then re-run;
3. the head branch of an **open** PR (`gh pr list --state open --json headRefName`).
   Merged-into-main does not prove the PR is closed — it may target another base.

Local refs are deleted after a second `git merge-base --is-ancestor` check, via
`git update-ref -d`, so unusual names cannot be mis-parsed. Remote refs go with
`git push origin --delete` in batches, falling back to one-by-one so a protected
branch does not abort the rest.

## After running

```bash
git branch -vv            # local branches left = unmerged or in a worktree
git branch -r --no-merged origin/main
```

`--no-merged` is the audit list: what survived and still needs a decision. Report
those to the user instead of deleting them.

## Do not

- `git branch -D` / `git push --delete` a branch you have not proven merged.
- `git fetch --prune` alone: it only drops stale remote-tracking refs, not branches.
- Delete branches for work that is only staged in a worktree's uncommitted files.
