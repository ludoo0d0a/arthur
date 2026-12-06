# Watchface Play Console init recorder

Record / replay **register + init** for a new paid Genart watchface on Play Console
(create app + declarations). Store listing media/text is uploaded via the existing
Play API scripts — not Playwright file pickers.

**Stable config template:** [`configs/_template.json`](configs/_template.json)  
Generate a per-face config with `npm run init-config -- --slug <slug>` (fills slug /
package / appName / listingsDir / appId from the watchface listing manifest).

**Stable create / declarations flows:** [`flows/_create.flow.json`](flows/_create.flow.json),
[`flows/_declarations.flow.json`](flows/_declarations.flow.json) (placeholders
`{{appName}}` / `{{package}}` / `{{appId}}` / `{{homeUrl}}`).

**Architecture:** page control lives in [`scripts/engine/`](scripts/engine/)
(`PageEngine` + `FlowRunner`); flow/step data stays in [`flows/*.json`](flows/)
(see [`flows/_ops.schema.json`](flows/_ops.schema.json)). Configs stay in
[`configs/`](configs/).

**Before first CI upload:** enable Wear OS form factor (creates `wear:internal`):
Paramètres avancés → Facteurs de forme →
`…/advanced-distribution?tab=releaseTypes` → **Ajouter un facteur de forme** → **Wear OS**.

**Out of scope:** AAB upload, production. Use
`python3 watchfaces/scripts/play_pipeline.py` after Wear form factor + init.

## Setup (once)

```bash
cd watchfaces/scripts/console_init
npm install
./login.sh
```

**Google sign-in must use real Chrome**, not Playwright. Automated Chromium is
rejected with “This browser or app may not be secure”.

1. `./login.sh` opens **Google Chrome** with `./profile/` + CDP `:9222`.
2. Sign in (+ 2FA) until Play Console loads — **leave Chrome open**.
3. `npm run init-config -- --slug <slug>` writes `configs/<slug>.json` from `_template.json`.
4. `./record.sh --slug <slug> --drive` attaches over CDP (keeps your session),
   creates the app and writes a replayable flow — **or** skip record and replay the
   stable `_create` flow.
5. Later: `./replay.sh --slug <slug>` runs the **full pipeline** (create →
   declarations → store-settings → paid-app → listing API), skipping stages
   already done (`flows/_pipeline.json`).

## New watchface

```bash
cd watchfaces/scripts/console_init
npm run init-config -- --slug <slug>
./login.sh                           # leave Chrome OPEN
./replay.sh --slug <slug>            # create app via stable _create flow
# or re-record if Console UI drifted:
./record.sh --slug <slug> --drive
./record.sh --slug <slug> --declarations
./replay.sh --slug <slug> --declarations
```

1. Checklist prints from `configs/<slug>.json` — keep it visible.
2. Create **paid** app (name from config), then fill App content declarations
   (trader, IARC, data safety = no collection, no ads, no advertising ID, …).
3. **Do not** upload an AAB.
4. Optionally copy [`session.template.md`](session.template.md) → `recordings/<slug>.session.md`.
5. Copy `appId` from the dashboard URL `…/app/<APP_ID>/…` and bootstrap:

```bash
npm run bootstrap -- --slug <slug> --app-id <APP_ID>
```

6. Upload listing via API:

```bash
npm run listing -- --slug <slug>
```

Guided headed pass without codegen (pauses each step):

```bash
npm run replay:guided -- --slug <slug>
```

If selectors broke after a Google UI change: re-run `./record.sh --drive`, then fold the
new capture into `flows/_create.flow.json` / `flows/_declarations.flow.json`
(prefer `getByRole` / `getByLabel` over CSS).

## Commands

| Command | Purpose |
|---------|---------|
| `npm run init-config -- --slug X` | Copy `_template.json` → `configs/X.json` (manifest-aware) |
| `./login.sh` | Real Chrome + CDP `:9222` (leave open) |
| `npm run checklist -- --slug X` | Print declaration answers + Console steps |
| `./record.sh --slug X --drive` | Create app + capture flow over CDP |
| `./record.sh --slug X --declarations` | Fill App content declarations + record flow |
| `./replay.sh --slug X` | Full pipeline (skip done stages) |
| `./replay.sh --slug X --create` | Create-app flow only |
| `./replay.sh --slug X --from declarations` | Pending declarations only (`Commencer` + Attention requise) |
| `./replay.sh --slug X --force` | Full pipeline without skips |
| `npm run bootstrap -- --slug X --app-id N` | Write `playConsole` into listing manifest + config |
| `npm run listing -- --slug X` | `gen_listing_assets` + `publish_listings --draft` |

Python equivalent for bootstrap:

```bash
python3 watchfaces/scripts/play_pipeline.py bootstrap \
  --slug <slug> --app-id <APP_ID>
```

## Declaration defaults (WFF faces)

See `configs/_template.json` → `declarations`. Highlights:

- Paid app, category Personalization
- Privacy: `https://arthur.geoking.fr/privacy.html`
- No ads, no Advertising ID, no health/gov/finance
- Data safety: **does not** collect/share required user data (do not reuse Arthur phone `data_safety.csv`)
- Target age: all ages including minors (COPPA cert; not Teacher Approved)
- Trader: yes (GeoKing)
- IARC: All other app types / Everyone-equivalent

## Layout

```
console_init/
  configs/_template.json   # stable answers + consoleSteps
  configs/<slug>.json      # generated via init-config
  flows/_create.flow.json  # stable create-app replay
  flows/_declarations…     # stable declarations replay
  profile/                 # Google session (gitignored)
  recordings/              # local captures (gitignored except .gitkeep)
  login.sh
  record.sh                # capture / fill
  replay.sh                # replay saved / stable flows
  replay.mjs               # guided headed checklist pass
  scripts/
    init-config.mjs
    checklist.mjs
    bootstrap-app-id.mjs
    listing-via-api.mjs
    lib.mjs
```
