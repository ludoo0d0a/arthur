# Plasma palette cosinus

- **Genart ID** : `genart.cosineplasma`
- **Numéro** : 262
- **Engine** : `CosinePalettePlasmaEngine` (`GenartEngineId.CosinePalettePlasma`)
- **Theme** : `fluids_plasma`
- **Source / inspiration** : Cosine color palette (Inigo Quilez, publicly documented); plasma field original.
- **Author** : Arthur (original); palette formula credit IQ
- **License** : Original (IQ palette formula is widely shared/public)

## Visuel

Classic cosine-palette plasma field with soft vignette.

## Paramètres

- frequency
- palette a/b/c/d from colors
- speed
- brightness

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: frame sequence (`WatchFaceCapability.FrameSequence`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `cosineplasma`.
- Still bake: 94.1 ms @ 360px
- Still PNG: 146.3 KB · ambient OLED: 44.1 KB
- Ambient lit-pixel: 0.6%
- Frames / WebP: 10 / 19.5 KB
