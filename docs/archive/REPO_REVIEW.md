# REPO_REVIEW.md

# Pracely — Pre-Courier Repository Review

**Stance:** Critical pass after contract docs.  
**Outcome:** Contracts are ready to lock. Scaffold is lean enough to proceed—with a short punch-list before/during first courier work.  
**Do not implement courier business logic until contracts are explicitly signed off.**

---

## 1. Verdict

| Area | Assessment |
|------|------------|
| Vision / product | Strong, coherent |
| Privacy posture | Strong; encoded in manifest + docs |
| Modular scaffold | Appropriately lean (`app/core/domain/courier`) |
| Status / data contracts | **Now locked** in new docs—scaffold enum lags (`INFO_RECEIVED`) |
| Over-engineering risk | **Low–moderate** (watch UseCase ceremony, dual DTO stacks) |
| Missing before courier #1 | Status enum rename, `content_fingerprint` column, registry wiring |

**Overall:** Good foundation. Not over-built. Ready for first provider **after** aligning code enums with `STATUS_SYSTEM.md`.

---

## 2. Unnecessary Complexity / Premature Abstraction

| Finding | Severity | Recommendation |
|---------|----------|----------------|
| `UseCase` marker interface with little use | Low | Keep optional; **don’t** wrap every repo call |
| `TrackingSnapshot` named both domain + “DTO” | Low | **One type** in `:domain` (already preferred in `DATA_MODEL.md`) |
| Empty feature packages + stub providers | OK | Fine for scaffold; don’t add more empty Gradle modules |
| `LoggingUiEventSink` unused | Low | Remove when touching `BaseViewModel` next, or use it |
| Retrofit placeholder `baseUrl = localhost` | Low | Prefer OkHttp-only calls per adapter until a real API needs Retrofit service interfaces |
| Coil on classpath with no images | Low | Acceptable per request; don’t fetch remote courier logos in MVP |

**Not premature (keep):** RefreshCoordinator split, CourierProvider, Paging, canonical status, Hilt modules, WorkManager unique work.

---

## 3. Over-Engineering Watchlist

- Do **not** add `:feature:*` Gradle modules yet  
- Do **not** introduce CMP/Wear “just in case”  
- Do **not** add SQLCipher, Sync, or AI scaffolds now  
- Do **not** build a generic “HTML scraper framework”—start with one courier’s concrete parser + fixtures  

---

## 4. Scalability Gaps (Client-Scale)

| Gap | Action |
|-----|--------|
| Registry currently `emptyList()` | Wire ship-gate stubs + Fake for debug |
| No per-courier backoff state persisted | Add simple cooldown fields or in-memory map in coordinator impl |
| FTS not created yet | Add with first search implementation / migration |
| Proxy story undocumented per courier | Fill provider template in `API_SPEC.md` when access ≠ DIRECT |

Docs adequately cover 1M-device polling theory; implementation must obey caps.

---

## 5. Android Best Practices — Gaps

| Item | Status |
|------|--------|
| Edge-to-edge | Present in `MainActivity` |
| Predictive back | **Not yet wired** — add with first UI polish |
| Baseline Profiles module | Profile checked in; not yet measured on a mid-range phone |
| `benchmark` build type | Present |
| Room destructive migration in debug | OK pre-beta; **remove for RC** |
| Hilt WorkManager initializer removal | Present in manifest |
| WindowSizeClass | Not used yet — OK for phone-first MVP |
| Screenshot tests | Not yet — add when UI stabilizes |

---

## 6. Privacy Considerations — Gaps

| Item | Status |
|------|--------|
| Backup exclusion | Encoded |
| Cleartext denied | Encoded |
| Privacy Center UI | Shell only — **must ship before public beta** |
| Clipboard policy | Spec’d; not implemented |
| Notification redaction | Spec’d; dispatcher stub |
| Data Safety form | Documented mapping; not filed |

No hidden analytics SDK found in Gradle catalog—good.

---

## 7. Contract Alignment Issues (Must Resolve at Implementation Start)

| Contract | Scaffold drift |
|----------|----------------|
| `STATUS_SYSTEM.md` | Code still has `INFO_RECEIVED`; missing `FAILED`/`LOST`/`CANCELLED`/`CREATED` |
| `DATA_MODEL.md` | `content_fingerprint` column not in entity yet |
| Labels | Correctly absent from MVP UI |
| `COMPETITORS.md` | Living; pricing needs store re-verify before claims |

**Rule:** Update Kotlin to match contracts in the **same PR series** as first courier—not in a drive-by mid-feature.

---

## 8. Document Map (Authoritative Order)

1. `VISION.md` — North Star  
2. `PRODUCT.md` / `ROADMAP.md` — scope  
3. `PRIVACY.md` — egress law  
4. `STATUS_SYSTEM.md` — status law  
5. `DATA_MODEL.md` / `API_SPEC.md` — data & provider law  
6. `FEATURE_SPEC.md` / `DESIGN_TOKENS.md` — UX law  
7. `ARCHITECTURE.md` — system shape  
8. `QUALITY.md` — Done means Done  
9. `COMPETITORS.md` — market context  
10. `ARCHITECTURE_REVIEW.md` / this file — decision history  

---

## 9. Go / No-Go for First Courier

| Check | Status |
|-------|--------|
| Vision locked | Yes |
| Privacy locked | Yes |
| Status system locked | Yes (docs) |
| Provider API locked | Yes |
| Feature specs MVP | Yes |
| Quality DoD | Yes |
| Code enum synced | **No — do first** |
| Business logic started | No (correct) |

**Recommendation:** Sign off contracts → sync `CanonicalStatus` + schema fingerprint → implement **Delhivery** (or Fake E2E vertical slice then Delhivery) per `API_SPEC.md` checklist.

---

## Document Control

| Field | Value |
|-------|--------|
| **Date** | 2026-07-21 |
| **Status** | Pre-courier gate |
