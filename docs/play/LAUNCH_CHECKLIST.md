# Launch checklist (2.0.0)

Pracely is already live on Google Play as 1.0.6. In section A, an unticked box means: check in Play Console that it is still right for 2.0.0. The phone checks are written out step by step in [`WINDOWS_CHECKS.md`](./WINDOWS_CHECKS.md).

**Ship bar:** trust · reliability · polish — not feature count.  
Full product criteria: [`SHIP_CRITERIA.md`](./SHIP_CRITERIA.md).  
Principles: [`PRODUCT_PRINCIPLES.md`](../../PRODUCT_PRINCIPLES.md).

**Hero metric:** % of shipments successfully refreshed without user intervention.

Close these gates before promoting Internal testing → Production.

---

## A. Trust & Play Console

- [x] Deploy `pracely-pages` → `https://santhoshse7en.github.io/pracely-pages/privacy/` (HTTP 200)
- [x] Confirm licenses at `https://santhoshse7en.github.io/pracely-pages/licenses/`
- [ ] Paste privacy URL into Play Console — see [`PLAY_CONSOLE_PACK.md`](./PLAY_CONSOLE_PACK.md)
- [ ] Fill Data Safety using [`DATA_SAFETY.md`](./DATA_SAFETY.md)
- [ ] Paste store listing from [`STORE_LISTING.md`](./STORE_LISTING.md) (local-first delivery tracker)
- [ ] Upload the current feature graphic [`store/feature_graphic.png`](./store/feature_graphic.png)
- [x] Phone screenshots ready — [`SCREENSHOTS.md`](./SCREENSHOTS.md) (upload in Console)
- [ ] Upload the six captioned phone pictures in Play Console (`docs/play/store/01_home.png` to `06_privacy.png`)
- [ ] Complete content rating questionnaire
- [ ] Confirm contact email `santhoshse7en@gmail.com`
- [ ] No account required (verify fresh install path)
- [ ] Export + delete local data work
- [ ] Every permission has a clear explanation (store + in-app)

## B. Release binary

- [x] Create upload keystore ([`RELEASE_SIGNING.md`](./RELEASE_SIGNING.md)) — stored in `pracely-secrets/` (outside git)
- [x] Add local `keystore.properties` (gitignored)
- [x] `./gradlew :app:bundleRelease` succeeds → `app/build/outputs/bundle/release/app-release.aab`
- [ ] Upload signed `app-release.aab` to **Internal testing** first
- [x] `versionName` is `2.0.0` and `versionCode` is higher than 6 (1.0.6 used 6)
- [x] Startup profile recorded again after the redesign (`./gradlew :app:generateReleaseBaselineProfile`), 26 December 2026
- [x] `CHANGELOG.md` has a `2.0.0` heading with the date
- [x] Note AAB size for regression tracking: 22.9 MB for 2.0.0 (1.0.6 was 23.2 MB)

## C. Reliability (real device) — quality over breadth

Fixtures cover mappers. On a **physical phone** with network:

| Courier | Detection | Refresh / UI | Exceptions OK | Notifs calm | Notes |
|---------|-----------|--------------|---------------|-------------|-------|
| Delhivery | [ ] | [ ] | [ ] | [ ] | Must be production quality |
| Ekart | [ ] | [ ] | [ ] | [ ] | Must be production quality |
| Blue Dart | [ ] | [ ] | [ ] | [ ] | Must be production quality |
| Trackon | [ ] | [ ] | [ ] | [ ] | Never confirmed with a real package |
| Zopoxo | [ ] | [ ] | [ ] | [ ] | Fallback when the number doesn't show the courier |
| Valmo | [ ] | [ ] | [ ] | [ ] | |
| Gati | [ ] | [ ] | [ ] | [ ] | |
| Allcargo | [ ] | [ ] | [ ] | [ ] | |
| Shree Maruti | [ ] | [ ] | [ ] | [ ] | |
| DTDC | [ ] | N/A — website | — | — | Do not claim in-app |
| Xpressbees | [ ] | N/A — website | — | — | Do not claim in-app |
| Shadowfax | [ ] | [ ] | [ ] | [ ] | Must be production quality |
| India Post | [ ] | N/A — website | — | — | Do not claim in-app |
| ST Courier | [ ] | N/A — website | — | — | Do not claim in-app |

Also:

- [ ] Offline: open a previously refreshed shipment in airplane mode
- [ ] Share target: Share delivery message/text → Add prefilled (no SMS permission)
- [ ] Notifications: permission path + at least one meaningful update (no spam)
- [ ] Lock-screen redaction hides sensitive fields
- [ ] Export JSON; Delete all data wipe works
- [ ] Spot-check: most refreshes succeed without manual retry (hero metric)

## D. Android quality & performance

- [ ] Material 3 / Dynamic Color / edge-to-edge look correct on a mid-range device
- [ ] Predictive Back: Detail → Home feels native
- [ ] Home scroll feels smooth
- [ ] TalkBack: add shipment, open detail, go back
- [ ] Large text / display size: cards remain usable
- [ ] Contrast: status not color-only
- [ ] Cold start measured ([`COLD_START.md`](./COLD_START.md)); note warm start too
- [ ] Battery: background refresh does not feel abusive
- [ ] Network: refresh uses only expected courier traffic

## E. Privacy QA

- [ ] Fresh install → add shipments
- [ ] Airplane mode → history still opens
- [ ] Reboot → data intact
- [ ] Clear cache → shipment data intact
- [ ] Cloud backup / D2D → shipment DB **excluded**
- [ ] Export + delete all
- [ ] Notification redaction
- [ ] Logcat free of tracking numbers during refresh

## F. Honesty / non-goals

- [ ] Store listing does **not** claim in-app tracking for DTDC / India Post / ST Courier / Xpressbees
- [ ] About lists website-only couriers correctly
- [ ] Privacy policy matches shipped behavior
- [ ] Did **not** sneak in: mandatory accounts, default cloud sync, ads, AI gimmicks, vanity courier count

---

## Exit criteria

| Criterion | Bar |
|-----------|-----|
| Trust | Policy live + Data Safety accurate + export/delete |
| Reliability | 3 DIRECT couriers production-quality on device |
| Website fallback | DTDC + India Post + ST Courier + Xpressbees detect + deep-link |
| Offline | Prior history readable |
| Privacy architecture | No central user delivery history; backup excluded |
| Android polish | M3 + a11y smoke + cold start measured |
| Hero metric | High unattended refresh success (qualitative OK for first ship) |
| CI | Unit tests + Detekt + lint + assembleRelease green |

When A–F are checked → Internal → Closed → Production.

**Ambition:** the default Android home for a person’s deliveries — not the biggest platform.
