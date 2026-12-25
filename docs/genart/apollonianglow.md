# Lueur apollonienne

- **Genart ID** : `genart.apollonianglow`
- **Numéro** : 272
- **Engine** : `ApollonianGlowEngine` (`GenartEngineId.ApollonianGlow`)
- **Theme** : `fractals`
- **Source / inspiration** : Apollonian gasket (classic geometry); original soft glow render.
- **Author** : Arthur (original)
- **License** : Original / public-domain math

## Visuel

Soft Apollonian-gasket style circle inversions as ambient glow.

## Paramètres

- depth (quality)
- glow
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still only (`WatchFaceCapability.StillOnly`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `apollonianglow`.
- Still bake: 4.9 ms @ 360px
- Still PNG: 140.6 KB · ambient OLED: 50.2 KB
- Ambient lit-pixel: 2.5%
- Frames / WebP: 0 / not measured KB
