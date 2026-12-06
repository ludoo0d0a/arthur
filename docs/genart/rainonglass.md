# Pluie sur vitre

- **Genart ID** : `genart.rainonglass`
- **Numéro** : 69
- **Engine** : `RainOnGlassEngine` (`GenartEngineId.RainOnGlass`)
- **Source** : `genart-engine/src/main/kotlin/fr/geoking/arthur/genart/engines/`

## Visuel

Condensation droplets on glass over a softly blurred backdrop. Each composition rolls a rain intensity (light → heavy) that scales bead count, how often drops run, and how far the rivulets travel — calm, car-safe.

## Prompt musique (Google Flow)

```text
Create a seamless, loopable ambient music track (60 seconds, no fade-in or fade-out, so it can loop) that matches the visual scene "Pluie sur vitre": Condensation droplets on glass over a softly blurred backdrop. Each composition rolls a rain intensity (light → heavy) that scales bead count, how often drops run, and how far the rivulets travel — calm, car-safe. Mood: rainy, brooding, soft and hushed. Instruments: soft piano, distant rolling thunder textures, muted strings, gentle rain-like shimmer. Tempo around 56–72 BPM, no hard drums, no sudden dynamic spikes or sharp attacks, slow evolving textures, calm and relaxing, suitable as background music for a phone wallpaper or car display.
```

## Prompt MusicGen (local)

Prompt court de type « légende », utilisé par `scripts/genart-music/generate-music.sh` (MusicGen ignore les consignes et les négations).

```text
Relaxing melodic instrumental, soft felt piano melody with slow cello line and gentle vibraphone notes, warm deep bass, lush string pad, rainy, hushed mood, D minor, 64 bpm, rich layered arrangement, wide stereo, high quality studio recording
```

## Paramètres

- Durée : 60 s, boucle sans raccord (loop seamless)
- Tempo : 56–72 BPM
- Ambiance : rainy, brooding, soft and hushed
- Instruments : soft piano, distant rolling thunder textures, muted strings, gentle rain-like shimmer
- Contraintes : pas de batterie, pas d'attaque brusque, pas de flash sonore (cohérent avec le genart « car-safe »)

## Notes

- Générer le prompt dans Google Flow, puis vérifier la boucle (début/fin) avant de l'intégrer.
- Prompt généré automatiquement depuis la KDoc du moteur ; à affiner à l'écoute.
