# Android TV screenshots

Play Store TV listing shots and docs live under `screenshots/tv/{en,fr}/`.

## Spec

| Property | Value |
|----------|-------|
| Size | **1920×1080** landscape PNG |
| Layout density | **960×540 dp @ xhdpi** (real 1080p TV) |
| Locales | `fr` (primary) + `en` |
| Method | Robolectric + Roborazzi (`:androidApp:generateTvScreenshots`) |
| Qualifiers | `w960dp-h540dp-land-television-xhdpi` |

Emulator capture is preferred when `/dev/kvm` is available; this repo’s repeatable
path is the Roborazzi task above (same stack as phone screenshots).

## Regenerate

Run **one locale per Gradle invocation** (mid-process `setQualifiers` breaks
Activity focus). Example:

```bash
./gradlew :androidApp:generateTvScreenshots -PscreenshotLocales=en
./gradlew :androidApp:generateTvScreenshots -PscreenshotLocales=fr
```

Outputs overwrite `screenshots/tv/{lang}/01_….png` … `17_….png`.

PNGs are laid out in a fixed **960×540 dp** box (real TV dp), then scaled to
**1920×1080 px** for the store asset size. Focus rings come from **genuine
Compose focus** (asserted before capture); D-pad navigation is covered by
`TvDpadNavigationTest`.

## Notes / limitations

- **Prices**: boutique / paywall shots inject formatted prices via
  `FakePurchasesGateway` **in the screenshot test only** — not production code.
  Real Play Billing prices may differ on device.
- **Genart**: ambient shots use pre-baked still PNGs from `screenshots/#N-*.png`
  so Roborazzi stays offline (no live shader animation).
- **Music chrome**: `FeatureFlag.musicEnabled` is currently off, so ambient mute
  controls are hidden; the details (info) button is the focused TV chrome.
- **Focus chrome**: dual teal ring via `drawWithContent` + real FocusRequester /
  D-pad. No production `LocalTvScreenshotFocusedTag` override.
- **Robolectric NATIVE**: `GraphicsMode.NATIVE` breaks FocusRequester in this
  harness, so captures use non-NATIVE + post-scale to 1920×1080.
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
| 16 | `16_settings_scrolled.png` | Settings scrolled (quote provider focused) |
| 17 | `17_control_plane_settings_focus.png` | Header settings via D-pad |
