---
name: arthur-commit-build
description: >-
  Verify Arthur builds successfully before every git commit, with a path-aware
  gate: watchface-only changes build only the watch faces, shared engine/app
  changes rebuild everything. Use when committing, preparing a commit, fixing CI
  compile failures, or when the user asks to build properly on each commit.
---

# Arthur: build before every commit

**Hard rule:** do not create a git commit in this repo until a local build matching the changed scope has succeeded for the current working tree.

## Required gate (before `git commit`)

1. Use **JDK 21** (the script resolves it itself; see the `jdk21` skill).
2. Run:

```bash
./scripts/build-gate.sh
```

3. Only if that succeeds, proceed with the commit.
4. If it fails, fix compile/test errors, re-run the gate, then commit. Never commit known-broken Kotlin/Android code.

The script diffs the working tree (staged + unstaged + untracked) and picks the smallest build that covers it:

| Changed paths | Build |
|---|---|
| `watchfaces/**` only | touched `:watchfaces:face-<slug>:assembleRelease`; all faces when a watchface-wide file changed (`watchface-core`, `wff/`, `face-*.gradle`); plus `:watchfaces:watchface-core:compileReleaseKotlin` when the baker changed |
| `genart-engine/**`, `shared/**`, `fractal/**`, `androidApp/**`, `composeApp/**`, Gradle build config (`gradle/`, `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, `buildSrc/`) | **full**: `:androidApp:assembleFullDebug`; plus `:watchfaces:watchface-core:compileDebugKotlin` when the engine/build config changed, plus faces when watchfaces also changed |
| docs, listings, screenshots, CI, IDE config, tooling scripts | nothing |
| anything unclassified | full (safe default) |

`genart-engine` is the **shared engine**: `:androidApp` and the WFF baker (`:watchfaces:watchface-core`) both consume it, so any engine change always rebuilds the phone app. Face modules are resource-only AABs (no code, no genart link), so a watchface-only change never needs `:androidApp`.

Watch face XML changes also run the official WFF XSD validator (`watchfaces/scripts/wff-validate.sh --slug …`); skip it with `--no-validate`.

Flags:

```bash
./scripts/build-gate.sh --dry-run           # show mode + tasks, run nothing
./scripts/build-gate.sh --full              # force :androidApp:assembleFullDebug
./scripts/build-gate.sh --watchfaces        # force all face modules
./scripts/build-gate.sh --base origin/main  # PR scope: merge-base..HEAD
./scripts/build-gate.sh --quiet             # errors + summary only
```

## Faster loop while fixing

When iterating on `genart` / Kotlin compile errors only:

```bash
./gradlew :genart-engine:compileDebugKotlin --quiet
```

Re-run `./scripts/build-gate.sh` once before the commit.

## CI alignment

CI still uses the full builds: `.github/workflows/android-ci.yml` assembles `:androidApp:assembleFullDebug`, and `.github/workflows/release-watchfaces.yml` bakes/validates/memory-checks each face. The path-aware gate only shortens the local loop; it does not change CI.

Related unit-test modules on release workflows include `:genart-engine:testDebugUnitTest` and `:fractal:testDebugUnitTest` — run those when the change touches those modules or when CI reports test failures.

## Common genart pitfalls

- `Brush.verticalGradient` / `horizontalGradient`: pass `colors = listOf(...)` (or color-stop pairs `0f to color`), not bare `Color` varargs with `startY`/`endY`.
- Compose `Stroke`: use `width = ...`, not `strokeWidth = ...`.
- Android `LinearGradient(..., intArrayOf(...), …)` needs the `FloatArray?` positions argument (or `null`) before `TileMode`.
- Package-private `data class` / `const val` names in `genart/.../engines/` must be unique across the package (rename per-file helpers; do not clash with `HeavySimAgsl.kt`).

## Do not skip

- Do not commit with `--no-verify` to bypass this gate unless the user explicitly requests it.
- Do not hand-pick a smaller build than the gate reports: if the change touches shared code, the full build is required. If in doubt, `./scripts/build-gate.sh --full`.
