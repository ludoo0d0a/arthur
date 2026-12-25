# Poussière en orbite

- **Genart ID** : `genart.softorbitdust`
- **Numéro** : 273
- **Engine** : `SoftOrbitDustEngine` (`GenartEngineId.SoftOrbitDust`)
- **Theme** : `particles`
- **Source / inspiration** : Orbital particle systems; original Canvas/AGSL hybrid-friendly still.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Soft dust particles on elliptical orbits with trail glow.

## Paramètres

- count (quality)
- orbitEccentricity
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `softorbitdust`.
- Still bake: 4.1 ms @ 360px
- Still PNG: 109.4 KB · ambient OLED: 29.5 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 28.3 KB
