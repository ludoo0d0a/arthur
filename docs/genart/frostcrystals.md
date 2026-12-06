# Premiers cristaux de givre

- **Genart ID** : `genart.frostcrystals`
- **Numéro** : 51
- **Engine** : `FrostCrystalsEngine` (`GenartEngineId.FrostCrystals`)
- **Source** : `genart-engine/src/main/kotlin/fr/geoking/arthur/genart/engines/`

## Visuel

Pale sparkle glyphs scattered across the frame, each fading in, holding, then fading out on its own slow cycle, like frost forming and receding across a window.

## Prompt musique (Google Flow)

```text
Create a seamless, loopable ambient music track (60 seconds, no fade-in or fade-out, so it can loop) that matches the visual scene "Premiers cristaux de givre": Pale sparkle glyphs scattered across the frame, each fading in, holding, then fading out on its own slow cycle, like frost forming and receding across a window. Mood: calm, misty, meditative and very slow. Instruments: warm drone pads, soft ambient piano notes far apart, airy flute, long reverb tails. Tempo around 48–60 BPM, no hard drums, no sudden dynamic spikes or sharp attacks, slow evolving textures, calm and relaxing, suitable as background music for a phone wallpaper or car display.
```

## Prompt MusicGen (local)

Prompt court de type « légende », utilisé par `scripts/genart-music/generate-music.sh` (MusicGen ignore les consignes et les négations).

```text
Relaxing melodic instrumental, sparse piano melody with airy flute phrases and soft harp, warm deep bass, lush string pad, calm, meditative, misty mood, A major pentatonic, 54 bpm, rich layered arrangement, wide stereo, high quality studio recording
```

## Paramètres

- Durée : 60 s, boucle sans raccord (loop seamless)
- Tempo : 48–60 BPM
- Ambiance : calm, misty, meditative and very slow
- Instruments : warm drone pads, soft ambient piano notes far apart, airy flute, long reverb tails
- Contraintes : pas de batterie, pas d'attaque brusque, pas de flash sonore (cohérent avec le genart « car-safe »)

## Notes

- Générer le prompt dans Google Flow, puis vérifier la boucle (début/fin) avant de l'intégrer.
- Prompt généré automatiquement depuis la KDoc du moteur ; à affiner à l'écoute.
