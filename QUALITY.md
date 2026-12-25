# QUALITY.md

# Pracely — Engineering Quality Standards

Standards for every PR, release, and AI/human contributor.  
Related: `ARCHITECTURE.md`, `PRIVACY.md`, `POSITIONING.md`, `FEATURE_SPEC.md`, `API_SPEC.md`.

**Architecture is a feature** — local-first history, offline read, no account wall, honest egress, and battery-aware refresh are product value, not invisible plumbing (`POSITIONING.md`).

---

## 1. Definition of Done (Feature / Courier / Bugfix)

A change is **Done** only when all applicable boxes pass:

- [ ] Matches locked contracts (`DATA_MODEL`, `STATUS_SYSTEM`, `API_SPEC`, `FEATURE_SPEC`, `DESIGN_TOKENS`)  
- [ ] Aligns with `POSITIONING.md` pillars and **non-goals** (not a catalog race / cloud-first creep)  
- [ ] Aligns with `PRODUCT_PRINCIPLES.md` (reliability > coverage · native · explainable)  
- [ ] No new permission/egress without `PRIVACY.md` + Privacy Center update  
- [ ] Unit tests for new mappers/logic; fixtures for courier parsers  
- [ ] UI uses canonical status only (no raw status branching in chrome)  
- [ ] Offline path verified (read works without network)  
- [ ] Error path keeps last-known local data  
- [ ] Accessibility smoke (TalkBack labels, 48 dp targets, not color-only)  
- [ ] No tracking numbers in logs  
- [ ] Detekt + Spotless clean on touched modules  
- [ ] Performance: no main-thread network/DB writes; list uses Paging  
- [ ] Changelog / PR description explains user impact  

Courier-specific extra:

- [ ] Status mapping table complete + tested  
- [ ] Success + NotFound fixtures  
- [ ] Website fallback URL documented  
- [ ] Access mode (`DIRECT`/`PROXY_REQUIRED`) correct  

---

## 2. Coverage Goals

| Layer | Goal | Notes |
|-------|------|-------|
| Courier mappers / parsers | **≥ 90%** line on mapper packages | Fixtures mandatory |
| Domain pure functions | **≥ 80%** | |
| RefreshCoordinator | **≥ 70%** | Fake providers + in-memory Room |
| ViewModels | **≥ 60%** | Turbine on UiState |
| Compose UI | Critical smoke flows (androidTest) | Not % obsessed |
| Overall app | Trend upward; no hard vanity % gate pre-MVP | CI must stay green |

**Fail CI on:** broken unit, device or proxy tests, unformatted code, Detekt or Lint errors, assemble failure, leaked secrets.

---

## 3. Code Review Checklist

### Architecture
- [ ] Dependencies point inward (`app → core → domain`, `courier → domain`)  
- [ ] No Room/Compose types in `:courier`  
- [ ] No network models in Compose  
- [ ] No god classes; RefreshCoordinator owns refresh side effects  

### Product / UX
- [ ] Edge cases from `FEATURE_SPEC` considered  
- [ ] Loading/offline/error states explicit  
- [ ] Copy is plain language  

### Privacy / Security
- [ ] Minimal egress  
- [ ] No secrets in APK  
- [ ] Backup rules untouched unless intentional  
- [ ] Custom Tabs not WebView for courier HTML  

### Android
- [ ] Edge-to-edge / insets respected  
- [ ] Process death: SavedState where needed  
- [ ] WorkManager unique work; no FGS creep  
- [ ] Permissions feature-scoped  

### Quality
- [ ] Tests added/updated  
- [ ] No unexplained `!!`  
- [ ] Magic numbers avoided (use design tokens)  

---

## 4. Performance Budget

| Metric | Budget (mid-range) |
|--------|---------------------|
| Cold → first list frame (warm DB) | ≤ **500 ms** p50 |
| Cold → interactive | ≤ **1.0 s** p50 |
| Frame jank on Home scroll | Rare; investigate >1% frozen frames |
| Refresh concurrency | ≤ **3** |
| APK size (download) | Track in CI; justify jumps > **10%** |
| Periodic work | ≥ **15 min** floor; batched |

**Rules:** Baseline Profiles before public launch; R8 on release; no Coil decode storms (prefer vectors for courier marks).

---

## 5. Accessibility Checklist

- [ ] TalkBack: Home, Add, Detail, Settings  
- [ ] Content descriptions on icon-only controls  
- [ ] Min touch target 48×48 dp  
- [ ] Status = icon + text + color  
- [ ] Large font / display size doesn’t clip critical actions  
- [ ] Reduced motion respected  
- [ ] Contrast AA for text and critical icons (incl. status on dynamic surfaces)  
- [ ] Focus order logical; scanner not only path  

---

## 6. Privacy Checklist

- [ ] Still no central personal history DB  
- [ ] Tracking # leaves device only for lookup  
- [ ] Notes/labels never egress  
- [ ] Clipboard only on Add focus  
- [ ] Notification redaction default sane  
- [ ] Crash opt-in default off; scrubbed  
- [ ] No analytics SDK without new contract  
- [ ] Data Safety form still accurate  
- [ ] `PRIVACY.md` updated if egress/permission changed  

---

## 7. Security Checklist

- [ ] HTTPS only; cleartext false  
- [ ] Pin only Pracely proxy hosts (if any)  
- [ ] No WebView rendering of courier HTML  
- [ ] No API keys in repo/APK  
- [ ] Release minify enabled  
- [ ] Dependabot, CodeQL and dependency review findings handled  
- [ ] Exported components reviewed (`exported=true` minimal)  

---

## 8. Release Checklist

- [ ] Ship-gate couriers meet reliability bar (4–5)  
- [ ] `versionName` / `versionCode` bumped  
- [ ] `CHANGELOG.md` section for the version (it becomes the GitHub release notes)  
- [ ] Play Data Safety aligned  
- [ ] Privacy policy URL live  
- [ ] ProGuard/R8 smoke launch  
- [ ] Cold start measured on mid-range device  
- [ ] Notification channels verified Android 13+ permission path  
- [ ] Backup exclusion verified (no shipment DB in cloud backup)  
- [ ] Crash opt-in path tested  
- [ ] Rollback plan (previous AAB retained)  

---

## 9. CI Gates (Minimum)

```text
assembleDebug
assembleRelease (unsigned OK without keystore)
unit tests (domain, courier, core, app)
spotlessCheck
detekt
:app:lintRelease
device tests on an emulator (:app:connectedDebugAndroidTest)
proxy typecheck and tests
secret scan of the full history
CodeQL and dependency review (once the repository is public)
```

Later: Baseline Profile gen on schedule; cold-start assert via Macrobenchmark.

---

## 10. AI / Contributor Guardrails

1. Read `VISION.md` before large changes.  
2. Do not invent statuses outside `STATUS_SYSTEM.md`.  
3. Do not add modules without architecture amendment.  
4. Prefer simplest fix that preserves local-first.  
5. Never “temporarily” log tracking numbers.  

---

## Document Control

| Field | Value |
|-------|--------|
| **Status** | Active engineering contract |
| **Related** | All foundation + contract docs |
