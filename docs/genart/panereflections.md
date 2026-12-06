# Reflets de vitre

- **Genart ID** : `genart.panereflections`
- **Numéro** : 114
- **Engine** : `PaneReflectionsEngine` (`GenartEngineId.PaneReflections`)
- **Source** : `genart-engine/src/main/kotlin/fr/geoking/arthur/genart/engines/`

## Visuel

Soft reflections drifting across a vertical glass pane — blurred city/light blobs behind the glass, specular streaks and glints sliding slowly on the surface.

## Prompt musique (Google Flow)

```text
Create a seamless, loopable ambient music track (60 seconds, no fade-in or fade-out, so it can loop) that matches the visual scene "Reflets de vitre": Soft reflections drifting across a vertical glass pane — blurred city/light blobs behind the glass, specular streaks and glints sliding slowly on the surface. Mood: intimate, domestic, gentle and cozy. Instruments: felt piano, music-box melody, soft nylon guitar, muted vibraphone, light room tone. Tempo around 60–70 BPM, no hard drums, no sudden dynamic spikes or sharp attacks, slow evolving textures, calm and relaxing, suitable as background music for a phone wallpaper or car display.
```

## Prompt MusicGen (local)

Prompt court de type « légende », utilisé par `scripts/genart-music/generate-music.sh` (MusicGen ignore les consignes et les négations).

```text
Relaxing melodic instrumental, felt piano melody with music box and muted vibraphone, warm deep bass, lush string pad, intimate, gentle, cozy mood, C major, 65 bpm, rich layered arrangement, wide stereo, high quality studio recording
```

## Paramètres

- Durée : 60 s, boucle sans raccord (loop seamless)
- Tempo : 60–70 BPM
- Ambiance : intimate, domestic, gentle and cozy
- Instruments : felt piano, music-box melody, soft nylon guitar, muted vibraphone, light room tone
- Contraintes : pas de batterie, pas d'attaque brusque, pas de flash sonore (cohérent avec le genart « car-safe »)

## Notes

- Générer le prompt dans Google Flow, puis vérifier la boucle (début/fin) avant de l'intégrer.
- Prompt généré automatiquement depuis la KDoc du moteur ; à affiner à l'écoute.
