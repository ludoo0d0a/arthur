# Genart Fireflies

Warm sparks over a dusk dial.

[Catalog](README.md) · Shared-template face

## Identity

| | |
|--|--|
| Slug | `fireflies` |
| Package | `fr.geoking.face.fireflies` |
| Module | `:watchfaces:face-fireflies` |
| Engine | `GenartEngineId.Fireflies` |
| Template | [`watchfaces/wff/watchface.template.xml`](wff/watchface.template.xml) |

## Editor

Palettes: **Amber Ember · Golden Dusk · Copper Glow · Solar Flare · Candlelight**.

Shared editor: 5 time positions · Device / 12-hour / 24-hour · Digital / Analog · type size · 20 theme time colors (Soft White, Amber, Golden, Copper, Warm Ember, …) · fonts Inter / Space Grotesk / Playfair Display / JetBrains Mono / Bebas Neue · Flavors **Digital / Digital Bold / Analog**.

## Play

- [Store](https://play.google.com/store/apps/details?id=fr.geoking.face.fireflies)
- [Internal testers](https://play.google.com/apps/internaltest/4698117053338920904/join?hl=en-US)
- [Console](https://play.google.com/console/u/0/developers/8648842673731499425/app/4975003390001399530/app-dashboard) (`appId` 4975003390001399530)
- Listing pack: `doc/playstore/watchfaces/fireflies/listings/1.0.0/`

## Previews

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/fireflies/interactive.png) | ![ambient](../screenshots/watchfaces/fireflies/ambient.png) | ![icon](../playstore/watchfaces/fireflies/icon-512.png) | ![feature](../playstore/watchfaces/fireflies/feature-graphic.png) |

### Palettes

| Amber Ember | Golden Dusk | Copper Glow | Solar Flare | Candlelight |
|:-----------:|:-----------:|:-----------:|:-----------:|:-----------:|
| ![Amber Ember](face-fireflies/src/main/res/drawable-nodpi/prev_palette_0.png) | ![Golden Dusk](face-fireflies/src/main/res/drawable-nodpi/prev_palette_1.png) | ![Copper Glow](face-fireflies/src/main/res/drawable-nodpi/prev_palette_2.png) | ![Solar Flare](face-fireflies/src/main/res/drawable-nodpi/prev_palette_3.png) | ![Candlelight](face-fireflies/src/main/res/drawable-nodpi/prev_palette_4.png) |

<video src="../screenshots/watchfaces/fireflies/loop.mp4" controls width="320"></video>

Loop: [loop.mp4](../screenshots/watchfaces/fireflies/loop.mp4) · Wear shots: `screenshots/watchfaces/fireflies/wear/screen/{en,fr}/`

## Commands

```bash
./gradlew bakeWffAssets -PwffBakeSlug=fireflies
./gradlew validateWffXml -PwffXmlSlug=fireflies
./gradlew validateWffMemory -PwffMemorySlug=fireflies
watchfaces/scripts/regen-assets.sh --face fireflies
python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug fireflies
```
