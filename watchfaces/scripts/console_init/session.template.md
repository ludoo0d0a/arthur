# Play Console init session — `<slug>`

Use this file while / after `./record.sh --slug <slug> --drive` (replay: `./replay.sh --slug <slug>`).

## Checklist

- [ ] `npm run init-config -- --slug <slug>`
- [ ] `./login.sh` (Chrome left open)
- [ ] Codegen / drive saved (optional) to `recordings/<slug>.*`
- [ ] App created (or replayed via `flows/_create.flow.json`)
- [ ] `appId` captured via `npm run bootstrap -- --slug <slug> --app-id …`
- [ ] App content declarations filled (see `configs/<slug>.json`)
- [ ] Listing uploaded via `npm run listing -- --slug <slug>`
- [ ] **No AAB** uploaded in this session

## Notes

```
appId:
opt-in URL (later):
```

## Commands

```bash
cd watchfaces/scripts/console_init
npm run init-config -- --slug <slug>
npm run bootstrap -- --slug <slug> --app-id <APP_ID>
npm run listing -- --slug <slug>
```
