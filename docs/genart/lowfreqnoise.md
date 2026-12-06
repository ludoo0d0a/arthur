# Champ de bruit basse fréquence

- **Genart ID** : `genart.lowfreqnoise`
- **Numéro** : 85
- **Engine** : `LowFreqNoiseFieldEngine` (`GenartEngineId.LowFreqNoiseField`)
- **Source** : `genart-engine/src/main/kotlin/fr/geoking/arthur/genart/engines/`

## Visuel

A handful of large, slow-breathing color regions driven by looping fbm noise — fewer and bigger than Soft Noise Field's many small wobbling blobs, reading as a genuinely large-scale, low-frequency field rather than a busier variant.

## Prompt musique (Google Flow)

```text
Create a seamless, loopable ambient music track (60 seconds, no fade-in or fade-out, so it can loop) that matches the visual scene "Champ de bruit basse fréquence": A handful of large, slow-breathing color regions driven by looping fbm noise — fewer and bigger than Soft Noise Field's many small wobbling blobs, reading as a genuinely large-scale, low-frequency field rather than a busier variant. Mood: organic, earthy, open-air and peaceful. Instruments: fingerpicked nylon guitar, bamboo flute, light wind chimes, soft ambient field recordings of birds and breeze. Tempo around 62–74 BPM, no hard drums, no sudden dynamic spikes or sharp attacks, slow evolving textures, calm and relaxing, suitable as background music for a phone wallpaper or car display.
```

## Prompt MusicGen (local)

Prompt court de type « légende », utilisé par `scripts/genart-music/generate-music.sh` (MusicGen ignore les consignes et les négations).

```text
Relaxing melodic instrumental, nylon guitar melody with bamboo flute and light hand percussion, warm deep bass, lush string pad, earthy, peaceful, open-air mood, D major pentatonic, 68 bpm, rich layered arrangement, wide stereo, high quality studio recording
```

## Paramètres

- Durée : 60 s, boucle sans raccord (loop seamless)
- Tempo : 62–74 BPM
- Ambiance : organic, earthy, open-air and peaceful
- Instruments : fingerpicked nylon guitar, bamboo flute, light wind chimes, soft ambient field recordings of birds and breeze
- Contraintes : pas de batterie, pas d'attaque brusque, pas de flash sonore (cohérent avec le genart « car-safe »)

## Notes

- Générer le prompt dans Google Flow, puis vérifier la boucle (début/fin) avant de l'intégrer.
- Prompt généré automatiquement depuis la KDoc du moteur ; à affiner à l'écoute.
