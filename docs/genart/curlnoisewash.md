# Lavis bruit curl

- **Genart ID** : `genart.curlnoisewash`
- **Numéro** : 259
- **Engine** : `CurlNoiseWashEngine` (`GenartEngineId.CurlNoiseWash`)
- **Theme** : `noise_flow`
- **Source / inspiration** : Curl noise (Bridson / Stam-style); original ambient visualization.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Soft curl-noise derived flow field visualized as flowing ribbons.

## Paramètres

- density (quality)
- curlScale
- speed
- palette
- brightness

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `curlnoisewash`.
- Still bake: 16.2 ms @ 360px
- Still PNG: 129.5 KB · ambient OLED: 42.0 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 99.5 KB
