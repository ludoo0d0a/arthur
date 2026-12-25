# Tunnel hexagonal

- **Genart ID** : `genart.hexraytunnel`
- **Numéro** : 265
- **Engine** : `HexRayTunnelEngine` (`GenartEngineId.HexRayTunnel`)
- **Theme** : `tunnels_raymarch`
- **Source / inspiration** : Classic demoscene tunnel; original AGSL (not a Shadertoy port).
- **Author** : Arthur (original)
- **License** : Original

## Visuel

Perspective hexagonal tunnel with soft neon edges (ambient-safe).

## Paramètres

- sides
- fog
- speed
- palette

## Targets

- TV live: yes (AGSL API 33+, Canvas fallback)
- Wear WFF: frame sequence (`WatchFaceCapability.FrameSequence`); live AGSL on Wear: no
- Still bake: yes

## Wear bake (measured)

See [`docs/shaders/watch-perf.md`](../shaders/watch-perf.md) row `hexraytunnel`.
- Still bake: 6.0 ms @ 360px
- Still PNG: 129.9 KB · ambient OLED: 41.4 KB
- Ambient lit-pixel: 0.0%
- Frames / WebP: 10 / 118.2 KB
