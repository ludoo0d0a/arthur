# Voile de poussière nébuleuse

- **Genart ID** : `genart.nebuladustveil`
- **Numéro** : 277
- **Engine** : `NebulaDustVeilEngine` (`GenartEngineId.NebulaDustVeil`)
- **Theme** : `light_aurora`
- **Source / inspiration** : FBM nebula washes; original AGSL.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Layered nebula dust veil with slow parallax noise.

## Paramètres

- layers (quality)
- parallax
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `nebuladustveil`.
- Still bake: 10.2 ms @ 360px
- Still PNG: 159.1 KB · ambient OLED: 73.6 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 17.8 KB
