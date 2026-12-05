---
name: watchface-animation
description: Use when writing, baking or reviewing animated watch face backgrounds (genart stills, WFF WebP loops, PartAnimatedImage) — motion must be slow and the loop seamless.
---

# Watch face animation rules

Watch face motion must be **slow, calm and endless**. It is ambient decoration behind a clock, not a demo.

## Rules

1. **Slow by default.** Nothing should read as "moving fast" at a glance. Target one full object
   revolution in ≥ 40 s, drifting lights/spots ≥ 12 s per cycle. If a user says "too fast", halve it
   again rather than nudging.
2. **`phase` is already radians.** `WatchFaceAnimation.Frame.phase` spans `0..2π` over one loop. Never do
   `phase * 2π` (that gave ~6 turns per loop in `LitLatticeStill`). Use `phase`, `phase * k` with integer
   `k`, or a fraction of it for slower motion.
3. **Seamless loop.** The first and last baked frame must match. Every term must be periodic over the
   loop: use whole multiples of `phase` (`cos(phase)`, `sin(2*phase)`), never `angle * 0.55`.
   For rotating symmetric geometry, rotate by one symmetry step per loop (e.g. 4-fold lattice →
   `phase / 4`). Verify with `WatchFaceLoopSeamTest`.
4. **Endless playback in WFF:** `<AnimationController play="ON_VISIBLE" repeat="TRUE" resumePlayBack="TRUE" />`,
   plus an AMBIENT variant that hides the animation and shows the still `genart_ambient_N`.
5. **Budget:** ≤ 15 fps (we bake 8 fps × 12 s loop, 360 px). Slow motion hides the low fps; do not raise
   fps to compensate for speed.
6. **Per-engine check after any change:** rebake the face
   (`scripts/watchfaces/watchface-regen-assets.sh --face <slug>`), review the loop video
   (`watchface_encode_loop_videos.sh`) and look for motion that is fast or pops at the seam.

## Where speed lives

- `watchfaces/watchface-core/.../WatchFaceAnimation.kt` — loop length and `phase`.
- `watchfaces/watchface-core/.../WffBakeConfig.kt` — fps / loop duration.
- `genart-engine/.../stills/<Engine>Still.kt` — per-engine use of `phase` (the place to slow things down).
