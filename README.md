# README.md

# Pracely

**A local-first delivery tracker for India.**

Your delivery history stays on your phone. Not in our database.

Local-first · India-first · Android-first · Lightweight

Read **[`POSITIONING.md`](./POSITIONING.md)** and **[`VISION.md`](./VISION.md)** first.
## Status

**Version:** `1.0.0` — Play launch candidate. Core app is shipped; finish deploy + signing + device QA using [`docs/play/LAUNCH_CHECKLIST.md`](./docs/play/LAUNCH_CHECKLIST.md).

**Thirteen couriers registered.** Nine track in-app directly; DTDC tracks in-app via the thin proxy once deployed; Trackon, India Post & ST Courier remain website deep-link until their DIRECT/proxy paths ship.

| Courier | Detection | In-app tracking | Notes |
|---------|-----------|-----------------|-------|
| Delhivery | ✅ | ✅ Direct (public web API) | Reference implementation |
| Ekart | ✅ | ✅ Direct (session-bootstrapped public API) | CSRF token fetched from track page, no secrets |
| Blue Dart | ✅ | ✅ Direct (public result page) | Server-rendered `trackdartresultthirdparty` page, parsed on-device — no key |
| Xpressbees | ✅ | ✅ Direct (public track API + on-device ALTCHA PoW) | Same challenge the website widget solves; no secrets |
| Shadowfax | ✅ | ✅ Direct (public track API + cookie bootstrap) | `sfxTrackStaticToken` from tracker SPA; no merchant secrets |
| Valmo | ✅ | ✅ Direct (public track BFF) | `GET /api/valmo-web/track-order` — same surface as valmo.in/track |
| Gati | ✅ | ✅ Direct (public mobile JSON) | `POST …/GatijsonDktTrack3.jsp` — no secrets |
| Allcargo | ✅ | ✅ Direct (same JSON as Gati) | Post-merger Express brand; shared `GatijsonDktTrack3` surface |
| Shree Maruti | ✅ | ✅ Direct (public track API) | SMILe `GET …/tracking/v2/{AWB}` — same as tracking.shreemaruti.com |
| ST Courier | ✅ | 🔗 Website deep link | Cookie HTML form only; DIRECT mapper next — see `courier/.../stcourier/README.md` |
| Trackon | ✅ | 🔗 Website deep link | CSRF HTML form only; DIRECT mapper next — see `courier/.../trackon/README.md` |
| DTDC | ✅ | ✅ Private relay (merchant API) | `PROXY_REQUIRED` — see [`proxy/README.md`](./proxy/README.md); website fallback if proxy unset |
| India Post | ✅ | 🔗 Website deep link | Track & Trace is CAPTCHA-gated; CEPT API is contractual → `PROXY_REQUIRED` |

`PROXY_REQUIRED` couriers never ship merchant secrets in the APK (`PRIVACY.md`). Set `pracely.proxy.baseUrl` in `local.properties` after deploying the Worker.

Contracts remain authoritative. Additional couriers should mostly be new provider + status mapper + fixtures.

Read **[`VISION.md`](./VISION.md)** first.

---

## Current capabilities (app today)

### Screens & flows

| Area | Status |
|------|--------|
| **Home** | Paging list; Active / Completed / Favorites / **Archived** filters; shopping-category chips; full-screen search; weather-style delivery summary; swipe actions (archive, delete, mark delivered, share, favorite); pull-to-refresh |
| **Shipment detail** | Hero + package intelligence; timeline with human scan copy; **journey replay** + **in-app facility map** (MapLibre); rename, archive, delete, copy/share; per-shipment notifications; AWB successor handoff |
| **Add shipment** | Universal paste (SMS / URL / AWB); Share target prefill; clipboard chip on Add focus; auto-detect courier; merchant + order preview; duplicate detection |
| **Delivery Insights** | On-device stats: active/delivered/archived, typical delivery time, your couriers, journey route preview; richer dashboard unlocks after 5 delivered packages |
| **Settings** | Privacy hero, notification + lock-screen redaction, Material You toggle, **JSON export**, delete-all, About link |
| **About** | Story, privacy demo, shipped/coming roadmap, contact |

### Smart shipment detection (on-device)

- `ShipmentExtractor` — share or paste a delivery message, URL, or AWB → merchant, order ID, courier, tracking number
- **No SMS permission** — inbox is never scanned; only text you explicitly paste or share
- `MerchantCatalog` — ~53 Indian merchants across 10 shopping categories
- Merchant-first Home cards, category chips, multi-field search
- `PackageIntelligence` — smart titles (shoes, laptop, phone, card, Amazon, Apple, govt docs, etc.)

### Privacy & data

- Room SSOT; no account; no analytics/ads SDK
- Clipboard suggest **only on Add screen** (not background)
- Shared/pasted text processed in-memory; only confirmed fields saved
- Lock-screen notification redaction (default redact)
- Cloud backup + D2D transfer exclude shipment DB

### Not yet shipped

- Home screen widget (Glance)
- Barcode scanner (`CAMERA` not in manifest)
- Import / encrypted backup round-trip
- Refresh policy UI (stored in DataStore, not exposed)
- Theme picker UI (follow-system + dynamic toggle only)
- Dedicated Privacy Center screen (distributed across Settings + About)
- In-app **facility journey map** (MapLibre + OpenFreeMap tiles; optional Open in Google Maps)
- DTDC / India Post / Trackon in-app refresh (proxy or HTML mapper)
- DHL, Ecom Express, FedEx providers

---

## Document Index

### North Star & Product

| Doc | Purpose |
|-----|---------|
| [`VISION.md`](./VISION.md) | Permanent North Star for humans & AI agents |
| [`POSITIONING.md`](./POSITIONING.md) | Category lock: local-first delivery tracker for India |
| [`PRODUCT_PRINCIPLES.md`](./PRODUCT_PRINCIPLES.md) | v1 immutable: reliability > coverage · native · explainable |
| [`EXECUTION.md`](./EXECUTION.md) | Next 90 days: trust filter · first milestone · evidence after launch |
| [`ORDER_INBOX.md`](./ORDER_INBOX.md) | Smart shipment detection: extraction engine, merchant catalog, Share/paste (no SMS read) |
| [`PRODUCT.md`](./PRODUCT.md) | Vision, users, MVP scope |
| [`ROADMAP.md`](./ROADMAP.md) | Phased delivery |
| [`COMPETITORS.md`](./COMPETITORS.md) | Living competitor landscape |

### Contracts (lock before courier implementation)

| Doc | Purpose |
|-----|---------|
| [`STATUS_SYSTEM.md`](./STATUS_SYSTEM.md) | Canonical statuses (UI law) |
| [`DATA_MODEL.md`](./DATA_MODEL.md) | Entities, Room, mapping |
| [`API_SPEC.md`](./API_SPEC.md) | `CourierProvider` contract |
| [`FEATURE_SPEC.md`](./FEATURE_SPEC.md) | MVP feature behaviors |
| [`DESIGN_TOKENS.md`](./DESIGN_TOKENS.md) | Frozen visual tokens |
| [`QUALITY.md`](./QUALITY.md) | DoD, checklists, budgets |

### Architecture & Privacy

| Doc | Purpose |
|-----|---------|
| [`ARCHITECTURE.md`](./ARCHITECTURE.md) | System design |
| [`ARCHITECTURE_REVIEW.md`](./ARCHITECTURE_REVIEW.md) | Critical architecture review |
| [`DESIGN_SYSTEM.md`](./DESIGN_SYSTEM.md) | UX language |
| [`PRIVACY.md`](./PRIVACY.md) | Privacy & security contract |
| [`REPO_REVIEW.md`](./REPO_REVIEW.md) | Pre-courier repo gate |
| [`PRODUCTION_REVIEW.md`](./PRODUCTION_REVIEW.md) | Delhivery slice production review — the quality bar for every courier |

---

## Modules

```text
:app :core :domain :courier :baselineprofile
```

Stack: Kotlin · Compose · Material 3 · Hilt · Room · DataStore · OkHttp/Retrofit · WorkManager · Paging 3 · Timber · Detekt/ktlint

`minSdk 26` · `targetSdk 35`

---

## Setup

```bash
cp local.properties.example local.properties
# set sdk.dir=  (JDK 17 required)

./gradlew :app:assembleDebug
./gradlew test detekt
```

### Release AAB (Play upload)

```bash
cp keystore.properties.example keystore.properties
# fill storeFile / passwords — see docs/play/RELEASE_SIGNING.md

./gradlew :app:bundleRelease
# → app/build/outputs/bundle/release/app-release.aab
```

Play listing assets and Data Safety answers: [`docs/play/`](./docs/play/).  
Privacy HTML (GitHub Pages project): [`../pracely-pages`](../pracely-pages) → `https://santhoshse7en.github.io/pracely-pages/privacy/`.

---

## What happens next

1. **Deploy privacy + licenses pages** — [`docs/legal/DEPLOY.md`](./docs/legal/DEPLOY.md)  
2. **Sign & upload AAB** — [`docs/play/RELEASE_SIGNING.md`](./docs/play/RELEASE_SIGNING.md)  
3. **Fill Play Console** — [`docs/play/STORE_LISTING.md`](./docs/play/STORE_LISTING.md) + [`docs/play/DATA_SAFETY.md`](./docs/play/DATA_SAFETY.md)  
4. **Device QA** — [`docs/play/LAUNCH_CHECKLIST.md`](./docs/play/LAUNCH_CHECKLIST.md)  
5. **Thin proxy** — unlock DTDC / India Post in-app refresh (`PROXY_REQUIRED`)  
6. **V1 polish** — Glance widget, import round-trip, refresh-policy UI  

**Do not invent statuses, permissions, or cloud history along the way.**

---

## License

Independent software. Third-party notices: [`docs/legal/licenses.html`](./docs/legal/licenses.html).
