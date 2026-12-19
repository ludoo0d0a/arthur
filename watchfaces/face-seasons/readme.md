# Genart Seasons

Spring, summer, autumn, and winter washes with weather and Flavors.

[Catalog](README.md) · Seasons template

## Identity

| | |
|--|--|
| Slug | `seasons` |
| Package | `fr.geoking.face.seasons` |
| Module | `:watchfaces:face-seasons` |
| Engines | `SeasonSpringWash` · `SeasonSummerWash` · `SeasonAutumnWash` · `SeasonWinterWash` |
| Template | [`watchfaces/wff/watchface.seasons.template.xml`](wff/watchface.seasons.template.xml) |

## Editor

Palettes: **Spring · Summer · Autumn · Winter**.

Same clock axes as the shared faces (position, 12/24, Digital / Analog, type size, 20 season-tied time colors, fonts). Flavors: **Spring Digital · Autumn Digital · Winter Analog**.

Extras: `[WEATHER.*]` strip · season name under the complication · one `SHORT_TEXT` complication slot (defaults: sunrise/sunset, steps, unread notifications per Flavor).

## Play

Store listing is still in init.

- [Console](https://play.google.com/console/u/0/developers/8648842673731499425/app/4974012808802023576/app-dashboard) (`appId` 4974012808802023576)
- Init recorder: [`watchfaces/scripts/console_init/`](scripts/console_init/) — `npm run init-config -- --slug seasons` then `./replay.sh --slug seasons`
- Still manual: App content declarations, then `play_pipeline.py checklist --slug seasons`
- Listing pack: `doc/playstore/watchfaces/seasons/listings/1.0.0/`

## Previews

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/seasons/interactive.png) | ![ambient](../screenshots/watchfaces/seasons/ambient.png) | ![icon](../playstore/watchfaces/seasons/icon-512.png) | ![feature](../playstore/watchfaces/seasons/feature-graphic.png) |

### Seasons

| Spring | Summer | Autumn | Winter |
|:------:|:------:|:------:|:------:|
| ![Spring](face-seasons/src/main/res/drawable-nodpi/prev_palette_0.png) | ![Summer](face-seasons/src/main/res/drawable-nodpi/prev_palette_1.png) | ![Autumn](face-seasons/src/main/res/drawable-nodpi/prev_palette_2.png) | ![Winter](face-seasons/src/main/res/drawable-nodpi/prev_palette_3.png) |

### Flavors

| Spring Digital | Autumn Digital | Winter Analog |
|:--------------:|:--------------:|:-------------:|
| ![Spring Digital](face-seasons/src/main/res/drawable-nodpi/prev_flavor_spring_digital.png) | ![Autumn Digital](face-seasons/src/main/res/drawable-nodpi/prev_flavor_autumn_digital.png) | ![Winter Analog](face-seasons/src/main/res/drawable-nodpi/prev_flavor_winter_analog.png) |

Wear shots: `screenshots/watchfaces/seasons/wear/screen/{en,fr}/`. Encode a loop with `watchfaces/scripts/encode_loop_videos.sh` after a full `bakeWffAssets` if `loop.mp4` is missing.

## Commands

```bash
./gradlew bakeWffAssets -PwffBakeSlug=seasons
./gradlew validateWffXml -PwffXmlSlug=seasons
./gradlew validateWffMemory -PwffMemorySlug=seasons
watchfaces/scripts/regen-assets.sh --face seasons
python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug seasons
```
