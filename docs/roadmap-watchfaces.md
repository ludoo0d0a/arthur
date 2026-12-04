# Watch faces (genart Wear)

Product backlog for sellable Wear OS faces under `watchfaces/face-*`, sharing `:genart-engine` via `:watchfaces:watchface-core`.

**Goal:** keep each face a calm, battery-first genart dial that looks intentional on the wrist — then layer **optional** complications, branding, and settings without turning the face into a dashboard.

How to ship a new listing: [`add-a-face.md`](add-a-face.md). Play drafts are **paid**.

Status: `idea` until shipped (then move to **Shipped** or strike through with a note).

## Principles

- Ambient first: frozen still + readable time in AOD; no busy chrome or strobing.
- Battery budget beats fidelity — bake size / fps already capped in `GenartWatchFaceConfig`.
- Shared behavior lives in `:watchfaces:watchface-core`; per-face modules stay thin (config + identity).
- Complications and settings are opt-in layers on the same renderer, not forks per face.
- Paid listings stay one engine / one identity per APK (`fr.geoking.face.<slug>`).

## Shipped (foundation)

| Piece | Notes |
|-------|--------|
| Separate paid Play APKs | Aurora, Nebula, Fireflies, Silk (`face-*`) |
| `GenartWatchFaceService` | Canvas digital face; empty style schema + empty complication slots |
| Interactive genart | `GenartStillRenderer.drawFrame` + `WatchFaceAnimation` |
| Ambient still | Muted frozen bake + digital time |
| Themed clock | `WatchFaceTimeStyle` (palette-derived color / weight) |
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

`ComplicationSlotsManager` is empty today — add slots that respect genart:

- **Slots:** date, battery, steps / heart (permission-gated), weather, monochrome text
- Layout presets that leave the center art clear (edge / lower third)
- Ambient: monochrome / outlined complication drawables only
- Editor highlight layer (`renderHighlightLayer`) so the Wear editor shows slot bounds
- Per-face defaults in `GenartWatchFaceConfig` (which slots, bounding boxes)

### Settings (UserStyle + editor)

`UserStyleSchema` is empty — expose a small, TV/remote-safe set of discrete options:

- Show / hide **seconds**; 12h vs 24h
- Time **position** (center / lower) and size steps
- Animation **intensity** or pause interactive motion
- Palette / **generation** variant (seed presets, not free-form)
- Complication visibility toggles
- Optional on-watch **editor activity** or system style UI only (prefer system first)

### Time & typography polish

- Date line under time (optional)
- Seconds tick without raising interactive fps budget
- Outline / shadow tokens tuned per face (still palette-driven)
- Optional thin **analog** hands overlay (digital remains default)

### Interactions

- Tap zones: peek complications, cycle seed, show branding briefly
- Long-press → system editor (document; don’t fight Wear UX)
- No continuous drag controls (same discipline as TV: no sliders on wrist UI we own)

### Battery & ambient quality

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
- Screenshot catalog + CI matrix entry per slug (see [`add-a-face.md`](add-a-face.md))
- Avoid shipping `watchSafe = false` engines on wrist

## Blocker: Watch Face Format (Play)

As of **14 Jan 2026**, Play rejects uploads that are not [Watch Face Format](https://developer.android.com/training/wearables/wff) (HTTP 400 on `bundles.upload`). Our faces are Jetpack `WatchFaceService` + Canvas (`GenartStillRenderer`) — builds succeed, **Play internal/production upload fails**.

| Path | Notes |
|------|--------|
| Migrate each face to **WFF** | Required to ship on Play; declarative XML + assets |
| Keep Canvas faces for sideload / internal APK | Not publishable on Play |
| Genart motion under WFF | Limited — prefer baked animation frames / photo sequences / static stills unless WFF gains richer custom draw |

Until WFF packaging lands, CI `release-watchfaces.yml` will fail at Play upload even when the AAB builds.

## Out of scope (for now)

- Live Compose `GenartEffectCanvas` on Wear (stay on `GenartStillRenderer` for non-Play / pre-WFF)
- In-face IAP / ads (the APK itself is the paid product)
- Phone Control Plane as required companion for v1 settings (system editor first)
- Bundling multiple `applicationId`s in one module
