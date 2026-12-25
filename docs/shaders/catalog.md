# Shader / generative effects catalog

Searchable catalog of AGSL + Compose Canvas genart engines added for ambient TV,
Wear still/bake pipelines, and phone preview. Live path prefers `RuntimeShader`
(AGSL) on API 33+ with a Canvas grid fallback below that.

Canonical registration: `GenartRegistry` / `GenartSource` / `GenartPackTopics`.
Per-engine music/docs notes also live under [`docs/genart/`](../genart/).

See also: [How to add a shader engine](how-to-add.md).

## Summary (this wave)

- **New engines in this wave:** 26 (`#258`–`#283`)
- **Architecture:** AGSL `RuntimeShader` (API 33+) + Canvas fallback; still bakers for Auto/Wear
- **License policy:** no LYGIA source ports (Prosperity / non-commercial); no Shadertoy default CC BY-NC-SA ports; original reimplementations with inspiration credits
- **Also fixed:** `genart.seasonsummerwash` wired into `GenartSource` + Nature pack (engine already existed)

### Counts by theme

| Theme | Count | Ids |
|-------|------:|-----|
| Noise / flow fields | 4 | `domainwarpfbm`, `curlnoisewash`, `hextruchetflow`, `fbmridgebands` |
| Fluids / plasma | 3 | `cosineplasma`, `softmetaballs`, `polarwaveplasma` |
| Tunnels / raymarching | 3 | `hexraytunnel`, `softsdforbs`, `spiralcorridor` |
| Geometric / tilings | 3 | `polarstartessera`, `diamondpulselattice`, `circlepackripple` |
| Fractals (ambient) | 2 | `juliaambientwash`, `apollonianglow` |
| Particles | 2 | `softorbitdust`, `glowparticleswarm` |
| Light / aurora / nebula | 3 | `ribbonaurorabands`, `softgodrays`, `nebuladustveil` |
| Organic / biological | 2 | `cellularbloom`, `branchingveinwash` |
| Retro / CRT / glitch | 2 | `softvhswash`, `phosphortrail` |
| Water / caustics | 2 | `causticlattice`, `waveinterferencepool` |

## Engines

### `domainwarpfbm` — #258 Bruit fbm déformé

- **Enum:** `GenartEngineId.DomainWarpFbm`
- **Theme:** `noise_flow` (Noise / flow fields)
- **Pack:** `abstract`
- **Description:** Domain-warped fractional Brownian motion clouds with palette mixing.
- **Source / inspiration:** Classic domain-warping technique popularized by Inigo Quilez (public articles); original AGSL reimplementation.
- **Author:** Arthur (original)
- **License:** Original (algorithm inspiration only)
- **Parameters:** octaves (quality), warpStrength, speed, palette colors, brightness
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/DomainWarpFbmEngine.kt`, `stills/DomainWarpFbmStill.kt`

### `curlnoisewash` — #259 Lavis bruit curl

- **Enum:** `GenartEngineId.CurlNoiseWash`
- **Theme:** `noise_flow` (Noise / flow fields)
- **Pack:** `abstract`
- **Description:** Soft curl-noise derived flow field visualized as flowing ribbons.
- **Source / inspiration:** Curl noise (Bridson / Stam-style); original ambient visualization.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** density (quality), curlScale, speed, palette, brightness
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/CurlNoiseWashEngine.kt`, `stills/CurlNoiseWashStill.kt`

### `hextruchetflow` — #260 Truchet hexagonal animé

- **Enum:** `GenartEngineId.HexTruchetFlow`
- **Theme:** `noise_flow` (Noise / flow fields)
- **Pack:** `geometry`
- **Description:** Animated hexagonal Truchet arcs with slow palette cycling.
- **Source / inspiration:** Truchet tiling (classic public-domain pattern); hexagonal variant original.
- **Author:** Arthur (original)
- **License:** Original / public-domain pattern
- **Parameters:** cellScale (quality), stroke, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/HexTruchetFlowEngine.kt`, `stills/HexTruchetFlowStill.kt`

### `fbmridgebands` — #261 Bandes de crêtes fbm

- **Enum:** `GenartEngineId.FbmRidgeBands`
- **Theme:** `noise_flow` (Noise / flow fields)
- **Pack:** `abstract`
- **Description:** Ridged fbm bands drifting gently — terrain-like abstract wash.
- **Source / inspiration:** Ridged multifractal noise (Musgrave-style); original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** octaves, ridgeSharpness, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/FbmRidgeBandsEngine.kt`, `stills/FbmRidgeBandsStill.kt`

### `cosineplasma` — #262 Plasma palette cosinus

- **Enum:** `GenartEngineId.CosinePalettePlasma`
- **Theme:** `fluids_plasma` (Fluids / plasma)
- **Pack:** `abstract`
- **Description:** Classic cosine-palette plasma field with soft vignette.
- **Source / inspiration:** Cosine color palette (Inigo Quilez, publicly documented); plasma field original.
- **Author:** Arthur (original); palette formula credit IQ
- **License:** Original (IQ palette formula is widely shared/public)
- **Parameters:** frequency, palette a/b/c/d from colors, speed, brightness
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/CosinePalettePlasmaEngine.kt`, `stills/CosinePalettePlasmaStill.kt`

### `softmetaballs` — #263 Métaballes douces

- **Enum:** `GenartEngineId.SoftMetaballs`
- **Theme:** `fluids_plasma` (Fluids / plasma)
- **Pack:** `abstract`
- **Description:** Blended soft metaballs drifting in a dark field.
- **Source / inspiration:** Classic metaball implicit surfaces (Blinn); original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** ballCount (quality), blendK, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/SoftMetaballsEngine.kt`, `stills/SoftMetaballsStill.kt`

### `polarwaveplasma` — #264 Plasma ondes polaires

- **Enum:** `GenartEngineId.PolarWavePlasma`
- **Theme:** `fluids_plasma` (Fluids / plasma)
- **Pack:** `abstract`
- **Description:** Polar-coordinate plasma rings with slow breathing.
- **Source / inspiration:** Polar plasma demoscene classic; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** rings (quality), twist, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/PolarWavePlasmaEngine.kt`, `stills/PolarWavePlasmaStill.kt`

### `hexraytunnel` — #265 Tunnel hexagonal

- **Enum:** `GenartEngineId.HexRayTunnel`
- **Theme:** `tunnels_raymarch` (Tunnels / raymarching)
- **Pack:** `planets`
- **Description:** Perspective hexagonal tunnel with soft neon edges (ambient-safe).
- **Source / inspiration:** Classic demoscene tunnel; original AGSL (not a Shadertoy port).
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** sides, fog, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/HexRayTunnelEngine.kt`, `stills/HexRayTunnelStill.kt`

### `softsdforbs` — #266 Orbes SDF fusionnés

- **Enum:** `GenartEngineId.SoftSdfOrbs`
- **Theme:** `tunnels_raymarch` (Tunnels / raymarching)
- **Pack:** `material`
- **Description:** Soft-min SDF orb union with cheap raymarch lighting.
- **Source / inspiration:** IQ SDF primitives + smooth-min (public articles); original scene.
- **Author:** Arthur (original)
- **License:** Original (algorithm inspiration IQ)
- **Parameters:** orbCount, smoothK, maxSteps (quality), speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/SoftSdfOrbsEngine.kt`, `stills/SoftSdfOrbsStill.kt`

### `spiralcorridor` — #267 Corridor spiralé

- **Enum:** `GenartEngineId.SpiralCorridor`
- **Theme:** `tunnels_raymarch` (Tunnels / raymarching)
- **Pack:** `planets`
- **Description:** Spiral corridor / wormhole wash with soft depth fog.
- **Source / inspiration:** Spiral tunnel demoscene motif; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** twist, fog, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/SpiralCorridorEngine.kt`, `stills/SpiralCorridorStill.kt`

### `polarstartessera` — #268 Tesselle étoile polaire

- **Enum:** `GenartEngineId.PolarStarTessera`
- **Theme:** `geometric_tilings` (Geometric / tilings)
- **Pack:** `geometry`
- **Description:** Polar star tessellation with breathing stroke weight.
- **Source / inspiration:** Polar repetition / kaleidoscope math; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** segments (quality), stroke, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/PolarStarTesseraEngine.kt`, `stills/PolarStarTesseraStill.kt`

### `diamondpulselattice` — #269 Treillis diamant pulsé

- **Enum:** `GenartEngineId.DiamondPulseLattice`
- **Theme:** `geometric_tilings` (Geometric / tilings)
- **Pack:** `geometry`
- **Description:** Diamond lattice with soft pulse propagation.
- **Source / inspiration:** Isometric lattice pattern; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** cellScale, pulseSpeed, palette, brightness
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/DiamondPulseLatticeEngine.kt`, `stills/DiamondPulseLatticeStill.kt`

### `circlepackripple` — #270 Cercles empilés ondulants

- **Enum:** `GenartEngineId.CirclePackRipple`
- **Theme:** `geometric_tilings` (Geometric / tilings)
- **Pack:** `geometry`
- **Description:** Animated circle-pack cells with ripple phase offsets.
- **Source / inspiration:** Circle packing aesthetic; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** density (quality), ripple, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/CirclePackRippleEngine.kt`, `stills/CirclePackRippleStill.kt`

### `juliaambientwash` — #271 Lavis Julia ambient

- **Enum:** `GenartEngineId.JuliaAmbientWash`
- **Theme:** `fractals` (Fractals (ambient))
- **Pack:** `abstract`
- **Description:** Soft ambient Julia-set orbit wash (low iteration, palette-mapped).
- **Source / inspiration:** Julia set mathematics (public domain); original soft ambient mapping — not a Shadertoy port.
- **Author:** Arthur (original)
- **License:** Original / public-domain math
- **Parameters:** iterations (quality), cParam drift, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/JuliaAmbientWashEngine.kt`, `stills/JuliaAmbientWashStill.kt`

### `apollonianglow` — #272 Lueur apollonienne

- **Enum:** `GenartEngineId.ApollonianGlow`
- **Theme:** `fractals` (Fractals (ambient))
- **Pack:** `geometry`
- **Description:** Soft Apollonian-gasket style circle inversions as ambient glow.
- **Source / inspiration:** Apollonian gasket (classic geometry); original soft glow render.
- **Author:** Arthur (original)
- **License:** Original / public-domain math
- **Parameters:** depth (quality), glow, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/ApollonianGlowEngine.kt`, `stills/ApollonianGlowStill.kt`

### `softorbitdust` — #273 Poussière en orbite

- **Enum:** `GenartEngineId.SoftOrbitDust`
- **Theme:** `particles` (Particles)
- **Pack:** `planets`
- **Description:** Soft dust particles on elliptical orbits with trail glow.
- **Source / inspiration:** Orbital particle systems; original Canvas/AGSL hybrid-friendly still.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** count (quality), orbitEccentricity, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/SoftOrbitDustEngine.kt`, `stills/SoftOrbitDustStill.kt`

### `glowparticleswarm` — #274 Essaim de particules lumineuses

- **Enum:** `GenartEngineId.GlowParticleSwarm`
- **Theme:** `particles` (Particles)
- **Pack:** `light`
- **Description:** Gentle glowing particle swarm with shared wind scalar.
- **Source / inspiration:** Flocking / noise-driven particles; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** count (quality), glowRadius, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/GlowParticleSwarmEngine.kt`, `stills/GlowParticleSwarmStill.kt`

### `ribbonaurorabands` — #275 Rubans d'aurore shader

- **Enum:** `GenartEngineId.RibbonAuroraBands`
- **Theme:** `light_aurora` (Light / aurora / nebula)
- **Pack:** `weather`
- **Description:** Vertical aurora ribbons via layered sine + noise (AGSL).
- **Source / inspiration:** Aurora ribbon techniques common in demoscene; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** bandCount (quality), noiseOctaves, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/RibbonAuroraBandsEngine.kt`, `stills/RibbonAuroraBandsStill.kt`

### `softgodrays` — #276 Rayons volumétriques doux

- **Enum:** `GenartEngineId.SoftGodRays`
- **Theme:** `light_aurora` (Light / aurora / nebula)
- **Pack:** `light`
- **Description:** Soft volumetric god-rays from an off-center light disc.
- **Source / inspiration:** Radial god-ray / light-shaft approximation; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** rayCount (quality), spread, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/SoftGodRaysEngine.kt`, `stills/SoftGodRaysStill.kt`

### `nebuladustveil` — #277 Voile de poussière nébuleuse

- **Enum:** `GenartEngineId.NebulaDustVeil`
- **Theme:** `light_aurora` (Light / aurora / nebula)
- **Pack:** `planets`
- **Description:** Layered nebula dust veil with slow parallax noise.
- **Source / inspiration:** FBM nebula washes; original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** layers (quality), parallax, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/NebulaDustVeilEngine.kt`, `stills/NebulaDustVeilStill.kt`

### `cellularbloom` — #278 Floraison cellulaire

- **Enum:** `GenartEngineId.CellularBloom`
- **Theme:** `organic` (Organic / biological)
- **Pack:** `nature`
- **Description:** Soft cellular/Worley bloom growing and fading.
- **Source / inspiration:** Worley cellular noise (Steven Worley, 1996 — algorithm); original visualization.
- **Author:** Arthur (original)
- **License:** Original (Worley algorithm is a published technique)
- **Parameters:** cellScale, bloom, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/CellularBloomEngine.kt`, `stills/CellularBloomStill.kt`

### `branchingveinwash` — #279 Lavis de veines branchues

- **Enum:** `GenartEngineId.BranchingVeinWash`
- **Theme:** `organic` (Organic / biological)
- **Pack:** `nature`
- **Description:** Branching vein-like noise field (ambient organic).
- **Source / inspiration:** Space colonization / vein aesthetics; original soft noise field (not a Physarum sim).
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** branchDensity, thickness, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/BranchingVeinWashEngine.kt`, `stills/BranchingVeinWashStill.kt`

### `softvhswash` — #280 Lavis VHS doux

- **Enum:** `GenartEngineId.SoftVhsWash`
- **Theme:** `retro_crt` (Retro / CRT / glitch)
- **Pack:** `vintage`
- **Description:** Gentle VHS chroma drift + soft scan — no strobe/flash (Auto/TV safe).
- **Source / inspiration:** VHS aesthetic (public domain look); original soft implementation.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** chromaDrift, scanOpacity, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/SoftVhsWashEngine.kt`, `stills/SoftVhsWashStill.kt`

### `phosphortrail` — #281 Traînées phosphore CRT

- **Enum:** `GenartEngineId.PhosphorTrail`
- **Theme:** `retro_crt` (Retro / CRT / glitch)
- **Pack:** `vintage`
- **Description:** Phosphor decay trails on a dark CRT-like field.
- **Source / inspiration:** CRT phosphor persistence look; original.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** trailLength, glow, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/PhosphorTrailEngine.kt`, `stills/PhosphorTrailStill.kt`

### `causticlattice` — #282 Treillis de caustiques

- **Enum:** `GenartEngineId.CausticLattice`
- **Theme:** `water_caustics` (Water / caustics)
- **Pack:** `water`
- **Description:** Animated caustic lattice via summed sines (pool-floor look).
- **Source / inspiration:** Classic water caustic approximation (sum-of-sines); original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** waveCount (quality), scale, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
- **Code:** `engines/CausticLatticeEngine.kt`, `stills/CausticLatticeStill.kt`

### `waveinterferencepool` — #283 Bassin d'interférences

- **Enum:** `GenartEngineId.WaveInterferencePool`
- **Theme:** `water_caustics` (Water / caustics)
- **Pack:** `water`
- **Description:** Multi-source circular wave interference on a pool surface.
- **Source / inspiration:** Wave interference physics (public domain); original AGSL.
- **Author:** Arthur (original)
- **License:** Original
- **Parameters:** sources (quality), wavelength, speed, palette
- **Targets:** TV live ✅ · Watch face live/ambient ✅ · Still bake ✅
- **Performance:** quality scales uniforms (octaves/steps/counts); Canvas fallback uses a coarse grid; prefer Medium on mid-tier TV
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
