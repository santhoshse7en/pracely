# Play Console — Data Safety form

Fill **App content → Data safety** to match this table and [`PRIVACY.md`](../../PRIVACY.md).
If code changes, update this file in the same PR.

**Does your app collect or share any of the required user data types?**  
→ Answer carefully using the rows below. For Pracely MVP the honest summary is:

- We do **not** collect personal info (name/email/phone) into a Pracely account.
- Tracking numbers are **processed on-device** and **sent to couriers** only to look up status (ephemeral lookup — Pracely does not store a cloud history).
- Opening the journey map loads tiles from **OpenFreeMap**, which sees the map areas loaded and the IP address, not the tracking number or device location.
- No ads, no advertising ID, no analytics SDK.

---

## Overview answers

| Question | Answer |
|----------|--------|
| Collects user data? | **Yes** — see “App activity / App info” nuance and “Other” if Play requires declaring tracking numbers processed for functionality. Prefer declaring **App info and performance** only if you later enable opt-in crash reporting. For courier lookup, declare under the closest type Play offers for identifiers used for app functionality, and state **not shared with third parties for advertising**. |
| Encrypted in transit? | **Yes** (TLS) |
| Users can request deletion? | **Yes** — in-app delete shipment / delete all data (local). No cloud history to delete by default. |

Practical Play Console approach used by similar local-first apps:

1. **Data collected**  
   - Declare tracking numbers as **App activity → Other user-generated content**, both collected and shared (Play has no exact type for them).  
   - Purpose: **App functionality**.  
   - Shared: **Yes, with courier services** (necessary to retrieve tracking) — not for advertising.  
   - Ephemeral / not retained by Pracely on a server.

2. **Not collected**  
   - Location  
   - Personal info (name, email, phone, address)  
   - Financial info  
   - Photos / videos  
   - SMS / call log  
   - Contacts  
   - Web browsing  
   - Health  
   - Advertising ID  

3. **Security practices**  
   - Data encrypted in transit: **Yes**  
   - Users can request that data be deleted: **Yes** (local wipe)  
   - Independent security review: **No** (unless you commission one)  
   - Committed to Play Families / Designed for Families: **No** (not a kids app)

4. **Data sharing**  
   - Couriers receive the tracking number for lookup.  
   - Keep “shared” declared: background refreshes make the user-initiated exemption hard to rely on.  
   - OpenFreeMap receives map tile requests when the journey map is opened.  
   - Google Play receives a rating or review only if the user submits its in-app card. Play handles that data itself, and Pracely never sees it through the app.  
   - No sale of data.  
   - No advertising partners.

5. **Problem reports**  
   - “Report a problem” opens a draft in the user's own email app, after showing the text. It leaves out the tracking number, package name and notes. The user decides whether to send it.

6. **Optional crash reporting**  
   - Currently **not wired**. Leave crash stacks undeclared until an SDK ships and is opt-in.  
   - When added: declare App info and performance → Crash logs, optional, user-controlled.

---

## Mapping from PRIVACY.md §11

| Data type | Collected by Pracely cloud? | Shared? | Purpose |
|-----------|----------------------------|---------|---------|
| Name / email / phone | No | — | — |
| Location | No | — | — |
| SMS / call log | No | — | — |
| Photos / videos | No | — | — |
| Advertising ID | No | — | — |
| Tracking number | Not stored in Pracely cloud; processed for refresh | Sent to courier / future relay | App functionality |
| Map areas loaded | No | OpenFreeMap, when the map is opened | App functionality |
| Crash stacks | Only if future opt-in | Vendor if opted | Stability |

---

## Permissions disclosure (merged APK)

Declare honestly in the listing / Data Safety notes if asked:

| Permission | Why |
|------------|-----|
| `INTERNET` | Courier / network refresh |
| `ACCESS_NETWORK_STATE` | Avoid useless refresh work |
| `POST_NOTIFICATIONS` | Optional delivery updates (Android 13+) |
| `RECEIVE_BOOT_COMPLETED` | WorkManager reschedule (library) |
| `FOREGROUND_SERVICE` / `WAKE_LOCK` | WorkManager (library) |

No `CAMERA`, SMS, location or Wi-Fi state permissions. MapLibre declares location and Wi-Fi state; `app/src/main/AndroidManifest.xml` removes them. Check the merged manifest after upgrading it.

---

## Before submit

- [ ] Privacy policy URL returns 200  
- [ ] This form matches the shipping APK  
- [ ] About screen privacy link opens the same URL  
- [ ] Store listing courier claims match the README's courier table, and each in-app courier really updates (Ekart still needs a check with a real package)
