# ROADMAP.md

# Pracely — Product Roadmap

**Build the trust standard for delivery tracking in India—phase by phase.**

**Current build:** `1.0.6` — Play launch pack ready; finish privacy deploy, signed AAB, and device QA.  
See `README.md` for the full capability inventory.

Post–architecture review. Quality and privacy beat feature count. Relative sequencing until a launch calendar is set.

See also: `ARCHITECTURE_REVIEW.md`, `PRODUCT.md`.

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
 └─ Reliable local tracking users trust (in progress — most core flows shipped)
```

**Shipped ahead of schedule:** Share target · JSON export + import · Theme picker · Refresh frequency · Archive IA · Delivery Insights · Journey replay · Order Inbox extraction · `:baselineprofile` module · `benchmark` build type.

---

## MVP — Reliable Local Tracking

### Outcome

Indian shoppers add a tracking number, see a correct timeline for **ship-gate couriers**, get calm privacy-aware notifications, and keep history on-device—**without an account**.

### Themes

- Room SSOT + Paging + FTS  
- 4–5 rock-solid courier adapters  
- Material You, edge-to-edge, simple UDF  
- Clipboard-assist add, copy, share-out, open-website fallback  
- WorkManager batched refresh (no FGS)  
- Privacy Center + cloud-backup exclusion  
- CI: unit tests, Lint, Detekt, adapter fixtures  

### Features

| Feature | Status |
|---------|--------|
| Add tracking | ✅ Manual + validation + duplicate detection |
| Clipboard assist | ✅ Only while Add is focused |
| Share target | ✅ `ACTION_SEND` text/plain → Add prefill |
| Universal paste | ✅ SMS / URL / AWB via `ShipmentExtractor` |
| Courier detect | ✅ Heuristics + confirm; merchant tie-break |
| Timeline | ✅ Canonical statuses + human scan copy |
| Journey replay | ✅ Detail `JourneyPanel` + Open in Maps (external) |
| Organization | ✅ Favorites + Active/Completed/Favorites/**Archived** |
| Search | ⚠️ In-memory multi-field — **not FTS yet** |
| Detail actions | ✅ Copy, share, open site, mark delivered, rename, archive, notify toggle |
| Delivery Insights | ✅ On-device stats (progressive unlock) |
| Scanner | ❌ Not implemented |
| Notifications | ✅ Milestones/exceptions; grouping; lock-screen redaction |
| Background refresh | ✅ WorkManager periodic + parallel per-courier coordinator; frequency in Settings |
| Theme | ✅ Light/Dark/System picker + dynamic color toggle |
| Privacy | ⚠️ Distributed (Settings + About); no dedicated Privacy Center screen |
| Export | ✅ JSON via Settings share sheet |
| Import | ✅ JSON backup via Settings |
| Offline | ✅ Full local read |
| Clear data | ✅ Settings wipe |

### Courier Ship Gate (MVP Launch Bar)

| Courier | In-app refresh | Status |
|---------|----------------|--------|
| Delhivery | ✅ DIRECT | Shipped |
| Ekart | ✅ DIRECT | Shipped |
| Blue Dart | ✅ DIRECT | Shipped |
| DTDC | 🔗 Website until the proxy is deployed | Registered; `PROXY_REQUIRED` |
| Xpressbees | ✅ DIRECT | Shipped |
| Shadowfax | ✅ DIRECT | Shipped |
| India Post | 🔗 Website only | Registered; needs proxy |

Stretch inside MVP only if stable: Ecom Express.  
Best-effort later: Amazon Logistics, Flipkart Logistics, Professional Couriers.

### Non-Goals (MVP)

- Labels / collections (beyond favorites)  
- Widgets, QS tile  
- SQLCipher  
- Accounts, sync, AI, SMS/email ingestion  
- In-app maps (external Maps from journey only)  
- Ads, analytics SDKs  
- Product flavors (`free`/`pro`)  
- Wear / Desktop / CMP  
- Root detection  

*Share target, export, archive, and insights were originally V1/V2 — now shipped; listed above under Features.*

### Exit Criteria

Ship bar: **trust · reliability · polish** — see [`docs/play/SHIP_CRITERIA.md`](./docs/play/SHIP_CRITERIA.md).  
Hero metric: **% of shipments refreshed without user intervention** (not courier count).

- [x] ≥3 DIRECT ship-gate adapters with fixtures (Delhivery, Ekart, Blue Dart, Xpressbees, Shadowfax); DTDC/India Post website fallback
- [x] Offline read after first successful fetch
- [x] No central personal history DB; backup rules exclude shipment DB
- [x] Notifications meaningful + redaction mode works
- [ ] TalkBack + large text + contrast smoke pass (see `docs/play/LAUNCH_CHECKLIST.md`)
- [x] Privacy copy + Play Data Safety pack aligned with `PRIVACY.md` (`docs/play/`, `docs/legal/`)
- [x] CI green: assemble, unit tests, Detekt, lintRelease
- [x] Release R8 minify/shrink; signing + AAB runbook ready
- [ ] Cold-start + performance numbers recorded (`docs/play/COLD_START.md`)
- [x] Custom Tabs for HTTPS (courier / legal links)
- [ ] Real-device courier sampling + privacy QA (`docs/play/LAUNCH_CHECKLIST.md`)
- [ ] Privacy policy live at HTTPS URL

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
| QS tile (optional) | ❌ |
| Labels | ❌ (favorites + archive only) |
| Archive IA | ✅ Shipped |
| Import / Export | ✅ JSON backup via Settings |
| Encrypted backup file | ❌ |
| Quiet hours + per-status notify prefs | ❌ |
| More couriers | In progress (proxy for DTDC / India Post) |
| Deep links / App Links | ✅ `pracely://shipment/{id}` |
| Proxy cert pinning | ❌ |
| SQLCipher evaluate | ❌ |
| Baseline Profiles module | ✅ `:baselineprofile` |
| `benchmark` build type | ✅ |
| Hi/En string readiness | ❌ |
| Performance pass | Partial |
| Refresh policy UI | ✅ Settings (15m / 30m / 1h / Manual) |
| Home clipboard suggestion | ❌ (Add screen only today) |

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
- Local insights — **partially shipped** (`Delivery Insights` screen; progressive unlock)  
- Optional E2E encrypted multi-device sync (Pracely cannot read plaintext)  
- AI summaries/ETA assist **default off**; redacted payloads if cloud ever used  
- SMS detection only if alternatives fail—and only opt-in with strong rationale  
- Notification listener discovery (opt-in, on-device)  
- Tablet/fold layout polish; richer widgets  

### Non-Goals (V2)

- Ad networks; selling personal insights; mandatory identity; marketplace pivot  

### Exit Criteria

- [ ] Sync threat model published  
- [ ] AI paths documented with example payloads in Privacy Center  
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

- [x] PRODUCT / ARCHITECTURE / DESIGN / ROADMAP / PRIVACY / README  
- [x] `ARCHITECTURE_REVIEW.md` + doc revisions  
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

- [x] 5 providers registered (3 DIRECT + 2 PROXY_REQUIRED) + fixtures  
- [x] RefreshCoordinator + background worker  
- [x] Clipboard assist, copy, share-out, Share target, duplicates  
- [x] Order Inbox extraction + merchant catalog  
- [x] Journey replay, Delivery Insights, archive IA, JSON export  
- [ ] Privacy Center dedicated screen; crash opt-in UI  
- [ ] Proxy for DTDC / India Post

### M4 — MVP Launch Candidate

- [ ] Exit criteria + `docs/play/LAUNCH_CHECKLIST.md` device QA  
- [x] Data Safety form guide + store listing pack (`docs/play/`)  
- [x] Consumer privacy HTML ready (`docs/legal/privacy.html` → deploy to pracely.app/privacy)  
- [x] Release signing + AAB runbook (`docs/play/RELEASE_SIGNING.md`)  
- [x] `versionName` `1.0.0` or later  
- [ ] Baseline profile pass on mid-range  
- [ ] Cold-start measurement

### M5 — V1

- [ ] Widget, labels, Home clipboard suggestion

---

## Document Control

| Field | Value |
|-------|--------|
| **Product** | Pracely |
| **Status** | `1.0.6` — Play launch pack ready; deploy privacy URL + signed AAB + device QA |
| **Related** | `ARCHITECTURE_REVIEW.md`, `PRODUCT.md`, `ARCHITECTURE.md`, `PRIVACY.md`, `DESIGN_SYSTEM.md`, `README.md`, `docs/play/` |
