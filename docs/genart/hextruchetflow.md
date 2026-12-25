# Truchet hexagonal animé

- **Genart ID** : `genart.hextruchetflow`
- **Numéro** : 260
- **Engine** : `HexTruchetFlowEngine` (`GenartEngineId.HexTruchetFlow`)
- **Theme** : `noise_flow`
- **Source / inspiration** : Truchet tiling (classic public-domain pattern); hexagonal variant original.
- **Author** : Arthur (original)
- **License** : Original / public-domain pattern

## Visuel

Animated hexagonal Truchet arcs with slow palette cycling.

## Paramètres

- cellScale (quality)
- stroke
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `hextruchetflow`.
- Still bake: 9.8 ms @ 360px
- Still PNG: 120.2 KB · ambient OLED: 37.6 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 89.1 KB
