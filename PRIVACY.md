# PRIVACY.md

# Pracely — Privacy & Security Model

**Your deliveries belong to you. By default, they stay on your device.**

Enforceable contract for product, engineering, Play Console Data Safety, and store listings. If code diverges, **fix the code**—or update this document *before* shipping.

Post–architecture review. Related: `ARCHITECTURE_REVIEW.md`, `ARCHITECTURE.md`.

**Implementation note (`1.0.0`):** Privacy copy is distributed across Settings (hero, export, delete-all, notification redaction) and About — not a standalone Privacy Center screen yet. JSON export is user-initiated via share sheet. Crash opt-in preference exists in DataStore but no SDK is wired.

**Consumer-facing policy:** Hosted at `https://santhoshse7en.github.io/pracely-pages/privacy/` from the [`pracely-pages`](../pracely-pages) GitHub Pages project (see that repo’s README). Play Data Safety answers: [`docs/play/DATA_SAFETY.md`](./docs/play/DATA_SAFETY.md).

---

## 1. Privacy Promise

### We Promise

1. Delivery history is stored **locally by default**.  
2. We do **not** maintain a central database of your personal shipment history.  
3. Only the **minimum** data required to retrieve tracking updates is transmitted.  
4. Optional features (crash reporting, future sync/AI/SMS) remain **opt-in**.  
5. We explain permissions and network categories in-app (Privacy Center).

### We Do Not Claim

| Claim | Why rejected |
|-------|----------------|
| “Zero servers” | Proxy/config may exist |
| “Nothing ever leaves your device” | Tracking numbers must be queried |
| “Complete anonymity” | Couriers/networks see metadata |

---

## 2. Data Classification & Flow

| Class | Examples | Default egress |
|-------|----------|----------------|
| **P0** Personal shipment data | Tracking #, events, notes, favorites | Only tracking # + courier routing for refresh |
| **P1** Preferences | Theme, refresh policy, notif privacy | No |
| **P2** Operational | Tracking lookup requests | Yes (minimum) |
| **P3** Telemetry | Crashes | Only if opted in; scrubbed |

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
| Coarse UA / app version | Endpoint | Transient ops logs only if proxy; short TTL |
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

Notes, labels (when added), favorites, full event history, camera frames, name/email/phone (not collected in MVP).

### Hidden Risks & Mitigations

| Risk | Mitigation |
|------|------------|
| Lock-screen notification shows tracking # | **Redaction mode** (default recommend redact on secure lock) |
| Clipboard misuse | Suggest **only on Add screen focus**; never background listener |
| Proxy correlation | No user IDs; minimal headers; short TTL logs; rate limits |
| Raw HTML holds PII fragments | **Do not store raw HTML** by default |
| Crash breadcrumbs | Opt-in + scrubber; never log tracking numbers |
| Advertising ID / Play Integrity | **Not integrated** in MVP |
| Unofficial endpoint ToS | Legal risk register; prefer official APIs; website fallback |

---

## 3. Local Storage & Backup (Locked)

| Store | Contents |
|-------|----------|
| Room | Shipments + events |
| DataStore | Prefs + privacy acknowledgements |
| App files | User exports (JSON via Settings share sheet — **shipped**) |

### Access

App-private storage. No account required. Uninstall deletes local data unless user exported.

### Android Backup / Transfer — **Locked Decision**

| Path | Policy |
|------|--------|
| **Cloud backup** (Google One / Auto Backup) | **Exclude** Room DB and sensitive export files via `fullBackupContent` / `dataExtractionRules` |
| **Device-to-device transfer** | **Exclude** shipment DB until V1 encrypted export/restore exists (avoid silent plaintext copies) |
| **User export** | SAF share sheet; versioned JSON (`TrackingHistoryExporter`); optional encryption in V1 |

MVP restore story = re-add tracking numbers or wait for V1 export. This is intentional.

### Encryption at Rest

| Phase | Policy |
|-------|--------|
| MVP | Rely on app-private storage + **file-based encryption** |
| V1 | Evaluate SQLCipher and/or encrypted export files |
| Secrets | Android Keystore + EncryptedSharedPreferences if any appear |

---

## 4. Permissions

| Permission | When | Required? |
|------------|------|-----------|
| `INTERNET` | Refresh | Yes for live tracking |
| `ACCESS_NETWORK_STATE` | Avoid useless work | Recommended |
| `POST_NOTIFICATIONS` (13+) | Updates | Optional |
| `CAMERA` | Scanner | Optional |
| `RECEIVE_BOOT_COMPLETED` | Reschedule WM | Yes if background refresh ships |
| `READ_SMS` | — | **Never MVP**; V2+ last-resort opt-in only |
| Location / Contacts / broad media | — | **Not used** (MapLibre's location and Wi-Fi permissions are removed in the app manifest) |
| Foreground service | — | **Not used in MVP** |

### UX Rules

Feature-scoped prompts; rationale before system dialog; never gate viewing local history on optional permissions.

---

## 5. Network Requests & Security Config

### Egress Categories

| Cat | MVP | Notes |
|-----|-----|-------|
| A Courier tracking | Yes | DIRECT |
| B Thin proxy | Maybe | `PROXY_REQUIRED` only |
| C Crash | Opt-in | Scrubbed |
| D Non-identifying config | Optional | No shipment payloads |
| E AI / sync | No | Document before enable |
| F Map tiles | Yes | OpenFreeMap; only when the map is opened |
| G Play rating card | Yes | Handled by the Play Store app; no shipment data |

### Minimization

Refresh only needed shipments; never upload DB; never attach notes; redact logs; concurrency caps.

### Network Security Configuration (MVP)

- `cleartextTrafficPermitted="false"`  
- Production `network_security_config.xml` at scaffold  
- Debug cleartext overrides **only** on debuggable builds if ever needed (prefer never)  

### Certificate Pinning

| Host class | Pin? |
|------------|------|
| Pracely proxy | **Yes** (primary + backup pins; remote kill-switch via config if feasible) |
| Courier CDNs | **No** (rotation outages) |

Pin failure → keep local cache + user-visible error (fail soft on data, fail closed on insecure transport).

### Thin Proxy Rules

Purpose limitation; **no history DB**; no user identity; short TTL security logs; audited access; Privacy Center disclosure when used; in-app “using private relay” when applicable. If unmet → don’t ship that courier via proxy.

**DTDC (current):** Node thin proxy at `proxy/` holds merchant `x-access-token` / api-key in `.env` (no cloud login required for local). App calls `GET /v1/track/dtdc?awb=` only. Configure `pracely.proxy.baseUrl` in `local.properties`. Debug builds may allow cleartext to `10.0.2.2` / `localhost` for a local proxy; production must use HTTPS and pin Pracely proxy hosts when a production hostname is live.

### Third Parties

- Couriers see lookups like any tracking client  
- OpenFreeMap serves map tiles and sees the areas loaded  
- Google Play shows its own rating card and receives any rating the user submits  
- No ad SDKs  
- No product analytics SDKs in MVP  
- Play services only if required by chosen libraries; prefer non-GMS barcode stack  

---

## 6. Threat Model

| Asset | Adversary | Impact | Control |
|-------|-----------|--------|---------|
| On-device history | Shoulder surf / unlocked phone | PII | Lock screen; notif redaction |
| On-device history | Root / malware | PII | OS app-private; accept residual risk |
| Tracking # in transit | MITM | Lookup intercept | TLS; pin Pracely proxy |
| Secrets in APK | RE | Abuse | No secrets; proxy |
| Proxy capacity | Bots | Cost / bans | Rate limit |
| Scraped HTML | Injection | XSS | **No WebView** for courier HTML; Custom Tabs only |
| Backup cloud copy | Account compromise | History leak | **Exclude DB from cloud backup** |

### Explicitly Out of Scope (MVP)

Root detection, runtime tamper detection, SafetyNet/Play Integrity (unless future abuse forces a narrow review).

---

## 7. Notifications

Generated on-device from diffs. May include courier + status + tracking # when not redacted. Global + per-shipment toggles. No marketing pushes.

---

## 8. Scanner, Clipboard & Shared Text (smart shipment detection)

- Camera frames on-device only; never uploaded  
- Clipboard read only as **user-visible assist on Add**; comply with Android clipboard access expectations  
- Text shared via the system Share sheet (e.g. a delivery message from Messages) is parsed **entirely on-device** by the extraction engine; the raw text is processed in memory only — never transmitted, logged, or persisted. Only the fields the user confirms (tracking number, courier, merchant, order ID, title) are saved  
- **No SMS permissions. No inbox scanning.** Pracely does not request `READ_SMS`/`RECEIVE_SMS`. Discovery is Share sheet → clipboard assist on Add → (future) opt-in notification listener — see `ORDER_INBOX.md`  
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
| No account | Full MVP |
| Delete shipment | Local row + events |
| Clear all data | Wipe local DB |
| Notification privacy | Lock-screen redaction mode |
| Disable notifications / background refresh | Settings |
| Crash opt-in | Default off |
| Export (V1) | User-owned via SAF |

---

## 11. Play Data Safety (Mapping)

| Data type | Collected? | Shared? | Purpose |
|-----------|------------|---------|---------|
| Personal info (name/email/phone) | No | — | — |
| Location | No | — | — |
| SMS / call log | No (MVP) | — | — |
| Photos / videos | No (camera preview not stored) | — | — |
| App activity (crash stacks) | Only if opt-in | Vendor if opted | Stability |
| Web browsing | No | — | — |
| Tracking numbers | Processed for refresh; **not** collected into Pracely history cloud | Sent to courier/relay for lookup | App functionality |

Advertising ID: **Not used**.  
Data encrypted in transit: **Yes (TLS)**.  
Users can request deletion: **Yes (local clear/delete)**; no cloud history to delete by default.

Exact Play Console form must be filled to match this table at release — use the operator guide in [`docs/play/DATA_SAFETY.md`](./docs/play/DATA_SAFETY.md).

---

## 12. Privacy Center (In-App)

Must answer:

1. Where is my data stored?  
2. What leaves my phone on refresh?  
3. Do you store my history? (**No**, by default.)  
4. What permissions?  
5. Backup behavior (cloud excluded)?  
6. Optional features and what they change?  
7. When is the private relay used?  

---

## 13. Change Management

PRs that add destinations, permissions, backup inclusion, identity, or off-device shipment storage **must** update this file + Privacy Center strings + Data Safety as needed in the **same** change.

---

## 14. Summary

| Question | MVP default |
|----------|-------------|
| History on device? | **Yes** |
| History on Pracely servers? | **No** |
| Account required? | **No** |
| Tracking # leaves device? | **Yes, for lookup** |
| Cloud backup of DB? | **Excluded** |
| Ads / analytics SDKs? | **No** |
| SMS / location? | **No** |

---

## Document Control

| Field | Value |
|-------|--------|
| **Product** | Pracely |
| **Status** | `1.0.0` — consumer policy + Play Data Safety pack ready |
| **Related** | `ARCHITECTURE_REVIEW.md`, `PRODUCT.md`, `ARCHITECTURE.md`, `ROADMAP.md`, `README.md` |
