# Comparatif musique genart — airbubbles

Pistes comparées : `assets/music/127-airbubbles/`. Mesures faites avec `scripts/genart-music/analyze_audio.py` (librosa, mix mono pour l'analyse, stéréo pour la largeur).

## Tableau

| Mesure | Flow Music | MusicGen v1 (small, prompt long) | MusicGen small (prompt légende) | MusicGen stereo-medium (essai) | MusicGen v2 (stereo-medium, légende) | ACE-Step 1.5 (turbo, 60 s) |
|---|---|---|---|---|---|---|
| Durée | 182 s | 28 s | 28 s | 28 s | 28 s | 58 s |
| Onsets / s | 3,74 | 7,98 | 3,08 | 4,04 | 3,33 | 1,31 |
| Tempo détecté (BPM) | 64 | 94 | 83 | 125 | 85 | 64 |
| Énergie 20–80 Hz | 0,6 % | 0,0 % | 43,2 % | 0,1 % | 5,2 % | 44,0 % |
| Énergie 80–250 Hz | 45,6 % | 2,9 % | 33,8 % | 34,7 % | 67,3 % | 21,1 % |
| Énergie 250–1000 Hz | 52,7 % | 96,9 % | 22,9 % | 62,3 % | 27,2 % | 33,2 % |
| Énergie 1–4 kHz | 1,1 % | 0,2 % | 0,1 % | 2,7 % | 0,3 % | 1,6 % |
| Centroïde spectral (Hz) | 671 | 481 | 445 | 1105 | 370 | 1050 |
| Niveau moyen (dB) | −22,5 | −15,1 | −18,2 | −20,0 | −21,9 | −21,1 |
| Plage dynamique p95–p5 (dB) | 8,5 | 10,5 | 9,5 | 10,8 | 10,0 | 25,3 |
| Changements de note dominante / s | 4,48 | 2,93 | 2,00 | 2,93 | 4,44 | 1,55 |
| Variété de notes (entropie chroma, max 3,58) | 3,32 | 2,51 | 3,31 | 3,13 | 3,32 | 3,22 |
| Part percussive / harmonique | 0,031 | 0,001 | 0,025 | 0,023 | 0,067 | 0,018 |
| Largeur stéréo (side/mid) | 0,42 | 0 (mono) | 0 (mono) | 0,69 | 0,77 | 0,39 |

## Lecture

- **Flow Music** : référence. Énergie équilibrée entre basse et médium, notes qui changent souvent (4,5/s), stéréo modérée.
- **MusicGen v1** : bourdon. 97 % de l'énergie entre 250 et 1000 Hz, quasi pas de basse, deux notes dominantes. C'est le problème initial.
- **MusicGen small, prompt légende** : plus de basse, mais tout reste mono et les notes changent peu (2/s).
- **MusicGen stereo-medium, prompt légende (v2)** : le plus proche sur le nombre de notes et la stéréo. Basse trop présente (67 % contre 46 % pour Flow), 30 s seulement.
- **ACE-Step 1.5 turbo** : le plus calme et le plus dynamique (25 dB), mais peu de changements de note (1,5/s). Vraie stéréo à 48 kHz. Plus long (58 s) et le plus lent (382 s pour 60 s).

## Conditions de test

- Machine : MacBook M5, 24 Go, Apple Silicon.
- MusicGen : `facebook/musicgen-small` et `facebook/musicgen-stereo-medium`, seed 42, guidance 3.0, 30 s, crossfade 2 s.
- ACE-Step : `acestep-v15-turbo`, 8 étapes, `thinking=false`, instrumental, seed 42, 64 BPM, crossfade 2 s.
- Prompt MusicGen : bloc « Prompt MusicGen » de `docs/genart/airbubbles.md`.
- Limites : analyse objective, sans écoute. Une piste de 28 s ne se compare pas directement à une piste de 182 s.

## Fichiers

- Pistes : `assets/music/127-airbubbles/` (`flowmusic-airbubbles.m4a`, `musicgen-airbubbles.m4a`, `musicgen-airbubbles-v2.m4a`, `acestep-airbubbles.m4a`).
- Analyse : `scripts/genart-music/analyze_audio.py`.
- Feuille de route : [roadmap-genart-music.md](roadmap-genart-music.md).
