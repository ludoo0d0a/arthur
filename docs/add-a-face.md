# Add a sellable watch face

Each face is a **separate Wear APK** under `watchfaces/`, sharing `:genart-engine` via `:watchfaces:watchface-core`.

Missing / next features (logo, complications, settings, …): [`roadmap-watchfaces.md`](roadmap-watchfaces.md).

## Checklist

1. **Pick a watch-safe engine**  
   Prefer engines where `GenartRegistry.watchSafe(stableId)` is true (`GenartRegistry.watchSafeEngines()`). Example: `GenartEngineId.Aurora` / `genart.aurora`.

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
   | `AndroidManifest.xml` | service class name if renamed |
   | `src/.../strings.xml` | `app_name`, `watch_face_name` |
   | Kotlin package dir | `fr/geoking/face/<slug>/` |
   | Preview / launcher drawables | `drawable-nodpi/watch_preview.png` + `playstore/watchfaces/<slug>/icon-512.png` |

5. **Register screenshot catalog** in
   [`WatchFaceScreenshotCatalog.kt`](../watchfaces/watchface-core/src/main/kotlin/fr/geoking/arthur/genart/watchface/WatchFaceScreenshotCatalog.kt):
   ```kotlin
   Entry(
       slug = "<slug>",
       config = GenartWatchFaceConfig(
           engineId = GenartEngineId.<YourEngine>,
           generation = /* distinct seed */,
           interactiveFramePeriodMs = 100L,
           bakeSizePx = 320,
       ),
   ),
   ```
   Point the face service at that entry (same as Aurora).

6. **Build**
   ```bash
   ./gradlew :watchfaces:face-<slug>:assembleDebug
   ```

7. **Bake visual-check screenshots**
   ```bash
   ./gradlew generateWatchFaceScreenshots
   # → screenshots/watchfaces/<slug>/interactive.png
   # → screenshots/watchfaces/<slug>/ambient.png
   ```

8. **Install on Wear** and set as active watch face.

9. **Play Console** — create a **paid** draft app with `applicationId` `fr.geoking.face.<slug>` (same developer account / Play SA as Arthur). Set base price under *Monétiser → Tarification de l'application* before first publish (free→paid is irreversible after publish).

10. **CI deploy** — [`.github/workflows/release-watchfaces.yml`](../.github/workflows/release-watchfaces.yml) matrix-uploads faces via `gk-release-play`:
    - Push to `main` touching `watchfaces/**` / `genart-engine/**`, or
    - **Actions → Release watch faces to Play Store → Run workflow** (optional `faces=aurora,nebula`).
    - Add the new slug to the workflow `ALL` JSON in the `prepare` job.
    - Reuses Arthur `KEYSTORE_*` + `PLAY_SERVICE_ACCOUNT_JSON` secrets.

## Do not

- Put multiple `applicationId`s in one module.
- Use live Compose `GenartEffectCanvas` on the watch — stick to `GenartStillRenderer` via `:watchfaces:watchface-core`.
- Ship engines with `watchSafe = false`.
- Host a second copy of genart outside `:genart-engine`.
