# Roadmap — musique genart (MusicGen local)

Outil actuel : `scripts/genart-music/generate-music.sh --slug=<slug>` → `~/arthur-genart-music/<slug>.m4a`
(bloc « Prompt MusicGen » de `docs/genart/<slug>.md`, `musicgen-stereo-medium` sur MPS, boucle 30 s avec crossfade).

Mesure (MacBook M5 24 Go, 30 s) : ~40 s en stereo-medium, ~23 s en small ; modèle chargé à chaque appel.

## Réglages retenus (comparaison Flow Music, airbubbles)

| Mesure | Flow Music | MusicGen v1 (small, prompt long) | MusicGen v2 (stereo-medium, prompt légende) |
|---|---|---|---|
| Énergie 80–250 Hz (basse) | 46 % | 3 % | 67 % |
| Énergie 250–1000 Hz | 53 % | 97 % | 27 % |
| Changements de note dominante / s | 4,5 | 2,9 | 4,4 |
| Variété de notes (entropie chroma, max 3,58) | 3,32 | 2,51 | 3,32 |
| Stéréo (side/mid) | 0,42 | 0 (mono) | 0,77 |

- Le bourdon venait du prompt : texte long en mode consigne, avec « ambient », « drone », « pads », « textures » et des négations que MusicGen ne comprend pas.
- Prompt MusicGen = légende courte : instruments mélodiques nommés, basse, tonalité, BPM, « rich layered arrangement ».
- Modèle stéréo medium : plus d'instruments distincts et vraie stéréo ; small restait mono et chargé en infra-basses.

## Court terme

- [ ] **Durée 60 s** : les prompts demandent 60 s, MusicGen sort 30 s max. Générer 2 segments par continuation (dernier segment conditionné sur la fin du précédent) puis crossfader.
- [ ] **Mode batch** : `--all` ou `--slugs=a,b,c` pour charger le modèle une seule fois (gain de temps sur 257 genarts).
- [ ] **Cache** : ne pas regénérer si le prompt (hash) et les paramètres n'ont pas changé ; stocker le hash à côté du m4a.
- [ ] **Normalisation** : `ffmpeg loudnorm` cible identique pour toutes les pistes (cohérence Auto / TV).
- [ ] **Contrôle qualité** : vérifier la boucle (écart de niveau début/fin, clics) et logguer un score simple.
- [ ] **Prompts** : les prompts MusicGen sont dérivés de 9 familles d'ambiance ; les spécialiser par genart (instrument signature, tonalité) et valider à l'écoute.
- [ ] **Basse** : v2 est plus chargée en basses que Flow (67 % contre 46 %) ; tester un EQ léger ou retirer « deep » du prompt.

## Stems et combinaisons

Objectif : pouvoir superposer des pistes par genart (nappe + texture + accent) et composer des ambiances à la demande.

- [ ] **Séparation de stems** : [Demucs](https://github.com/facebookresearch/demucs) (`htdemucs`) pour extraire drums / bass / other / vocals d'une piste existante. Utile pour réutiliser une piste, moins pour générer des stems propres.
- [ ] **Stems générés par prompt** : un prompt par couche (« deep drone pad », « soft water texture », « sparse celesta ») avec la même seed et la même durée, puis mixage. Plus fidèle que la séparation a posteriori.
- [ ] **Alignement** : même durée exacte et même tempo pour toutes les couches, sinon les boucles dérivent. Fixer un BPM dans le prompt et découper sur une mesure.
- [ ] **Bibliothèque de stems** : `~/arthur-genart-music/stems/<family>/<name>.m4a` partagés entre genarts (ex. `rain_texture`, `warm_pad_c`), avec un index JSON pour les combinaisons.
- [ ] **Combinaisons** : un fichier `combo.json` par genart listant les stems et leurs gains ; script de rendu `render-combo.sh`.

## Modèles

- [ ] Comparer MusicGen-small / medium / large sur 5 prompts (qualité, temps, mémoire). Medium devrait tenir sur 24 Go.
- [ ] Tester **ACE-Step 1.5** (backend MLX) pour des pistes plus longues en une passe.
- [ ] MusicGen-melody pour conditionner une mélodie de référence (cohérence entre genarts d'un même pack).

## Intégration Arthur

- [ ] Décider où vivent les m4a finaux (assets Android, CDN, ou pas dans le repo — les audio sont lourds).
- [ ] Brancher la piste sur le genart correspondant (`GenartRegistry`) si la lecture audio est validée.
