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
- [ ] Tester **ACE-Step 1.5** en local — voir la section dédiée ci-dessous.
- [ ] MusicGen-melody pour conditionner une mélodie de référence (cohérence entre genarts d'un même pack).

## ACE-Step 1.5 en local

Source : docs du dépôt [ACE-Step/ACE-Step-1.5](https://github.com/ACE-Step/ACE-Step-1.5) (README, INSTALL, INFERENCE, API, GPU_COMPATIBILITY). Rien n'a encore été installé ni mesuré sur le M5.

### Pourquoi l'essayer

| Point | MusicGen (actuel) | ACE-Step 1.5 |
|---|---|---|
| Durée par génération | 30 s max | 10 s à 10 min en une passe |
| Sortie | 32 kHz | 48 kHz |
| Contrôle musical | texte seul | `bpm`, `keyscale`, signature rythmique en paramètres |
| Instrumental | implicite dans le prompt | paramètre `instrumental` ou paroles `[Instrumental]` |
| Stems | aucun | `extract` / `lego` / `complete` (modèles base), « Track Separation » |
| Style maison | non | LoRA (annoncé : 8 morceaux, 1 h sur RTX 3090) |
| Backend Mac | PyTorch MPS | MLX (scripts macOS dédiés) |

Ce sont les trois manques constatés face à Flow Music : durée (3 min), nombre d'instruments, mélodie cadrée par tonalité et tempo.

### Installation (macOS Apple Silicon)

Python 3.11–3.12, `uv`, environ 10 Go de disque pour les modèles de base (téléchargés depuis Hugging Face au premier lancement).

```bash
git clone https://github.com/ACE-Step/ACE-Step-1.5.git
cd ACE-Step-1.5
uv sync
chmod +x start_gradio_ui_macos.sh start_api_server_macos.sh
./start_gradio_ui_macos.sh      # interface web, port 7860
./start_api_server_macos.sh     # API REST, port 8001
```

Installer hors du repo Arthur (ex. `~/tools/ACE-Step-1.5`).

### Modèles

- **DiT 2B** : `acestep-v15-turbo` (8 étapes, rapide), `acestep-v15-sft` et `acestep-v15-base` (50 étapes). Environ 4,7 Go de poids en mémoire.
- **DiT XL 4B** : `xl-turbo`, `xl-sft`, `xl-base`. Environ 9 Go de poids ; 20 Go recommandés sans déchargement.
- **LM** (planification, optionnel) : 0.6B, 1.7B, 4B.
- Seuls `base` et `xl-base` font `extract` / `lego` / `complete` (stems).

Départ conseillé sur 24 Go : `acestep-v15-turbo` + LM 1.7B (config d'exemple macOS de la doc). XL à tester ensuite ; les paliers de la doc sont donnés en VRAM GPU, pas en mémoire unifiée Mac.

### Automatisation

Deux voies scriptables (le CLI `cli.py` est un assistant interactif, à éviter) :

- **API Python** : `generate_music(dit_handler, llm_handler, GenerationParams(...), GenerationConfig(...), save_dir=...)` avec `caption` (512 caractères max), `instrumental=True`, `bpm`, `keyscale`, `duration`, `seed`, `inference_steps` ; sortie `audio_format` = `flac`, `wav`, `aac`, `mp3`, `opus`.
- **API REST** : `POST /release_task`, puis `POST /query_result` jusqu'au statut 1, puis `GET /v1/audio?path=...`. Le serveur garde le modèle chargé, ce qui règle le rechargement à chaque appel.

Le bloc « Prompt MusicGen » des docs genart sert de `caption` ; BPM et tonalité y figurent déjà et peuvent passer en paramètres.

### Plan

- [x] Installer (fait dans `~/dev/ia/ACE-Step-1.5`), générer airbubbles en 60 s (turbo, 8 étapes, instrumental, 64 BPM, seed 42) : `scripts/genart-music/generate-acestep.sh --slug=airbubbles` → `assets/music/127-airbubbles/acestep-airbubbles.m4a`. Mesure : **382 s** de génération pour 60 s, 48 kHz stéréo, serveur MLX sur M5 (17,8 Go unifiés détectés).
- [ ] Tester 180 s (`--duration=180`) et le modèle XL.
- [ ] Repasser `analyze` (1er essai : 1,3 onset/s, basses 21 %, médium 33 %, plage dynamique 25 dB — plus posé que Flow et MusicGen, à confirmer à l'écoute) (basses, variété de notes, stéréo) et comparer à Flow Music et MusicGen v2, puis à l'écoute.
- [x] Script `generate-acestep.sh` (API REST locale, sans LM, sortie m4a + crossfade).
- [ ] Tester `xl-turbo` / `xl-sft` si la qualité turbo ne suffit pas.
- [ ] Stems : tester `extract` / `lego` avec `base` pour la bibliothèque de stems partagés (section ci-dessus).
- [ ] LoRA « son Arthur » à partir des pistes Flow Music validées — seulement après vérification des droits.

### À vérifier avant usage

- **Licence** : code sous MIT ; licence des poids et usage commercial des sorties non précisés dans la doc lue — vérifier le fichier LICENSE et la fiche Hugging Face avant toute publication dans l'app.
- **Vitesse sur Mac** : aucun chiffre Apple Silicon publié (« moins de 10 s par morceau » annoncé sur RTX 3090).
- **Seamless loop** : pas de mode boucle natif documenté ; garder le crossfade du script.

## Intégration Arthur

- [ ] Décider où vivent les m4a finaux (assets Android, CDN, ou pas dans le repo — les audio sont lourds).
- [ ] Brancher la piste sur le genart correspondant (`GenartRegistry`) si la lecture audio est validée.
