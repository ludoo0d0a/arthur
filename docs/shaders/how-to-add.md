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
9. **Bake a catalog preview** (see below) and embed it in the catalog.
10. Run:

```bash
./gradlew :shared:testAndroidHostTest :fractal:testDebugUnitTest :genart-engine:testDebugUnitTest
./scripts/build-gate.sh
```

## Bake / regenerate preview stills

Previews for the shader catalog live in [`previews/`](previews/) as **384px WebP** (slug = stable id without `genart.`).

### One-shot (shader wave #258–#283)

```bash
./scripts/gen-shaders/bake-shader-previews.sh
# then compress/convert if you changed the script defaults:
# (script already writes PNGs; convert step is documented below)
```

Gradle equivalent (writes `#N-Name.png` + `<id>.png` under `docs/shaders/previews/`):

```bash
./gradlew :androidApp:generateShaderCatalogPreviews \
  -PgenartScreenshotSize=480 \
  -PgenartScreenshotSlugNames=true
```

### Specific engines only

```bash
./scripts/gen-shaders/bake-shader-previews.sh domainwarpfbm,juliaambientwash
# or:
./gradlew :androidApp:generateShaderCatalogPreviews \
  -PgenartScreenshotEngines=domainwarpfbm,258,CurlNoiseWash
```

Filter accepts stable ids (`domainwarpfbm`), `genart.*` ids, enum names, or catalog numbers.

### Full genart still dump (repo `screenshots/`)

```bash
./gradlew :androidApp:generateGenartScreenshots -PgenartScreenshotSize=720
```

### Convert PNG → docs WebP (optional)

After a bake that produced PNGs:

```bash
PYTHONPATH="$HOME/.local/lib/python3.12/site-packages" python3 - <<'PY'
from PIL import Image
from pathlib import Path
out = Path('docs/shaders/previews')
for f in out.glob('*.png'):
    if f.name.startswith('#'):
        f.unlink(); continue  # keep slug names only in docs
    im = Image.open(f).convert('RGB')
    if max(im.size) > 384:
        im = im.resize((384, 384), Image.Resampling.LANCZOS)
    im.save(f.with_suffix('.webp'), 'WEBP', quality=82, method=6)
    f.unlink()
PY
```

Or rely on `./scripts/gen-shaders/bake-shader-previews.sh`, which runs the Gradle task and (when Pillow is available) converts slug PNGs to 384px WebP.

## Visual quality rule (standing)

Renders must look **smooth and realistic** — never pixelated.

- **AGSL:** evaluate per pixel at full resolution. Prefer continuous mixes (`mix` / `smoothstep`). Add light dither against gradient banding when needed.
- **Canvas fallback (API &lt; 33):** soft radial / ribbon layers only. Do **not** sample a coarse cell grid of `drawRect`s, upscale a low-res offscreen buffer without filtering, or posterize to hard palette steps.
- **Still bakers:** same bar as live. Field effects (plasma, Julia, noise washes) should be full-resolution pixel fills or soft gradients — never visible blocks / banding / low-res cells. Intentional geometry (Truchet arcs, circle packs) is fine when anti-aliased.
- If a design cannot look great under this rule, **remove it** rather than shipping a blocky preview.

Shared smooth Canvas helpers for the shader wave: `ShaderWaveSmoothFieldCpu`, `ShaderWaveSmoothOrbsCpu`, `ShaderWaveSmoothBandsCpu` in `engines/ShaderWaveSmoothFallback.kt`.

## Color / palette rule

- Ship **both** dark/ambient presets (Wear night, Ambient mode) and **brighter vivid / multicolor** presets (neon, rainbow-soft, iridescent, pastel-bright, citrus, candy, prism).
- Do not default every engine to a single dark moody wash. Catalog previews should show variety (`AnimationPalettes.catalogGenerationFor`).
- Avoid clipping/oversaturation: soft mixes, vignette, and sub-LSB dither — not hard posterized steps.
- Named presets live in `AnimationPalettes` (`PaletteMood`: `AmbientDark` | `SoftBright` | `Vivid` | `Multicolor`). Still bakers use `GenartStillFx.drawMoodBackdrop`.

## AGSL conventions

- Uniforms: `iResolution`, `iTime`, `iEnergy`, `iColor0..2`, plus quality-scaled params.
- Respect `brightness`, `speed`, `isActive` (dim when inactive), and `GenartQuality`.
- Keep motion ambient-safe (no strobes) unless the pack is explicitly phone-only.
- Unique top-level `const val YOUR_NAME_AGSL` / private helpers per file (package-wide JVM name clashes).

## Wear / WFF capability (required for catalog honesty)

Watch Face Format **cannot** run custom AGSL / `RuntimeShader`. Set
`watchFaceCapability` on the `GenartEngineDescriptor`:

| Value | Meaning |
|-------|---------|
| `StillOnly` | Interactive still + ambient still only |
| `StillPlusLightAnimation` | Still + short WebP (≈8–12 frames, slow cycle) |
| `FrameSequence` | Worth a longer product loop (`WffBakeConfig`); short samples still OK for catalog |
| `NotSuitable` | Exclude from Wear product line (`watchSafe == false`) |

Also register the slug in `ShaderWaveWatchFaces.capabilities` when extending that wave map.
Never claim “Wear live/ambient: yes (`watchSafe`)” — say the capability and that live AGSL is no.

Ambient OLED stills: `GenartWatchFacePreviewBaker.bakeWffAmbientOled` (Night Ambient palette + heavy dim).

## Measure real Wear bake perf (required)

Do **not** copy-paste generic performance notes. Measure and record:

```bash
./scripts/gen-shaders/measure-watch-perf.sh
# or:
./gradlew :watchfaces:watchface-core:measureShaderWatchPerf \
  -PshaderWavePerfFrames=10 -PshaderWavePerfSize=360
```

Writes `docs/shaders/watch-perf.{tsv,md}` via Robolectric
(`ShaderWaveWatchPerfTest`). Paste per-engine numbers into [`catalog.md`](catalog.md).

What is measured (JVM / Robolectric NATIVE, SDK 34 — **not** a Wear device):

- still bake wall time (ms) @ 360×360
- still PNG / ambient OLED PNG size (KB)
- ambient lit-pixel % (Rec.601 luma > 16)
- for animated capabilities: mean frame bake ms, short-sequence WebP KB, estimated decoded MB

What is **not measured** (write `not measured`): live AGSL FPS on Wear (unsupported on WFF), device battery, Play memory-footprint evaluator (use `validateWffMemory` on a face APK separately).

## Measure real TV bake perf (required for TV-facing engines)

Do **not** invent TV FPS numbers. Measure Canvas still-bake cost at the live
internal sizes, then mark device AGSL FPS as **not measured** until a real box run:

```bash
./scripts/gen-shaders/measure-tv-perf.sh
# or:
./gradlew :androidApp:measureShaderTvPerf -PshaderWaveTvPerfFrames=3
```

Writes `docs/shaders/tv-perf.{tsv,md}` via Robolectric (`ShaderWaveTvPerfTest`).
Update [`catalog.md`](catalog.md) **TV performance** lines and refresh
`ShaderWaveTvPresets.costTier` when tiers shift.

What is measured (JVM / Robolectric NATIVE, SDK 34):

- Canvas `GenartStillRenderer.draw` mean ms at `GenartPerf.internalSizePx` for
  display min-side **1080** and **2160**, each × Low / Medium / High
- Suggested cost tier / TV quality ceiling from 1080p Medium bake

What is **not measured**: live AGSL/`RuntimeShader` FPS on a TV SoC, thermal
throttling, dual-engine crossfade GPU cost. To fill those on a Chromecast with
Google TV (or similar):

```bash
./gradlew :androidApp:installFullDebug
./scripts/gen-shaders/measure-tv-device-fps.sh   # adb dumpsys gfxinfo
```

Paste p50/p95 into `tv-perf.md` and the catalog; leave gaps as `not measured`.

### TV adaptive quality / FPS (shipping path)

- `GenartQualityGovernor` — EMA frame time, hysteresis, scale-then-quality degrade
- `ShaderWaveTvPresets` — per-engine Low/Med/High ceiling from measurements
- `RotationSettings.tvTargetFps` — Control Plane 30/60 (default 30); drives governor budget
- `ArtworkTransitionHost` — ~1400 ms soft crossfade between generative artworks on TV
- Upscale: `CompositingStrategy.Offscreen` + bilinear (never nearest-neighbour / blocky)

## Optional generator

`tools/gen-shaders/wave.json` + `tools/gen-shaders/generate_wave.py` scaffold Engine/Still/docs for a batch; still wire Registry / Source / PackTopics / tests afterward.
