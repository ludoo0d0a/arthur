# Pinterest API — Trial access submission

Developer docs: [API v5 introduction](https://developers.pinterest.com/docs/api/v5/introduction)

## Official known-issue threads (Aug–Oct 2026)

- [Trial pending / denied — how to get support](https://community.pinterest.biz/t/known-issue-support-for-trial-access-pending-or-denied-access/50249)
- [Privacy policy URL rejected — company name in URL](https://community.pinterest.biz/t/how-to-get-support-for-privacy-policy-url-rejected/50358)

Community mods **cannot** review apps, change status, or take App IDs in public posts. Private details go only in a Help Center ticket (or a mod DM when you have no App ID yet).

## Next steps to unlock Trial

### A. Privacy URL blocked (“include your company name…”) — no App ID yet

1. Prefer a **HTTPS privacy** URL with the company in the host/path, e.g.  
   `https://arthur.geoking.fr/privacy.html`  
   (company **GeoKing** → `geoking` in the domain). Avoid Notion / Google Sites / GitHub blob if the form keeps rejecting them.
2. On the app form, set **company name** to match the URL (`GeoKing`), not only “Arthur”.
3. Confirm the page is public, no login, HTTP 200, and shows GeoKing / Arthur in the body.
4. If the form still rejects and you **never got an App ID**: reply on the [privacy URL rejected thread](https://community.pinterest.biz/t/how-to-get-support-for-privacy-policy-url-rejected/50358) asking for a **moderator DM** (do **not** post App ID, email, secrets). Staff then share how to open a ticket without App ID.
5. Do not post secrets or App ID in the community.

### B. App exists — Trial pending, denied, or fields locked

1. Open a [Help Center](https://help.pinterest.com/contact/) ticket → **Pinterest API and Developer Tools** → **API Access** or **App Strike, Suspension, or Denial**.
2. In the ticket only, include: **App ID**, account email, current status (pending / denied), privacy URL, short description (below).
3. If urgent, mark the ticket **high priority** (they triage; no SLA via community).
4. Symptoms covered by the known issue: pending with no email, secret/redirect locked, OAuth blocked, `401` / consumer type not supported, Trial denied with locked fields.

### C. After Trial is approved

1. Unlock / set redirect URI + generate continuous-refresh OAuth token (`pins:read`, `boards:read`).
2. Set `PINTEREST_ACCESS_TOKEN` in `local.properties` + GitHub secret; rebuild.
3. Optional later: request beta **partner search** (`/v5/search/partner/pins`) via Help Center → *Request Access to Beta or Restricted Features*.

Without partner search, Arthur falls back to the token account’s pin search and board pins.

## URLs for the form

| Field | URL |
|--------|-----|
| Privacy (prefer) | https://arthur.geoking.fr/privacy.html |
| Terms | http://arthur.geoking.fr/terms (prefer https if available) |

## App details

- **App name:** Arthur (ART'hur) by GeoKing
- **Company name (form):** GeoKing
- **Scopes:** `pins:read`, `boards:read`
- **Contact:** privacy@geoking.fr

## Description to submit (EN)

Arthur is an ambient art Android application for phone, Android Auto, and Android TV. Users choose visual content packs (museums, stock photography, generative art) and display them as a calm, rotating slideshow on device.

We request Trial access to the Pinterest API v5 with OAuth 2.0 and scopes `pins:read` and `boards:read` so Arthur can load Pins from an authorized Pinterest account and show them in-app with attribution and a link back to Pinterest. Content is displayed only for personal ambient viewing on the user’s devices. We do not scrape Pinterest, do not collect Pinterest passwords or session cookies, do not resell Pin data, and do not use Pins to train AI models.

Privacy: https://arthur.geoking.fr/privacy.html  
Terms: http://arthur.geoking.fr/terms  
Contact: privacy@geoking.fr

## Short version (limited field)

Ambient Android art app (phone/TV/Auto). OAuth (`pins:read`, `boards:read`) to display attributed Pins on-device only. No scraping, no credential collection, no data resale. Privacy: https://arthur.geoking.fr/privacy.html

## Sample Help Center ticket body

Subject: Trial access pending/denied — request review (Arthur / GeoKing)

Body:

> Hello, our developer app for Arthur (GeoKing) is [pending Trial / denied Trial].  
> App ID: \<paste only in ticket\>  
> Privacy policy: https://arthur.geoking.fr/privacy.html  
> Terms: http://arthur.geoking.fr/terms  
> Use case: on-device ambient Pin display via OAuth (`pins:read`, `boards:read`); no scraping.  
> Please re-review or unblock Trial access. Thank you.

## Local / CI

```properties
PINTEREST_ACCESS_TOKEN=
```

Live e2e:

```bash
./gradlew :androidApp:testFullDebugUnitTest -Pe2eStockPhotos=true --tests '*StockPhotoSourceE2eTest.pinterest*'
```
