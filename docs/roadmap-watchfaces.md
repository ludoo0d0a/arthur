# Watch faces (genart Wear)

Product backlog for sellable Wear OS faces under `watchfaces/face-*`.
Faces ship as **Watch Face Format** (resource-only) AABs; genart is baked to
animated WebP via `:watchfaces:watchface-core` + `:genart-engine` at build time.

**Goal:** keep each face a calm, battery-first genart dial that looks intentional on the wrist — then layer **optional** complications, branding, and settings without turning the face into a dashboard.

Catalog recap: [`../watchfaces/README.md`](../watchfaces/README.md). Per-face docs: `watchfaces/face-<slug>/readme.md`.  
How to ship a new listing: [`add-a-face.md`](add-a-face.md). Play drafts are **paid**.

Status: `idea` until shipped (then move to **Shipped** or strike through with a note).

## Principles

- Ambient first: frozen still + readable WFF `DigitalClock` in AOD; no busy chrome or strobing.
- Battery budget beats fidelity — WFF bake capped in `WffBakeConfig` (360 px, 8 fps, 12 s).
- Shared bake logic lives in `:watchfaces:watchface-core`; per-face modules stay thin (identity + assets).
- Complications and settings are opt-in WFF XML layers later, not forks per face.
- Paid listings stay one engine / one identity per APK (`fr.geoking.face.<slug>`).
- Wear OS 5/6 compatible (WFF only — no Canvas `WatchFaceService`).

## Shipped (foundation)

| Piece | Notes |
|-------|--------|
| Separate paid Play AABs | Aurora, Nebula, Fireflies, Silk, Seasons, Futurist (`face-*`, `hasCode=false`) |
| WFF dial | `res/raw/watchface.xml` + `PartAnimatedImage` (WebP) + ambient `PartImage` |
| Interactive genart | Pre-baked WebP from `GenartStillRenderer` (`bakeWffAssets`) |
| Ambient still | Muted PNG + ambient `DigitalClock` |
| Themed clock colors | Palette hex baked into `watchface.xml` |
| WFF user styles | Shared 4-setting engine: palette ×3, position, classic/analog, type scale |
| WFF Flavors | Companion presets (Digital / Digital Bold / Analog); `FlavorsSupported` |
| Analog XOR digital | Scene `ListConfiguration displayStyle` — never both clocks |
| Screenshots CI helper | `generateWatchFaceScreenshots` → `screenshots/watchfaces/<slug>/` |
| Play matrix upload | `.github/workflows/release-watchfaces.yml` |

## Backlog

### Logo / branding

Subtle identity without covering the art:

- [x] Per-face **Play / launcher logos** — `playstore/watchfaces/<slug>/icon-512.png` + `drawable-nodpi/watch_preview.png` (picker / adaptive icon)
- Small **on-face mark** or GeoKing lettermark (interactive only, or fade in on tap)
- Optional **wordmark** in companion preview (not on AOD)
- Consistent on-dial placement rules (corner vs under time) shared in `watchface-core`
- Keep ambient logo-free by default (battery + clutter)

### Complications

Add WFF complication slots that respect genart:

- [x] **Seasons face** — one `SHORT_TEXT` slot + per-Flavor `DefaultProviderPolicy` + `[WEATHER.*]` strip
- **Slots (other faces):** date, battery, steps / heart (permission-gated), weather, monochrome text
- Layout presets that leave the center art clear (edge / lower third)
- Ambient: monochrome / outlined complication drawables only
- Per-face defaults in catalog / `watchface.xml`

### Settings (WFF user styles)

Shared engine in `WatchFaceCustomization` + `watchfaces/wff/watchface.template.xml`
(four discrete editor settings; per-face defaults in catalog):

- [x] **Palette** — 3 baked genart art variants
- [x] **Time position** — upper / center / lower
- [x] **Display** — digital (numeric) / analog hands (XOR via `ListConfiguration`)
- [x] **Type size** — compact / classic / bold
- [x] **Time color** — theme `ColorConfiguration` color circles (20 swatches per face, varied luminosity)
- [x] **Time font** — Inter / Space Grotesk / Playfair Display / JetBrains Mono / Bebas Neue
- [x] **Flavors** — Digital / Digital Bold / Analog presets (official Flavors sample shape)
- Show / hide **seconds**; explicit 12h vs 24h (device sync already)
- Animation on/off (hide `PartAnimatedImage`)
- Complication visibility toggles

### Time & typography polish

- Date line under time (optional)
- Seconds tick without raising interactive fps budget
- Outline / shadow tokens tuned per face (still palette-driven)
- [x] Thin **analog** hands overlay (classic digital remains default)

### Interactions

- Tap zones: peek complications, cycle seed, show branding briefly
- Long-press → system editor (document; don’t fight Wear UX)
- No continuous drag controls (same discipline as TV: no sliders on wrist UI we own)

### Battery & ambient quality

- [x] **WFF XML gate** — `./gradlew validateWffXml` (official WFF XSD; CI on release)
- [x] **Memory footprint gate** — `./gradlew validateWffMemory` (Google play-validations; CI on release)
- User-selectable bake size / fps presets (Low / Balanced / Smooth)
- True AOD path review on round + square (Chin devices)
- Burn-in mitigation for static time (subtle shift) if needed on OLED

### Store & packaging

- Per-face Play listing copy, icon, feature graphic
- Wear screenshot set validated for WO-G5 (no device frames)
- Base price / promo policy documented once (today: paid drafts at ~1,99 €)
- Privacy / permissions declarations when complications need body sensors or location

### More faces

- Grow catalog from `GenartRegistry.watchSafeEngines()` only
  (`WatchFaceCapability` ≠ `NotSuitable`; WFF cannot run AGSL live — bake still/WebP)
- Screenshot catalog + CI matrix entry per slug (see [`add-a-face.md`](add-a-face.md))
- [x] **Genart Seasons** — Spring / Summer / Autumn / Winter wash engines + weather strip + season label
- [x] **Genart Futurist** — hand-authored HUD; Lit Lattice / Plasma Nova / Superdrive backgrounds
- [x] **Genart Plasma** (demo) — shader-wave `CosinePalettePlasma` short WebP bake + honest capability metadata
- Styles a prevoir:
  - minimalist
  - digital
  - analog
  - modern
  - zodiac / astro
  - luxury
  - retro
  - sport / fitness
  - black
  - hybrid
  - colored
  - neon
  - military
- Avoid shipping `watchSafe = false` engines on wrist

## Watch Face Format (Play)

Faces are **WFF resource-only** AABs. Genart motion is a **baked animated WebP** (`bakeWffAssets`), not a live Canvas renderer — required for Wear OS 5/6 and Play.

| Piece | Notes |
|------|--------|
| Format | `PartAnimatedImage` + WebP + ambient PNG + `DigitalClock` |
| Bake | `./gradlew bakeWffAssets` (`WffBakeConfig`: 360 px / 8 fps / 12 s) |
| Validate | `./gradlew validateWffXml` (WFF XSD) + `./gradlew validateWffMemory` (Google [play-validations](https://github.com/google/watchface/tree/main/play-validations)) + Wear OS 5/6 emulator |

## Out of scope (for now)

- Live Compose `GenartEffectCanvas` on Wear (stay on `GenartStillRenderer` for non-Play / pre-WFF)
- In-face IAP / ads (the APK itself is the paid product)
- Phone Control Plane as required companion for v1 settings (system editor first)
- Bundling multiple `applicationId`s in one module
