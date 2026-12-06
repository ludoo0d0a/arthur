# Lueur d'âtre

- **Genart ID** : `genart.hearthglow`
- **Numéro** : 174
- **Engine** : `HearthGlowEngine` (`GenartEngineId.HearthGlow`)
- **Source** : `genart-engine/src/main/kotlin/fr/geoking/arthur/genart/engines/`

## Visuel

Soft Ambient Hearth Glow — seamless loop via loopedFbm. Deep rustic darkness with a warm glowing hearth/fireplace cavity at the base, softly pulsing ember beds with shifting heat gradients, subtle upward drifting embers/sparks, and warm firelight wash on nearby floor/hearth bricks.

## Prompt musique (Google Flow)

```text
Create a seamless, loopable ambient music track (60 seconds, no fade-in or fade-out, so it can loop) that matches the visual scene "Lueur d'âtre": Soft Ambient Hearth Glow — seamless loop via loopedFbm. Deep rustic darkness with a warm glowing hearth/fireplace cavity at the base, softly pulsing ember beds with shifting heat gradients, subtle upward drifting embers/sparks, and warm firelight wash on nearby floor/hearth bricks. Mood: fluid, flowing, weightless and serene. Instruments: glass harmonica, soft marimba, warm pads, slow harp arpeggios, gentle water-like textures. Tempo around 58–70 BPM, no hard drums, no sudden dynamic spikes or sharp attacks, slow evolving textures, calm and relaxing, suitable as background music for a phone wallpaper or car display.
```

## Prompt MusicGen (local)

Prompt court de type « légende », utilisé par `scripts/genart-music/generate-music.sh` (MusicGen ignore les consignes et les négations).

```text
Relaxing melodic instrumental, gentle piano melody with harp arpeggios and soft marimba notes, warm deep bass, lush string pad, dreamy, flowing, underwater mood, F sharp major pentatonic, 64 bpm, rich layered arrangement, wide stereo, high quality studio recording
```

## Paramètres

- Durée : 60 s, boucle sans raccord (loop seamless)
- Tempo : 58–70 BPM
- Ambiance : fluid, flowing, weightless and serene
- Instruments : glass harmonica, soft marimba, warm pads, slow harp arpeggios, gentle water-like textures
- Contraintes : pas de batterie, pas d'attaque brusque, pas de flash sonore (cohérent avec le genart « car-safe »)

## Notes

- Générer le prompt dans Google Flow, puis vérifier la boucle (début/fin) avant de l'intégrer.
- Prompt généré automatiquement depuis la KDoc du moteur ; à affiner à l'écoute.
