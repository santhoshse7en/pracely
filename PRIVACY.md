# PRIVACY.md

# Pracely — Privacy & Security Model

**Your deliveries belong to you. By default, they stay on your device.**

Enforceable contract for product, engineering, Play Console Data Safety, and store listings. If code diverges, **fix the code**—or update this document *before* shipping.

In the app, this is explained under **Your privacy** in Settings, on the Add screen and in About.

**Consumer-facing policy:** Hosted at `https://santhoshse7en.github.io/pracely-pages/privacy/` from the `pracely-pages` GitHub Pages project (see that repo’s README). Play Data Safety answers: [`docs/play/DATA_SAFETY.md`](./docs/play/DATA_SAFETY.md).

---

## 1. Privacy Promise

### We Promise

1. Delivery history is stored **locally by default**.  
2. We do **not** maintain a central database of your personal shipment history.  
3. Only the **minimum** data required to retrieve tracking updates is transmitted.  
4. Any future sync, AI or crash reporting will be **opt-in**.  
5. We explain what leaves the phone inside the app.

### We Do Not Claim

| Claim | Why rejected |
|-------|----------------|
| “Zero servers” | The optional DTDC proxy is a server |
| “Nothing ever leaves your device” | Tracking numbers must be queried |
| “Complete anonymity” | Couriers/networks see metadata |

---

## 2. Data Classification & Flow

| Class | Examples | Default egress |
|-------|----------|----------------|
| **P0** Personal shipment data | Tracking #, events, notes, favorites | Only tracking # + courier routing for refresh |
| **P1** Preferences | Theme, refresh policy, notif privacy | No |
| **P2** Operational | Tracking lookup requests | Yes (minimum) |
| **P3** Telemetry | Crashes, usage | Not collected by Pracely |

### Default Flow

```
Enter tracking # → Room (SSOT)
       ↓
HTTPS refresh → DIRECT courier  or  PROXY_REQUIRED relay (no history store)
       ↓
Normalize → transactional upsert → UI / local notifications
```

### Leaves Device on Refresh

| Data | Destination | Pracely retains history? |
|------|-------------|---------------------------|
| Tracking number | Courier or relay | **No** |
| Courier id | Courier or relay | **No** |
| App name (`Pracely/1.0`), not the app or phone version | Endpoint | **No** |
| IP address | Courier or relay | Relay: in memory only, to count requests in the current minute |
| IP | Normal internet | Not used to build a user history profile |

### Leaves Device When the Journey Map Is Used

| Data | Destination | When |
|------|-------------|------|
| Map areas loaded (can hint at the route), IP, network metadata | OpenFreeMap (`tiles.openfreemap.org`) | User opens the Map tab |
| Facility names or coordinates | Google Maps or another map app | User taps to open it there |

Tracking numbers, notes and device location are not sent to either.

### Leaves Device When Google Play's Rating Card Is Used

| Data | Destination | When |
|------|-------------|------|
| Star rating and optional review | Google Play | User submits the card |

Pracely asks the Play Store app to show the card at most once every 120 days, after a tracked delivery. It passes no shipment data and is never told whether the user rated.

### Does Not Leave (Default)

Notes, favorites, full event history. Name, email and phone are never asked for.

### Hidden Risks & Mitigations

| Risk | Mitigation |
|------|------------|
| Lock-screen notification shows tracking # | **Redaction mode** (on by default) |
| Clipboard misuse | Read **only while Add or Home is on screen**; never a background listener. Home skips anything marked sensitive or copied over an hour ago |
| Proxy correlation | No user IDs; minimal headers; no stored history; request limits |
| Raw HTML holds PII fragments | **Do not store raw HTML** by default |
| Tracking numbers in logs | Never logged; release logs are redacted |
| Advertising ID / Play Integrity | **Not integrated** |
| Unofficial endpoint ToS | Legal risk register; prefer official APIs; website fallback |

---

## 3. Local Storage & Backup (Locked)

| Store | Contents |
|-------|----------|
| Room | Shipments + events |
| DataStore | Preferences |
| App cache | Backup file while the user exports it |

### Access

App-private storage. No account required. Uninstall deletes local data unless user exported.

### Android Backup / Transfer — **Locked Decision**

| Path | Policy |
|------|--------|
| **Cloud backup** (Google One / Auto Backup) | **Exclude** Room DB and sensitive export files via `allowBackup="false"` and `dataExtractionRules` |
| **Device-to-device transfer** | **Exclude** shipment DB until encrypted backup exists (avoid silent plaintext copies) |
| **User export** | JSON file, started by the user from Settings, and imported the same way. The file is **not encrypted** |

To move to a new phone, export on the old one and import on the new one.

### Encryption at Rest

App-private storage plus Android's file-based encryption. Encrypted backup files are on the [roadmap](ROADMAP.md).

**SQLCipher: not adopting.** It would encrypt the database a second time, inside the app.

- A lost, locked phone is already covered by Android's own encryption, and other apps can't open Pracely's storage.
- The database is left out of cloud backup and device transfer, so no copy of it leaves the phone that way.
- The key would have to be on the phone and usable whenever Pracely runs, background refresh included. Someone with full control of an unlocked phone could use it too.
- It adds a native library to ship and keep patched, and work every time the database opens.

Look at it again if Pracely gets an app lock, where the user holds the key, or any kind of sync.

---

## 4. Permissions

| Permission | When | Required? |
|------------|------|-----------|
| `INTERNET` | Refresh | Yes for live tracking |
| `ACCESS_NETWORK_STATE` | Avoid useless work | Recommended |
| `POST_NOTIFICATIONS` (13+) | Updates | Optional |
| Boot, wake lock and foreground service | Added by Android's WorkManager library so background refresh survives a restart | Added by the library |
| SMS, camera, contacts, media | — | **Not used** |
| Location and Wi-Fi | — | **Not used** (MapLibre's location and Wi-Fi permissions are removed in the app manifest) |

### UX Rules

Feature-scoped prompts; rationale before system dialog; never gate viewing local history on optional permissions.

---

## 5. Network Requests & Security Config

### Egress Categories

| Category | Used? | Notes |
|-----|-----|-------|
| A Courier tracking | Yes | DIRECT |
| B Thin proxy | Not in the store build | DTDC only, when a proxy address is set |
| C Crash reports | No | |
| D Remote config | No | |
| E AI / sync | No | Document before enable |
| F Map tiles | Yes | OpenFreeMap; only when the map is opened |
| G Play rating card | Yes | Handled by the Play Store app; no shipment data |

### Minimization

Refresh only needed shipments; never upload DB; never attach notes; redact logs; one request at a time per courier.

### Network Security Configuration

- `cleartextTrafficPermitted="false"` in every release build  
- Only the system's certificate authorities are trusted  
- No certificate pinning. Couriers change certificates without notice. Pinning the Pracely proxy is worth doing once it has a public address

A failed connection keeps the saved data and shows an error.

### Thin Proxy Rules

Purpose limitation; **no history DB**; no user identity; tracking numbers never logged; explained in the app when used. If unmet → don’t ship that courier via proxy.

**DTDC (current):** Node thin proxy at `proxy/` holds merchant `x-access-token` / api-key in `.env` (no cloud login required for local). App calls `GET /v1/track/dtdc?awb=` only. Configure `pracely.proxy.baseUrl` in `local.properties`. Debug builds may allow cleartext to `10.0.2.2` / `localhost` for a local proxy; production must use HTTPS.

### Third Parties

- Couriers see lookups like any tracking client  
- OpenFreeMap serves map tiles and sees the areas loaded  
- Google Play shows its own rating card and receives any rating the user submits  
- No ad SDKs  
- No analytics or crash SDKs  
- Google Play's review library is the only Play service used  

---

## 6. Threat Model

| Asset | Adversary | Impact | Control |
|-------|-----------|--------|---------|
| On-device history | Shoulder surf / unlocked phone | PII | Lock screen; notif redaction |
| On-device history | Root / malware | PII | OS app-private; accept residual risk |
| Tracking # in transit | MITM | Lookup intercept | TLS |
| Secrets in APK | RE | Abuse | No secrets; proxy |
| Proxy capacity | Bots | Cost / bans | Rate limit |
| Scraped HTML | Injection | XSS | **No WebView** for courier HTML; Custom Tabs only |
| Backup cloud copy | Account compromise | History leak | **Exclude DB from cloud backup** |

### Out of Scope

Root detection, runtime tamper detection, SafetyNet/Play Integrity (unless future abuse forces a narrow review).

---

## 7. Notifications

Generated on-device from diffs. May include courier + status + tracking # when not redacted. Global and per-shipment toggles, and a choice of which kinds of update to get. No marketing pushes.

---

## 8. Clipboard & Shared Text (smart shipment detection)

- Clipboard read only as a **user-visible assist on Add and Home**, while that screen is in front; comply with Android clipboard access expectations  
- Home first checks what Android says about the copied item without opening it. It skips anything that isn't text, is marked sensitive or was copied over an hour ago, and reads each copied text once. It offers only a number it is sure about or a delivery message, and does nothing until the user taps "Track"  
- Text shared via the system Share sheet (e.g. a delivery message from Messages) is parsed **entirely on-device** by the extraction engine; the raw text is processed in memory only — never transmitted, logged, or persisted. Only the fields the user confirms (tracking number, courier, merchant, order ID, title) and the arrival date the message promises are saved  
- **No SMS permissions. No inbox scanning.** Pracely does not request `READ_SMS`/`RECEIVE_SMS`. Discovery is Share sheet → clipboard assist on Add and Home → (future) opt-in notification listener  
- Store / marketing must **not** say “SMS intelligence”; prefer **smart shipment detection** / **share or paste** so users and Play reviewers do not infer background SMS access  

**Public line:**

> Smart shipment detection — Share or paste any delivery message, and Pracely extracts your tracking details on-device. No SMS permission. No inbox scanning.

---

## 9. Children’s Privacy & DPDP

General productivity utility; not directed at children. Tracking numbers treated as sensitive logistics data.

Align practices with India’s **DPDP** principles: purpose limitation, minimization, user control (delete/clear), transparency. Consumer-facing policy: `https://santhoshse7en.github.io/pracely-pages/privacy/`. Keep this file as the engineering source of truth.

---

## 10. User Controls

| Control | Behavior |
|---------|----------|
| No account | Everything works without one |
| Delete shipment | Local row + events |
| Clear all data | Wipe local DB |
| Notification privacy | Lock-screen redaction mode |
| Disable notifications / background refresh | Settings |
| Auto-delete | Removes finished deliveries after 30 days, 90 days or a year. Off by default |
| Export and import | A JSON file the user keeps |
| Report a problem | Shows the text, then opens it as a draft in the user's own email app. It holds the courier, the pattern of the number, the shown status, the last error and the app and Android versions. Tracking number, package name and notes are left out. Pracely sends nothing itself |

---

## 11. Play Data Safety (Mapping)

| Data type | Collected? | Shared? | Purpose |
|-----------|------------|---------|---------|
| Personal info (name/email/phone) | No | — | — |
| Location | No | — | — |
| SMS / call log | No | — | — |
| Photos / videos | No | — | — |
| Crash stacks | No | — | — |
| Web browsing | No | — | — |
| Tracking numbers | Processed for refresh; **not** collected into Pracely history cloud | Sent to courier/relay for lookup | App functionality |

Advertising ID: **Not used**.  
Data encrypted in transit: **Yes (TLS)**.  
Users can request deletion: **Yes (local clear/delete)**; no cloud history to delete by default.

Exact Play Console form must be filled to match this table at release — use the operator guide in [`docs/play/DATA_SAFETY.md`](./docs/play/DATA_SAFETY.md).

---

## 12. In-App Privacy Text

Together, **Your privacy** in Settings, the Add screen and About should answer:

1. Where is my data stored?  
2. What leaves my phone on refresh?  
3. Do you store my history? (**No**, by default.)  
4. What permissions?  
5. Backup behavior (cloud excluded)?  
6. Optional features and what they change?  
7. When is the private relay used?  

---

## 13. Change Management

PRs that add destinations, permissions, backup inclusion, identity, or off-device shipment storage **must** update this file + the in-app privacy text + Data Safety as needed in the **same** change.

---

## 14. Summary

| Question | Answer |
|----------|-------------|
| History on device? | **Yes** |
| History on Pracely servers? | **No** |
| Account required? | **No** |
| Tracking # leaves device? | **Yes, for lookup** |
| Cloud backup of DB? | **Excluded** |
| Ads / analytics SDKs? | **No** |
| SMS / location? | **No** |
