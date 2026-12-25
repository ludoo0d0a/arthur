# Orbes SDF fusionnés

- **Genart ID** : `genart.softsdforbs`
- **Numéro** : 266
- **Engine** : `SoftSdfOrbsEngine` (`GenartEngineId.SoftSdfOrbs`)
- **Theme** : `tunnels_raymarch`
- **Source / inspiration** : IQ SDF primitives + smooth-min (public articles); original scene.
- **Author** : Arthur (original)
- **License** : Original (algorithm inspiration IQ)

## Visuel

Soft-min SDF orb union with cheap raymarch lighting.

## Paramètres

- orbCount
- smoothK
- maxSteps (quality)
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `softsdforbs`.
- Still bake: 5.0 ms @ 360px
- Still PNG: 104.0 KB · ambient OLED: 30.7 KB
- Ambient lit-pixel: 1.9%
- Frames / WebP: 10 / 27.2 KB
