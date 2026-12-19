# Genart Silk

Soft silk folds on a calm dial.

[Catalog](README.md) · Shared-template face

## Identity

| | |
|--|--|
| Slug | `silk` |
| Package | `fr.geoking.face.silk` |
| Module | `:watchfaces:face-silk` |
| Engine | `GenartEngineId.SilkFolds` |
| Template | [`watchfaces/wff/watchface.template.xml`](wff/watchface.template.xml) |

## Editor

Palettes: **Soft Violet · Rose Dusk · Slate · Midnight Silk · Champagne**.

Shared editor: 5 time positions · Device / 12-hour / 24-hour · Digital / Analog · type size · 20 theme time colors (Soft White, Violet, Rose, Slate, Champagne, …) · fonts Inter / Space Grotesk / Playfair Display / JetBrains Mono / Bebas Neue · Flavors **Digital / Digital Bold / Analog**.

## Play

- [Store](https://play.google.com/store/apps/details?id=fr.geoking.face.silk)
- [Internal testers](https://play.google.com/apps/internaltest/4699712513186698060/join?hl=en-US)
- [Console](https://play.google.com/console/u/0/developers/8648842673731499425/app/4975040380519313173/app-dashboard) (`appId` 4975040380519313173)
- Listing pack: `doc/playstore/watchfaces/silk/listings/1.0.0/`

## Previews

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/silk/interactive.png) | ![ambient](../screenshots/watchfaces/silk/ambient.png) | ![icon](../playstore/watchfaces/silk/icon-512.png) | ![feature](../playstore/watchfaces/silk/feature-graphic.png) |

### Palettes

| Soft Violet | Rose Dusk | Slate | Midnight Silk | Champagne |
|:-----------:|:---------:|:-----:|:-------------:|:---------:|
| ![Soft Violet](face-silk/src/main/res/drawable-nodpi/prev_palette_0.png) | ![Rose Dusk](face-silk/src/main/res/drawable-nodpi/prev_palette_1.png) | ![Slate](face-silk/src/main/res/drawable-nodpi/prev_palette_2.png) | ![Midnight Silk](face-silk/src/main/res/drawable-nodpi/prev_palette_3.png) | ![Champagne](face-silk/src/main/res/drawable-nodpi/prev_palette_4.png) |

<video src="../screenshots/watchfaces/silk/loop.mp4" controls width="320"></video>

Loop: [loop.mp4](../screenshots/watchfaces/silk/loop.mp4) · Wear shots: `screenshots/watchfaces/silk/wear/screen/{en,fr}/`

## Commands

```bash
./gradlew bakeWffAssets -PwffBakeSlug=silk
./gradlew validateWffXml -PwffXmlSlug=silk
./gradlew validateWffMemory -PwffMemorySlug=silk
watchfaces/scripts/regen-assets.sh --face silk
python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug silk
```
