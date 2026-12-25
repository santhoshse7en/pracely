# ARCHITECTURE_REVIEW.md

# Pracely — Final Architecture Review

**Reviewer stance:** Lead Android Architect (critical).  
**Scope:** All foundation docs prior to scaffold.  
**Rule:** Challenge defaults. Prefer redesign-before-code over polite agreement.

**Verdict:** Directionally strong (local-first, Room SSOT, courier adapters, honest privacy). **Not yet production-quality.** Several decisions will create tech debt, Play-policy risk, or MVP bloat if left unchanged. This report lists findings, then **Accepted Changes** that must land in the docs before scaffolding.

---

## Implementation status (2026-07-22)

**Scaffold shipped.** `0.1.0-scaffold` is a working Android app — the pre-scaffold gate below is **historical**. Use `README.md` + `ROADMAP.md` for current capability truth.

| Accepted change area | Status |
|----------------------|--------|
| Lean modules (`app`, `core`, `domain`, `courier`, `baselineprofile`) | ✅ |
| Room SSOT + Paging | ✅ (schema v5; FTS deferred) |
| Split read/write repos + RefreshCoordinator | ✅ |
| 5 courier providers (3 DIRECT, 2 PROXY_REQUIRED) | ✅ |
| Backup exclusion rules | ✅ |
| Share target + Order Inbox extraction | ✅ (ahead of original V1) |
| Delivery Insights + journey replay | ✅ (ahead of original V2) |
| Baseline Profiles module + benchmark build type | ✅ |
| Privacy Center dedicated screen | ❌ (distributed UI) |
| FTS search | ❌ (in-memory filter) |
| Scanner | ❌ |
| Glance widget | ❌ |
| Lint in CI + cold-start budget sign-off | ❌ (launch blockers) |

**Remaining launch risks:** DTDC/Xpressbees need proxy; adapter real-device QA; refresh-policy UI unwired; notes UI missing; overclaiming courier count in marketing copy.

---

## Executive Summary

| Area | Grade | One-line |
|------|-------|----------|
| Product vision | A− | Clear wedge; competitor specificity weak; MVP slightly fat |
| Architecture | B | Solid offline-first core; module/DI/KMP posture under-specified; proxy scale risk |
| Privacy | B+ | Honest promises; backup decision soft; Android 15+ / Play Data Safety incomplete |
| Performance | C+ | Intent good; missing Baseline Profiles, Paging, WorkManager quotas, cold-start budget |
| Design / UX | B | Strong Material You; adaptive/fold/tablet/widget contracts thin for MVP readiness |
| Engineering ops | D | CI/CD, flavors, quality gates, analytics policy largely absent |
| Security | C | Threat model shallow; network security config / pinning / at-rest encryption undecided |

**Do not scaffold until Accepted Changes below are merged into the six foundation docs.**

---

## 1. Architecture

### 1.1 Is this scalable to 1M+ users?

**Challenge:** Local-first apps do not “scale” like backends. At 1M users, the bottlenecks are:

1. **Courier rate limits / IP bans** if every client polls aggressively  
2. **Thin proxy** becoming a de-facto backend (cost, abuse, ToS, correlation risk)  
3. **APK size + startup** as courier parsers accumulate  
4. **Support load** when adapters break overnight  

Current docs treat proxy as a casual “optional.” At scale, a proxy that many couriers require **is** infrastructure—and “no history DB” does not mean “no scale problem.”

**Accepted change:**

- Document **Client-scale architecture**: budgets for concurrent refreshes, global backoff, jitter, and per-courier quotas.  
- Classify couriers as `DIRECT` | `PROXY_REQUIRED` | `UNSUPPORTED`.  
- Proxy design constraints for 1M users: anonymized relay, no user IDs, short TTL logs, abuse rate limits, multi-region optional later.  
- Explicit statement: **1M users is a client + courier-health problem first; cloud history is not the scaling path.**

### 1.2 Anti-patterns in the current plan

| Anti-pattern | Why it hurts | Fix |
|--------------|--------------|-----|
| One Gradle module per courier on day one | Slow builds, dependency hell, fake modularity | Single `:courier` impl module; packages per courier; split only when binary isolation is needed |
| UseCase for every CRUD | Ceremony; ViewModel → Repository is enough for MVP | Optional interactors only for multi-repo orchestration |
| Vague “MVI / UDF” | Teams over-build Orbit/Redux clones | **Simple UDF**: immutable `UiState` + `UiEvent` + one-shot `UiEffect`; no global store |
| `refresh_state` persisted on every poll | Write amplification, Flow storms | Persist durable freshness timestamps; keep **ephemeral** refreshing flags in memory / `MutableStateFlow` |
| Moshi **or** Kotlin Serialization | Indecision = dual stacks | **Kotlin Serialization only** |
| CameraX + ML Kit **or** ZXing | ML Kit / GMS weight; policy surface | MVP: **CameraX + ZXing/ML Kit barcode** decision locked — prefer **ZXing or barcode-scanning library without mandatory GMS** unless Play Services already required |
| Coil “if needed” | Dead dependency | **No image loader in MVP**; courier marks as Vector/XML |
| God `ShipmentRepository` | Becomes untestable blob | Split `ShipmentReadRepository` / `ShipmentWriteRepository` / `RefreshCoordinator` (or clear internal collaborators) |

### 1.3 Better package / module structure

**Reject** early `:feature:home`, `:feature:scanner`, … Gradle explosion.

**Accepted scaffold modules (lean):**

```
:app                 # shell, nav host, DI entry
:core                # model, database, datastore, network, common, ui
:domain              # pure Kotlin contracts + optional use cases (no Android)
:courier             # api + all adapter implementations (packages)
:baselineprofile     # (add by V1 launch candidate)
```

Features live as **packages** under `app` or `core` until a feature needs its own lifecycle/binary boundary.

**KMP / Wear / Desktop future-proofing:**

- Current docs say “no CMP in MVP” but never design the seam.  
- **Accepted:** `:domain` + courier **API** pure Kotlin (no Android imports). Android adapters (OkHttp, Room) stay in `:core` / `:courier` android variants.  
- **Do not** adopt Compose Multiplatform, Wear, or Desktop in roadmap as commitments until Android phone MVP wins. Document as **non-goals with seams reserved.**  
- Wear OS glance later should read the **same Room DB** via multi-process carefully—or a small shared DataStore summary; do not design Wear now.

### 1.4 Dependency injection

**Hilt is fine for Android-only MVP.** Challenge: Hilt is a CMP dead-end and hurts compile times.

**Accepted:**

- MVP: **Hilt**  
- Decision log: if CMP becomes real, migrate DI to **kotlin-inject** or similar; do not leak `android.*` into `:domain`  
- Avoid entry-point sprawl; prefer constructor injection; limit `@Singleton` surface (OkHttp, DB, Registry)

### 1.5 State management

**Accepted standard:**

```
UiState (immutable, Stable where possible)
UiEvent (user intents)
UiEffect (one-shot: snackbar, nav) via Channel/SharedFlow
ViewModel + SavedStateHandle for process death (add-shipment draft, scroll anchors)
```

No global Redux. No MVI framework dependency in MVP.

### 1.6 Repository pattern

**Keep** SSOT via Room. **Tighten:**

- UI collects `Flow` from DB only  
- `RefreshCoordinator` owns locks, jitter, concurrency caps  
- Idempotent upserts by `fingerprint`  
- Explicit `RefreshOutcome`  
- Never expose courier DTOs above repository boundary  

### 1.7 Offline-first correctness

Gaps in docs:

- Race: two workers refresh same shipment → need **per-shipment Mutex** + transactional upsert  
- Partial failure: events written but shipment status not updated → **single transaction**  
- Clock skew: courier timestamps vs device → store both `event_time` and `received_at`  
- “Stale” definition missing numeric thresholds  
- Search: LIKE won’t scale → **FTS4** on title/tracking/notes  

**Accepted:** add correctness section with transactional refresh, mutex, FTS, ephemeral refresh flags, stale TTLs.

---

## 2. Privacy

### 2.1 Hidden privacy risks (docs understated)

| Risk | Why it matters | Mitigation to document |
|------|----------------|------------------------|
| **Notification shade / lock screen** | Tracking numbers visible to shoulder-surfers, screenshots | Sensitive notification flag / redacted lock-screen text; user toggle |
| **Clipboard** | Auto-read clipboard is sensitive (Android 12+ toast / privacy) | Clipboard suggest **only on Add screen focus**, never background sniffer |
| **Proxy correlation** | Same relay IP + timing can link shipments | No user ID; TLS; minimal headers; short logs; consider oblivious patterns later |
| **Crash reporters** | Stack traces + breadcrumbs leak PII | Default **off** or scrubber-first; never log tracking # |
| **Play Integrity / Advertising ID** | Not needed; easy foot-gun | **Do not integrate** unless abuse demands |
| **HTML scraping** | May capture recipient city/phone fragments in pages | Strip/minimize stored fields; don’t keep raw HTML by default |
| **Device backup / transfer** | Cloud backup vs D2D transfer differ on Android 12+ | Explicit `dataExtractionRules` |
| **Legal ToS** | Unofficial tracking endpoints may violate courier ToS | Product/legal risk register; prefer official APIs; degrade gracefully |

### 2.2 Google Play policy compliance

Docs missing:

- Play **Data safety** form mapping  
- Photo/Video permission policy (CAMERA only; no broad READ_MEDIA)  
- Foreground service types if used (prefer **no FGS** in MVP—WorkManager only)  
- Declared ads = **No**  
- Deceptive behavior: scraping presented honestly  
- Background location = unused (confirm)  

### 2.3 Android 15+ considerations

- Edge-to-edge required behaviors  
- Predictive back  
- Notification permission UX already noted—add **private notifications**  
- Partial media permissions N/A if camera-only  
- Credential Manager N/A without accounts  

### 2.4 Backup / restore

**Challenge:** “Exclude or document” is not a decision.

**Accepted lock:**

- `fullBackupContent` / `dataExtractionRules`: **exclude Room DB + sensitive files from cloud backup**  
- Allow **device-to-device transfer** only if encrypted path is defined; otherwise exclude there too until V1 export exists  
- V1: user-initiated encrypted export via SAF is the restore story  

### 2.5 Network security configuration

**Accepted MVP:**

- `cleartextTrafficPermitted="false"`  
- `network_security_config.xml` committed at scaffold  
- Debug overrides only on `debuggable` builds  

### 2.6 Certificate pinning

**Challenge:** “Evaluate in V1” is late for the **Pracely proxy** (if any). Pinning public courier CDNs is fragile (cert rotation).

**Accepted:**

- Pin **only** Pracely-operated hosts (if proxy exists), with backup pins + kill-switch  
- Do **not** pin arbitrary courier CDNs in MVP  
- Document pin failure UX (fail closed to local cache + error)  

### 2.7 Encryption at rest

**Challenge:** “Consider SQLCipher later” ignores that File-Based Encryption already protects idle devices; SQLCipher mainly helps **rooted / backup extraction** edge cases.

**Accepted:**

- MVP: rely on **app-private storage + FBE**; no SQLCipher  
- V1: optional SQLCipher **or** EncryptedFile exports—pick based on threat model review  
- Secrets (if any): Android Keystore + EncryptedSharedPreferences  

### 2.8 Data export / delete

**Accepted MVP minimum:**

- Delete one shipment  
- Clear all local data  
- **V1:** JSON export/import (portable schema versioned)  

Document retention: terminal shipments retained until user deletes (no silent cloud purge—there is no cloud history).

---

## 3. Performance

### 3.1 Cold start

Missing budgets. **Accepted targets (mid-range, e.g. Snapdragon 6/7 gen class):**

| Metric | Budget |
|--------|--------|
| Time to first frame (local list from warm DB) | ≤ 500 ms p50 goal |
| Time to interactive | ≤ 1.0 s p50 goal |
| Deferred init | OkHttp/courier registry lazy; no disk I/O on main beyond first Room open |

Tools: **Baseline Profiles**, R8 full mode, App Startup only for critical paths, avoid reflection-heavy DI graphs at first frame.

### 3.2 Battery & background refresh

**Challenge:** “Frequent” mode fights Doze and Play policy optics.

**Accepted:**

- Default **Balanced**  
- Single **unique periodic worker** batching active shipments (not N workers)  
- Min interval respect WorkManager practical floors (~15 min periodic)  
- Jitter + per-courier backoff  
- Stop/slow refresh for `DELIVERED`/`RETURNED`  
- No exact alarms in MVP  
- No foreground service in MVP  

### 3.3 WorkManager limits

Document: unique work names, `ExistingPeriodicWorkPolicy.UPDATE`, expedited work **only** for user-initiated refresh, constraint sets, and Android 12+ quota behavior (degrade to manual).

### 3.4 Large Room DB

**Accepted:**

- **Paging 3** for home list from day one (even if early users have few rows—correctness habit)  
- Detail loads events for one `shipment_id` only  
- Indexes as specified + FTS  
- Optional event pruning policy later (keep last N + all status-changing events)  

### 3.5 Image loading

**Accepted:** No Coil/Glide in MVP. Vector courier badges.

### 3.6 Memory leaks / Compose

Document engineering rules:

- `viewModelScope` / `lifecycleScope` only  
- `LazyColumn(key = shipment.id)`  
- Immutable/`@Immutable` list models where practical  
- Avoid holding `Context` in singletons beyond `applicationContext`  
- Cancel camera analyzer on dispose  

---

## 4. Product

### 4.1 MVP is slightly overweight

**Cut or defer:**

| Item | Action | Why |
|------|--------|-----|
| Simple labels | → V1 | Favorites + notes cover 80% |
| Archive | Keep MVP but simplify (hide delivered) via filter—not full archive IA | Reduce IA complexity |
| 9–11 couriers | **MVP ship gate = 4–5 rock-solid** | Quality > vanity count |
| Scanner | Keep (activation) but non-blocking if camera denied | Core path = manual entry |
| Auto-detect multi-probe | Confirm-first only | Avoid fan-out bans |

### 4.2 Missing MVP features users actually care about

**Add to MVP:**

1. **Paste / clipboard assist on Add screen** (session-scoped, not background)  
2. **Copy tracking number**  
3. **Open on courier website** (external intent) as fallback when parse fails  
4. **Duplicate tracking detection**  
5. **Manual status override / “Mark delivered”** (local-only) for edge cases  
6. **Share text into app** can wait for V1, but **plain share-out** of tracking status is cheap—add MVP share-out  
7. **Expected-today / Active vs Completed** default home filter  

### 4.3 Competitive advantage vs TrackParcel, 17TRACK, AfterShip

Docs were generic (“various Play Store trackers”). **Accepted named comparison:**

| Competitor | Strength | Gap Pracely exploits |
|------------|----------|----------------------|
| **17TRACK** | Huge courier catalog, cross-border | Cloud account gravity; not India-UX-first; privacy opaque |
| **AfterShip** | Strong B2B tracking infrastructure; consumer surface uneven | Not privacy-local; not Android-craft/India companion |
| **TrackParcel / India Play trackers** | Local couriers, Hindi sometimes | Ads, clutter, weak trust story, mediocre Material design |

**Killer differentiators to emphasize:** local-first by architecture, no ads, Material You craft, India status taxonomy (RTO/COD realities), transparent egress, lock-screen-safe notifications.

### 4.4 “Killer features” worth protecting

1. Trustworthy local history without account wall  
2. Calm, milestone-only notifications  
3. Fast add (clipboard + scanner + detect)  
4. Honest failure + courier site fallback  
5. (V1) Widget showing **today’s expected** packages  

AI is **not** a killer feature for MVP—correct.

---

## 5. Android UX

### Gaps

- No **edge-to-edge** / **predictive back** contract  
- Tablet / fold deferred too casually—should use **WindowSizeClass** scaffolding even if single-column  
- Widget design preview OK for V1; add **Glance** as implementation choice  
- Notification **grouping**, summary, and **lock-screen redaction** missing  
- Dynamic color + **semantic status colors** conflict—document that status hues are **fixed semantic**, not dynamic  

### Accepted UX locks

- Edge-to-edge from MVP  
- Predictive back enabled  
- `WindowSizeClass` ready; phone-first layouts  
- Status colors **do not** follow wallpaper  
- Notification privacy modes in Settings  
- Large-font / TalkBack as exit criteria (already)  

---

## 6. Engineering (largely missing)

**Accepted additions to architecture/roadmap/readme:**

| Topic | Decision |
|-------|----------|
| CI | GitHub Actions: assemble, unit tests, lint, detekt on PR |
| Code quality | Detekt + Spotless (ktlint) + Android Lint |
| Dependencies | Gradle Version Catalog + Dependabot/Renovate |
| Build types | `debug`, `release`, `benchmark` (benchmark by V1) |
| Flavors | **No product flavors in MVP** (avoid `free/pro`); use build types only |
| Logging | Timber (or similar) + **PiiRedactingTree**; logs stripped in release |
| Crash reporting | **Opt-in** after onboarding privacy screen; scrubbing mandatory; vendor TBD (Sentry vs Play Vitals-only) |
| Analytics | **No third-party product analytics in MVP**; Play Vitals only; optional first-party later |
| Testing | Mapper fixtures mandatory; VM tests; smoke Compose UI; screenshot in CI later |
| R8 | Minify + shrink resources on release from day one |
| Signing | Play App Signing; secrets in CI OIDC—not in git |

---

## 7. Security

### Threat model (must add)

| Asset | Adversary | Impact | Control |
|-------|-----------|--------|---------|
| Tracking history on device | Casual shoulder surf / stolen unlocked phone | PII leak | Lock screen; notif redaction; optional encrypt later |
| Tracking history on device | Root / malware | PII leak | OS boundary; accept residual risk |
| Tracking number in transit | Network MITM | Intercept lookups | TLS; pin Pracely proxy only |
| Adapter secrets | Reverse engineering | Abuse | No secrets in APK; proxy |
| Proxy abuse | Bots at 1M scale | Cost / ban | Rate limit, WAF later |
| Scraped HTML | Malicious content | XSS if WebView | **No WebView rendering of courier HTML** |

### Reject for MVP

- Root detection / tamper / SafetyNet theater (hurts enthusiasts; weak security; privacy optics)  
- Obfuscation-as-security fantasy beyond normal R8  

### Accept

- Network security config  
- No cleartext  
- No WebView for tracking pages (Custom Tabs for “Open website” only)  
- Keystore if secrets appear  
- Export encryption in V1  

---

## 8. Future / Tech Debt / Redesigns Before Code

### Decisions that become debt if unchanged

1. HTML scrape adapters without fixture CI → weekend fire drills  
2. Per-courier Gradle modules too early → build-time debt  
3. Hilt + Android-tainted domain → painful CMP later  
4. Persisted refresh spinner state → janky Flows  
5. Unbounded courier logos via URL → privacy + perf debt (avoid)  
6. Soft backup policy → accidental Google cloud copies of history  
7. Pinning courier CDNs → production outages  

### Redesign before writing code (mandatory)

1. Lean module graph (`app` / `core` / `domain` / `courier`)  
2. Lock serialization, barcode stack, no image loader  
3. Hard backup exclusion rules  
4. RefreshCoordinator + ephemeral UI refresh state  
5. Paging + FTS in schema  
6. MVP courier ship gate = 4–5  
7. Add clipboard-assist / copy / open-website / duplicate detection to MVP  
8. Engineering ops section (CI, logging, crash opt-in, no analytics SDK)  
9. Named competitor section  
10. Threat model + network security + proxy pinning policy  

### Still missing from docs (must add)

- Legal/ToS risk register for unofficial endpoints  
- Versioned export schema  
- Performance budgets  
- Data Safety form mapping  
- Incident response when a courier breaks  
- Localization plan (string resources from day one even if English-only)  
- `minSdk` / `targetSdk` lock  
- App size budget  

---

## Accepted Change Checklist (Documentation Update)

- [x] Produce this review report  
- [x] Update `PRODUCT.md` — MVP cuts/adds, named competitors, killer features  
- [x] Update `ARCHITECTURE.md` — modules, UDF, RefreshCoordinator, performance, CI, security, KMP seams  
- [x] Update `DESIGN_SYSTEM.md` — edge-to-edge, adaptive, status vs dynamic color, notification privacy UX  
- [x] Update `ROADMAP.md` — rephase labels/archive; engineering milestones; ship gate  
- [x] Update `PRIVACY.md` — backup lock, Data Safety, notifications, clipboard, DPDP, threat model  
- [x] Update `README.md` — new module graph, review link, toolchain locks  

**Documentation is production-quality for foundation purposes.**  
**Scaffolding remains blocked until explicit product/engineering sign-off.**

---

## Document Control

| Field | Value |
|-------|--------|
| **Product** | Pracely |
| **Status** | Review complete — docs updated |
| **Related** | All foundation markdown files |
