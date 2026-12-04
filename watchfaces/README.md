# Watch faces (Genart Wear)

Sellable **Wear OS** faces as Watch Face Format AABs (`hasCode=false`).
Genart is baked at build time to animated WebP + ambient PNG via
`:watchfaces:watchface-core` + `:genart-engine`.

| Doc | Role |
|-----|------|
| [Add a face](../docs/add-a-face.md) | Checklist to ship a new listing |
| [Roadmap](../docs/roadmap-watchfaces.md) | Backlog (logo, complications, settings) |
| [Release workflow](../.github/workflows/release-watchfaces.yml) | CI bake + Play upload matrix |

Play drafts are **paid**. Publisher: **GeoKing**. Privacy: https://arthur.geoking.fr/privacy.html

---

## Catalog

| Title | Slug | Package | Module | Play Store |
|-------|------|---------|--------|------------|
| **Genart Aurora** | `aurora` | `fr.geoking.face.aurora` | `:watchfaces:face-aurora` | [Open](https://play.google.com/store/apps/details?id=fr.geoking.face.aurora) |
| **Genart Nebula** | `nebula` | `fr.geoking.face.nebula` | `:watchfaces:face-nebula` | [Open](https://play.google.com/store/apps/details?id=fr.geoking.face.nebula) |
| **Genart Fireflies** | `fireflies` | `fr.geoking.face.fireflies` | `:watchfaces:face-fireflies` | [Open](https://play.google.com/store/apps/details?id=fr.geoking.face.fireflies) |
| **Genart Silk** | `silk` | `fr.geoking.face.silk` | `:watchfaces:face-silk` | [Open](https://play.google.com/store/apps/details?id=fr.geoking.face.silk) |

Shared editor (all faces): 3 palettes · time position · classic / analog · type size.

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

Regenerate stills / wear shots: `./gradlew generateWatchFaceScreenshots`  
Regenerate loop MP4s: `scripts/watchfaces/watchface_encode_loop_videos.sh`  
Regenerate Play listing texts + feature graphics: `python3 scripts/playstore/watchface_gen_listing_assets.py`  
Publish listings: `python3 scripts/playstore/watchface_publish_listings.py --dry-run`

---

## Genart Aurora

Calm aurora bands on a dark dial.

- **Palettes:** Ocean · Ice · Teal Mist
- **Play:** https://play.google.com/store/apps/details?id=fr.geoking.face.aurora
- **Package / module:** `fr.geoking.face.aurora` · `:watchfaces:face-aurora`
- **Loop video:** [loop.mp4](../screenshots/watchfaces/aurora/loop.mp4)

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/aurora/interactive.png) | ![ambient](../screenshots/watchfaces/aurora/ambient.png) | ![icon](../playstore/watchfaces/aurora/icon-512.png) | ![feature](../playstore/watchfaces/aurora/feature-graphic.png) |

<video src="../screenshots/watchfaces/aurora/loop.mp4" controls width="320"></video>

---

## Genart Nebula

Indigo clouds through a night-sky dial.

- **Palettes:** Indigo Night · Soft Violet · Deep Blue
- **Play:** https://play.google.com/store/apps/details?id=fr.geoking.face.nebula
- **Package / module:** `fr.geoking.face.nebula` · `:watchfaces:face-nebula`
- **Loop video:** [loop.mp4](../screenshots/watchfaces/nebula/loop.mp4)

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/nebula/interactive.png) | ![ambient](../screenshots/watchfaces/nebula/ambient.png) | ![icon](../playstore/watchfaces/nebula/icon-512.png) | ![feature](../playstore/watchfaces/nebula/feature-graphic.png) |

<video src="../screenshots/watchfaces/nebula/loop.mp4" controls width="320"></video>

---

## Genart Fireflies

Warm sparks over a dusk dial.

- **Palettes:** Amber Ember · Golden Dusk · Copper Glow
- **Play:** https://play.google.com/store/apps/details?id=fr.geoking.face.fireflies
- **Package / module:** `fr.geoking.face.fireflies` · `:watchfaces:face-fireflies`
- **Loop video:** [loop.mp4](../screenshots/watchfaces/fireflies/loop.mp4)

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/fireflies/interactive.png) | ![ambient](../screenshots/watchfaces/fireflies/ambient.png) | ![icon](../playstore/watchfaces/fireflies/icon-512.png) | ![feature](../playstore/watchfaces/fireflies/feature-graphic.png) |

<video src="../screenshots/watchfaces/fireflies/loop.mp4" controls width="320"></video>

---

## Genart Silk

Soft silk folds on a calm dial.

- **Palettes:** Soft Violet · Rose Dusk · Slate
- **Play:** https://play.google.com/store/apps/details?id=fr.geoking.face.silk
- **Package / module:** `fr.geoking.face.silk` · `:watchfaces:face-silk`
- **Loop video:** [loop.mp4](../screenshots/watchfaces/silk/loop.mp4)

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/silk/interactive.png) | ![ambient](../screenshots/watchfaces/silk/ambient.png) | ![icon](../playstore/watchfaces/silk/icon-512.png) | ![feature](../playstore/watchfaces/silk/feature-graphic.png) |

<video src="../screenshots/watchfaces/silk/loop.mp4" controls width="320"></video>

---

## Quick commands

```bash
# Bake WFF WebP/PNG + watchface.xml for one face
./gradlew bakeWffAssets -PwffBakeSlug=aurora

# Screenshots (interactive / ambient / wear slots)
./gradlew generateWatchFaceScreenshots

# Loop preview MP4s from bake frames
scripts/watchfaces/watchface_encode_loop_videos.sh

# Play listing pack (titles, copy, feature graphic)
python3 scripts/playstore/watchface_gen_listing_assets.py

# Upload listings (draft / commit)
python3 scripts/playstore/watchface_publish_listings.py --dry-run
```
