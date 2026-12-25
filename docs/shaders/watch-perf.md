## Measuring method

- **Host:** Robolectric `GraphicsMode.NATIVE`, SDK 34, JVM unit test
  (`:watchfaces:watchface-core` / `ShaderWaveWatchPerfTest`).
- **Not measured:** live AGSL/`RuntimeShader` FPS on Wear (WFF cannot run
  custom shaders — motion is baked WebP/PNG only).
- **Resolution:** 360×360 px (WFF dial bake size).
- **Interactive still:** one `GenartWatchFacePreviewBaker.bakeWffInteractiveFrame`
  at progress 0.15, generation=12 (vivid palette sample).
- **Ambient OLED still:** `bakeWffAmbientOled` with Night Ambient generation
  (21) + dim alpha
  200.
- **Lit-pixel %:** share of pixels with Rec.601 luma >
  16/255 on the ambient bitmap.
- **Sequence:** 10 frames evenly spaced on [0,1) for capabilities
  that bake animation; still-only → no sequence.
- **WebP:** ffmpeg `libwebp_anim` when available (quality 72); else
  `sequenceWebpKb=not measured`.
- **Bake time:** wall-clock `System.nanoTime` around still CPU bake
  (per-frame mean for sequences), after a one-shot JIT/Robolectric warmup.
- **Est. memory:** uncompressed ARGB_8888 ≈ size² × 4 × frameCount bytes
  for a decoded sequence (upper bound; Wear decoder may differ).

## Classification counts

- **still only:** 4
- **still + light WFF animation:** 18
- **frame sequence:** 4
- **not suitable:** 0

## Perf table (measured)

| Id | Capability | Still bake ms | Mean frame ms | Still KB | Ambient KB | Seq WebP KB | Frames | Ambient lit % | Est. decoded MB |
|----|------------|--------------:|--------------:|---------:|-----------:|----------:|-------:|--------------:|----------------:|
| `domainwarpfbm` | still + light WFF animation | 10.6 | 9.3 | 152.9 | 60.4 | 31.0 | 10 | 1.0 | 4.9 |
| `curlnoisewash` | still + light WFF animation | 16.2 | 5.1 | 129.5 | 42.0 | 99.5 | 10 | 0.0 | 4.9 |
| `hextruchetflow` | still + light WFF animation | 9.8 | 4.9 | 120.2 | 37.6 | 89.1 | 10 | 0.0 | 4.9 |
| `fbmridgebands` | still + light WFF animation | 5.9 | 4.7 | 91.7 | 26.6 | 74.0 | 10 | 0.0 | 4.9 |
| `cosineplasma` | frame sequence | 94.1 | 32.4 | 146.3 | 44.1 | 19.5 | 10 | 0.6 | 4.9 |
| `softmetaballs` | still + light WFF animation | 6.6 | 4.3 | 113.5 | 36.2 | 27.0 | 10 | 1.2 | 4.9 |
| `polarwaveplasma` | still + light WFF animation | 6.9 | 4.9 | 151.2 | 48.8 | 130.9 | 10 | 0.0 | 4.9 |
| `hexraytunnel` | frame sequence | 6.0 | 4.3 | 129.9 | 41.4 | 118.2 | 10 | 0.0 | 4.9 |
| `softsdforbs` | still + light WFF animation | 5.0 | 4.0 | 104.0 | 30.7 | 27.2 | 10 | 1.9 | 4.9 |
| `spiralcorridor` | frame sequence | 8.0 | 7.3 | 223.1 | 79.9 | 242.5 | 10 | 0.4 | 4.9 |
| `polarstartessera` | still + light WFF animation | 5.8 | 4.4 | 124.6 | 38.1 | 90.0 | 10 | 0.0 | 4.9 |
| `diamondpulselattice` | still + light WFF animation | 6.0 | 4.9 | 138.5 | 41.5 | 157.6 | 10 | 0.0 | 4.9 |
| `circlepackripple` | still + light WFF animation | 5.3 | 4.5 | 122.9 | 39.8 | 103.0 | 10 | 0.0 | 4.9 |
| `juliaambientwash` | still only | 57.3 | not measured | 140.8 | 25.6 | not measured | 0 | 0.0 | not measured |
| `apollonianglow` | still only | 4.9 | not measured | 140.6 | 50.2 | not measured | 0 | 2.5 | not measured |
| `softorbitdust` | still + light WFF animation | 4.1 | 3.9 | 109.4 | 29.5 | 28.3 | 10 | 0.0 | 4.9 |
| `glowparticleswarm` | still + light WFF animation | 4.7 | 4.1 | 118.9 | 29.8 | 28.7 | 10 | 0.0 | 4.9 |
| `ribbonaurorabands` | frame sequence | 4.7 | 4.0 | 84.8 | 23.4 | 37.5 | 10 | 0.0 | 4.9 |
| `softgodrays` | still + light WFF animation | 4.7 | 3.9 | 117.4 | 34.8 | 54.6 | 10 | 0.0 | 4.9 |
| `nebuladustveil` | still + light WFF animation | 10.2 | 9.0 | 159.1 | 73.6 | 17.8 | 10 | 0.0 | 4.9 |
| `cellularbloom` | still + light WFF animation | 5.3 | 4.0 | 120.9 | 35.3 | 33.4 | 10 | 0.0 | 4.9 |
| `branchingveinwash` | still only | 4.6 | not measured | 95.9 | 24.8 | not measured | 0 | 0.0 | not measured |
| `softvhswash` | still only | 16.2 | not measured | 158.0 | 55.6 | not measured | 0 | 0.0 | not measured |
| `phosphortrail` | still + light WFF animation | 4.1 | 4.1 | 87.1 | 22.3 | 29.7 | 10 | 0.0 | 4.9 |
| `causticlattice` | still + light WFF animation | 5.6 | 4.7 | 119.6 | 34.8 | 67.5 | 10 | 0.0 | 4.9 |
| `waveinterferencepool` | still + light WFF animation | 5.4 | 4.5 | 154.8 | 45.8 | 137.1 | 10 | 0.0 | 4.9 |

Raw TSV: `watch-perf.tsv`
