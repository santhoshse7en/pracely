# ARCHITECTURE.md

# Pracely — System Architecture

**Offline-first. Local-first. Privacy-respecting. Android-native.**

Post–architecture review. Implementation must follow these decisions unless this document is revised first.

Related: `ARCHITECTURE_REVIEW.md`, `PRIVACY.md`, `PRODUCT.md`.

---

## 1. Architectural Goals

| Goal | Implication |
|------|-------------|
| **Local-first** | On-device Room is source of truth for user shipment data |
| **Offline-first** | Reads never require network; refresh degrades gracefully |
| **Client-scale** | Designed for 1M+ **devices** via batched refresh, jitter, courier quotas—not a central history DB |
| **Minimal, honest infrastructure** | Prefer direct courier access; proxy is real infra when required |
| **Privacy by design** | No central personal shipment history database by default |
| **Testable boundaries** | Pure Kotlin domain + fixture-tested adapters |
| **Battery-aware** | One coalesced WorkManager pipeline; no FGS in MVP |
| **Lean modules** | Few Gradle modules; packages over fragmentation |

### Non-Goals

- Multi-tenant cloud history backend  
- WebSockets / realtime push from couriers in MVP  
- Compose Multiplatform / Wear / Desktop **product** in MVP  
- Accounts / identity in MVP  
- Root detection / tamper “protection” theater  

### Scale Reality (1M+ Users)

At 1M users, bottlenecks are **courier rate limits**, **proxy cost/abuse** (if used), **adapter breakage**, and **APK/startup**—not “sharding a shipments table.”

| Concern | Strategy |
|---------|----------|
| Poll stampedes | Single batched periodic worker + jitter + per-shipment min interval |
| Courier bans | Per-courier backoff; classify `DIRECT` / `PROXY_REQUIRED` / `UNSUPPORTED` |
| Proxy load | Stateless relay; no user IDs; rate limits; short TTL logs; pin Pracely hosts only |
| Support load | Fixture CI; courier incident playbook |

---

## 2. System Context

```
┌─────────────────────────────────────────────────────────────-┐
│                     Pracely Android App                      │
│  Compose UI → ViewModel (UDF) → Repositories / Coordinator   │
│         │                         │                          │
│         │                         ▼                          │
│         │                  Room + DataStore (SSOT)           │
│         │                         ▲                          │
│         │     RefreshCoordinator  │                          │
│         │             │           │                          │
│         │             ▼           │                          │
│         │      CourierRegistry / Adapters                    │
│         │             │                                      │
│         ▼             ▼                                      │
│  Notifications   OkHttp (HTTPS only)                         │
└─────────┬─────────────┬────────────────────────────────────-─┘
          │             ├──► Courier endpoints (DIRECT)
          │             └──► Pracely thin proxy (PROXY_REQUIRED only)
          └──► NotificationManager (on-device diffs)
```

### MVP Cloud Posture

| Component | Stance |
|-----------|--------|
| Personal shipment DB in cloud | **Do not build** |
| User accounts | **Do not build** |
| Thin proxy | Only for `PROXY_REQUIRED` couriers; no history store |
| Product analytics SDKs | **None in MVP** |
| Crash reporting | **Opt-in**, scrubbed |
| Play Vitals | Allowed (platform) |

---

## 3. Offline-First Correctness

### Rules

1. UI reads **only** from Room (and DataStore for prefs).  
2. Network results map to domain → **transactional upsert** into Room.  
3. Offline/error → last-known state + freshness/error affordance.  
4. Local mutations (notes, favorite, mark delivered) are immediate.  
5. Refresh is a side effect—never a gate to open detail.

### Correctness Guarantees

| Topic | Rule |
|-------|------|
| Concurrency | Per-shipment `Mutex`; unique work coalescing |
| Atomicity | Status + events + freshness updated in **one Room transaction** |
| Dedupe | `UNIQUE(shipment_id, fingerprint)` on events |
| Time | Store `event_time` (courier) and `received_at` (device) separately |
| Ephemeral UI state | `isRefreshing` lives in memory (`StateFlow`), **not** written every poll |
| Durable freshness | Persist `last_refreshed_at`, `last_attempt_at`, `last_error_code` |
| Stale TTL (default) | Soft-refresh if active shipment older than **6h** when opening detail (user-configurable later) |

### Offline UX Contract

- List/detail always available if stored.  
- Empty states: no shipments vs never fetched vs courier unsupported.  
- Pull-to-refresh is user-initiated expedited work (quota-aware).

---

## 4. Android Stack

| Layer | Choice | Notes |
|-------|--------|-------|
| Language | Kotlin | |
| UI | Jetpack Compose + Material 3 | Edge-to-edge; predictive back |
| State | **Simple UDF** | `UiState` + `UiEvent` + one-shot `UiEffect`; no Redux framework |
| DI | **Hilt** (MVP) | Keep `:domain` free of Android; CMP would require later DI migration |
| DB | Room + **Paging 3** + **FTS4** | |
| Prefs | DataStore | |
| Async | Coroutines + Flow | |
| JSON | **Kotlin Serialization only** | No Moshi |
| HTTP | OkHttp | `network_security_config`; cleartext false |
| Images | **None in MVP** | Vector courier badges |
| Background | WorkManager only | No FGS in MVP; no exact alarms |
| Navigation | Navigation Compose | Single-activity |
| Scanner | CameraX + **ZXing-based** (or equivalent non-GMS-mandatory) barcode | Manual entry always available |
| Browser fallback | Custom Tabs | Never render courier HTML in WebView |
| Profiles | Baseline Profiles by launch candidate | Module `:baselineprofile` |

`minSdk`: **26** · `targetSdk`: **36** · `compileSdk`: **37** (compileSdk follows the libraries; raising targetSdk changes runtime behaviour, so do it on its own).

---

## 5. Module Structure (Lean)

```
pracely/
├── app/                 # Application, NavHost, Hilt entry, feature packages
├── core/                # database, datastore, network, ui, common (Android)
├── domain/              # pure Kotlin models + contracts (no Android imports)
├── courier/             # api + all adapters as packages (single module)
└── baselineprofile/     # added by launch candidate
```

### Feature code location

Feature UI/ViewModels live as **packages** under `app` (or `core/ui` for shared composables) until a binary boundary is justified. **Do not** create `:feature:*` Gradle modules on day one.

### Future evolution (when justified by pain)

If build times, ownership, or optional courier shipping demand it, evolve toward:

```
:courier-api
:courier-delhivery
:courier-bluedart
…
:data            # optional extract of Room/network from :core
:feature-home    # only with a hard binary boundary need
```

Until then: **packages inside lean modules**. Delhivery shipped as `courier/delhivery/*` without a new Gradle module.

### Courier packages (inside `:courier`)

```
courier/
  api/           # BaseCourierProvider helpers
  delhivery/     # FIRST complete provider (network + mapper + fixtures)
  ekart/ …       # stubs until implemented
  fake/          # test doubles
```

### KMP / Wear / Desktop posture

| Platform | MVP | Seam |
|----------|-----|------|
| Android phone | **Yes** | — |
| CMP / iOS | Non-goal | Keep `:domain` + courier **API** pure Kotlin |
| Wear | Non-goal | Future glance should not require redesign of Room schema |
| Desktop | Non-goal | Same |

Do not adopt CMP tooling until Android product-market fit is proven.

### Layering

```
Compose → ViewModel → (optional UseCase) → Repository / RefreshCoordinator
                              ↓
              RoomLocalDataSource    CourierRegistry
```

- ViewModels do not touch OkHttp/DAOs.  
- Optional UseCases only when orchestrating multiple collaborators.  
- Adapters return domain snapshots; no Room/Compose types inside adapters.

### UDF Pattern

```
UiEvent → ViewModel → UiState (immutable)
                   └→ UiEffect (nav, snackbar) via Channel
SavedStateHandle for process death (add draft, filter chip)
```

---

## 6. Networking

### Principles

1. Prefer `DIRECT` device → courier when viable and lawful.  
2. `PROXY_REQUIRED` only for secrets, hard blocks, or unsafe client parsing.  
3. Proxy **must not** persist personal shipment history (see `PRIVACY.md`).  
4. HTTPS only; cleartext denied.

### HTTP Policy

| Concern | Policy |
|---------|--------|
| Timeouts | Short connect/read; fail soft to local |
| Retries | Idempotent GETs; exponential backoff + jitter; capped |
| Cache | Disable HTTP cache for live track; Room is cache |
| UA | Documented minimal UA |
| Secrets | Never ship long-lived courier secrets in APK |
| Pinning | **Pin Pracely proxy hosts only** (backup pins + kill-switch); do **not** pin courier CDNs |
| Cleartext | `cleartextTrafficPermitted=false` |

### Refresh Triggers

| Trigger | Mechanism |
|---------|-----------|
| Manual | User refresh → expedited one-time work (quota-aware) |
| Open detail | Soft refresh if past stale TTL |
| Background | **One** unique periodic worker batching active shipments |
| App start | Coalesce into same coordinator (debounced) |

### Rate Limiting

- Global concurrency cap (e.g. 2–3)  
- Per-shipment minimum interval  
- Per-courier backoff on 429/5xx/parse storms  
- User policy: Battery / **Balanced (default)** / Frequent (still capped; no Doze-hostile behavior)

---

## 7. Courier Abstraction

### Classification

| Class | Meaning |
|-------|---------|
| `DIRECT` | Device talks to courier over HTTPS |
| `PROXY_REQUIRED` | Pracely relay required |
| `UNSUPPORTED` | Show guidance + open website only |

### Interfaces (Conceptual)

```
CourierProvider
  id, displayName, access: DIRECT|PROXY_REQUIRED
  capabilities: TRACK | DETECT | ETA
  detect(trackingNumber): Confidence
  track(trackingNumber): TrackingSnapshot

CourierRegistry.all() / find() / detect()

TrackingSnapshot
  trackingNumber, courierId, status, events, eta?
  contentFingerprint  // change detection
  fetchedAt
```

### Canonical Statuses

**Locked in `STATUS_SYSTEM.md`.** UI must not branch on courier-specific raw statuses.

```text
UNKNOWN · CREATED · PICKED_UP · IN_TRANSIT · AT_HUB · OUT_FOR_DELIVERY
DELIVERED · FAILED · DELAYED · EXCEPTION · RETURN_IN_PROGRESS · RETURNED
LOST · CANCELLED
```

Retain `rawStatus` for transparency. Map RTO-like language into return statuses deliberately.

> Scaffold code may still contain `INFO_RECEIVED` until the first implementation PR syncs the enum to this lock.

### Detection

Heuristics + confidence; **user confirm when ambiguous**. No speculative multi-courier network fan-out in MVP.

### Adapter Rules

- Pure parsers + fixture golden files in CI  
- Typed errors: `NotFound`, `ParseError`, `Blocked`, `Network`, `Unsupported`  
- **Do not store raw HTML** by default  
- No PII in logs  
- Incident playbook: feature-flag disable courier remotely only via non-identifying config (optional) or app update

### MVP Ship Gate

Launch requires **4–5** adapters meeting reliability bar (see `PRODUCT.md` order). More is optional stretch—not a vanity metric.

---

## 8. Repository & RefreshCoordinator

### Split Responsibilities

| Collaborator | Role |
|--------------|------|
| `ShipmentReadRepository` | Observe paged lists, detail, FTS search |
| `ShipmentWriteRepository` | Add/update meta/delete/mark delivered |
| `RefreshCoordinator` | Locks, batching, courier calls, transactional upsert, notify dispatch |

Avoid a single god repository class even if façades wrap these.

### Pipeline

```
enqueue(shipmentIds)
  → mutex per id
  → provider.track()
  → fingerprint diff
  → room.withTransaction { upsert events; update shipment }
  → NotificationPolicy → NotificationDispatcher
```

---

## 9. Database Schema

### `shipments`

| Column | Notes |
|--------|-------|
| `id` TEXT PK | UUID |
| `tracking_number` TEXT | Indexed; unique with courier optional |
| `courier_id` TEXT | |
| `title` TEXT NULL | |
| `canonical_status` TEXT | Indexed |
| `eta_at` INTEGER NULL | |
| `is_favorite` INTEGER | |
| `notes` TEXT NULL | |
| `last_refreshed_at` / `last_attempt_at` | Durable freshness |
| `last_error_code` / `last_error_message` | User-safe |
| `created_at` / `updated_at` / `delivered_at` | |
| `notification_enabled` INTEGER | Default 1 |
| `manual_delivered` INTEGER | Local override |

**Indexes:** `(updated_at)`, `(tracking_number)`, `(canonical_status)`, `(is_favorite)`, active filter composite as needed.

**Not persisted:** ephemeral `isRefreshing`.

### `tracking_events`

| Column | Notes |
|--------|-------|
| `id` TEXT PK | |
| `shipment_id` TEXT FK CASCADE | |
| `event_time` INTEGER NULL | Courier timestamp |
| `received_at` INTEGER | Device observe time |
| `canonical_status` / `raw_status` | |
| `description` / `location` | |
| `sort_key` INTEGER | |
| `fingerprint` TEXT | |
| **UNIQUE** `(shipment_id, fingerprint)` | |

### FTS

`shipments_fts` on `tracking_number`, `title`, `notes` (and courier display name if denormalized).

### DataStore

Theme, dynamic color, refresh policy, notification master + lock-screen redaction, privacy acknowledgements, crash opt-in.

### Terminal Policy

`DELIVERED` / `RETURNED` / `manual_delivered` → slow or stop background refresh unless user forces.

### Paging

Home list via **Paging 3** from day one. Detail loads events for one shipment only.

---

## 10. Notifications

```
diff → NotificationPolicy → NotificationDispatcher → NotificationCompat
```

| Channel | Use |
|---------|-----|
| `delivery_updates` | Milestones |
| `exceptions` | Delays / problems |
| `misc` | Rare system |

Rules: no marketing; group by shipment; deep link to detail; respect per-shipment toggle; **lock-screen redaction mode** (hide tracking number on secure lock screen).

---

## 11. Performance Budgets

| Metric | Goal (mid-range) |
|--------|------------------|
| Cold → first list frame (warm DB) | ≤ 500 ms p50 |
| Cold → interactive | ≤ 1.0 s p50 |
| Home scroll | 60 fps jank-free for typical lists |
| Refresh batch | Cap concurrency; never block UI thread |

### Techniques

- Baseline Profiles + R8 full mode + resource shrink  
- Lazy init OkHttp / registry  
- `LazyColumn` keys; immutable UI models where practical  
- No image decoder pipeline in MVP  
- App Startup only for truly critical pieces  

### WorkManager

- One unique periodic work for background refresh  
- `ExistingPeriodicWorkPolicy.UPDATE`  
- Constraints: network; battery-not-low for Battery/Balanced  
- Practical periodic floor ~15 minutes  
- Expedited only for user-initiated refresh  

---

## 12. Security (Engineering)

| Topic | Decision |
|-------|----------|
| Transport | TLS only; network security config |
| Pinning | Pracely proxy hosts only |
| WebView | **Forbidden** for courier HTML; Custom Tabs for fallback |
| At rest (MVP) | App-private + FBE; no SQLCipher |
| Backups | Cloud backup **excludes** shipment DB (`dataExtractionRules`) |
| Logging | Redacting tree; no tracking numbers in release |
| Root detection | **Do not implement** |
| API keys | Not in APK; proxy if required |

Full threat model: `PRIVACY.md`.

---

## 13. Engineering Operations

| Topic | Decision |
|-------|----------|
| CI | GitHub Actions: `assemble`, unit tests, Lint, Detekt on PRs |
| Style | Spotless + ktlint; Detekt |
| Deps | Version Catalog + Renovate/Dependabot |
| Build types | `debug`, `release` (add `benchmark` by launch candidate) |
| Product flavors | **None in MVP** |
| Logging | Timber + PII redaction; none/sparse in release |
| Crash | Opt-in scrubbed reporter **or** Play Vitals only until opted in |
| Analytics | **No** third-party product analytics SDK in MVP |
| Tests | Adapter fixtures mandatory; VM tests; critical Compose smoke |
| Localization | String resources from day one (English copy OK) |
| Size budget | Track APK/AAB size in CI; avoid GMS-heavy stacks without need |

### Courier Incident Playbook

1. Detect via fixture failure / user reports  
2. Disable or mark `UNSUPPORTED` in registry  
3. UI: last-known + Open website  
4. Fix parser + fixtures  
5. Ship hotfix  

---

## 14. Testing Strategy

| Layer | Approach |
|-------|----------|
| Parsers | Golden HTML/JSON fixtures per courier |
| Coordinator | Fake providers + in-memory Room |
| ViewModels | Turbine on UiState |
| UI | Critical flow Compose tests; screenshots later |
| Work | WorkManager test driver |

---

## 15. Decision Log

| ID | Decision | Status |
|----|----------|--------|
| D1 | Room SSOT; UI never binds to network models | Accepted |
| D2 | No accounts / central history in MVP | Accepted |
| D3 | Courier adapters + canonical statuses | Accepted |
| D4 | WorkManager only; no FGS MVP | Accepted |
| D5 | Compose + M3 | Accepted |
| D6 | Proxy only if `PROXY_REQUIRED`; no history store | Accepted |
| D7 | Lean modules: app/core/domain/courier | Accepted |
| D8 | Simple UDF; no MVI framework | Accepted |
| D9 | Kotlin Serialization only; no Coil MVP | Accepted |
| D10 | Paging 3 + FTS from day one | Accepted |
| D11 | Ephemeral refresh flags; durable timestamps | Accepted |
| D12 | Pin Pracely hosts only; never pin courier CDNs | Accepted |
| D13 | No root detection; no product analytics SDK MVP | Accepted |
| D14 | Hilt for MVP; domain stays pure Kotlin | Accepted |
| D15 | minSdk 26; target 35 | Accepted |

---

## Document Control

| Field | Value |
|-------|--------|
| **Product** | Pracely |
| **Status** | Foundation — post-review |
| **Related** | `ARCHITECTURE_REVIEW.md`, `PRODUCT.md`, `PRIVACY.md`, `DESIGN_SYSTEM.md`, `ROADMAP.md`, `README.md` |
