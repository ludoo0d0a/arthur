# Lavis VHS doux

- **Genart ID** : `genart.softvhswash`
- **Numéro** : 280
- **Engine** : `SoftVhsWashEngine` (`GenartEngineId.SoftVhsWash`)
- **Theme** : `retro_crt`
- **Source / inspiration** : VHS aesthetic (public domain look); original soft implementation.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Gentle VHS chroma drift + soft scan — no strobe/flash (Auto/TV safe).

## Paramètres

- chromaDrift
- scanOpacity
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still only (`WatchFaceCapability.StillOnly`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `softvhswash`.
- Still bake: 16.2 ms @ 360px
- Still PNG: 158.0 KB · ambient OLED: 55.6 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 0 / not measured KB
