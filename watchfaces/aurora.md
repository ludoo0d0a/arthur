# Genart Aurora

Calm aurora bands on a dark dial.

[Catalog](README.md) · Shared-template face

## Identity

| | |
|--|--|
| Slug | `aurora` |
| Package | `fr.geoking.face.aurora` |
| Module | `:watchfaces:face-aurora` |
| Engine | `GenartEngineId.Aurora` |
| Template | [`watchfaces/wff/watchface.template.xml`](wff/watchface.template.xml) |

## Editor

Palettes: **Ocean · Ice · Teal Mist · Aurora Glow · Deep Sea**.

Shared editor: 5 time positions · Device / 12-hour / 24-hour · Digital / Analog · type size · 20 theme time colors (Soft White, Ice, Ocean, Teal Mist, Soft Gold, …) · fonts Inter / Space Grotesk / Playfair Display / JetBrains Mono / Bebas Neue · Flavors **Digital / Digital Bold / Analog**.

## Play

- [Store](https://play.google.com/store/apps/details?id=fr.geoking.face.aurora)
- [Internal testers](https://play.google.com/apps/internaltest/4697702097515784283/join?hl=en-US)
- [Console](https://play.google.com/console/u/0/developers/8648842673731499425/app/4972950568607291474/app-dashboard) (`appId` 4972950568607291474)
- Listing pack: `doc/playstore/watchfaces/aurora/listings/1.0.0/`

## Previews

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/aurora/interactive.png) | ![ambient](../screenshots/watchfaces/aurora/ambient.png) | ![icon](../playstore/watchfaces/aurora/icon-512.png) | ![feature](../playstore/watchfaces/aurora/feature-graphic.png) |

### Palettes

| Ocean | Ice | Teal Mist | Aurora Glow | Deep Sea |
|:-----:|:---:|:---------:|:-----------:|:--------:|
| ![Ocean](face-aurora/src/main/res/drawable-nodpi/prev_palette_0.png) | ![Ice](face-aurora/src/main/res/drawable-nodpi/prev_palette_1.png) | ![Teal Mist](face-aurora/src/main/res/drawable-nodpi/prev_palette_2.png) | ![Aurora Glow](face-aurora/src/main/res/drawable-nodpi/prev_palette_3.png) | ![Deep Sea](face-aurora/src/main/res/drawable-nodpi/prev_palette_4.png) |

<video src="../screenshots/watchfaces/aurora/loop.mp4" controls width="320"></video>

Loop: [loop.mp4](../screenshots/watchfaces/aurora/loop.mp4) · Wear shots: `screenshots/watchfaces/aurora/wear/screen/{en,fr}/`

## Commands

```bash
./gradlew bakeWffAssets -PwffBakeSlug=aurora
./gradlew validateWffXml -PwffXmlSlug=aurora
./gradlew validateWffMemory -PwffMemorySlug=aurora
watchfaces/scripts/regen-assets.sh --face aurora
python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug aurora
```
