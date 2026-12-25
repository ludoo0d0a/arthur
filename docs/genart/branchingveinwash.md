# Lavis de veines branchues

- **Genart ID** : `genart.branchingveinwash`
- **Numéro** : 279
- **Engine** : `BranchingVeinWashEngine` (`GenartEngineId.BranchingVeinWash`)
- **Theme** : `organic`
- **Source / inspiration** : Space colonization / vein aesthetics; original soft noise field (not a Physarum sim).
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Branching vein-like noise field (ambient organic).

## Paramètres

- branchDensity
- thickness
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still only (`WatchFaceCapability.StillOnly`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `branchingveinwash`.
- Still bake: 4.6 ms @ 360px
- Still PNG: 95.9 KB · ambient OLED: 24.8 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 0 / not measured KB
