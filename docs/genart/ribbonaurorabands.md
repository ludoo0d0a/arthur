# Rubans d'aurore shader

- **Genart ID** : `genart.ribbonaurorabands`
- **Numéro** : 275
- **Engine** : `RibbonAuroraBandsEngine` (`GenartEngineId.RibbonAuroraBands`)
- **Theme** : `light_aurora`
- **Source / inspiration** : Aurora ribbon techniques common in demoscene; original AGSL.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Vertical aurora ribbons via layered sine + noise (AGSL).

## Paramètres

- bandCount (quality)
- noiseOctaves
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: frame sequence (`WatchFaceCapability.FrameSequence`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `ribbonaurorabands`.
- Still bake: 4.7 ms @ 360px
- Still PNG: 84.8 KB · ambient OLED: 23.4 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 37.5 KB
