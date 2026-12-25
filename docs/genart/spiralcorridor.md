# Corridor spiralé

- **Genart ID** : `genart.spiralcorridor`
- **Numéro** : 267
- **Engine** : `SpiralCorridorEngine` (`GenartEngineId.SpiralCorridor`)
- **Theme** : `tunnels_raymarch`
- **Source / inspiration** : Spiral tunnel demoscene motif; original AGSL.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Spiral corridor / wormhole wash with soft depth fog.

## Paramètres

- twist
- fog
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: frame sequence (`WatchFaceCapability.FrameSequence`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `spiralcorridor`.
- Still bake: 8.0 ms @ 360px
- Still PNG: 223.1 KB · ambient OLED: 79.9 KB
- Ambient lit-pixel: 0.4%
- Frames / WebP: 10 / 242.5 KB
