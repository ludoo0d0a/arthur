# Traînées phosphore CRT

- **Genart ID** : `genart.phosphortrail`
- **Numéro** : 281
- **Engine** : `PhosphorTrailEngine` (`GenartEngineId.PhosphorTrail`)
- **Theme** : `retro_crt`
- **Source / inspiration** : CRT phosphor persistence look; original.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Phosphor decay trails on a dark CRT-like field.

## Paramètres

- trailLength
- glow
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `phosphortrail`.
- Still bake: 4.1 ms @ 360px
- Still PNG: 87.1 KB · ambient OLED: 22.3 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 29.7 KB
