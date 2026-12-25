# Métaballes douces

- **Genart ID** : `genart.softmetaballs`
- **Numéro** : 263
- **Engine** : `SoftMetaballsEngine` (`GenartEngineId.SoftMetaballs`)
- **Theme** : `fluids_plasma`
- **Source / inspiration** : Classic metaball implicit surfaces (Blinn); original AGSL.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Blended soft metaballs drifting in a dark field.

## Paramètres

- ballCount (quality)
- blendK
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `softmetaballs`.
- Still bake: 6.6 ms @ 360px
- Still PNG: 113.5 KB · ambient OLED: 36.2 KB
- Ambient lit-pixel: 1.2%
- Frames / WebP: 10 / 27.0 KB
