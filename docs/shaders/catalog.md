# Shader / generative effects catalog

Searchable catalog of AGSL + Compose Canvas genart engines for ambient TV,
Wear still/bake pipelines, and phone preview. Live path prefers `RuntimeShader`
(AGSL) on API 33+ with a Canvas fallback below that.

Canonical registration: `GenartRegistry` / `GenartSource` / `GenartPackTopics`.
Per-engine notes also under [`docs/genart/`](../genart/).
Preview stills: [`previews/`](previews/) (384px WebP, from `GenartStillRenderer`).

See also: [How to add a shader engine](how-to-add.md).

## Summary (this wave)

- **Engines:** 26 (`#258`–`#283`)
- **Architecture:** AGSL + Canvas fallback + still bakers
- **License policy:** no LYGIA source ports (Prosperity); no Shadertoy default CC BY-NC-SA ports; original reimplementations with inspiration credits
- **Previews generated:** 26 / 26 (all rendered)
- **Visual quality:** smooth / realistic only — no coarse cell grids, blocky upscales, or hard banding (see how-to-add.md)
- **Palettes:** vivid / multicolor presets included; catalog previews vary bright + ambient-dark (see [Palettes](#palettes))

### Counts by theme

| Theme | Count |
|-------|------:|
| Noise / flow fields | 4 |
| Fluids / plasma | 3 |
| Tunnels / raymarching | 3 |
| Geometric / tilings | 3 |
| Fractals (ambient) | 2 |
| Particles | 2 |
| Light / aurora / nebula | 3 |
| Organic / biological | 2 |
| Retro / CRT / glitch | 2 |
| Water / caustics | 2 |

## Android TV live (honest)

Live genart on TV uses AGSL (`RuntimeShader`, API 33+) with Canvas fallback, adaptive
quality (`GenartQualityGovernor`), smooth upscale, and soft crossfades between shaders.

Measured Canvas still-bake table: [`tv-perf.md`](tv-perf.md) · raw [`tv-perf.tsv`](tv-perf.tsv).
Method: `./scripts/gen-shaders/measure-tv-perf.sh` or `./gradlew :androidApp:measureShaderTvPerf`.
Real Chromecast / Google TV box FPS: **not measured** (see tv-perf.md + `measure-tv-device-fps.sh`).

## Wear / WFF (honest)

Watch Face Format **cannot** run custom AGSL / `RuntimeShader` (declarative XML,
`hasCode=false`). Wrist motion is always a **build-time bake** (still PNG and/or
animated WebP via `PartAnimatedImage`). Classification lives in
`WatchFaceCapability` / `ShaderWaveWatchFaces`.

| Capability | Count |
|------------|------:|
| still only | 4 |
| still + light WFF animation | 18 |
| frame sequence | 4 |
| not suitable | 0 |

Measured bake table: [`watch-perf.md`](watch-perf.md) · raw [`watch-perf.tsv`](watch-perf.tsv).
Method: `./scripts/gen-shaders/measure-watch-perf.sh` or `./gradlew measureShaderWatchPerf`.

## Visual gallery by theme

### Noise / flow fields

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/domainwarpfbm.webp" width="120" alt="domainwarpfbm" /> | `domainwarpfbm` | #258 Bruit fbm déformé |
| <img src="previews/curlnoisewash.webp" width="120" alt="curlnoisewash" /> | `curlnoisewash` | #259 Lavis bruit curl |
| <img src="previews/hextruchetflow.webp" width="120" alt="hextruchetflow" /> | `hextruchetflow` | #260 Truchet hexagonal animé |
| <img src="previews/fbmridgebands.webp" width="120" alt="fbmridgebands" /> | `fbmridgebands` | #261 Bandes de crêtes fbm |

### Fluids / plasma

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/cosineplasma.webp" width="120" alt="cosineplasma" /> | `cosineplasma` | #262 Plasma palette cosinus |
| <img src="previews/softmetaballs.webp" width="120" alt="softmetaballs" /> | `softmetaballs` | #263 Métaballes douces |
| <img src="previews/polarwaveplasma.webp" width="120" alt="polarwaveplasma" /> | `polarwaveplasma` | #264 Plasma ondes polaires |

### Tunnels / raymarching

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/hexraytunnel.webp" width="120" alt="hexraytunnel" /> | `hexraytunnel` | #265 Tunnel hexagonal |
| <img src="previews/softsdforbs.webp" width="120" alt="softsdforbs" /> | `softsdforbs` | #266 Orbes SDF fusionnés |
| <img src="previews/spiralcorridor.webp" width="120" alt="spiralcorridor" /> | `spiralcorridor` | #267 Corridor spiralé |

### Geometric / tilings

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/polarstartessera.webp" width="120" alt="polarstartessera" /> | `polarstartessera` | #268 Tesselle étoile polaire |
| <img src="previews/diamondpulselattice.webp" width="120" alt="diamondpulselattice" /> | `diamondpulselattice` | #269 Treillis diamant pulsé |
| <img src="previews/circlepackripple.webp" width="120" alt="circlepackripple" /> | `circlepackripple` | #270 Cercles empilés ondulants |

### Fractals (ambient)

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/juliaambientwash.webp" width="120" alt="juliaambientwash" /> | `juliaambientwash` | #271 Lavis Julia ambient |
| <img src="previews/apollonianglow.webp" width="120" alt="apollonianglow" /> | `apollonianglow` | #272 Lueur apollonienne |

### Particles

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/softorbitdust.webp" width="120" alt="softorbitdust" /> | `softorbitdust` | #273 Poussière en orbite |
| <img src="previews/glowparticleswarm.webp" width="120" alt="glowparticleswarm" /> | `glowparticleswarm` | #274 Essaim de particules lumineuses |

### Light / aurora / nebula

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/ribbonaurorabands.webp" width="120" alt="ribbonaurorabands" /> | `ribbonaurorabands` | #275 Rubans d'aurore shader |
| <img src="previews/softgodrays.webp" width="120" alt="softgodrays" /> | `softgodrays` | #276 Rayons volumétriques doux |
| <img src="previews/nebuladustveil.webp" width="120" alt="nebuladustveil" /> | `nebuladustveil` | #277 Voile de poussière nébuleuse |

### Organic / biological

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/cellularbloom.webp" width="120" alt="cellularbloom" /> | `cellularbloom` | #278 Floraison cellulaire |
| <img src="previews/branchingveinwash.webp" width="120" alt="branchingveinwash" /> | `branchingveinwash` | #279 Lavis de veines branchues |

### Retro / CRT / glitch

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/softvhswash.webp" width="120" alt="softvhswash" /> | `softvhswash` | #280 Lavis VHS doux |
| <img src="previews/phosphortrail.webp" width="120" alt="phosphortrail" /> | `phosphortrail` | #281 Traînées phosphore CRT |

### Water / caustics

| Preview | Id | Title |
|:-------:|----|-------|
| <img src="previews/causticlattice.webp" width="120" alt="causticlattice" /> | `causticlattice` | #282 Treillis de caustiques |
| <img src="previews/waveinterferencepool.webp" width="120" alt="waveinterferencepool" /> | `waveinterferencepool` | #283 Bassin d'interférences |

## Palettes

Shared named presets in `AnimationPalettes` (Control Plane / Ambient Rotation / still bake via `fromGeneration`). Indices **0–11** are legacy-stable; vivid/multicolor presets are appended; **Micro** stays last.

| Index | Name | Mood | Notes |
|------:|------|------|-------|
| 0 | Ocean | SoftBright | Cyan / teal calm |
| 1 | Deep Blue | AmbientDark | Night / Wear ambient |
| 2 | Ice | SoftBright | Cool lift |
| 3 | Teal Mist | SoftBright | Soft aqua |
| 4 | Amber Ember | Vivid | Warm punch |
| 5 | Golden Dusk | SoftBright | Soft gold |
| 6 | Copper Glow | Vivid | Orange copper |
| 7 | Forest | AmbientDark | Deep green ambient |
| 8 | Indigo Night | AmbientDark | Night indigo |
| 9 | Soft Violet | SoftBright | Lavender |
| 10 | Rose Dusk | SoftBright | Soft rose |
| 11 | Slate | AmbientDark | Neutral night |
| 12 | Neon Spectrum | Multicolor | Hot pink → cyan neon |
| 13 | Rainbow Soft | Multicolor | Soft rainbow span |
| 14 | Iridescent | Multicolor | Pearlescent multi |
| 15 | Pastel Bright | SoftBright | Candy pastels |
| 16 | Hot Magenta | Vivid | Magenta + cyan accents |
| 17 | Citrus Pop | Vivid | Red → lime citrus |
| 18 | Aurora Neon | Multicolor | Neon aurora triad |
| 19 | Candy | Vivid | Pink candy |
| 20 | Prism | Multicolor | Full prism / rainbow |
| 21 | Night Ambient | AmbientDark | Wear / night low-luma |
| last | Micro | AmbientDark | Legacy pin (`microPaletteIndex`) |

Catalog previews pick a generation per engine via `AnimationPalettes.catalogGenerationFor` (mostly vivid/multicolor + soft-bright, with a minority ambient-dark) so the gallery is not one muddy wash. Live TV / phone still honor the user’s Control Plane palette + brightness; Ambient / Wear night can stay on `AmbientDark` moods.

## Engines (detailed)

### `domainwarpfbm` — #258 Bruit fbm déformé

![Bruit fbm déformé](previews/domainwarpfbm.webp)

- **Enum:** `GenartEngineId.DomainWarpFbm`
- **Theme:** `noise_flow` (Noise / flow fields)
- **Pack:** `abstract` (`GenartPackTopics`)
- **Look:** Soft nebula-like clouds built from domain-warped fbm: the UV field is displaced by nested noise so color blobs drift and fold without hard edges.
- **Summary:** Domain-warped fractional Brownian motion clouds with palette mixing.
- **Source / inspiration:** Classic domain-warping technique popularized by Inigo Quilez (public articles); original AGSL reimplementation.
- **Author:** Arthur (original)
- **License:** Original (algorithm inspiration only)
- **Parameters & effect:**
  - **octaves (quality):** Low=3 / Med=4 / High=5 noise layers — more octaves = finer wisps, higher GPU cost.
  - **warpStrength (iWarp):** How strongly noise displaces the domain; higher = more folded, turbulent clouds.
  - **speed:** Advances the time uniform; slow ambient drift.
  - **palette / brightness:** Maps fbm value through three palette stops; brightness scales energy when Ambient dims.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 17.8/25.7/46.6 ms; 4K Low/Med/High: 45.5/76.6/130.1 ms. Cost tier **Moderate** → TV ceiling **Medium**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 10.6 ms @ 360px; still PNG 152.9 KB; ambient OLED PNG 60.4 KB; ambient lit-pixel 1.0%; seq mean frame 9.3 ms × 10; seq WebP 31.0 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/DomainWarpFbmEngine.kt`, `stills/DomainWarpFbmStill.kt`

### `curlnoisewash` — #259 Lavis bruit curl

![Lavis bruit curl](previews/curlnoisewash.webp)

- **Enum:** `GenartEngineId.CurlNoiseWash`
- **Theme:** `noise_flow` (Noise / flow fields)
- **Pack:** `abstract` (`GenartPackTopics`)
- **Look:** Flowing ink ribbons that follow a 2D curl-noise vector field — calm streamlines rather than particles.
- **Summary:** Soft curl-noise derived flow field visualized as flowing ribbons.
- **Source / inspiration:** Curl noise (Bridson / Stam-style); original ambient visualization.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **curlScale (iScale):** Spatial frequency of the curl field; larger = tighter curls.
  - **density (quality):** How many advection steps accumulate into the wash.
  - **speed:** Field evolution rate.
  - **palette / brightness:** Colors the integrated field; energy dims when inactive.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 8.9/12.7/22.1 ms; 4K Low/Med/High: 21.5/35.3/58.8 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 16.2 ms @ 360px; still PNG 129.5 KB; ambient OLED PNG 42.0 KB; ambient lit-pixel 0.0%; seq mean frame 5.1 ms × 10; seq WebP 99.5 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/CurlNoiseWashEngine.kt`, `stills/CurlNoiseWashStill.kt`

### `hextruchetflow` — #260 Truchet hexagonal animé

![Truchet hexagonal animé](previews/hextruchetflow.webp)

- **Enum:** `GenartEngineId.HexTruchetFlow`
- **Theme:** `noise_flow` (Noise / flow fields)
- **Pack:** `geometry` (`GenartPackTopics`)
- **Look:** A hexagonal Truchet tiling of quarter-arcs that flip cell-by-cell with a slow palette pulse — geometric but ambient.
- **Summary:** Animated hexagonal Truchet arcs with slow palette cycling.
- **Source / inspiration:** Truchet tiling (classic public-domain pattern); hexagonal variant original.
- **Author:** Arthur (original)
- **License:** Original / public-domain pattern
- **Parameters & effect:**
  - **cellScale (quality):** Number of tiles across the frame.
  - **stroke (iStroke):** Arc thickness; thinner on High quality for cleaner lines.
  - **speed:** Pulse phase for per-cell color cycling.
  - **palette:** Arc tint per cell.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 8.4/11.9/21.3 ms; 4K Low/Med/High: 21.1/34.9/58.6 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 9.8 ms @ 360px; still PNG 120.2 KB; ambient OLED PNG 37.6 KB; ambient lit-pixel 0.0%; seq mean frame 4.9 ms × 10; seq WebP 89.1 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/HexTruchetFlowEngine.kt`, `stills/HexTruchetFlowStill.kt`

### `fbmridgebands` — #261 Bandes de crêtes fbm

![Bandes de crêtes fbm](previews/fbmridgebands.webp)

- **Enum:** `GenartEngineId.FbmRidgeBands`
- **Theme:** `noise_flow` (Noise / flow fields)
- **Pack:** `abstract` (`GenartPackTopics`)
- **Look:** Horizontal ridged-fbm bands like soft mountain strata or terrain contour washes.
- **Summary:** Ridged fbm bands drifting gently — terrain-like abstract wash.
- **Source / inspiration:** Ridged multifractal noise (Musgrave-style); original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **octaves:** Detail of the ridged multifractal.
  - **ridgeSharpness (iSharp):** Pow exponent on ridges — sharper crests vs soft dunes.
  - **speed / palette:** Slow vertical drift of the noise phase and color mapping.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 8.4/12.3/22.0 ms; 4K Low/Med/High: 21.5/35.8/60.2 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 5.9 ms @ 360px; still PNG 91.7 KB; ambient OLED PNG 26.6 KB; ambient lit-pixel 0.0%; seq mean frame 4.7 ms × 10; seq WebP 74.0 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/FbmRidgeBandsEngine.kt`, `stills/FbmRidgeBandsStill.kt`

### `cosineplasma` — #262 Plasma palette cosinus

![Plasma palette cosinus](previews/cosineplasma.webp)

- **Enum:** `GenartEngineId.CosinePalettePlasma`
- **Theme:** `fluids_plasma` (Fluids / plasma)
- **Pack:** `abstract` (`GenartPackTopics`)
- **Look:** Classic plasma field colored with an IQ-style cosine palette — full-resolution smooth gradients (no cell sampling), hypnotic color cycling.
- **Summary:** Classic cosine-palette plasma field with soft vignette.
- **Source / inspiration:** Cosine color palette (Inigo Quilez, publicly documented); plasma field original.
- **Author:** Arthur (original); palette formula credit IQ
- **License:** Original (IQ palette formula is widely shared/public)
- **Parameters & effect:**
  - **frequency (iFreq):** Spatial frequency of summed sines.
  - **palette a/b/c/d:** Derived from the three Control Plane colors into the cosine palette formula.
  - **speed:** Phase of the plasma.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — short sample 10 frames; product faces may use longer WffBakeConfig loops (`WatchFaceCapability.FrameSequence`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 125.2/186.2/350.0 ms; 4K Low/Med/High: 351.5/594.2/1065.2 ms. Cost tier **Heavy** → TV ceiling **Low**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 94.1 ms @ 360px; still PNG 146.3 KB; ambient OLED PNG 44.1 KB; ambient lit-pixel 0.6%; seq mean frame 32.4 ms × 10; seq WebP 19.5 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/CosinePalettePlasmaEngine.kt`, `stills/CosinePalettePlasmaStill.kt`

### `softmetaballs` — #263 Métaballes douces

![Métaballes douces](previews/softmetaballs.webp)

- **Enum:** `GenartEngineId.SoftMetaballs`
- **Theme:** `fluids_plasma` (Fluids / plasma)
- **Pack:** `abstract` (`GenartPackTopics`)
- **Look:** Soft blended metaball orbs drifting and merging on a dark field — implicit-surface look without a heavy sim.
- **Summary:** Blended soft metaballs drifting in a dark field.
- **Source / inspiration:** Classic metaball implicit surfaces (Blinn); original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **ballCount (quality):** 2–5 orbs.
  - **blendK (iBlend):** Field threshold for the soft edge.
  - **speed:** Orbital drift of ball centers.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 7.7/11.7/21.5 ms; 4K Low/Med/High: 20.9/35.6/61.3 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 6.6 ms @ 360px; still PNG 113.5 KB; ambient OLED PNG 36.2 KB; ambient lit-pixel 1.2%; seq mean frame 4.3 ms × 10; seq WebP 27.0 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/SoftMetaballsEngine.kt`, `stills/SoftMetaballsStill.kt`

### `polarwaveplasma` — #264 Plasma ondes polaires

![Plasma ondes polaires](previews/polarwaveplasma.webp)

- **Enum:** `GenartEngineId.PolarWavePlasma`
- **Theme:** `fluids_plasma` (Fluids / plasma)
- **Pack:** `abstract` (`GenartPackTopics`)
- **Look:** Polar rings and spokes breathing from center — plasma in radial coordinates.
- **Summary:** Polar-coordinate plasma rings with slow breathing.
- **Source / inspiration:** Polar plasma demoscene classic; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **rings (quality):** Radial frequency.
  - **twist (iTwist):** Angular coupling that spirals the rings.
  - **speed:** Rotation / breath rate.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 7.7/10.8/19.1 ms; 4K Low/Med/High: 18.7/30.7/59.9 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 6.9 ms @ 360px; still PNG 151.2 KB; ambient OLED PNG 48.8 KB; ambient lit-pixel 0.0%; seq mean frame 4.9 ms × 10; seq WebP 130.9 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/PolarWavePlasmaEngine.kt`, `stills/PolarWavePlasmaStill.kt`

### `hexraytunnel` — #265 Tunnel hexagonal

![Tunnel hexagonal](previews/hexraytunnel.webp)

- **Enum:** `GenartEngineId.HexRayTunnel`
- **Theme:** `tunnels_raymarch` (Tunnels / raymarching)
- **Pack:** `planets` (`GenartPackTopics`)
- **Look:** Perspective hexagonal tunnel with soft neon edges and depth fog — demoscene tunnel, ambient-safe.
- **Summary:** Perspective hexagonal tunnel with soft neon edges (ambient-safe).
- **Source / inspiration:** Classic demoscene tunnel; original AGSL (not a Shadertoy port).
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **sides (iSides):** Polygon sides (default hex).
  - **fog (iFog):** Depth falloff strength.
  - **speed:** Forward travel through the tunnel.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — short sample 10 frames; product faces may use longer WffBakeConfig loops (`WatchFaceCapability.FrameSequence`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 6.8/10.0/18.1 ms; 4K Low/Med/High: 17.7/29.4/58.8 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 6.0 ms @ 360px; still PNG 129.9 KB; ambient OLED PNG 41.4 KB; ambient lit-pixel 0.0%; seq mean frame 4.3 ms × 10; seq WebP 118.2 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/HexRayTunnelEngine.kt`, `stills/HexRayTunnelStill.kt`

### `softsdforbs` — #266 Orbes SDF fusionnés

![Orbes SDF fusionnés](previews/softsdforbs.webp)

- **Enum:** `GenartEngineId.SoftSdfOrbs`
- **Theme:** `tunnels_raymarch` (Tunnels / raymarching)
- **Pack:** `material` (`GenartPackTopics`)
- **Look:** Cheap raymarched soft-min SDF orbs with soft lighting — flagship AGSL look with Canvas disc fallback.
- **Summary:** Soft-min SDF orb union with cheap raymarch lighting.
- **Source / inspiration:** IQ SDF primitives + smooth-min (public articles); original scene.
- **Author:** Arthur (original)
- **License:** Original (algorithm inspiration IQ)
- **Parameters & effect:**
  - **orbCount / smoothK:** How many spheres and how strongly they blend.
  - **maxSteps (quality):** Raymarch budget; Low≈20 High≈44.
  - **speed:** Orbital motion of centers.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 6.6/10.0/20.5 ms; 4K Low/Med/High: 20.9/35.7/60.3 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 5.0 ms @ 360px; still PNG 104.0 KB; ambient OLED PNG 30.7 KB; ambient lit-pixel 1.9%; seq mean frame 4.0 ms × 10; seq WebP 27.2 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/SoftSdfOrbsEngine.kt`, `stills/SoftSdfOrbsStill.kt`

### `spiralcorridor` — #267 Corridor spiralé

![Corridor spiralé](previews/spiralcorridor.webp)

- **Enum:** `GenartEngineId.SpiralCorridor`
- **Theme:** `tunnels_raymarch` (Tunnels / raymarching)
- **Pack:** `planets` (`GenartPackTopics`)
- **Look:** Wormhole / spiral corridor with spokes and depth rings fading into fog.
- **Summary:** Spiral corridor / wormhole wash with soft depth fog.
- **Source / inspiration:** Spiral tunnel demoscene motif; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **twist / fog:** Spiral tightness and distance haze.
  - **speed:** Travel along the corridor.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — short sample 10 frames; product faces may use longer WffBakeConfig loops (`WatchFaceCapability.FrameSequence`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 11.8/16.5/28.4 ms; 4K Low/Med/High: 27.7/44.7/72.1 ms. Cost tier **Moderate** → TV ceiling **Medium**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 8.0 ms @ 360px; still PNG 223.1 KB; ambient OLED PNG 79.9 KB; ambient lit-pixel 0.4%; seq mean frame 7.3 ms × 10; seq WebP 242.5 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/SpiralCorridorEngine.kt`, `stills/SpiralCorridorStill.kt`

### `polarstartessera` — #268 Tesselle étoile polaire

![Tesselle étoile polaire](previews/polarstartessera.webp)

- **Enum:** `GenartEngineId.PolarStarTessera`
- **Theme:** `geometric_tilings` (Geometric / tilings)
- **Pack:** `geometry` (`GenartPackTopics`)
- **Look:** Polar star tessellation with breathing stroke weight — kaleidoscopic but calm.
- **Summary:** Polar star tessellation with breathing stroke weight.
- **Source / inspiration:** Polar repetition / kaleidoscope math; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **segments (quality):** Star points / sectors.
  - **stroke:** Line weight of the star edges.
  - **speed:** Slow rotation / breath.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 7.8/11.6/21.2 ms; 4K Low/Med/High: 20.8/34.5/58.4 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 5.8 ms @ 360px; still PNG 124.6 KB; ambient OLED PNG 38.1 KB; ambient lit-pixel 0.0%; seq mean frame 4.4 ms × 10; seq WebP 90.0 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/PolarStarTesseraEngine.kt`, `stills/PolarStarTesseraStill.kt`

### `diamondpulselattice` — #269 Treillis diamant pulsé

![Treillis diamant pulsé](previews/diamondpulselattice.webp)

- **Enum:** `GenartEngineId.DiamondPulseLattice`
- **Theme:** `geometric_tilings` (Geometric / tilings)
- **Pack:** `geometry` (`GenartPackTopics`)
- **Look:** Isometric diamond lattice with a soft pulse propagating through cells.
- **Summary:** Diamond lattice with soft pulse propagation.
- **Source / inspiration:** Isometric lattice pattern; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **cellScale:** Lattice density.
  - **pulseSpeed (iPulse):** How fast the brightness wave travels.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 8.2/12.1/22.1 ms; 4K Low/Med/High: 21.5/36.2/60.7 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 6.0 ms @ 360px; still PNG 138.5 KB; ambient OLED PNG 41.5 KB; ambient lit-pixel 0.0%; seq mean frame 4.9 ms × 10; seq WebP 157.6 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/DiamondPulseLatticeEngine.kt`, `stills/DiamondPulseLatticeStill.kt`

### `circlepackripple` — #270 Cercles empilés ondulants

![Cercles empilés ondulants](previews/circlepackripple.webp)

- **Enum:** `GenartEngineId.CirclePackRipple`
- **Theme:** `geometric_tilings` (Geometric / tilings)
- **Pack:** `geometry` (`GenartPackTopics`)
- **Look:** Packed circles with per-cell ripple phase — soft bubble mosaic.
- **Summary:** Animated circle-pack cells with ripple phase offsets.
- **Source / inspiration:** Circle packing aesthetic; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **density (quality):** Grid density.
  - **ripple:** Amplitude of radius oscillation.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 8.2/12.1/21.6 ms; 4K Low/Med/High: 21.2/35.1/58.8 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 5.3 ms @ 360px; still PNG 122.9 KB; ambient OLED PNG 39.8 KB; ambient lit-pixel 0.0%; seq mean frame 4.5 ms × 10; seq WebP 103.0 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/CirclePackRippleEngine.kt`, `stills/CirclePackRippleStill.kt`

### `juliaambientwash` — #271 Lavis Julia ambient

![Lavis Julia ambient](previews/juliaambientwash.webp)

- **Enum:** `GenartEngineId.JuliaAmbientWash`
- **Theme:** `fractals` (Fractals (ambient))
- **Pack:** `abstract` (`GenartPackTopics`)
- **Look:** Low-iteration ambient Julia-set wash — soft escape-time colors, not a fractal explorer UI.
- **Summary:** Soft ambient Julia-set orbit wash (low iteration, palette-mapped).
- **Source / inspiration:** Julia set mathematics (public domain); original soft ambient mapping — not a Shadertoy port.
- **Author:** Arthur (original)
- **License:** Original / public-domain math
- **Parameters & effect:**
  - **iterations (quality):** Escape budget 16/28/40.
  - **cParam drift:** Slow orbit of the Julia constant via time.
  - **speed / palette:** Animation rate and escape color map.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still bake only (no short WebP loop) (`WatchFaceCapability.StillOnly`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 100.5/203.8/296.1 ms; 4K Low/Med/High: 279.0/487.1/854.4 ms. Cost tier **Heavy** → TV ceiling **Low**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 57.3 ms @ 360px; still PNG 140.8 KB; ambient OLED PNG 25.6 KB; ambient lit-pixel 0.0%; sequence: n/a (still only). Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/JuliaAmbientWashEngine.kt`, `stills/JuliaAmbientWashStill.kt`

### `apollonianglow` — #272 Lueur apollonienne

![Lueur apollonienne](previews/apollonianglow.webp)

- **Enum:** `GenartEngineId.ApollonianGlow`
- **Theme:** `fractals` (Fractals (ambient))
- **Pack:** `geometry` (`GenartPackTopics`)
- **Look:** Nested Apollonian-style circle inversions rendered as glowing ring structures.
- **Summary:** Soft Apollonian-gasket style circle inversions as ambient glow.
- **Source / inspiration:** Apollonian gasket (classic geometry); original soft glow render.
- **Author:** Arthur (original)
- **License:** Original / public-domain math
- **Parameters & effect:**
  - **depth (quality):** Recursion / inversion layers.
  - **glow:** Edge glow falloff.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still bake only (no short WebP loop) (`WatchFaceCapability.StillOnly`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 7.7/11.1/19.5 ms; 4K Low/Med/High: 18.6/30.6/51.9 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 4.9 ms @ 360px; still PNG 140.6 KB; ambient OLED PNG 50.2 KB; ambient lit-pixel 2.5%; sequence: n/a (still only). Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/ApollonianGlowEngine.kt`, `stills/ApollonianGlowStill.kt`

### `softorbitdust` — #273 Poussière en orbite

![Poussière en orbite](previews/softorbitdust.webp)

- **Enum:** `GenartEngineId.SoftOrbitDust`
- **Theme:** `particles` (Particles)
- **Pack:** `planets` (`GenartPackTopics`)
- **Look:** Soft dust motes on elliptical orbits with trail glow — planetary ambient.
- **Summary:** Soft dust particles on elliptical orbits with trail glow.
- **Source / inspiration:** Orbital particle systems; original Canvas/AGSL hybrid-friendly still.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **count (quality):** Particle count.
  - **orbitEccentricity (iEcc):** Ellipse flattening.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 6.5/10.3/18.0 ms; 4K Low/Med/High: 17.5/30.2/50.0 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 4.1 ms @ 360px; still PNG 109.4 KB; ambient OLED PNG 29.5 KB; ambient lit-pixel 0.0%; seq mean frame 3.9 ms × 10; seq WebP 28.3 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/SoftOrbitDustEngine.kt`, `stills/SoftOrbitDustStill.kt`

### `glowparticleswarm` — #274 Essaim de particules lumineuses

![Essaim de particules lumineuses](previews/glowparticleswarm.webp)

- **Enum:** `GenartEngineId.GlowParticleSwarm`
- **Theme:** `particles` (Particles)
- **Pack:** `light` (`GenartPackTopics`)
- **Look:** Gentle glowing particle swarm with a shared wind scalar — firefly-adjacent, not flocking AI.
- **Summary:** Gentle glowing particle swarm with shared wind scalar.
- **Source / inspiration:** Flocking / noise-driven particles; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **count / glowRadius:** Density and soft glow size.
  - **speed:** Drift + wind evolution.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 7.2/10.4/19.3 ms; 4K Low/Med/High: 18.5/31.3/52.4 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 4.7 ms @ 360px; still PNG 118.9 KB; ambient OLED PNG 29.8 KB; ambient lit-pixel 0.0%; seq mean frame 4.1 ms × 10; seq WebP 28.7 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/GlowParticleSwarmEngine.kt`, `stills/GlowParticleSwarmStill.kt`

### `ribbonaurorabands` — #275 Rubans d'aurore shader

![Rubans d'aurore shader](previews/ribbonaurorabands.webp)

- **Enum:** `GenartEngineId.RibbonAuroraBands`
- **Theme:** `light_aurora` (Light / aurora / nebula)
- **Pack:** `weather` (`GenartPackTopics`)
- **Look:** Vertical aurora ribbons via layered sine + fbm — AGSL bands for Weather pack.
- **Summary:** Vertical aurora ribbons via layered sine + noise (AGSL).
- **Source / inspiration:** Aurora ribbon techniques common in demoscene; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **bandCount / noiseOctaves:** Number of ribbons and noise detail.
  - **speed:** Horizontal undulation rate.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — short sample 10 frames; product faces may use longer WffBakeConfig loops (`WatchFaceCapability.FrameSequence`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 6.7/10.0/18.2 ms; 4K Low/Med/High: 17.8/30.5/50.6 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 4.7 ms @ 360px; still PNG 84.8 KB; ambient OLED PNG 23.4 KB; ambient lit-pixel 0.0%; seq mean frame 4.0 ms × 10; seq WebP 37.5 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/RibbonAuroraBandsEngine.kt`, `stills/RibbonAuroraBandsStill.kt`

### `softgodrays` — #276 Rayons volumétriques doux

![Rayons volumétriques doux](previews/softgodrays.webp)

- **Enum:** `GenartEngineId.SoftGodRays`
- **Theme:** `light_aurora` (Light / aurora / nebula)
- **Pack:** `light` (`GenartPackTopics`)
- **Look:** Soft volumetric god-rays from an off-center light disc — Light pack shafts.
- **Summary:** Soft volumetric god-rays from an off-center light disc.
- **Source / inspiration:** Radial god-ray / light-shaft approximation; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **rayCount / spread:** Spoke count and beam width.
  - **speed:** Slow sway of the light angle.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 6.6/10.0/18.1 ms; 4K Low/Med/High: 17.7/29.8/50.4 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 4.7 ms @ 360px; still PNG 117.4 KB; ambient OLED PNG 34.8 KB; ambient lit-pixel 0.0%; seq mean frame 3.9 ms × 10; seq WebP 54.6 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/SoftGodRaysEngine.kt`, `stills/SoftGodRaysStill.kt`

### `nebuladustveil` — #277 Voile de poussière nébuleuse

![Voile de poussière nébuleuse](previews/nebuladustveil.webp)

- **Enum:** `GenartEngineId.NebulaDustVeil`
- **Theme:** `light_aurora` (Light / aurora / nebula)
- **Pack:** `planets` (`GenartPackTopics`)
- **Look:** Layered nebula dust with parallax fbm — Planets / space ambient.
- **Summary:** Layered nebula dust veil with slow parallax noise.
- **Source / inspiration:** FBM nebula washes; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **layers / parallax:** Depth layers and relative scroll.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 17.5/26.5/48.8 ms; 4K Low/Med/High: 47.6/80.6/137.3 ms. Cost tier **Moderate** → TV ceiling **Medium**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 10.2 ms @ 360px; still PNG 159.1 KB; ambient OLED PNG 73.6 KB; ambient lit-pixel 0.0%; seq mean frame 9.0 ms × 10; seq WebP 17.8 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/NebulaDustVeilEngine.kt`, `stills/NebulaDustVeilStill.kt`

### `cellularbloom` — #278 Floraison cellulaire

![Floraison cellulaire](previews/cellularbloom.webp)

- **Enum:** `GenartEngineId.CellularBloom`
- **Theme:** `organic` (Organic / biological)
- **Pack:** `nature` (`GenartPackTopics`)
- **Look:** Worley cellular bloom — cells grow and fade like soft organic spores.
- **Summary:** Soft cellular/Worley bloom growing and fading.
- **Source / inspiration:** Worley cellular noise (Steven Worley, 1996 — algorithm); original visualization.
- **Author:** Arthur (original)
- **License:** Original (Worley algorithm is a published technique)
- **Parameters & effect:**
  - **cellScale / bloom:** Cell density and glow exponent.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 6.8/10.3/18.8 ms; 4K Low/Med/High: 18.4/31.0/52.9 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 5.3 ms @ 360px; still PNG 120.9 KB; ambient OLED PNG 35.3 KB; ambient lit-pixel 0.0%; seq mean frame 4.0 ms × 10; seq WebP 33.4 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/CellularBloomEngine.kt`, `stills/CellularBloomStill.kt`

### `branchingveinwash` — #279 Lavis de veines branchues

![Lavis de veines branchues](previews/branchingveinwash.webp)

- **Enum:** `GenartEngineId.BranchingVeinWash`
- **Theme:** `organic` (Organic / biological)
- **Pack:** `nature` (`GenartPackTopics`)
- **Look:** Branching vein-like noise field — organic ambient (not a Physarum sim).
- **Summary:** Branching vein-like noise field (ambient organic).
- **Source / inspiration:** Space colonization / vein aesthetics; original soft noise field (not a Physarum sim).
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **branchDensity / thickness:** Vein frequency and stroke width.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still bake only (no short WebP loop) (`WatchFaceCapability.StillOnly`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 6.2/9.5/17.1 ms; 4K Low/Med/High: 16.6/28.1/54.4 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 4.6 ms @ 360px; still PNG 95.9 KB; ambient OLED PNG 24.8 KB; ambient lit-pixel 0.0%; sequence: n/a (still only). Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/BranchingVeinWashEngine.kt`, `stills/BranchingVeinWashStill.kt`

### `softvhswash` — #280 Lavis VHS doux

![Lavis VHS doux](previews/softvhswash.webp)

- **Enum:** `GenartEngineId.SoftVhsWash`
- **Theme:** `retro_crt` (Retro / CRT / glitch)
- **Pack:** `vintage` (`GenartPackTopics`)
- **Look:** Gentle VHS chroma drift + soft scanlines — Auto/TV safe (no strobe).
- **Summary:** Gentle VHS chroma drift + soft scan — no strobe/flash (Auto/TV safe).
- **Source / inspiration:** VHS aesthetic (public domain look); original soft implementation.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **chromaDrift / scanOpacity:** RGB offset strength and scan intensity.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still bake only (no short WebP loop) (`WatchFaceCapability.StillOnly`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 16.9/27.4/50.9 ms; 4K Low/Med/High: 49.7/84.5/144.4 ms. Cost tier **Moderate** → TV ceiling **Medium**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 16.2 ms @ 360px; still PNG 158.0 KB; ambient OLED PNG 55.6 KB; ambient lit-pixel 0.0%; sequence: n/a (still only). Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/SoftVhsWashEngine.kt`, `stills/SoftVhsWashStill.kt`

### `phosphortrail` — #281 Traînées phosphore CRT

![Traînées phosphore CRT](previews/phosphortrail.webp)

- **Enum:** `GenartEngineId.PhosphorTrail`
- **Theme:** `retro_crt` (Retro / CRT / glitch)
- **Pack:** `vintage` (`GenartPackTopics`)
- **Look:** CRT phosphor decay trails on a dark green field — soft persistence curves.
- **Summary:** Phosphor decay trails on a dark CRT-like field.
- **Source / inspiration:** CRT phosphor persistence look; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **trailLength / glow:** How many fade segments and glow radius.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 7.1/10.7/19.8 ms; 4K Low/Med/High: 19.3/32.7/55.6 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 4.1 ms @ 360px; still PNG 87.1 KB; ambient OLED PNG 22.3 KB; ambient lit-pixel 0.0%; seq mean frame 4.1 ms × 10; seq WebP 29.7 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/PhosphorTrailEngine.kt`, `stills/PhosphorTrailStill.kt`

### `causticlattice` — #282 Treillis de caustiques

![Treillis de caustiques](previews/causticlattice.webp)

- **Enum:** `GenartEngineId.CausticLattice`
- **Theme:** `water_caustics` (Water / caustics)
- **Pack:** `water` (`GenartPackTopics`)
- **Look:** Pool-floor caustic lattice from summed directional sines.
- **Summary:** Animated caustic lattice via summed sines (pool-floor look).
- **Source / inspiration:** Classic water caustic approximation (sum-of-sines); original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **waveCount / scale:** Number of wave directions and spatial scale.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 8.6/12.6/22.7 ms; 4K Low/Med/High: 22.3/36.8/61.7 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 5.6 ms @ 360px; still PNG 119.6 KB; ambient OLED PNG 34.8 KB; ambient lit-pixel 0.0%; seq mean frame 4.7 ms × 10; seq WebP 67.5 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/CausticLatticeEngine.kt`, `stills/CausticLatticeStill.kt`

### `waveinterferencepool` — #283 Bassin d'interférences

![Bassin d'interférences](previews/waveinterferencepool.webp)

- **Enum:** `GenartEngineId.WaveInterferencePool`
- **Theme:** `water_caustics` (Water / caustics)
- **Pack:** `water` (`GenartPackTopics`)
- **Look:** Multi-source circular wave interference on a dark pool.
- **Summary:** Multi-source circular wave interference on a pool surface.
- **Source / inspiration:** Wave interference physics (public domain); original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters & effect:**
  - **sources / wavelength:** Emitter count and ring spacing.
- **Targets:**
  - Android TV live: yes (AGSL + fallback)
  - Wear WFF: yes — still + short WebP (10 frames @ 2 fps) (`WatchFaceCapability.StillPlusLightAnimation`)
  - Wear live AGSL/`RuntimeShader`: **no** (WFF is declarative; bake only)
  - Still bake (Auto / WFF): yes
- **TV performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderTvPerf`). Canvas still bake @ internal sizes — 1080p Low/Med/High: 8.2/12.2/22.2 ms; 4K Low/Med/High: 21.7/36.3/60.6 ms. Cost tier **Light** → TV ceiling **High**. Live AGSL FPS on TV box: **not measured**. See [tv-perf.md](tv-perf.md).
- **Performance (measured):** Robolectric NATIVE / SDK 34 / JVM (`./gradlew measureShaderWatchPerf`). Still bake 5.4 ms @ 360px; still PNG 154.8 KB; ambient OLED PNG 45.8 KB; ambient lit-pixel 0.0%; seq mean frame 4.5 ms × 10; seq WebP 137.1 KB; est. decoded 4.9 MB. Live Wear AGSL FPS: **not measured** (unsupported on WFF). TV live AGSL: API 33+ (not timed here). See [watch-perf.md](watch-perf.md).
- **Code:** `engines/WaveInterferencePoolEngine.kt`, `stills/WaveInterferencePoolStill.kt`

## Candidates / skipped (future work)

| Id | Status | Notes |
|----|--------|-------|
| `lygia-fbm-port` | **SKIPPED** | LYGIA library is Prosperity License (non-commercial). Do not port LYGIA source into Arthur. Reimplement algorithms from first principles instead (as DomainWarpFbm / CurlNoiseWash do). |
| `shadertoy-default-cc-by-nc-sa` | **SKIPPED** | Shadertoy default license is CC BY-NC-SA — incompatible with commercial Play distribution. Only use Shadertoy when the author explicitly set a permissive license, or reimplement from algorithm description with inspiration credit. |
| `openshaders-curated` | **CANDIDATE** | https://github.com/openshaders/openshaders — audit per-file licenses before porting. |
| `book-of-shaders` | **CANDIDATE** | The Book of Shaders examples (Patricio Gonzalez Vivo / Jen Lowe) — check per-example license; many teaching snippets are freely shareable but verify before shipping. |
| `iq-articles` | **CANDIDATE** | Further IQ article techniques (SDF ops, soft shadows, ambient occlusion) for future AGSL engines. |
| `radiant-shaders` | **CANDIDATE** | https://radiant-shaders.com/ — verify licenses before any direct port. |
| `shaders-com` | **CANDIDATE** | https://shaders.com/ — marketplace/community; license varies per asset. |
| `steamtinkerlaunch-list` | **CANDIDATE** | https://github.com/sonic2kk/steamtinkerlaunch/wiki/Shader-Repositories — pointer list for future audits. |

## Existing related engines (pre-wave)

Already in the catalog (not part of this wave) that use AGSL or shader-inspired looks:
`interferencewash`, `soapfilm`, `rayorbs`, physarum/reactions packs, `lwpplasma`,
`neongrid`, `vortextunnel`, CRT/PPSSPP family, paper noise family, etc. See `GenartRegistry`.
