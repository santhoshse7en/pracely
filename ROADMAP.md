# ROADMAP.md

# Pracely — Product Roadmap

**Build the trust standard for delivery tracking in India—phase by phase.**

**Current release:** `1.0.6`, live on [Google Play](https://play.google.com/store/apps/details?id=com.pracely.android).  
**Now:** finish the phone checks in [`docs/play/WINDOWS_CHECKS.md`](./docs/play/WINDOWS_CHECKS.md), release `2.0.0`, then start V1.  
See `README.md` for a feature overview.

Quality and privacy beat feature count. Relative sequencing until a launch calendar is set.

---

## Guiding Rules

1. No phase ships if it breaks local-first defaults.  
2. Courier quality > courier quantity (**MVP ship gate: 4–5 solid adapters**).  
3. Account/cloud features opt-in only; deferred until tracking is excellent.  
4. Each phase has outcomes, non-goals, and exit criteria.  
5. Update architecture/privacy docs in the same change as behavior shifts.  
6. Engineering gates (CI, R8, fixtures) are product requirements—not afterthoughts.

---

## Phase Overview

```
MVP ──► V1 ──► V2 ──► Long-term
 │       │      │         └─ India's default delivery companion
 │       │      └─ Optional E2E sync, cautious AI, notification listener
 │       └─ Widgets, scanner, labels, encrypted backup, more couriers
 └─ Reliable local tracking users trust (live on Google Play; QA follow-ups open)
```

**Shipped ahead of schedule:** Share target · JSON export + import · Theme picker · Refresh frequency · Archive IA · Delivery times · Journey replay · In-app facility map · Order Inbox extraction · `:baselineprofile` module · `benchmark` build type.

---

## MVP — Reliable Local Tracking

### Outcome

Indian shoppers add a tracking number, see a correct timeline for **ship-gate couriers**, get calm privacy-aware notifications, and keep history on-device—**without an account**.

### Themes

- Room SSOT + Paging  
- 4–5 rock-solid courier adapters  
- Material You, edge-to-edge, simple UDF  
- Clipboard-assist add, copy, share-out, open-website fallback  
- WorkManager batched refresh (no FGS)  
- Clear privacy text in the app + cloud-backup exclusion  
- CI: unit tests, Lint, Detekt, adapter fixtures  

### Features

| Feature | Status |
|---------|--------|
| Add tracking | ✅ Manual + validation + duplicate detection |
| Clipboard assist | ✅ On Add, and on Home for numbers it is sure about |
| Share target | ✅ `ACTION_SEND` text/plain → Add prefill |
| Universal paste | ✅ SMS / URL / AWB via `ShipmentExtractor` |
| Courier detect | ✅ Heuristics + confirm; merchant tie-break |
| Arrival dates | ✅ From the courier, or from a pasted delivery message until the courier has news |
| Notes | ✅ On each package; search finds them |
| Timeline | ✅ Canonical statuses + human scan copy |
| Journey replay | ✅ In-app facility map (MapLibre) + Open in Maps (external) |
| Organization | ✅ Home by arrival day; All packages with Finished/Favorites/**Archived** |
| Search | ⚠️ In-memory multi-field — **not FTS yet** |
| Detail actions | ✅ Copy, share, open site, mark delivered, rename, archive, notify toggle |
| Delivery times | ✅ Average per courier, on the phone |
| Scanner | ❌ Not implemented |
| Notifications | ✅ Milestones/exceptions; grouping; lock-screen redaction; choice of updates; switch per package |
| Background refresh | ✅ WorkManager periodic + parallel per-courier coordinator; frequency in Settings |
| Theme | ✅ Light/Dark/System picker + dynamic color toggle |
| Privacy | ⚠️ Distributed (“Your privacy” in Settings, and About); no dedicated screen |
| Export | ✅ JSON via Settings share sheet |
| Import | ✅ JSON backup via Settings |
| Offline | ✅ Full local read |
| Clear data | ✅ Settings wipe |

### Courier Ship Gate (MVP Launch Bar)

| Courier | In-app refresh | Status |
|---------|----------------|--------|
| Delhivery | ✅ DIRECT | Shipped |
| Ekart | ✅ DIRECT | Moved to Ekart's new address in December 2026. Still to be confirmed with a real package |
| Blue Dart | ✅ DIRECT | Shipped |
| DTDC | 🔗 Website until the proxy is deployed | Registered; `PROXY_REQUIRED` |
| Xpressbees | 🔗 Website only | Registered; their site puts an anti-bot puzzle before every lookup |
| Shadowfax | ✅ DIRECT | Shipped |
| Valmo | ✅ DIRECT | Shipped |
| Gati | ✅ DIRECT | Shipped |
| Allcargo | ✅ DIRECT | Shipped |
| Shree Maruti | ✅ DIRECT | Shipped |
| India Post | 🔗 Website only | Registered; needs proxy |
| Trackon | ✅ DIRECT | Built from the layout of Trackon's own page. Still to be confirmed with a real package |
| ST Courier | 🔗 Website only | Registered; needs a real successful result to build from |
| Zopoxo | ✅ DIRECT | Fallback for parcels booked through Zopoxo. Checked with one real package |

Stretch inside MVP only if stable: Ecom Express.  
Best-effort later: Amazon Logistics, Flipkart Logistics, Professional Couriers.

### Non-Goals (MVP)

- Labels / collections (beyond favorites)  
- Widgets  
- SQLCipher  
- Accounts, sync, AI, SMS/email ingestion  
- Ads, analytics SDKs  
- Product flavors (`free`/`pro`)  
- Wear / Desktop / CMP  
- Root detection  

*Share target, export, archive, the Quick Settings tile and delivery times were originally V1/V2, and in-app maps were an MVP non-goal. All have shipped; see Features above.*

### Exit Criteria

Ship bar: **trust · reliability · polish** — see [`docs/play/SHIP_CRITERIA.md`](./docs/play/SHIP_CRITERIA.md).  
Hero metric: **% of shipments refreshed without user intervention** (not courier count).

- [x] ≥3 DIRECT ship-gate adapters with fixtures (10 shipped); DTDC, India Post, ST Courier and Xpressbees use the website fallback
- [x] Offline read after first successful fetch
- [x] No central personal history DB; backup rules exclude shipment DB
- [x] Notifications meaningful + redaction mode works
- [ ] TalkBack + large text + contrast smoke pass on a device (code fixes are in; see `docs/play/LAUNCH_CHECKLIST.md`)
- [x] Privacy copy + Play Data Safety pack aligned with `PRIVACY.md` (`docs/play/`, `docs/legal/`)
- [x] CI green: assemble, unit tests, Detekt, lintRelease
- [x] Release R8 minify/shrink; signing + AAB runbook ready
- [ ] Cold-start + performance numbers recorded (`docs/play/COLD_START.md`)
- [x] Custom Tabs for HTTPS (courier / legal links)
- [ ] Real-device courier sampling + privacy QA (`docs/play/LAUNCH_CHECKLIST.md`)
- [x] [Privacy policy](https://santhoshse7en.github.io/pracely-pages/privacy/) live at HTTPS URL
- [x] Published on [Google Play](https://play.google.com/store/apps/details?id=com.pracely.android)

**v1.0 does not require:** 50+ couriers, AI, social, default cloud sync, merchant accounts, ads/affiliates.

---

## V1 — System Citizen + Portability

### Outcome

Pracely feels native on Android: widgets, scanner, labels, encrypted backup, broader couriers—still no forced account.

*Share target, JSON export/import, theme picker and refresh frequency already shipped; see MVP Features table.*

### Features

| Feature | Status |
|---------|--------|
| Glance widget | ❌ Not started |
| Share target | ✅ Shipped |
| QS tile (optional) | ✅ "Track package" opens Add |
| Labels | ❌ (favorites + archive only) |
| Archive IA | ✅ Shipped |
| Import / Export | ✅ JSON backup via Settings |
| Encrypted backup file | ❌ |
| Quiet hours + per-status notify prefs | Partial (choice of updates shipped; quiet hours not started) |
| More couriers | In progress (proxy for DTDC / India Post; DIRECT mapper for ST Courier) |
| Deep links / App Links | ✅ `pracely://shipment/{id}` |
| Proxy cert pinning | ❌ |
| SQLCipher evaluate | ✅ Not adopting; reasons in [PRIVACY.md](PRIVACY.md#encryption-at-rest) |
| Baseline Profiles module | ✅ `:baselineprofile` |
| `benchmark` build type | ✅ |
| Hi/En string readiness | ❌ |
| Performance pass | Partial (measured on an emulator; mid-range phone still to do) |
| Refresh policy UI | ✅ Settings (15m / 30m / 1h / Manual) |
| Home clipboard suggestion | ✅ Shipped |

### Non-Goals (V1)

- Multi-device sync, SMS/email reading, AI  
- Marketplace OAuth imports (research only)  
- Privacy-hostile monetization  

### Exit Criteria

- [ ] Widget + Share target QA matrix  
- [ ] Export/import round-trip on versioned schema  
- [ ] Privacy.md updated for any new egress  
- [ ] Battery defaults validated against Play vitals  

---

## V2 — Companion Intelligence (Opt-In)

### Outcome

Richer organization, **on-device** insights, optional E2E sync, cautious AI—defaults remain local and private.

### Features

- Collections, advanced filters, returns-focused views  
- Local insights — **partially shipped** (the `Delivery times` screen)  
- Optional E2E encrypted multi-device sync (Pracely cannot read plaintext)  
- AI summaries/ETA assist **default off**; redacted payloads if cloud ever used  
- SMS detection only if alternatives fail—and only opt-in with strong rationale  
- Notification listener discovery (opt-in, on-device)  
- Richer widgets (two panes on tablets and foldables already shipped)  

### Non-Goals (V2)

- Ad networks; selling personal insights; mandatory identity; marketplace pivot  

### Exit Criteria

- [ ] Sync threat model published  
- [ ] AI paths documented with example payloads in the app  
- [ ] Insights work offline  
- [ ] Any SMS feature passes privacy + Play policy review  

---

## Long-Term Vision

**India's default delivery companion.**

Strategic bets: trust standard · India depth (COD/RTO) · home-screen gravity · minimal infra · Android excellence before other platforms.

Possible later: family E2E sharing; opt-in anonymized courier reliability index; vernacular leadership; open adapters under legal review.

Non-goals: enterprise logistics as primary identity; data-broker monetization.

---

## Risks

| Risk | Phases | Mitigation |
|------|--------|------------|
| Courier API/HTML fragility | MVP+ | Fixtures, incident playbook, official APIs preferred |
| ToS / legal scraping risk | MVP+ | Risk register; website fallback; minimize stored fields |
| Play background limits | MVP–V1 | Batched WM; no FGS; user-visible refresh |
| Proxy scale/abuse at 1M users | MVP+ if proxy | Rate limits; no history DB; pin + kill-switch |
| SMS permission backlash | V2 | Prefer Share/clipboard; SMS last resort |
| Scope creep | All | Ship gates + decision filter |
| Hilt vs future CMP | Long-term | Domain pure Kotlin; revisit DI if CMP becomes real |

---

## Execution Milestones

### M0 — Foundation

- [x] Product, architecture, design, privacy and roadmap documents  
- [x] Scaffold sign-off (implementation underway)

### M1 — Scaffold

- [x] Lean modules: `app`, `core`, `domain`, `courier`, `baselineprofile`  
- [x] Theme + edge-to-edge + core UI  
- [x] Room schema v5 + Paging (FTS deferred)  
- [x] Network security config; backup exclusion rules  
- [x] Hilt + UDF template  
- [x] CI skeleton (assemble, test, Detekt)

### M2 — Vertical Slice

- [x] Add → `DIRECT` courier → timeline → notify → open website fallback

### M3 — Ship-gate Couriers + Closed Beta

- [x] 14 providers registered (10 DIRECT, 2 `PROXY_REQUIRED`, 2 website only); DIRECT providers have fixtures (Allcargo shares Gati's)  
- [x] RefreshCoordinator + background worker  
- [x] Clipboard assist, copy, share-out, Share target, duplicates  
- [x] Order Inbox extraction + merchant catalog  
- [x] Journey replay, Delivery times, archive IA, JSON export  
- [ ] Dedicated privacy screen  
- [ ] Proxy for DTDC / India Post (DTDC code is in `proxy/`; not used by the store build)

### M4 — MVP Launch

- [x] `1.0.6` live on Google Play  
- [ ] Remaining exit criteria + `docs/play/LAUNCH_CHECKLIST.md` device QA  
- [x] Data Safety form guide + store listing pack (`docs/play/`)  
- [x] [Consumer privacy policy](https://santhoshse7en.github.io/pracely-pages/privacy/) deployed  
- [x] Release signing + AAB runbook (`docs/play/RELEASE_SIGNING.md`)  
- [x] `versionName` `1.0.0` or later  
- [ ] `2.0.0` on Google Play  
- [ ] Baseline profile pass on mid-range  
- [ ] Cold-start measurement

### M5 — V1

- [x] Home clipboard suggestion
- [ ] Widget, labels
