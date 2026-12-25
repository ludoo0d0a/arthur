## Measuring method

- **Host:** Robolectric `GraphicsMode.NATIVE`, SDK 34, JVM unit test
  (`:androidApp` / `ShaderWaveTvPerfTest`).
- **What is measured:** wall-clock `System.nanoTime` around
  `GenartStillRenderer.draw` (Canvas CPU still path / Auto-style bake).
- **Internal sizes:** for each display min-side (1080 = 1080p panel,
  2160 = 4K panel) and each [GenartQuality], bake at
  `GenartPerf.internalSizePx(displayMin, quality)` — the live TV
  buffer size before smooth upscale.
- **Samples:** 3 timed draws after one warmup per cell;
  report mean ms.
- **Palette:** generation=12 (vivid Neon Spectrum sample).
- **AGSL live / RuntimeShader FPS:** **not measured** on this JVM host
  (still bakers are Canvas). Device TV FPS: see “Real TV box” below.
- **Not measured:** Chromecast / Google TV box FPS, thermal throttling,
  dual-engine crossfade cost, pairing push latency.


## Adaptive quality (runtime)

Live TV path (`AmbientScreen` → `GenartEffectCanvas`):

- Per-engine **ceiling** from `ShaderWaveTvPresets` (table above).
- `GenartQualityGovernor` EMA of draw time vs 30/60 fps budget; lowers scale then quality with hysteresis; recovers slowly.
- Internal buffer via `GenartPerf.effectiveRenderScale`; upscale uses `CompositingStrategy.Offscreen` (GPU bilinear — smooth, not blocky).
- Ambient rotations crossfade generative artworks (~1400 ms) with the outgoing engine at Low.
- Control Plane setting **TV genart frame rate** (`RotationSettings.tvTargetFps`, default **30**).

## Classification (from 1080p Medium Canvas bake + 4K consideration)

| Id | 1080p Med bake ms | Cost tier | TV ceiling |
|----|------------------:|-----------|------------|
| `domainwarpfbm` | 25.7 | Moderate | Medium |
| `curlnoisewash` | 12.7 | Light | High |
| `hextruchetflow` | 11.9 | Light | High |
| `fbmridgebands` | 12.3 | Light | High |
| `cosineplasma` | 186.2 | Heavy | Low |
| `softmetaballs` | 11.7 | Light | High |
| `polarwaveplasma` | 10.8 | Light | High |
| `hexraytunnel` | 10.0 | Light | High |
| `softsdforbs` | 10.0 | Light | High |
| `spiralcorridor` | 16.5 | Moderate | Medium |
| `polarstartessera` | 11.6 | Light | High |
| `diamondpulselattice` | 12.1 | Light | High |
| `circlepackripple` | 12.1 | Light | High |
| `juliaambientwash` | 203.8 | Heavy | Low |
| `apollonianglow` | 11.1 | Light | High |
| `softorbitdust` | 10.3 | Light | High |
| `glowparticleswarm` | 10.4 | Light | High |
| `ribbonaurorabands` | 10.0 | Light | High |
| `softgodrays` | 10.0 | Light | High |
| `nebuladustveil` | 26.5 | Moderate | Medium |
| `cellularbloom` | 10.3 | Light | High |
| `branchingveinwash` | 9.5 | Light | High |
| `softvhswash` | 27.4 | Moderate | Medium |
| `phosphortrail` | 10.7 | Light | High |
| `causticlattice` | 12.6 | Light | High |
| `waveinterferencepool` | 12.2 | Light | High |

## Perf table (measured Canvas bake ms)

| Id | 1080 Low | 1080 Med | 1080 High | 4K Low | 4K Med | 4K High | AGSL live |
|----|---------:|---------:|----------:|-------:|-------:|--------:|----------|
| `domainwarpfbm` | 17.8 | 25.7 | 46.6 | 45.5 | 76.6 | 130.1 | not measured |
| `curlnoisewash` | 8.9 | 12.7 | 22.1 | 21.5 | 35.3 | 58.8 | not measured |
| `hextruchetflow` | 8.4 | 11.9 | 21.3 | 21.1 | 34.9 | 58.6 | not measured |
| `fbmridgebands` | 8.4 | 12.3 | 22.0 | 21.5 | 35.8 | 60.2 | not measured |
| `cosineplasma` | 125.2 | 186.2 | 350.0 | 351.5 | 594.2 | 1065.2 | not measured |
| `softmetaballs` | 7.7 | 11.7 | 21.5 | 20.9 | 35.6 | 61.3 | not measured |
| `polarwaveplasma` | 7.7 | 10.8 | 19.1 | 18.7 | 30.7 | 59.9 | not measured |
| `hexraytunnel` | 6.8 | 10.0 | 18.1 | 17.7 | 29.4 | 58.8 | not measured |
| `softsdforbs` | 6.6 | 10.0 | 20.5 | 20.9 | 35.7 | 60.3 | not measured |
| `spiralcorridor` | 11.8 | 16.5 | 28.4 | 27.7 | 44.7 | 72.1 | not measured |
| `polarstartessera` | 7.8 | 11.6 | 21.2 | 20.8 | 34.5 | 58.4 | not measured |
| `diamondpulselattice` | 8.2 | 12.1 | 22.1 | 21.5 | 36.2 | 60.7 | not measured |
| `circlepackripple` | 8.2 | 12.1 | 21.6 | 21.2 | 35.1 | 58.8 | not measured |
| `juliaambientwash` | 100.5 | 203.8 | 296.1 | 279.0 | 487.1 | 854.4 | not measured |
| `apollonianglow` | 7.7 | 11.1 | 19.5 | 18.6 | 30.6 | 51.9 | not measured |
| `softorbitdust` | 6.5 | 10.3 | 18.0 | 17.5 | 30.2 | 50.0 | not measured |
| `glowparticleswarm` | 7.2 | 10.4 | 19.3 | 18.5 | 31.3 | 52.4 | not measured |
| `ribbonaurorabands` | 6.7 | 10.0 | 18.2 | 17.8 | 30.5 | 50.6 | not measured |
| `softgodrays` | 6.6 | 10.0 | 18.1 | 17.7 | 29.8 | 50.4 | not measured |
| `nebuladustveil` | 17.5 | 26.5 | 48.8 | 47.6 | 80.6 | 137.3 | not measured |
| `cellularbloom` | 6.8 | 10.3 | 18.8 | 18.4 | 31.0 | 52.9 | not measured |
| `branchingveinwash` | 6.2 | 9.5 | 17.1 | 16.6 | 28.1 | 54.4 | not measured |
| `softvhswash` | 16.9 | 27.4 | 50.9 | 49.7 | 84.5 | 144.4 | not measured |
| `phosphortrail` | 7.1 | 10.7 | 19.8 | 19.3 | 32.7 | 55.6 | not measured |
| `causticlattice` | 8.6 | 12.6 | 22.7 | 22.3 | 36.8 | 61.7 | not measured |
| `waveinterferencepool` | 8.2 | 12.2 | 22.2 | 21.7 | 36.3 | 60.6 | not measured |

## Real TV box (fill the gaps)

Live AGSL FPS on a Chromecast with Google TV (or similar) is **not
measured** in this harness. To capture it via adb:

```bash
# 1. Install a fullDebug APK on the TV
./gradlew :androidApp:installFullDebug
adb connect <tv-ip>

# 2. Start ambient with a genart rotation (Dream or AmbientActivity)
adb shell am start -n fr.geoking.arthur/.tv.AmbientActivity

# 3. Or use the helper script:
./scripts/gen-shaders/measure-tv-device-fps.sh
# (wraps dumpsys gfxinfo reset → wait → dump)

# 4. Optional systrace / Perfetto for GPU time
```

Record p50/p95 frame ms at 1080p and 4K, per quality preset and
target FPS (30/60), then paste into this doc and catalog entries.

Raw TSV: `tv-perf.tsv`

SDK_INT on host: 34
