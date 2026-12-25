# Floraison cellulaire

- **Genart ID** : `genart.cellularbloom`
- **Numéro** : 278
- **Engine** : `CellularBloomEngine` (`GenartEngineId.CellularBloom`)
- **Theme** : `organic`
- **Source / inspiration** : Worley cellular noise (Steven Worley, 1996 — algorithm); original visualization.
- **Author** : Arthur (original)
- **License** : Original (Worley algorithm is a published technique)

## Visuel

Soft cellular/Worley bloom growing and fading.

## Paramètres

- cellScale
- bloom
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `cellularbloom`.
- Still bake: 5.3 ms @ 360px
- Still PNG: 120.9 KB · ambient OLED: 35.3 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 33.4 KB
