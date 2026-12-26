# API_SPEC.md

# Pracely — CourierProvider API Specification

**Goal:** Adding a courier = implement one `CourierProvider` + fixtures + status map.  
No UI or Room knowledge inside providers.

Contracts live in `:domain` (`CourierProvider`, `CourierRegistry`).  
Implementations live in `:courier/<name>/`.

Related: `STATUS_SYSTEM.md`, `DATA_MODEL.md`, `PRIVACY.md`, `ARCHITECTURE.md`.

---

## 1. Design Principles

1. **Provider isolation** — one class (or package) per courier.  
2. **Canonical outputs only** — `TrackingSnapshot` uses `CanonicalStatus`.  
3. **Typed errors** — no free-form exceptions for expected failures.  
4. **Deterministic fixtures** — golden files in CI.  
5. **Access class explicit** — `DIRECT` / `PROXY_REQUIRED` / `UNSUPPORTED`.  
6. **No speculative fan-out** — detection is local heuristics; confirm in UI.  
7. **PII-safe** — never log tracking numbers; don’t persist raw HTML by default.

---

## 2. Core Interfaces

### 2.1 `CourierProvider`

```kotlin
interface CourierProvider {
    val id: CourierId
    val displayName: String
    val access: CourierAccess
    val capabilities: Set<CourierCapability>

    fun detect(trackingNumber: TrackingNumber): DetectionResult

    suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot>

    /** The courier's own page for this number, or null when there is none. */
    fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String? = null
}
```

### 2.2 `CourierRegistry`

```kotlin
interface CourierRegistry {
    fun all(): List<CourierProvider>
    fun find(id: CourierId): CourierProvider?
    fun detect(trackingNumber: TrackingNumber): List<DetectionResult> // sorted by confidence
}
```

### 2.3 Capabilities

| Capability | Meaning | Required? |
|------------|---------|-------------------------|
| `TRACK` | Can return `TrackingSnapshot` | **Yes** for ship-gate couriers |
| `DETECT` | Heuristic ID recognition | Strongly preferred |
| `ETA` | Provides ETA field when available | Optional |

A provider without `TRACK` must be `UNSUPPORTED` or catalog-only.

### 2.4 Access

| Access | Behavior |
|--------|----------|
| `DIRECT` | Device HTTPS to courier (preferred) |
| `PROXY_REQUIRED` | Via the Pracely proxy; say so in the in-app privacy text when used |
| `UNSUPPORTED` | UI offers open-website / manual only |

---

## 3. Inputs

### `track(trackingNumber)`

| Input | Rules |
|-------|-------|
| `trackingNumber` | Non-blank; provider may normalize (trim, uppercase) |
| Implicit | Network via injected OkHttp/client; timeouts from `NetworkDefaults` |
| Must **not** receive | Notes, user id, advertising id, precise location |

### `detect(trackingNumber)`

| Input | Rules |
|-------|-------|
| Local only | **No network** |
| Output | `DetectionResult(courierId, confidence)` |

| Confidence | UI behavior |
|------------|-------------|
| `HIGH` | Pre-select; still confirm if multiple HIGH |
| `MEDIUM` | Suggest; require confirm |
| `LOW` | Show in list weakly |
| `NONE` | Omit from suggestions |

---

## 4. Outputs

### Success: `TrackingSnapshot`

| Field | Requirement |
|-------|-------------|
| `trackingNumber` | Echo normalized form |
| `courierId` | Must equal `provider.id` |
| `status` | Canonical (`STATUS_SYSTEM.md`) |
| `events` | Chronological intent via fingerprints + sort keys applied by coordinator |
| `etaEpochMillis` | Only if capability/data supports |
| `contentFingerprint` | Stable hash of meaningful content for change detection |
| `fetchedAtEpochMillis` | Device time at fetch completion |

### Event rows

Each event **must** include:

- `fingerprint` (unique within shipment content)
- `description` (human-readable, sanitized)
- `status` (canonical)

Fingerprint recipe (recommended): hash(`rawStatus|description|location|eventTime`).

---

## 5. Errors (`Outcome.Failure` / `DomainError`)

| Error | When | Retryable? | User guidance |
|-------|------|------------|---------------|
| `Network` | DNS/TLS/timeout/offline mid-flight | Yes (backoff) | Keep local; retry |
| `NotFound` | Courier says unknown AWB | No (until user edits) | Check number/courier |
| `Parse` | Unexpected payload shape | Soft yes (after fix) | Open website fallback |
| `Blocked` | 403/captcha/WAF | Maybe via proxy later | Degrade; incident |
| `Unsupported` | Access unsupported / not implemented | No | Hide or website-only |
| `Validation` | Empty/illegal tracking format | No | Fix input |
| `Unknown` | Catch-all | Cautious | Generic error |

Providers **return** these; they don’t toast UI.

---

## 6. Retry Policy (Coordinator-Owned)

Providers should be **mostly side-effect free** per call. Retries live in `RefreshCoordinator`:

| Case | Policy |
|------|--------|
| `Network` | Up to 2 retries, after 1 and 2 seconds |
| `Parse` / `NotFound` / `Validation` | No auto-retry |
| `Blocked` | No retry; the whole courier is left alone for 15 minutes |
| Pulling to refresh | Skips a shipment checked in the last minute |
| Periodic worker | One pass per shipment per run; skips one checked in the last 10 minutes |

**Provider-level:** idempotent GETs only; no mutating courier APIs.

---

## 7. Rate Limiting

| Layer | Rule |
|-------|------|
| Per shipment | One request at a time, with the minimum gaps above |
| Per courier | One request at a time; 15 minute pause after `Blocked` |
| Across couriers | Side by side, so a slow one doesn't hold up the rest |
| Detect | Free (local) |
| Proxy | Limits requests per address; the app still backs off |

---

## 8. Authentication

| Pattern | Rule |
|---------|------------|
| None / public tracking page | Preferred |
| API key in APK | **Forbidden** |
| Session cookies | Avoid; if unavoidable, ephemeral in memory only |
| Proxy-held secrets | Allowed for `PROXY_REQUIRED` only |

Document auth mode in provider KDoc:

```text
AuthMode: NONE | PROXY_SECRET | EPHEMERAL_SESSION
```

---

## 9. Status Mapping

Every provider ships a pure mapper:

```text
rawStatus + context → CanonicalStatus
```

Must cover fixtures for ship-gate couriers. Unmapped → `UNKNOWN`.  
See `STATUS_SYSTEM.md`.

---

## 10. Timeline Mapping

| Concern | Rule |
|---------|------|
| Order | Coordinator assigns `sortKey`; provider events should be oldest→newest if possible |
| Dedupe | `fingerprint` unique per shipment |
| Empty timeline | Allowed if status-only; UI shows header status + empty state |
| Locations | Strings only; the app matches known places for the map |
| Sanitization | Strip scripts; collapse whitespace; max length guard |

---

## 11. Checklist: Adding a New Courier

1. Add `CourierId` constant.  
2. Implement `CourierProvider` in `:courier/<slug>/`.  
3. Status mapping table + unit tests.  
4. Golden fixtures (success, not found, weird payload).  
5. Register in `DefaultCourierRegistry` / DI list.  
6. Set `access` correctly; if proxy, update `PRIVACY.md` and the in-app privacy text.  
7. Provide website URL template for fallback.  
8. Manual device QA on mid-range network.  
9. Add a case to the live format check (`courier/src/test/.../live`), using a made-up number.  
10. Update the courier lists in `README.md`, `ROADMAP.md` and `docs/play/STORE_LISTING.md`.  

**No** changes to UI modules required beyond registry pickup.

---

## 12. Per-Provider Spec Template

Copy for each courier (fill during implementation—not business logic now):

### Provider: `<Name>`

| Field | Value |
|-------|-------|
| `id` | |
| Capabilities | TRACK / DETECT / ETA |
| Access | DIRECT / PROXY_REQUIRED |
| AuthMode | NONE / … |
| Inputs | tracking number format notes |
| Detect heuristics | regex/checksum summary |
| Track endpoint(s) | URL patterns (no secrets) |
| Status map | link to table |
| Timeline source | JSON field / HTML selectors (documented) |
| Errors observed | |
| Retry / rate notes | |
| Website fallback | |
| Fixtures path | `courier/src/test/resources/<id>/` |

### Current couriers

| # | Courier | Access | Track surface |
|---|---------|--------|---------------|
| 1 | Delhivery | `DIRECT` | Public web API (`GET /v3/track?wbn=`) |
| 2 | Ekart | `DIRECT` | Public web API (`POST /ekartlogistics-web-routes-api/ekartlogistics-web-proxy/trackings/v2`, session + CSRF bootstrap from track page — no secrets). The reply is keyed by tracking number, and `{}` means not found. Address changed in December 2026; a real package has not been checked yet |
| 3 | Blue Dart | `DIRECT` | Public result page (`GET /trackdartresultthirdparty?trackNo=`), server-rendered HTML parsed on-device — no key, no session |
| 4 | DTDC | `PROXY_REQUIRED` | Thin proxy → merchant `JSONCnTrk/getTrackDetails` (`x-access-token` server-side). App: AWB-only. See `proxy/README.md`. Website deep-link remains as fallback. |
| 5 | Xpressbees | `UNSUPPORTED` (website) | Detection and website link only. Their site asks for a solved puzzle before every lookup to keep automated lookups out, and Pracely respects that |
| 6 | Shadowfax | `DIRECT` | Public `GET …/web_app/delivery/track/{AWB}/` with `sfxTrackStaticToken` bootstrapped from `tracker.shadowfax.in` (same public client token as the website) |
| 7 | Valmo | `DIRECT` | Public `GET /api/valmo-web/track-order?tracking_id=` (same BFF as valmo.in/track SPA) |
| 8 | Gati | `DIRECT` | Public `POST /gwebforms/GatijsonDktTrack3.jsp` (`dktno=`) — consumer mobile JSON, no secrets |
| 9 | Allcargo | `DIRECT` | Same Express JSON as Gati (post-merger brand); website `allcargologistics.com/track-shipment` |
| 10 | Shree Maruti | `DIRECT` | Public `GET …/tracking/v2/{AWB}` (delcaper / hubops — same as SMILe tracker SPA) |
| 11 | Trackon | `DIRECT` | Public tracking page (`GET /courier-tracking?awb=`), server-rendered HTML parsed on-device, with no key or session. Success layout taken from the page's own script; a real package has not been checked yet |
| 12 | ST Courier | `UNSUPPORTED` (website) | Detection and website link only; in-app tracking needs a real successful result to build from |
| 13 | India Post | `PROXY_REQUIRED` | CAPTCHA-gated Track & Trace / contractual CEPT API; in-app = detect + website deep link until proxy exists |
| 14 | Zopoxo | `DIRECT` | Booking service, used only when the number doesn't clearly belong to a courier. Three public lookups (`GetOrderDetails` → `GetBrandTrackingDetails` → `GetTrackingWithAwbOrOrderName`), no key or session |

---

## 13. Test Contract

| Test | Required |
|------|----------|
| Mapper unit tests | Yes |
| Fixture `track()` success | Yes |
| Fixture not found | Yes |
| Detect NONE vs HIGH samples | Yes if DETECT |
| No network in `detect` | Enforced by review |
| PII absent from thrown messages | Yes |
| Live format check with a made-up number | Yes, for every `DIRECT` courier |

The live check runs daily in GitHub Actions (`courier-formats.yml`). It catches a changed address or answer shape. It can't catch a change that shows only for real packages.
