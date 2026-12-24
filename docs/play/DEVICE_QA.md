# Device QA — v1.0 smoke (physical phone)

Run on a **real device** with network before promoting Internal → Production.

## Setup

- [ ] Install the **Internal testing** build (not debug)
- [ ] Fresh install path: open app → no account wall
- [ ] Grant notifications only when prompted (optional path OK)

## Couriers (in-app)

| Courier | Add / detect | Refresh timeline | Exception / delay OK | Calm notif | Pass |
|---------|--------------|------------------|----------------------|------------|------|
| Delhivery | PASS (emulator 2026-07-23) | PASS — return path / LIVE Thane | PASS — Returning to sender | SKIP (grant only) | [x] emulator |
| Ekart | PASS detect | FAIL — couldn't reach Ekart | N/A | SKIP | [ ] needs live AWB + phone |
| Blue Dart | PASS | PASS — In transit / LIVE facility | PASS | SKIP | [x] emulator |
| Xpressbees | PASS (emulator 2026-07-23) | PASS — Delivered timeline for `134096116240415` | PASS | SKIP | [x] emulator |
| Shadowfax | | | | | [ ] needs live AWB |

Evidence: [`DEVICE_QA_RESULTS.json`](./DEVICE_QA_RESULTS.json) · runner: [`run_device_qa.py`](./run_device_qa.py)

## Website-only (honest)

| Courier | Detects | Opens website | Pass |
|---------|---------|---------------|------|
| DTDC | | | [ ] |
| India Post | | | [ ] |

## Privacy / offline

- [ ] Airplane mode: previously refreshed shipment still opens  
- [ ] Reboot: data intact  
- [ ] Export JSON works  
- [ ] Delete all data wipes shipments  
- [ ] Lock-screen redaction hides tracking details when enabled  
- [ ] Logcat during refresh shows **no** raw tracking numbers  

## Polish

- [ ] Home scroll smooth  
- [ ] Detail → Back feels native  
- [ ] Large text still usable  
- [ ] About → Privacy opens `https://santhoshse7en.github.io/pracely-pages/privacy/`  

## Sign-off

Tester: emulator smoke (Auto)  Date: 2026-07-23  
Build: debug (`com.pracely.android.debug`) — promote to Internal `1.0.0` / `versionCode 1` for final sign-off  

**Blocker for full courier gate:** Ekart live refresh failed on emulator with fixture `FMPC2427425830`. Re-run on a **physical phone** with a **current Ekart AWB** before Production.
