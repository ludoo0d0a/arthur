# Watch faces (Genart Wear)

| [![Genart Aurora](../screenshots/watchfaces/aurora/interactive.png)](face-aurora/readme.md) | [![Genart Nebula](../screenshots/watchfaces/nebula/interactive.png)](face-nebula/readme.md) | [![Genart Fireflies](../screenshots/watchfaces/fireflies/interactive.png)](face-fireflies/readme.md) |
|:---:|:---:|:---:|
| [Genart Aurora](face-aurora/readme.md) | [Genart Nebula](face-nebula/readme.md) | [Genart Fireflies](face-fireflies/readme.md) |
| [![Genart Silk](../screenshots/watchfaces/silk/interactive.png)](face-silk/readme.md) | [![Genart Seasons](../screenshots/watchfaces/seasons/interactive.png)](face-seasons/readme.md) | [![Genart Futurist](../screenshots/watchfaces/futurist/interactive.png)](face-futurist/readme.md) |
| [Genart Silk](face-silk/readme.md) | [Genart Seasons](face-seasons/readme.md) | [Genart Futurist](face-futurist/readme.md) |

Sellable **Wear OS** faces as Watch Face Format AABs (`hasCode=false`).
Genart is baked at build time to animated WebP + ambient PNG via
`:watchfaces:watchface-core` + `:genart-engine`.

Each face has its own doc in `face-<slug>/readme.md`, with theme / palette previews when the editor PNGs exist. This file is the catalog, shared notes, and commands.

| Doc | Role |
|-----|------|
| [Add a face](../docs/add-a-face.md) | Checklist to ship a new listing |
| [Roadmap](../docs/roadmap-watchfaces.md) | Backlog (logo, complications, settings) |
| [Release workflow](../.github/workflows/release-watchfaces.yml) | CI bake + Play upload matrix |

### Watch Face Format

| Link | Role |
|------|------|
| [WFF overview](https://developer.android.com/training/wearables/wff) | Format, versioning, publish |
| [WatchFace reference](https://developer.android.com/reference/wear-os/wff/watch-face?version=5) | Root XML element |
| [Flavors](https://developer.android.com/training/wearables/wff/user-configuration/flavor) | Companion presets (WFF v2) |
| [Weather data](https://developer.android.com/training/wearables/wff/weather) | `[WEATHER.*]` expressions |
| [GitHub samples](https://github.com/android/wear-os-samples/tree/main/WatchFaceFormat) | SimpleDigital, SimpleAnalog, Complications, Flavors, Weather |
| [Flavors sample XML](https://github.com/android/wear-os-samples/blob/main/WatchFaceFormat/Flavors/watchface/src/main/res/raw/watchface.xml) | Canonical `<Flavors>` + `ListConfiguration` shape |
| [Memory usage](https://developer.android.com/training/wearables/wff/memory-usage) | Ambient ≤10 MB / active ≤100 MB |
| [play-validations](https://github.com/google/watchface/tree/main/play-validations) | Official memory-footprint evaluator |

Play drafts are **paid**. Publisher: **GeoKing**. Privacy: https://arthur.geoking.fr/privacy.html

---

## Catalog

| Preview | Title | Kind | Palettes / backgrounds | Play | Doc |
|:-------:|-------|------|------------------------|------|-----|
| [![Aurora](../screenshots/watchfaces/aurora/interactive.png)](face-aurora/readme.md) | **Genart Aurora** | Shared template | Ocean · Ice · Teal Mist · Aurora Glow · Deep Sea | [Store](https://play.google.com/store/apps/details?id=fr.geoking.face.aurora) | [readme](face-aurora/readme.md) |
| [![Nebula](../screenshots/watchfaces/nebula/interactive.png)](face-nebula/readme.md) | **Genart Nebula** | Shared template | Indigo Night · Soft Violet · Deep Blue · Cosmic Dust · Blue Haze | [Store](https://play.google.com/store/apps/details?id=fr.geoking.face.nebula) | [readme](face-nebula/readme.md) |
| [![Fireflies](../screenshots/watchfaces/fireflies/interactive.png)](face-fireflies/readme.md) | **Genart Fireflies** | Shared template | Amber Ember · Golden Dusk · Copper Glow · Solar Flare · Candlelight | [Store](https://play.google.com/store/apps/details?id=fr.geoking.face.fireflies) | [readme](face-fireflies/readme.md) |
| [![Silk](../screenshots/watchfaces/silk/interactive.png)](face-silk/readme.md) | **Genart Silk** | Shared template | Soft Violet · Rose Dusk · Slate · Midnight Silk · Champagne | [Store](https://play.google.com/store/apps/details?id=fr.geoking.face.silk) | [readme](face-silk/readme.md) |
| [![Seasons](../screenshots/watchfaces/seasons/interactive.png)](face-seasons/readme.md) | **Genart Seasons** | Seasons template | Spring · Summer · Autumn · Winter | [Console](https://play.google.com/console/u/0/developers/8648842673731499425/app/4974012808802023576/app-dashboard) (init) | [readme](face-seasons/readme.md) |
| [![Futurist](../screenshots/watchfaces/futurist/interactive.png)](face-futurist/readme.md) | **Genart Futurist** | Hand-authored | Lit Lattice · Plasma Nova · Superdrive | [Console](https://play.google.com/console/u/0/developers/8648842673731499425/app/4972255114237647060/app-dashboard) (init) | [readme](face-futurist/readme.md) |
| — | **Genart Plasma** | Shared template (shader-wave demo) | Neon Spectrum · Ocean · Aurora Neon · Prism · Soft Night | Demo (not on Play) | [readme](face-plasma/readme.md) |

Package / module follow `fr.geoking.face.<slug>` and `:watchfaces:face-<slug>`.

Shared editor (Aurora, Nebula, Fireflies, Silk, Plasma): 5 art palettes · 5 time positions · System / 12-hour / 24-hour · Digital / Analog · text size · 20 theme time colors · fonts Inter / Space Grotesk / Playfair Display / JetBrains Mono / Bebas Neue · presets (Flavors).

Seasons uses 4 season palettes, a weather strip, a season name, and one complication slot.

Futurist keeps three backgrounds and a Blocks / Digital format. Palette defaults to Theme, which matches block colors to the background, and also offers Ice, Violet, Gold and Silver.

### Editor wording (EN / FR)

Canonical labels live in [`scripts/wff_editor_strings.py`](scripts/wff_editor_strings.py) and are written to each face’s `values/strings.xml` + `values-fr/strings.xml` (bake + `python3 watchfaces/scripts/wff_editor_strings.py sync`). Keep the same concept on the same word across faces; never show internal ids (`AmbientDark`, generation indexes, `Night Ambient` engine names) in the companion editor.

| Concept | EN | FR |
|---------|----|----|
| Art colors | Palette | Palette |
| Time placement | Time position · Top / Upper / Center / Lower / Bottom | Position de l’heure · Tout en haut / En haut / Centre / En bas / Tout en bas |
| 12/24 | Time format · System / 12-hour (AM/PM) / 24-hour | Format d’heure · Système / 12 heures (AM/PM) / 24 heures |
| Digits vs hands | Display · Digital / Analog | Affichage · Numérique / Analogique |
| Size | Text size · Compact / Classic / Bold | Taille du texte · Compacte / Classique / Gras |
| Digits color | Time color | Couleur de l’heure |
| Digits typeface | Font (+ family proper names) | Police |
| Preset | Digital / Digital Bold / Analog (Seasons: Spring/Autumn/Winter …) | Numérique / Numérique gras / Analogique (Printemps/Automne/Hiver …) |
| Complication | Info | Infos |
| Futurist art | Background · Lit Lattice / Plasma Nova / Superdrive | Fond · Grille lumineuse / Plasma nova / Superdrive |
| Futurist colors | Palette · Theme / Ice / Violet / Gold / Silver | Palette · Thème / Glace / Violet / Or / Argent |
| Futurist layout | Format · Blocks / Digital | Format · Blocs / Numérique |

Face-specific palette names stay poetic but plain (e.g. Aurora Glow, Midnight Silk, Soft Night — not engine mood names). Font family names stay untranslated.

### Asset paths (per slug)

| Asset | Path |
|-------|------|
| Interactive still | `screenshots/watchfaces/<slug>/interactive.png` |
| Ambient still | `screenshots/watchfaces/<slug>/ambient.png` |
| Loop preview video | `screenshots/watchfaces/<slug>/loop.mp4` |
| Wear Play shots | `screenshots/watchfaces/<slug>/wear/screen/{en,fr}/` |
| Play icon 512 | `playstore/watchfaces/<slug>/icon-512.png` |
| Feature graphic | `playstore/watchfaces/<slug>/feature-graphic.png` |
| Listing pack | `doc/playstore/watchfaces/<slug>/listings/1.0.0/` |
| Module | `watchfaces/face-<slug>/` |
| Face doc | `watchfaces/face-<slug>/readme.md` |
| Theme / palette editor previews | `watchfaces/face-<slug>/src/main/res/drawable-nodpi/prev_palette_<id>.png` (Futurist backgrounds: `prev_background_<id>.png`) |

Regenerate stills / wear shots: `./gradlew generateWatchFaceScreenshots`  
Regenerate loop MP4s: `watchfaces/scripts/encode_loop_videos.sh`  
Regenerate Play listing texts + feature graphics: `python3 watchfaces/scripts/gen_listing_assets.py`  
Publish listings: `python3 watchfaces/scripts/publish_listings.py --dry-run`  
Orchestrate publish + release + status: `python3 watchfaces/scripts/play_pipeline.py --help`  
First-time Play Console create + declarations (Playwright via geoking-tools): `./scripts/play-console-init.sh init-config --slug <slug>` → edit `scripts/play-console/<slug>.json` → `login` → `replay --slug <slug>`

---

## Quick commands

```bash
# Bake WFF WebP/PNG + watchface.xml for one face
./gradlew bakeWffAssets -PwffBakeSlug=aurora

# Validate watchface.xml against the official WFF XSD (google/watchface)
./gradlew validateWffXml -PwffXmlSlug=aurora
# or all faces:
./gradlew validateWffXml
# or script directly:
watchfaces/scripts/wff-validate.sh --slug aurora

# Memory footprint (Google play-validations; ambient ≤10MB / active ≤100MB)
./gradlew validateWffMemory -PwffMemorySlug=aurora
# or all faces:
./gradlew validateWffMemory
# or script directly (after assembleRelease):
watchfaces/scripts/memory_footprint.sh --slug aurora

# Screenshots (interactive / ambient / wear slots)
./gradlew generateWatchFaceScreenshots

# Loop preview MP4s from bake frames
watchfaces/scripts/encode_loop_videos.sh

# Play listing pack (titles, copy, feature graphic)
python3 watchfaces/scripts/gen_listing_assets.py

# Upload listings (draft / commit)
python3 watchfaces/scripts/publish_listings.py --dry-run

# Full watchface Play pipeline (generate assets + publish listings + upload wear:internal)
python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug aurora

# Inspect Play status / tracks
python3 watchfaces/scripts/play_pipeline.py status
python3 watchfaces/scripts/play_pipeline.py status --also-beta

# Promote wear:internal → wear:beta (open testing) without rebuilding
python3 watchfaces/scripts/play_pipeline.py promote --from-track wear:internal --to-track wear:beta --commit
# Or via Actions (after this workflow lands on main):
#   gh workflow run release-watchfaces.yml -f mode=promote -f face=all -f from_track=internal -f to_track=beta

# Print the remaining manual Play Console steps + deep links
python3 watchfaces/scripts/play_pipeline.py checklist --slug aurora
```

## Regenerate previews and assets

Everything under `watchfaces/face-<slug>/src/main/res/` that is not hand-written is generated.
One command runs steps 1–2, 4, 5 (and 6 with `--listings`):

```bash
watchfaces/scripts/regen-assets.sh                  # all faces
watchfaces/scripts/regen-assets.sh --face futurist  # one face
watchfaces/scripts/regen-assets.sh --frames 48 --skip-videos
```

Or run the steps by hand, in this order (each reads the output of the previous one):

| # | What | Command | Writes |
|---|------|---------|--------|
| 1 | Genart WebP / ambient / thumb, hands, `raw/watchface.xml` `UserConfigurations`, `cfg_*` strings | `./gradlew bakeWffAssets [-PwffBakeSlug=<slug>] [-PwffBakeFrameCount=48]` | `drawable-nodpi/genart_{interactive,ambient,thumb}_{0..4}`, `watch_preview.png`, `hand_*.png`, `raw/watchface.xml`, `values/strings.xml` |
| 2 | Bitmap-font glyphs (OFL fonts) | `python3 watchfaces/scripts/bitmap_fonts.py` | `drawable-nodpi/bf_<font>_<glyph>.png`, `BitmapFonts` block in templates / `watchface.xml` |
| 3 | Editor option previews | `python3 watchfaces/scripts/option_previews.py [slug ...]` | `drawable-nodpi/prev_*.png` (palette, background, colors, position, display, type, font and flavors) |
| 4 | Store stills (interactive / ambient / wear shots) | `./gradlew generateWatchFaceScreenshots` | `screenshots/watchfaces/<slug>/…` |
| 5 | Loop MP4 | `watchfaces/scripts/encode_loop_videos.sh` | `screenshots/watchfaces/<slug>/loop.mp4` |
| 6 | Play listing texts + feature graphic | `python3 watchfaces/scripts/gen_listing_assets.py` | `playstore/watchfaces/<slug>/…`, `doc/playstore/…` |

`regen-assets.sh` validates each generated `watchface.xml` between steps 1 and 4
with the official WFF XSD validator from
[google/watchface](https://github.com/google/watchface/tree/main/third_party/wff).
Run it by hand with `./gradlew validateWffXml [-PwffXmlSlug=<slug>]`.

Step 1 needs `ffmpeg` (or `cwebp` + `webpmux`) and Pillow for step 2–3 (`pip install Pillow`).
`bakeWffAssets` (bake frames via `WffAssetBakeTest`) and the encode step are driven by
`watchfaces/scripts/encode_wff_webp.sh`, which also copies `genart_thumb_0.png` to
`watch_preview.png` (manifest icon / editor preview).

> **Hand-authored faces (`face-futurist`)** are in `WatchFaceScreenshotCatalog` (so stills, loop video and
> Play assets work) but carry a `watchfaces/face-<slug>/.hand-authored` marker. With it, the bake scripts only
> write `genart_{interactive,ambient,thumb}_{0,1,2}` + `watch_preview.png`, and **never** touch its `raw/watchface.xml`,
> `strings.xml`, bitmap fonts or hands. Editor option previews are generated separately;
> keep `res/` to what `watchface.xml`, `AndroidManifest.xml` and `watch_face_info.xml` reference.

Editor previews use `prev_palette_<id>` for the five shared faces, `prev_background_<id>`,
`prev_palette_<id>` and `prev_format_<id>` for Futurist, `prev_clock_color_<id>` color-circle swatches for shared clock colors, and
`prev_flavor_<suffix>` for flavor IDs (`flavor_<suffix>`). They live in each module's
`drawable-nodpi` as PNGs no larger than 400×400. Check references, dimensions, XML and
shared-template consistency after generating them:

```bash
python3 -m unittest discover -s watchfaces/scripts -p 'test_option_previews.py'
```

WFF v2 accepts the color-option and flavor `icon` attributes, but they are deprecated in
newer WFF versions and modern Wear OS editors may ignore them; display varies by OS and editor.

## Full Play Procedure

### Durable data in manifests

Each face stores its durable publication metadata in:

- `doc/playstore/watchfaces/<slug>/listings/1.0.0/manifest.json`

This manifest is the source of truth for:

- package id
- listing locales
- icon / feature graphic paths
- Play Console ids and URLs in `playConsole` (including internal `optInUrl` join links)

`gen_listing_assets.py` now preserves existing `playConsole` data when it regenerates the listing pack, so app ids and Console links are not lost.

### What is automated

The scripts can already automate these steps:

1. Bake WFF assets with `bakeWffAssets`
2. Generate screenshots with `generateWatchFaceScreenshots`
3. Generate Play listing texts, Wear screenshots, and feature graphics
4. Publish EN/FR listing text, icon, feature graphic, and Wear screenshots through the Play Developer API
5. Upload local AABs to `wear:internal` through the Play Developer API
6. Print current Play bundle / track status
7. Print the remaining manual Play Console URLs from the manifest

Recommended command for a future face update:

```bash
python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug <slug>
```

Recommended command to verify what still needs human action:

```bash
python3 watchfaces/scripts/play_pipeline.py checklist --slug <slug>
```

### What is still manual in Play Console

Google Play still keeps some app-content forms outside the upload APIs. For a new face draft, these remain manual:

- **Wear OS form factor** (`…/advanced-distribution?tab=releaseTypes` → Ajouter un facteur de forme → Wear OS) — without this, CI fails with `Track not found: wear:internal`
- Trader status
- Content rating / IARC
- Data safety
- Health
- Final Publishing overview review

The script prints the exact Console URLs stored in the manifest so these steps are reproducible instead of being rediscovered manually.

### Full procedure for a new watchface

1. Create the new module and register the slug as described in `docs/add-a-face.md`.
2. Write `watchfaces/face-<slug>/readme.md` and add a catalog row (with preview) in this README.
3. Create the paid Play draft manually once with package `fr.geoking.face.<slug>`.
4. Save the Play Console ids / URLs in `doc/playstore/watchfaces/<slug>/listings/1.0.0/manifest.json`.
5. Enable Wear OS form factor: `playConsole.advancedDistribution` → **Ajouter un facteur de forme** → **Wear OS**.
6. Generate assets and publish the initial draft:

```bash
python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug <slug>
```

7. Open the remaining manual Play Console pages:

```bash
python3 watchfaces/scripts/play_pipeline.py checklist --slug <slug>
```

8. Complete the required Play Console forms once for that app.
9. For future updates, reuse the same `publish --generate --draft` command or the CI workflow `release-watchfaces.yml`.
