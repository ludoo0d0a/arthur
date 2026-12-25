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
- Watch face live/ambient: yes (watchSafe)
- Still bake: yes
