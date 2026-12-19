# Arthur (ART'hur)

Arthur is ambient art for Android: configure rotations on your phone, then enjoy museum works, photos, genart, and fractals on **Android Auto** and **Android TV**.

Phone is the Control Plane; Auto and TV are the Canvases. One App Shell APK.

Domain language: [`CONTEXT.md`](CONTEXT.md) · Decisions: [`docs/adr/`](docs/adr/) · Genart ideas: [`docs/roadmap-genart.md`](docs/roadmap-genart.md) · Watch faces: [`watchfaces/README.md`](watchfaces/README.md) ([roadmap](docs/roadmap-watchfaces.md)) · Museum Sources: [`docs/roadmap-museum-sources.md`](docs/roadmap-museum-sources.md) · Street art: [`docs/roadmap-streetart-sources.md`](docs/roadmap-streetart-sources.md) · Royalty-Free Audio: [`docs/roadmap-royalty-free-music-sources.md`](docs/roadmap-royalty-free-music-sources.md) · Roadmap: [`docs/roadmap.md`](docs/roadmap.md)

## Modules

| Module | Role |
|--------|------|
| `:shared` | KMP Content Engine, pairing codec, Sources |
| `:fractal` | Fractal Presets / Custom Fractal gates (Julius extract later) |
| `:genart-engine` | Procedural Compose Canvas engines (particles, tunnel, tonal geometry, …) — shared by App Shell and Wear faces |
| `:androidApp` | Phone UI, Media service, Dream + ambient launcher |
| `:watchfaces:watchface-core` | WFF bake + screenshots (genart stills → WebP/PNG) |
| `:watchfaces:face-aurora` | Aurora WFF face (`fr.geoking.face.aurora`) — [`watchfaces/aurora.md`](watchfaces/aurora.md) |
| `:watchfaces:face-nebula` | Nebula WFF face (`fr.geoking.face.nebula`) — [`watchfaces/nebula.md`](watchfaces/nebula.md) |
| `:watchfaces:face-fireflies` | Fireflies WFF face (`fr.geoking.face.fireflies`) — [`watchfaces/fireflies.md`](watchfaces/fireflies.md) |
| `:watchfaces:face-silk` | Silk WFF face (`fr.geoking.face.silk`) — [`watchfaces/silk.md`](watchfaces/silk.md) |
| `:watchfaces:face-seasons` | Seasons WFF face (`fr.geoking.face.seasons`) — [`watchfaces/seasons.md`](watchfaces/seasons.md) |
| `:watchfaces:face-futurist` | Futurist WFF face (`fr.geoking.face.futurist`) — [`watchfaces/futurist.md`](watchfaces/futurist.md) |

Watch-face catalog: [`watchfaces/README.md`](watchfaces/README.md). Per-face docs: `watchfaces/<slug>.md`.  
Bake: `./gradlew bakeWffAssets` · screenshots: `./gradlew generateWatchFaceScreenshots` · new face: [`docs/add-a-face.md`](docs/add-a-face.md).

Play deploy (per face listing): GitHub Actions **Release watch faces to Play Store** (`.github/workflows/release-watchfaces.yml`).

## Build

```bash
export JAVA_HOME="$HOME/.sdkman/candidates/java/21.0.2-open"
./gradlew :shared:testAndroidHostTest :fractal:testDebugUnitTest :genart-engine:testDebugUnitTest :androidApp:assembleFullDebug
```

## Tests

- Unit: `./gradlew :shared:testAndroidHostTest :fractal:testDebugUnitTest :genart-engine:testDebugUnitTest`
- UI: `./gradlew :androidApp:connectedDebugAndroidTest` (emulator)
- E2E (phone): `maestro test maestro/smoke.yaml`
- Android Auto (DHU): `./scripts/debug-play-dhu.sh --logcat` — see [`docs/android-auto-dhu-debug.md`](docs/android-auto-dhu-debug.md)

## Release spine

```bash
../geoking-tools/templates/bootstrap-new-app.sh --package fr.geoking.arthur --name Arthur
```

## Privacy / web

Static site in `website/` (monorepo), published on Cloudflare Workers (`wrangler.jsonc`, no npm build). Pattern: geoking-tools skill **gk-website-sync** (Scora-style sync).

- Hosting: https://arthur.geoking.fr
- Privacy: https://arthur.geoking.fr/privacy.html
- Deploy CI: `.github/workflows/cloudflare-pages.yml` on `website/**`
- Screenshot sync CI: `.github/workflows/website-screenshots.yml`

```bash
# Roborazzi → website/assets (via geoking-tools fill_website_screenshots.py)
./gradlew generateWebsiteScreenshots -PscreenshotLocales=en,fr
# or copy-only:
./scripts/fill_website_screenshots.py

npx wrangler dev      # local preview
npx wrangler deploy   # manual ship
```

Firebase project (Analytics / Crashlytics only): `arthur-geoking`.

## Screenshots (Roborazzi)

Same stack as Scora (Robolectric + Roborazzi 1.69.0, 411×891 dp @ xxhdpi):

```bash
export JAVA_HOME="$HOME/.sdkman/candidates/java/21.0.2-open"
./gradlew :androidApp:generatePhoneScreenshots -PscreenshotLocales=en,fr
./gradlew :androidApp:generatePhoneScreenshotsFramed -PscreenshotLocales=en,fr
```

Output: `screenshots/phone/{lang}/` and `screenshots/phone/framed/{lang}/`. Map into the landing via `website/screenshot-sources.json`.
