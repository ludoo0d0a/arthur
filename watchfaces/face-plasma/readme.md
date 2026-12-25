# Genart Plasma

Cosine-palette plasma wash on a dark dial — demo face for shader-wave Wear/WFF baking
(`GenartEngineId.CosinePalettePlasma`, capability **frame sequence**).

WFF cannot run AGSL live; interactive motion is a short baked WebP
([`ShaderWaveWatchBakeConfig`](../watchface-core/src/main/kotlin/fr/geoking/arthur/genart/watchface/ShaderWaveWatchBakeConfig.kt)).

[Catalog](../README.md) · Shared-template face · based on shader wave #262

## Identity

| | |
|--|--|
| Slug | `plasma` |
| Package | `fr.geoking.face.plasma` |
| Module | `:watchfaces:face-plasma` |
| Engine | `GenartEngineId.CosinePalettePlasma` |
| Template | [`watchfaces/wff/watchface.template.xml`](../wff/watchface.template.xml) |

## Editor

Palettes: **Neon Spectrum · Ocean · Aurora Neon · Prism · Night Ambient**.

Shared editor axes match Aurora (position / display / type / colors / fonts / Flavors).

## Play

Demo / bake proof face — not yet on Play. Create a paid draft before CI upload.

## Previews

| Interactive | Ambient |
|:-----------:|:-------:|
| ![interactive](../../screenshots/watchfaces/plasma/interactive.png) | ![ambient](../../screenshots/watchfaces/plasma/ambient.png) |

### Palettes

| Neon Spectrum | Ocean | Aurora Neon | Prism | Night Ambient |
|:-------------:|:-----:|:-----------:|:-----:|:-------------:|
| ![p0](src/main/res/drawable-nodpi/prev_palette_0.png) | ![p1](src/main/res/drawable-nodpi/prev_palette_1.png) | ![p2](src/main/res/drawable-nodpi/prev_palette_2.png) | ![p3](src/main/res/drawable-nodpi/prev_palette_3.png) | ![p4](src/main/res/drawable-nodpi/prev_palette_4.png) |

Regenerate with:

```bash
./gradlew bakeWffAssets -PwffBakeSlug=plasma -PwffBakeFrameCount=10
./gradlew generateWatchFaceScreenshots
```
