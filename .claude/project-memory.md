# Project Memory — Pracely

> Incremental knowledge cache for this repo. **Read this before reading source files.**
> Only open source/docs when the info needed isn't here or looks stale (check file mtimes vs. "Last verified" dates below).
> Update incrementally after exploring new files or observing changes — do NOT regenerate wholesale.

## What this is
Android app "Pracely" — local-first delivery/shipment tracker for India. No backend account;
Room DB is the single source of truth on-device. No analytics/ads SDK. Kotlin/Compose/Material3.
Not a git repo (no `.git` at root as of 2026-07-22).

Root docs are the authoritative product/architecture spec set (all at repo root, not in `docs/`
except Play/legal material). Prefer linking to these over re-deriving:
- `README.md` — project overview, status table (7 couriers), doc index, module list, setup/build commands
- `VISION.md`, `POSITIONING.md`, `PRODUCT_PRINCIPLES.md` — north star / immutable v1 principles (read first per README)
- `EXECUTION.md`, `ROADMAP.md`, `PRODUCT.md`, `ORDER_INBOX.md`, `COMPETITORS.md` — product direction
- `STATUS_SYSTEM.md`, `DATA_MODEL.md`, `API_SPEC.md` (CourierProvider contract), `FEATURE_SPEC.md`, `DESIGN_TOKENS.md`, `QUALITY.md` — contracts, lock before courier work
- `ARCHITECTURE.md`, `ARCHITECTURE_REVIEW.md`, `DESIGN_SYSTEM.md`, `PRIVACY.md`, `REPO_REVIEW.md`, `PRODUCTION_REVIEW.md` — architecture/privacy/quality bar
- `docs/play/` — Play Store launch checklist, signing, store listing, data safety
- `docs/legal/` — privacy policy HTML / licenses to host at pracely.app

## Build / tooling
- Gradle multi-module: `settings.gradle.kts` → `:app :core :domain :courier :baselineprofile`
- Stack: Kotlin, Compose, Material 3, Hilt, Room, DataStore, OkHttp/Retrofit, WorkManager, Paging 3, Timber, Detekt/ktlint
- `minSdk 26`, `targetSdk 35`, JDK 17 required
- Build: `./gradlew :app:assembleDebug`; test: `./gradlew test detekt`; release: `./gradlew :app:bundleRelease`
- Setup needs `local.properties` (from `.example`) and, for release, `keystore.properties` (from `.example`)

## Module map (source packages, build/ dirs excluded)
- **`:app`** (`com.pracely.android`) — UI shell. `di/`, `navigation/`, `ui/{brand,format}/`, `widget/`,
  `feature/{about,addshipment,home,insights,scanner,settings,shipmentdetail}`. Tests cover `addshipment`, `shipmentdetail`.
- **`:core`** (`com.pracely.core`) — infra layer. `database/{converter,dao,entity,mapper}` (Room; schema dir
  `core/schemas/com.pracely.core.database.PracelyDatabase`), `datastore/`, `di/`, `network/`, `notification/`,
  `repository/`, `work/` (WorkManager), `ui/{component,icon,theme,util}`, `common/`.
- **`:domain`** (`com.pracely.domain`) — pure domain/use-case layer, no Android framework deps implied by package names.
  `copy/`, `courier/`, `extraction/` (SMS/URL/AWB parsing — "Order Inbox"), `insights/`, `intelligence/`
  (`PackageIntelligence` smart titles), `journey/` (journey replay), `merchant/` (`MerchantCatalog`, ~53 merchants/10 categories),
  `model/`, `notification/`, `repository/` (interfaces), `result/`, `usecase/`.
- **`:courier`** (`com.pracely.courier`) — per-courier provider implementations behind `CourierProvider` contract
  (see `API_SPEC.md`). `api/`, `registry/`, `fake/` (test double), and one package per courier:
  `bluedart/`, `delhivery/` (reference impl), `dtdc/`, `ekart/`, `indiapost/`, `shadowfax/`, `xpressbees/`.
  Test fixtures under `courier/src/test/resources/{bluedart,delhivery,ekart}`.
- **`:baselineprofile`** — Macrobenchmark baseline profile generation module.
- **`brand/`** — icon/logo assets (not a Gradle module, just `icon/` `logo/` dirs at repo root).

## Courier integration status (from README, 2026-07-22)
| Courier | Detection | In-app tracking |
|---|---|---|
| Delhivery | yes | Direct (public web API) — reference implementation |
| Ekart | yes | Direct (session-bootstrapped, CSRF from track page) |
| Blue Dart | yes | Direct (parses server-rendered result page, no key) |
| DTDC | yes | Deep-link only — needs access token → `PROXY_REQUIRED` |
| Xpressbees | yes | Deep-link only — reCAPTCHA-gated → `PROXY_REQUIRED` |
| Shadowfax | yes | Deep-link only — merchant token needed → `PROXY_REQUIRED` |
| India Post | yes | Deep-link only — CAPTCHA/contractual → `PROXY_REQUIRED` |

`PROXY_REQUIRED` couriers wait on a "thin Pracely proxy" (see ARCHITECTURE.md) — no client secrets ship in APK ever (PRIVACY.md).

## Status (from README, as of 2026-07-22)
Version 1.0.0, Play launch candidate; core app shipped, finishing deploy/signing/device QA
(`docs/play/LAUNCH_CHECKLIST.md`). Not yet shipped: Glance home widget, barcode scanner (no CAMERA
permission in manifest yet — but `feature/scanner` package already exists in `:app`, worth checking
if scaffolding-only), import/encrypted backup round-trip, refresh-policy UI, theme picker UI, dedicated
Privacy Center screen, in-app map view, DTDC/Xpressbees/Shadowfax/India Post in-app refresh, DHL/Ecom Express providers.

## Open questions / not yet explored
- Actual contents of individual doc files beyond README (ARCHITECTURE.md, DATA_MODEL.md, API_SPEC.md etc.) not yet read in depth.
- No source `.kt` files read yet — only directory structure surveyed.
- `.cursor/`, `.idea/`, `.kotlin/`, `config/` dirs present but not inspected.

---
_Last full survey: 2026-07-22 (initial creation — README.md + module dir structure only)._
