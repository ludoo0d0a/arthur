# Treillis diamant pulsé

- **Genart ID** : `genart.diamondpulselattice`
- **Numéro** : 269
- **Engine** : `DiamondPulseLatticeEngine` (`GenartEngineId.DiamondPulseLattice`)
- **Theme** : `geometric_tilings`
- **Source / inspiration** : Isometric lattice pattern; original.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Diamond lattice with soft pulse propagation.

## Paramètres

- cellScale
- pulseSpeed
- palette
- brightness

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `diamondpulselattice`.
- Still bake: 6.0 ms @ 360px
- Still PNG: 138.5 KB · ambient OLED: 41.5 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 157.6 KB
