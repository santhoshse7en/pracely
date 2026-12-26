# Device QA (physical phone)

For 2.0.0, follow [`WINDOWS_CHECKS.md`](./WINDOWS_CHECKS.md) and record the results there. The July 2026 results below are from an older version on an emulator and are kept as history.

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
| Shadowfax | | | | | [ ] needs live AWB |

On 26 December 2026, on a physical phone with a 2.0.0 development build, real Blue Dart, Delhivery and Shadowfax packages updated in the app. Ekart answered but didn't know the number tried. Trackon has not been tried with a real package.

Evidence: [`DEVICE_QA_RESULTS.json`](./DEVICE_QA_RESULTS.json) · runner: [`run_device_qa.py`](./run_device_qa.py)

## Website-only (honest)

| Courier | Detects | Opens website | Pass |
|---------|---------|---------------|------|
| DTDC | | | [ ] |
| India Post | | | [ ] |
| ST Courier | | | [ ] |
| Xpressbees | | | [ ] |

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
Build: debug (`com.pracely.android.debug`) — needs a new sign-off on the Internal testing build of 2.0.0  

**Blocker for full courier gate:** Ekart live refresh failed on emulator with a stale AWB. Re-run on a **physical phone** with a **current Ekart AWB** before Production.
