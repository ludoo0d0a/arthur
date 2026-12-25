# Lavis Julia ambient

- **Genart ID** : `genart.juliaambientwash`
- **Numéro** : 271
- **Engine** : `JuliaAmbientWashEngine` (`GenartEngineId.JuliaAmbientWash`)
- **Theme** : `fractals`
- **Source / inspiration** : Julia set mathematics (public domain); original soft ambient mapping — not a Shadertoy port.
- **Author** : Arthur (original)
- **License** : Original / public-domain math

## Visuel

Soft ambient Julia-set orbit wash (low iteration, palette-mapped).

## Paramètres

- iterations (quality)
- cParam drift
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still only (`WatchFaceCapability.StillOnly`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `juliaambientwash`.
- Still bake: 57.3 ms @ 360px
- Still PNG: 140.8 KB · ambient OLED: 25.6 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 0 / not measured KB
