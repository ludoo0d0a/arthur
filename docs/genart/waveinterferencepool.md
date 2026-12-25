# Bassin d'interférences

- **Genart ID** : `genart.waveinterferencepool`
- **Numéro** : 283
- **Engine** : `WaveInterferencePoolEngine` (`GenartEngineId.WaveInterferencePool`)
- **Theme** : `water_caustics`
- **Source / inspiration** : Wave interference physics (public domain); original AGSL.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Multi-source circular wave interference on a pool surface.

## Paramètres

- sources (quality)
- wavelength
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `waveinterferencepool`.
- Still bake: 5.4 ms @ 360px
- Still PNG: 154.8 KB · ambient OLED: 45.8 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 137.1 KB
