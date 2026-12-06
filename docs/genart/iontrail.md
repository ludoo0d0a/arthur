# Traînée d'ions

- **Genart ID** : `genart.iontrail`
- **Numéro** : 52
- **Engine** : `IonTrailEngine` (`GenartEngineId.IonTrail`)
- **Source** : `genart-engine/src/main/kotlin/fr/geoking/arthur/genart/engines/`

## Visuel

A lone probe drifting along a lazy S-curve above a StarFieldEngine backdrop, dragging an exponentially-fading analytic trail of cyan-white glow segments behind it.

## Prompt musique (Google Flow)

```text
Create a seamless, loopable ambient music track (60 seconds, no fade-in or fade-out, so it can loop) that matches the visual scene "Traînée d'ions": A lone probe drifting along a lazy S-curve above a StarFieldEngine backdrop, dragging an exponentially-fading analytic trail of cyan-white glow segments behind it. Mood: vast, cosmic, floating and contemplative. Instruments: evolving synth pads, glassy bell tones, deep sub drones, sparse celesta. Tempo around 50–64 BPM, no hard drums, no sudden dynamic spikes or sharp attacks, slow evolving textures, calm and relaxing, suitable as background music for a phone wallpaper or car display.
```

## Prompt MusicGen (local)

Prompt court de type « légende », utilisé par `scripts/genart-music/generate-music.sh` (MusicGen ignore les consignes et les négations).

```text
Relaxing melodic instrumental, slow celesta and glassy bell melody over soft analog synth chords, warm deep bass, lush string pad, spacious, cosmic, floating mood, E minor, 57 bpm, rich layered arrangement, wide stereo, high quality studio recording
```

## Paramètres

- Durée : 60 s, boucle sans raccord (loop seamless)
- Tempo : 50–64 BPM
- Ambiance : vast, cosmic, floating and contemplative
- Instruments : evolving synth pads, glassy bell tones, deep sub drones, sparse celesta
- Contraintes : pas de batterie, pas d'attaque brusque, pas de flash sonore (cohérent avec le genart « car-safe »)

## Notes

- Générer le prompt dans Google Flow, puis vérifier la boucle (début/fin) avant de l'intégrer.
- Prompt généré automatiquement depuis la KDoc du moteur ; à affiner à l'écoute.
