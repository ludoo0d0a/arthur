# Tesselle étoile polaire

- **Genart ID** : `genart.polarstartessera`
- **Numéro** : 268
- **Engine** : `PolarStarTesseraEngine` (`GenartEngineId.PolarStarTessera`)
- **Theme** : `geometric_tilings`
- **Source / inspiration** : Polar repetition / kaleidoscope math; original.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Polar star tessellation with breathing stroke weight.

## Paramètres

- segments (quality)
- stroke
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `polarstartessera`.
- Still bake: 5.8 ms @ 360px
- Still PNG: 124.6 KB · ambient OLED: 38.1 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 90.0 KB
