# Cercles empilés ondulants

- **Genart ID** : `genart.circlepackripple`
- **Numéro** : 270
- **Engine** : `CirclePackRippleEngine` (`GenartEngineId.CirclePackRipple`)
- **Theme** : `geometric_tilings`
- **Source / inspiration** : Circle packing aesthetic; original AGSL.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Animated circle-pack cells with ripple phase offsets.

## Paramètres

- density (quality)
- ripple
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `circlepackripple`.
- Still bake: 5.3 ms @ 360px
- Still PNG: 122.9 KB · ambient OLED: 39.8 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 103.0 KB
