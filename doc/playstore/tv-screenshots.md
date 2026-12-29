# Android TV screenshots

Play Store TV listing shots and docs live under `screenshots/tv/{en,fr}/`.

## Spec

| Property | Value |
|----------|-------|
| Size | **1920×1080** landscape PNG |
| Locales | `fr` (primary) + `en` |
| Method | Robolectric + Roborazzi (`:androidApp:generateTvScreenshots`) |
| Qualifiers | `w1920dp-h1080dp-land-television-mdpi` |

Emulator capture is preferred when `/dev/kvm` is available; this repo’s repeatable
path is the Roborazzi task above (same stack as phone screenshots).

## Regenerate

```bash
./gradlew :androidApp:generateTvScreenshots -PscreenshotLocales=en,fr
# or:
./gradlew :androidApp:generateTvScreenshots -PscreenshotLocales=all
```

Outputs overwrite `screenshots/tv/{lang}/01_….png` … `15_….png`.

## Notes / limitations

- **Prices**: boutique / paywall shots inject formatted prices via
  `FakePurchasesGateway` **in the screenshot test only** — not production code.
  Real Play Billing prices may differ on device.
- **Genart**: ambient shots use pre-baked still PNGs from `screenshots/#N-*.png`
  so Roborazzi stays offline (no live shader animation).
- **Music chrome**: `FeatureFlag.musicEnabled` is currently off, so ambient mute
  controls are hidden; the details (info) button is the focused TV chrome.
- **Focus chrome**: dual teal ring is drawn with `drawWithContent` (Roborazzi does
  not reliably rasterize `Modifier.border`). Screenshot tests also set
  `LocalTvScreenshotFocusedTag` so the ring paints when Compose focus drops after
  real-time sleeps; D-pad unit tests assert real focus separately.
- Physical TV / remote verification is still recommended for 3 m readability.
  Emulator/`/dev/kvm` was unavailable on the capture VM.

## Screen inventory (code)

| # | File | Composable / surface |
|---|------|----------------------|
| 01 | `01_universe_picker.png` | `UniversePickerScreen` |
| 02 | `02_control_plane.png` | `TvControlPlaneContent` home |
| 03 | `03_control_plane_museum.png` | Museum sub-packs |
| 04 | `04_control_plane_genart.png` | Genart topics |
| 05 | `05_ambient.png` | `AmbientScreenContent` + focused details |
| 06 | `06_ambient_details.png` | `ArtworkDetailScreen` |
| 07 | `07_marketplace.png` | `MarketplaceScreen` boutique |
| 08 | `08_marketplace_pack.png` | Pack buy preview |
| 09 | `09_premium_paywall.png` | `PremiumPaywallScreen` |
| 10 | `10_settings.png` | `SettingsScreen` main |
| 11 | `11_settings_rotation.png` | Rotation interval sub-page |
| 12 | `12_settings_ambient_sound.png` | Ambient sound (TV discrete steps) |
| 13 | `13_pairing.png` | `TvLanPairingHostScreen` |
| 14 | `14_update_dialog.png` | `UpdateAvailableDialog` |
| 15 | `15_ambient_nebula.png` | Extra ambient still (locale-mirrored) |
