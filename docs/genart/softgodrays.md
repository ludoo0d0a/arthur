# Rayons volumétriques doux

- **Genart ID** : `genart.softgodrays`
- **Numéro** : 276
- **Engine** : `SoftGodRaysEngine` (`GenartEngineId.SoftGodRays`)
- **Theme** : `light_aurora`
- **Source / inspiration** : Radial god-ray / light-shaft approximation; original.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Soft volumetric god-rays from an off-center light disc.

## Paramètres

- rayCount (quality)
- spread
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `softgodrays`.
- Still bake: 4.7 ms @ 360px
- Still PNG: 117.4 KB · ambient OLED: 34.8 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 54.6 KB
