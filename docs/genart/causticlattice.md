# Treillis de caustiques

- **Genart ID** : `genart.causticlattice`
- **Numéro** : 282
- **Engine** : `CausticLatticeEngine` (`GenartEngineId.CausticLattice`)
- **Theme** : `water_caustics`
- **Source / inspiration** : Classic water caustic approximation (sum-of-sines); original AGSL.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Animated caustic lattice via summed sines (pool-floor look).

## Paramètres

- waveCount (quality)
- scale
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `causticlattice`.
- Still bake: 5.6 ms @ 360px
- Still PNG: 119.6 KB · ambient OLED: 34.8 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 67.5 KB
