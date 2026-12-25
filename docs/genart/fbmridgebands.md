# Bandes de crêtes fbm

- **Genart ID** : `genart.fbmridgebands`
- **Numéro** : 261
- **Engine** : `FbmRidgeBandsEngine` (`GenartEngineId.FbmRidgeBands`)
- **Theme** : `noise_flow`
- **Source / inspiration** : Ridged multifractal noise (Musgrave-style); original AGSL.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Ridged fbm bands drifting gently — terrain-like abstract wash.

## Paramètres

- octaves
- ridgeSharpness
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `fbmridgebands`.
- Still bake: 5.9 ms @ 360px
- Still PNG: 91.7 KB · ambient OLED: 26.6 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 74.0 KB
