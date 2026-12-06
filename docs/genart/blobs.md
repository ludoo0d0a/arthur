# Blobs morphing

- **Genart ID** : `genart.blobs`
- **Numéro** : 31
- **Engine** : `MorphingBlobsEngine` (`GenartEngineId.MorphingBlobs`)
- **Source** : `genart-engine/src/main/kotlin/fr/geoking/arthur/genart/engines/`

## Visuel

Soft overlapping blobs / capsules with paper-cut shadows — lava-lamp picture feel. Per-blob seeds randomize shape kind (round vs capsule), aspect, rotation, palette pick.

## Prompt musique (Google Flow)

```text
Create a seamless, loopable ambient music track (60 seconds, no fade-in or fade-out, so it can loop) that matches the visual scene "Blobs morphing": Soft overlapping blobs / capsules with paper-cut shadows — lava-lamp picture feel. Per-blob seeds randomize shape kind (round vs capsule), aspect, rotation, palette pick. Mood: warm, glowing, cozy and comforting. Instruments: acoustic guitar harmonics, warm analog pads, soft kalimba, gentle crackle texture. Tempo around 60–76 BPM, no hard drums, no sudden dynamic spikes or sharp attacks, slow evolving textures, calm and relaxing, suitable as background music for a phone wallpaper or car display.
```

## Prompt MusicGen (local)

Prompt court de type « légende », utilisé par `scripts/genart-music/generate-music.sh` (MusicGen ignore les consignes et les négations).

```text
Relaxing melodic instrumental, fingerpicked acoustic guitar melody with kalimba and soft Rhodes chords, warm deep bass, lush string pad, warm, cozy, glowing mood, G major, 68 bpm, rich layered arrangement, wide stereo, high quality studio recording
```

## Paramètres

- Durée : 60 s, boucle sans raccord (loop seamless)
- Tempo : 60–76 BPM
- Ambiance : warm, glowing, cozy and comforting
- Instruments : acoustic guitar harmonics, warm analog pads, soft kalimba, gentle crackle texture
- Contraintes : pas de batterie, pas d'attaque brusque, pas de flash sonore (cohérent avec le genart « car-safe »)

## Notes

- Générer le prompt dans Google Flow, puis vérifier la boucle (début/fin) avant de l'intégrer.
- Prompt généré automatiquement depuis la KDoc du moteur ; à affiner à l'écoute.
