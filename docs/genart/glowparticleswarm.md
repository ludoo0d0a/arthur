# Essaim de particules lumineuses

- **Genart ID** : `genart.glowparticleswarm`
- **Numéro** : 274
- **Engine** : `GlowParticleSwarmEngine` (`GenartEngineId.GlowParticleSwarm`)
- **Theme** : `particles`
- **Source / inspiration** : Flocking / noise-driven particles; original.
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Gentle glowing particle swarm with shared wind scalar.

## Paramètres

- count (quality)
- glowRadius
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: still + light WFF animation (`WatchFaceCapability.StillPlusLightAnimation`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `glowparticleswarm`.
- Still bake: 4.7 ms @ 360px
- Still PNG: 118.9 KB · ambient OLED: 29.8 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 28.7 KB
