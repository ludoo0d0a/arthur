# Genart Nebula

Indigo clouds through a night-sky dial.

[Catalog](README.md) · Shared-template face

## Identity

| | |
|--|--|
| Slug | `nebula` |
| Package | `fr.geoking.face.nebula` |
| Module | `:watchfaces:face-nebula` |
| Engine | `GenartEngineId.Nebula` |
| Template | [`watchfaces/wff/watchface.template.xml`](wff/watchface.template.xml) |

## Editor

Palettes: **Indigo Night · Soft Violet · Deep Blue · Cosmic Dust · Blue Haze**.

Shared editor: 5 time positions · Device / 12-hour / 24-hour · Digital / Analog · type size · 20 theme time colors (Soft White, Indigo, Violet, Deep Blue, Soft Pink, …) · fonts Inter / Space Grotesk / Playfair Display / JetBrains Mono / Bebas Neue · Flavors **Digital / Digital Bold / Analog**.

## Play

- [Store](https://play.google.com/store/apps/details?id=fr.geoking.face.nebula)
- [Internal testers](https://play.google.com/apps/internaltest/4699087655472846873/join?hl=en-US)
- [Console](https://play.google.com/console/u/0/developers/8648842673731499425/app/4972971987055399423/app-dashboard) (`appId` 4972971987055399423)
- Listing pack: `doc/playstore/watchfaces/nebula/listings/1.0.0/`

## Previews

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/nebula/interactive.png) | ![ambient](../screenshots/watchfaces/nebula/ambient.png) | ![icon](../playstore/watchfaces/nebula/icon-512.png) | ![feature](../playstore/watchfaces/nebula/feature-graphic.png) |

### Palettes

| Indigo Night | Soft Violet | Deep Blue | Cosmic Dust | Blue Haze |
|:------------:|:-----------:|:---------:|:-----------:|:---------:|
| ![Indigo Night](face-nebula/src/main/res/drawable-nodpi/prev_palette_0.png) | ![Soft Violet](face-nebula/src/main/res/drawable-nodpi/prev_palette_1.png) | ![Deep Blue](face-nebula/src/main/res/drawable-nodpi/prev_palette_2.png) | ![Cosmic Dust](face-nebula/src/main/res/drawable-nodpi/prev_palette_3.png) | ![Blue Haze](face-nebula/src/main/res/drawable-nodpi/prev_palette_4.png) |

<video src="../screenshots/watchfaces/nebula/loop.mp4" controls width="320"></video>

Loop: [loop.mp4](../screenshots/watchfaces/nebula/loop.mp4) · Wear shots: `screenshots/watchfaces/nebula/wear/screen/{en,fr}/`

## Commands

```bash
./gradlew bakeWffAssets -PwffBakeSlug=nebula
./gradlew validateWffXml -PwffXmlSlug=nebula
./gradlew validateWffMemory -PwffMemorySlug=nebula
watchfaces/scripts/regen-assets.sh --face nebula
python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug nebula
```
