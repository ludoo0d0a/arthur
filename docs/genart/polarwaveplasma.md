# Plasma ondes polaires

- **Genart ID** : `genart.polarwaveplasma`
- **Numéro** : 264
- **Engine** : `PolarWavePlasmaEngine` (`GenartEngineId.PolarWavePlasma`)
- **Theme** : `fluids_plasma`
- **Source / inspiration** : Polar plasma demoscene classic; original AGSL.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Polar-coordinate plasma rings with slow breathing.

## Paramètres

- rings (quality)
- twist
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `polarwaveplasma`.
- Still bake: 6.9 ms @ 360px
- Still PNG: 151.2 KB · ambient OLED: 48.8 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 130.9 KB
