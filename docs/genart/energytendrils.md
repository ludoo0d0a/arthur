# Vrilles d'énergie

- **Genart ID** : `genart.energytendrils`
- **Numéro** : 105
- **Engine** : `EnergyTendrilsEngine` (`GenartEngineId.EnergyTendrils`)
- **Source** : `genart-engine/src/main/kotlin/fr/geoking/arthur/genart/engines/`

## Visuel

Branching magenta/violet energy tendrils rising from a hot core over a cyan horizon haze. Soft bloom pulses; no hard flashes.

## Prompt musique (Google Flow)

```text
Create a seamless, loopable ambient music track (60 seconds, no fade-in or fade-out, so it can loop) that matches the visual scene "Vrilles d'énergie": Branching magenta/violet energy tendrils rising from a hot core over a cyan horizon haze. Soft bloom pulses; no hard flashes. Mood: retro-futuristic, synthetic and hypnotic. Instruments: analog synth arpeggios, soft gated pads, warm bass synth, light chiptune-style plucks, subtle sequencer pulse. Tempo around 96–112 BPM, no hard drums, no sudden dynamic spikes or sharp attacks, slow evolving textures, calm and relaxing, suitable as background music for a phone wallpaper or car display.
```

## Prompt MusicGen (local)

Prompt court de type « légende », utilisé par `scripts/genart-music/generate-music.sh` (MusicGen ignore les consignes et les négations).

```text
Relaxing melodic instrumental, analog synth arpeggio with plucked lead melody and soft electronic drums, warm deep bass, lush string pad, retro synthwave, hypnotic mood, A minor, 104 bpm, rich layered arrangement, wide stereo, high quality studio recording
```

## Paramètres

- Durée : 60 s, boucle sans raccord (loop seamless)
- Tempo : 96–112 BPM
- Ambiance : retro-futuristic, synthetic and hypnotic
- Instruments : analog synth arpeggios, soft gated pads, warm bass synth, light chiptune-style plucks, subtle sequencer pulse
- Contraintes : pas de batterie, pas d'attaque brusque, pas de flash sonore (cohérent avec le genart « car-safe »)

## Notes

- Générer le prompt dans Google Flow, puis vérifier la boucle (début/fin) avant de l'intégrer.
- Prompt généré automatiquement depuis la KDoc du moteur ; à affiner à l'écoute.
