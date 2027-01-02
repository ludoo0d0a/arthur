# Add a sellable watch face (WFF)

Each face is a **separate Wear / Watch Face Format APK** under `watchfaces/face-*`.
Genart is **baked at build time** into animated WebP + ambient PNG via
`:watchfaces:watchface-core` — face AABs are resource-only (`hasCode=false`).

Catalog recap: [`../watchfaces/README.md`](../watchfaces/README.md).  
Per-face docs: `watchfaces/face-<slug>/readme.md` ([aurora](../watchfaces/face-aurora/readme.md), [futurist](../watchfaces/face-futurist/readme.md), …).  
Missing / next features (logo, complications, settings, …): [`roadmap-watchfaces.md`](roadmap-watchfaces.md).

## Checklist

1. **Pick a watch-capable engine**  
   Prefer engines where `GenartRegistry.watchSafe(stableId)` is true (i.e.
   `watchFaceCapability != NotSuitable`). WFF cannot run AGSL live — motion is a
   baked still and/or WebP (`StillOnly` / `StillPlusLightAnimation` / `FrameSequence`).
   Example: `GenartEngineId.Aurora` or shader-wave `CosinePalettePlasma` (demo: `face-plasma`).

2. **Copy the Aurora module**
   ```bash
   cp -R watchfaces/face-aurora watchfaces/face-<slug>
   ```

3. **Register the module** in [`settings.gradle.kts`](../settings.gradle.kts):
   ```kotlin
   include(":watchfaces:face-<slug>")
   ```

4. **Rename identity** in `watchfaces/face-<slug>/`:
   | File | Change |
   |------|--------|
   | `build.gradle.kts` | `namespace` + `applicationId` → `fr.geoking.face.<slug>` |
   | `src/.../strings.xml` | `app_name`, `watch_face_name` |
   | Preview / launcher | `drawable-nodpi/watch_preview.png` + `playstore/watchfaces/<slug>/icon-512.png` |

5. **Register bake catalog** in
   [`WatchFaceScreenshotCatalog.kt`](../watchfaces/watchface-core/src/main/kotlin/fr/geoking/arthur/genart/watchface/WatchFaceScreenshotCatalog.kt):
   ```kotlin
   Entry(
       slug = "<slug>",
       config = GenartWatchFaceConfig(
           engineId = GenartEngineId.<YourEngine>,
           // Exactly 3 generation seeds → baked palette variants
           paletteGenerations = listOf(/* default */, /* alt */, /* alt */),
       ),
       paletteLabels = listOf("Label A", "Label B", "Label C"),
   ),
   ```
   Shared editor axes (position / display / type scale) live in
   [`WatchFaceCustomization`](../watchfaces/watchface-core/src/main/kotlin/fr/geoking/arthur/genart/watchface/WatchFaceCustomization.kt);
   override defaults on `GenartWatchFaceConfig` only when needed.

6. **Bake WFF assets** (needs `ffmpeg` or `cwebp`+`webpmux`):
   ```bash
   ./gradlew bakeWffAssets -PwffBakeSlug=<slug>
   # → genart_interactive_{0,1,2}.webp + ambient/thumb per palette
   # → hand_*.png, raw/watchface.xml (UserConfigurations), cfg_* strings
   ```
   Defaults: 360 px, 8 fps, 12 s loop (~96 frames × 3 palettes). Override with
   `-PwffBakeFrameCount=48` for faster iteration.

   Validate the generated XML against the official WFF XSD before building:
   ```bash
   ./gradlew validateWffXml -PwffXmlSlug=<slug>
   # or: watchfaces/scripts/wff-validate.sh --slug <slug>
   ```

7. **Build / install**
   ```bash
   ./gradlew :watchfaces:face-<slug>:assembleRelease
   adb install -r watchfaces/face-<slug>/build/outputs/apk/release/*.apk
   ```
   Use a **Wear OS 5/6** emulator or device. Android Studio: Watch Face run config,
   or set the face from the picker. Logcat filter: `runtime`.

8. **Visual checks**
   ```bash
   ./gradlew generateWatchFaceScreenshots
   # → screenshots/watchfaces/<slug>/{interactive,ambient}.png
   ```

9. **Memory footprint** (Google [play-validations](https://github.com/google/watchface/tree/main/play-validations); ambient ≤10 MB / active ≤100 MB)
   ```bash
   ./gradlew validateWffMemory -PwffMemorySlug=<slug>
   ```

10. **Play Console init** (create app + declarations) — engine in
    **geoking-tools** (`play-console-init/`); per-face config in
    `scripts/play-console/<slug>.json`:
   ```bash
   # once: ../geoking-tools/bin/link-scripts.sh  # exposes ./scripts/play-console-init.sh
   ./scripts/play-console-init.sh init-config --slug <slug>
   # edit scripts/play-console/<slug>.json (developerId, contact, declarations, …)
   ./scripts/play-console-init.sh login                 # leave Chrome open
   ./scripts/play-console-init.sh replay --slug <slug>  # or --config scripts/play-console/<slug>.json
   ./scripts/play-console-init.sh bootstrap --slug <slug> --app-id <APP_ID>
   ./scripts/play-console-init.sh replay --slug <slug> --listing
   ```
   Persist Play ids / URLs in
   `doc/playstore/watchfaces/<slug>/listings/1.0.0/manifest.json` under `playConsole`
   (include `optInUrl` from Internal testing → Testers → Copy link, with `/join?hl=en-US`).

11. **Wear OS form factor** (required before `wear:internal` exists)
    Open `playConsole.advancedDistribution`
    (`…/advanced-distribution?tab=releaseTypes`) → **Ajouter un facteur de forme** →
    **Wear OS**. Without this, CI fails with `Track not found: wear:internal`.

12. **Automated publication**
   ```bash
   python3 watchfaces/scripts/play_pipeline.py publish --generate --draft --slug <slug>
   python3 watchfaces/scripts/play_pipeline.py checklist --slug <slug>
   ```
   This automates asset generation, listing upload, and `wear:internal` release upload.
   The checklist command prints the remaining Console-only pages (content rating,
   data safety, trader status, etc.).

13. **CI** — [`.github/workflows/release-watchfaces.yml`](../.github/workflows/release-watchfaces.yml):
    add the slug to `FACES` in the `prepare` job. Workflow runs `bakeWffAssets` + `validateWffXml` + `validateWffMemory` before bundle.

14. **Docs** — add `watchfaces/face-<slug>/readme.md` (identity, editor, Play, previews) and a catalog row with preview in [`watchfaces/README.md`](../watchfaces/README.md).

15. **Editor wording (EN + FR)** — user-facing `cfg_*` / flavor / complication labels must follow the glossary in [`watchfaces/README.md`](../watchfaces/README.md#editor-wording-en--fr) and [`watchfaces/scripts/wff_editor_strings.py`](../watchfaces/scripts/wff_editor_strings.py). After bake (or when editing labels by hand):
    ```bash
    python3 watchfaces/scripts/wff_editor_strings.py sync --slug <slug>
    python3 watchfaces/scripts/wff_editor_strings.py check --slug <slug>
    ```
    Ship both `values/strings.xml` and `values-fr/strings.xml`. Do not leave French in the default EN file (or English option words in FR). Prefer plain marketing names over internal palette moods (`Night Ambient` → Soft Night, etc.).

## Debug on Wear OS 5/6

- Face modules are WFF → `DEBUG_SURFACE set-watchface` works when the package is installed.
- Debug applicationId is `fr.geoking.face.<slug>.debug`.
- No Activity / no `WatchFaceService` — “default activity not found” is expected for App run configs; use **Watch Face** launch or install + picker.

## Do not

- Put Kotlin / DEX in a face module (`hasCode` must stay `false`).
- Depend on `:watchfaces:watchface-core` from a face AAB (baker is build-time only).
- Use GIF or `SequenceImages` for genart loops (WebP + `AnimationController` only).
- Ship engines with `watchSafe = false`.
- Enable `isShrinkResources` on face modules (strips WFF assets).
