# Bruit fbm déformé

- **Genart ID** : `genart.domainwarpfbm`
- **Numéro** : 258
- **Engine** : `DomainWarpFbmEngine` (`GenartEngineId.DomainWarpFbm`)
- **Theme** : `noise_flow`
- **Source / inspiration** : Classic domain-warping technique popularized by Inigo Quilez (public articles); original AGSL reimplementation.
- **Author** : Arthur (original)
- **License** : Original (algorithm inspiration only)

## Visuel

Domain-warped fractional Brownian motion clouds with palette mixing.

## Paramètres

- octaves (quality)
- warpStrength
- speed
- palette colors
- brightness

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `domainwarpfbm`.
- Still bake: 10.6 ms @ 360px
- Still PNG: 152.9 KB · ambient OLED: 60.4 KB
- Ambient lit-pixel: 1.0%
- Frames / WebP: 10 / 31.0 KB
