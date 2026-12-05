# Watchface Play Console init recorder

Record / replay **register + init** for a new paid Genart watchface on Play Console
(create app + declarations). Store listing media/text is uploaded via the existing
Play API scripts — not Playwright file pickers.

**Sample config:** [`configs/seasons.json`](configs/seasons.json) (Genart Seasons).

**Out of scope:** AAB upload, `wear:internal`, production. Use
`python3 scripts/playstore/watchface_play_pipeline.py` after init.

## Setup (once)

```bash
cd scripts/playstore/watchface_console_init
npm install
./login.sh
```

**Google sign-in must use real Chrome**, not Playwright. Automated Chromium is
rejected with “This browser or app may not be secure”.

1. `./login.sh` opens **Google Chrome** with `./profile/` + CDP `:9222`.
2. Sign in (+ 2FA) until Play Console loads — **leave Chrome open**.
3. `./record.sh --slug seasons --drive` attaches over CDP (keeps your session),
   creates the app and writes a replayable flow.
4. Canonical flow (committed): [`flows/seasons.flow.json`](flows/seasons.flow.json)
   — role/text + xpath, `{{appName}}` / `{{package}}` placeholders.
5. Later: `./replay.sh --slug seasons` replays that flow (CDP, Chrome left open).

## Record Seasons (first face / UI drift)

```bash
./login.sh                           # leave Chrome OPEN
./record.sh --slug seasons --drive   # capture create-app flow
./record.sh --slug seasons --declarations  # fill + capture declarations
./replay.sh --slug seasons                 # replay create-app
./replay.sh --slug seasons --declarations  # replay declarations
```

1. Checklist prints from `configs/seasons.json` — keep it visible.
2. Drive attaches to your logged-in Chrome and walks Create app + captures selectors.
3. Create **paid** app **Genart Seasons**, then fill App content declarations
   (trader, IARC, data safety = no collection, no ads, no advertising ID, …).
4. **Do not** upload an AAB.
5. Save codegen output (default `recordings/seasons.codegen.spec.js`).
6. Optionally copy [`seasons.session.template.md`](seasons.session.template.md) → `recordings/seasons.session.md` and tick boxes.
7. Copy `appId` from the dashboard URL `…/app/<APP_ID>/…` and bootstrap:

```bash
npm run bootstrap -- --slug seasons --app-id <APP_ID>
```

8. Upload listing via API:

```bash
npm run listing -- --slug seasons
```

Guided headed pass without codegen (pauses each step):

```bash
npm run replay:guided -- --slug seasons
```

## New watchface (reuse)

```bash
cp configs/seasons.json configs/<slug>.json
# edit: slug, package, appName, listingsDir paths if needed
npm run checklist -- --slug <slug>
./record.sh --slug <slug> --drive          # re-record if Console UI changed
./replay.sh --slug <slug>                  # or replay existing flow
npm run bootstrap -- --slug <slug> --app-id <APP_ID>
npm run listing -- --slug <slug>
```

If selectors broke after a Google UI change: re-run `./record.sh --drive`, then fold the
new capture into `flows/` (prefer `getByRole` / `getByLabel` over CSS).

## Commands

| Command | Purpose |
|---------|---------|
| `./login.sh` | Real Chrome + CDP `:9222` (leave open) |
| `npm run checklist -- --slug seasons` | Print declaration answers + Console steps |
| `./record.sh --slug seasons --drive` | Create app + capture flow over CDP |
| `./record.sh --slug seasons --declarations` | Fill App content declarations + record flow |
| `./replay.sh --slug seasons` | Replay `flows/<slug>.flow.json` (create app) |
| `./replay.sh --slug seasons --declarations` | Replay `flows/<slug>.declarations.flow.json` |
| `npm run bootstrap -- --slug seasons --app-id N` | Write `playConsole` into listing manifest + config |
| `npm run listing -- --slug seasons` | `watchface_gen_listing_assets` + `watchface_publish_listings --draft` |

Python equivalent for bootstrap:

```bash
python3 scripts/playstore/watchface_play_pipeline.py bootstrap \
  --slug seasons --app-id <APP_ID>
```

## Declaration defaults (WFF faces)

See `configs/seasons.json` → `declarations`. Highlights:

- Paid app, category Personalization
- Privacy: `https://arthur.geoking.fr/privacy.html`
- No ads, no Advertising ID, no health/gov/finance
- Data safety: **does not** collect/share required user data (do not reuse Arthur phone `data_safety.csv`)
- Target age: all ages including minors (COPPA cert; not Teacher Approved)
- Trader: yes (GeoKing)
- IARC: All other app types / Everyone-equivalent

## Layout

```
watchface_console_init/
  configs/seasons.json     # answers + consoleSteps
  flows/                   # committed replayable JSON
  profile/                 # Google session (gitignored)
  recordings/              # local captures (gitignored except .gitkeep)
  login.sh
  record.sh                # capture / fill
  replay.sh                # replay saved flows
  replay.mjs               # guided headed checklist pass
  scripts/
    checklist.mjs
    bootstrap-app-id.mjs
    listing-via-api.mjs
    lib.mjs
```
