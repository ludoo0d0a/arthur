# How to add a shader / generative engine

## License checklist (do this first)

1. Prefer **original** AGSL reimplementations of public algorithms (noise, SDF, Julia math, Truchet, caustics).
2. **Do not** copy LYGIA source — Prosperity License is non-commercial; inspire only, rewrite from first principles.
3. **Do not** port Shadertoy entries under the default **CC BY-NC-SA** license. Use only when the author set a permissive license, or reimplement from a prose algorithm description and credit inspiration.
4. Keep author / inspiration / license lines in the engine KDoc and in [`catalog.md`](catalog.md).

## Wiring checklist

1. Add `GenartEngineId.YourName` in `genart-engine/.../GenartCatalog.kt`.
2. Implement `engines/YourNameEngine.kt` (AGSL on API 33+ + Canvas fallback) and `stills/YourNameStill.kt`.
3. Register a `GenartEngineDescriptor` in `GenartRegistry.all` (title `#N - …`, stable id `genart.yourname`).
4. Mirror the id/title in `:shared` `GenartSource` (constant + `defaultCatalog()` entry).
5. Put the id in **exactly one** `GenartPackTopics.*_IDS` set.
6. Bump `FreeTierLimits.maxGenart` and `ArtworkImageCache.MAX_GENART` together if near the ceiling.
7. Extend `GenartCatalogTest` stable id/title asserts for the new engine.
8. Add a row to [`catalog.md`](catalog.md) and a short `docs/genart/<id>.md` note.
9. Run:

```bash
./gradlew :shared:testAndroidHostTest :fractal:testDebugUnitTest :genart-engine:testDebugUnitTest
./scripts/build-gate.sh
```

## AGSL conventions

- Uniforms: `iResolution`, `iTime`, `iEnergy`, `iColor0..2`, plus quality-scaled params.
- Respect `brightness`, `speed`, `isActive` (dim when inactive), and `GenartQuality`.
- Keep motion ambient-safe (no strobes) unless the pack is explicitly phone-only.
- Unique top-level `const val YOUR_NAME_AGSL` / private helpers per file (package-wide JVM name clashes).

## Optional generator

`tools/gen-shaders/wave.json` + `tools/gen-shaders/generate_wave.py` scaffold Engine/Still/docs for a batch; still wire Registry / Source / PackTopics / tests afterward (or extend the wire script).
