# Seasons recording session log

Use this file while / after `./record.sh --slug seasons --drive` (replay: `./replay.sh --slug seasons`).

## Status

- [ ] `./login.sh` — real Chrome Google login into `./profile/` (not Playwright)
- [ ] Codegen saved to `seasons.codegen.spec.js`
- [ ] Paid app **Genart Seasons** created
- [ ] `appId` captured via `npm run bootstrap -- --slug seasons --app-id …`
- [ ] App content declarations filled (see `configs/seasons.json`)
- [ ] Listing uploaded via `npm run listing -- --slug seasons`
- [ ] No AAB uploaded (init only)

## Captured values

```
appId=
dashboard=
notes=
```

## After create

```bash
cd scripts/playstore/watchface_console_init
npm run bootstrap -- --slug seasons --app-id <APP_ID>
npm run listing -- --slug seasons
```
