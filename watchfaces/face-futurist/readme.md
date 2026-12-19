# Genart Futurist

Sci-fi lattices and plasma glows, read as a HUD of hour blocks plus minute and second bars.

[Catalog](README.md) · Hand-authored WFF

## Identity

| | |
|--|--|
| Slug | `futurist` |
| Package | `fr.geoking.face.futurist` |
| Module | `:watchfaces:face-futurist` |
| Backgrounds | `GenartEngineId.LitLattice` · `PlasmaNova` · `Superdrive` |
| Source | Hand-written [`watchfaces/face-futurist/src/main/res/raw/watchface.xml`](face-futurist/src/main/res/raw/watchface.xml) |
| Marker | `watchfaces/face-futurist/.hand-authored` |

Bake scripts stay in `WatchFaceScreenshotCatalog` so stills, loop video, and Play assets work. They write `genart_{interactive,ambient,thumb}_{0,1,2}` and `watch_preview.png`, and **never** rewrite `watchface.xml`, `strings.xml`, bitmap fonts, or hands.

## Editor

This face does **not** use the shared palette / analog / font / Flavor editor.

| Option | Values | Default |
|--------|--------|---------|
| Background | Lit Lattice · Plasma Nova · Superdrive | Lit Lattice |
| Palette | Theme · Ice · Violet · Gold · Silver | Theme (HUD colors match the background) |
| Format | HUD · Digital | HUD |

**Digital** shows numeric time at the bottom (`hh:mm`, device 12/24). Ambient freezes a muted still with a readable clock.

## Play

Store listing is still in init (no public tester join URL in the listing manifest yet).

- [Console](https://play.google.com/console/u/0/developers/8648842673731499425/app/4972255114237647060/app-dashboard) (`appId` 4972255114237647060)
- Listing pack: `doc/playstore/watchfaces/futurist/listings/1.0.0/`

## Previews

| Interactive | Ambient | Icon | Feature graphic |
|:-----------:|:-------:|:----:|:---------------:|
| ![interactive](../screenshots/watchfaces/futurist/interactive.png) | ![ambient](../screenshots/watchfaces/futurist/ambient.png) | ![icon](../playstore/watchfaces/futurist/icon-512.png) | ![feature](../playstore/watchfaces/futurist/feature-graphic.png) |

### Backgrounds

| Lit Lattice | Plasma Nova | Superdrive |
|:-----------:|:-----------:|:----------:|
| ![Lit Lattice](face-futurist/src/main/res/drawable-nodpi/prev_background_0.png) | ![Plasma Nova](face-futurist/src/main/res/drawable-nodpi/prev_background_1.png) | ![Superdrive](face-futurist/src/main/res/drawable-nodpi/prev_background_2.png) |

### Palettes (Lit Lattice)

| Theme | Ice | Violet | Gold | Silver |
|:-----:|:---:|:------:|:----:|:------:|
| ![Theme](face-futurist/src/main/res/drawable-nodpi/prev_palette_0.png) | ![Ice](face-futurist/src/main/res/drawable-nodpi/prev_palette_1.png) | ![Violet](face-futurist/src/main/res/drawable-nodpi/prev_palette_2.png) | ![Gold](face-futurist/src/main/res/drawable-nodpi/prev_palette_3.png) | ![Silver](face-futurist/src/main/res/drawable-nodpi/prev_palette_4.png) |

### Format

| HUD | Digital |
|:---:|:-------:|
| ![HUD](face-futurist/src/main/res/drawable-nodpi/prev_format_0.png) | ![Digital](face-futurist/src/main/res/drawable-nodpi/prev_format_1.png) |

Wear shots: `screenshots/watchfaces/futurist/wear/screen/{en,fr}/`. Encode a loop with `watchfaces/scripts/encode_loop_videos.sh` after bake if `loop.mp4` is missing.

Keep `res/` to what `watchface.xml`, `AndroidManifest.xml`, and `watch_face_info.xml` reference.

## Commands

```bash
./gradlew bakeWffAssets -PwffBakeSlug=futurist
./gradlew validateWffXml -PwffXmlSlug=futurist
./gradlew validateWffMemory -PwffMemorySlug=futurist
watchfaces/scripts/regen-assets.sh --face futurist
python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug futurist
```
