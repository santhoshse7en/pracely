# Pracely architecture

How the app is put together today. If the code and this page disagree, fix whichever is wrong in the same pull request.

Related: [privacy](PRIVACY.md) · [data model](DATA_MODEL.md) · [courier API](API_SPEC.md) · [statuses](STATUS_SYSTEM.md)

## 1. Goals

| Goal | What it means |
|---|---|
| Local first | The database on the phone is the only copy of someone's delivery history |
| Offline first | Every screen reads from the database. A failed refresh never hides what is already there |
| Private by design | No accounts, no server-side history, no analytics or ad SDKs |
| Little infrastructure | The app talks to couriers directly. A proxy exists only where a courier demands a secret key |
| Battery aware | One periodic background job; no foreground service and no exact alarms |

Not planned: accounts, a cloud history, push from couriers, other platforms, root detection.

## 2. Overview

```
Compose screens → ViewModels → repositories / RefreshCoordinator
                                   │              │
                                   ▼              ▼
                         Room + DataStore   CourierRegistry → providers → OkHttp (HTTPS)
                                                                   ├─► the courier
                                                                   └─► Pracely proxy (DTDC, optional)
```

The map loads its tiles from OpenFreeMap, only when it is opened.

## 3. Modules

| Module | Holds | May depend on |
|---|---|---|
| `:app` | Screens, view models, navigation, Hilt entry point | everything below |
| `:core` | Room, DataStore, network client, repositories, notifications, background work, shared UI | `:domain` |
| `:courier` | One package per courier, plus the registry | `:domain` |
| `:domain` | Models, contracts, message extraction, insights, user-facing copy. Plain Kotlin, no Android | nothing |
| `:baselineprofile` | Startup benchmark and baseline profile | `:app` |

Features are packages under `app/.../feature`, not separate Gradle modules. `proxy/` is a separate Node service and not part of the Android build.

Rules:

- View models never touch OkHttp or DAOs.
- Providers never import Room or Compose, and return only domain types.
- Screens use canonical statuses, never a courier's raw text, to decide what to show.

## 4. Stack

Kotlin, Compose with Material 3, Hilt, Room, Paging 3, DataStore, WorkManager, OkHttp, Kotlin Serialization, MapLibre, Custom Tabs, Timber. Versions are in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

`minSdk` 26 · `targetSdk` 36 · `compileSdk` 37. `compileSdk` follows the libraries. Raising `targetSdk` changes how the app behaves, so do it on its own.

Each screen has a view model that exposes immutable state as a `StateFlow`; there is no state-management framework. Search and filters on the packages list run in memory, not in SQL.

### Navigation

One activity. Routes: `home`, `packages` (search and history), `add?sharedText=`, `shipment/{id}`, `insights`, `settings`, `about`. Notifications open `pracely://shipment/{shipmentId}`; other apps can't use that link. Text shared from another app opens `add`, and so does the "Track package" Quick Settings tile. From 840 dp wide, `TwoPanes` shows home and a package side by side.

## 5. Refreshing

`RefreshCoordinator` is the only path from the network to the database.

| Trigger | Skips a shipment checked within the last |
|---|---|
| Refreshing one package by hand | never skips |
| Pulling to refresh the home list | 1 minute |
| Opening a package | 6 hours |
| Background job | 10 minutes |

- One lock per shipment, so overlapping requests don't fetch twice.
- Couriers run side by side; each courier gets one request at a time.
- A network failure is retried twice, after 1 and 2 seconds. Other errors are not retried.
- When a courier blocks us (`Blocked`), that courier is left alone for 15 minutes.
- Status, events and freshness are saved in one transaction. Events are de-duplicated by fingerprint.
- If nothing changed, only the time is updated.
- "Mark delivered" is the user's decision; a later courier answer never undoes it.
- Delivered, returned, lost, cancelled, marked-delivered and archived shipments are not refreshed in the background.

The background job is one unique periodic WorkManager job: every 15, 30 (default) or 60 minutes, or off. It needs a network and a battery that isn't low.

## 6. Network

- HTTPS only. Cleartext is off, and only the system's certificates are trusted.
- Connect timeout 10 seconds; read and write 20 seconds.
- User agent: `Pracely/1.0 (Android; privacy-first)`.
- No certificate pinning. Couriers rotate certificates without notice; pinning our own proxy is worth doing once it has a public address.
- No keys or secrets in the app. DTDC needs one, so it goes through the [proxy](proxy/README.md), which stores nothing.
- Courier pages open in Custom Tabs, never in a WebView.

## 7. Couriers

`CourierProvider` is the contract; see [API_SPEC.md](API_SPEC.md). Access is `DIRECT`, `PROXY_REQUIRED` or `UNSUPPORTED` (opens the courier's website). Finding the courier from a number is done on the phone, and the user confirms when it is unclear.

### When a courier changes its site

1. The daily **Courier formats** workflow fails, or someone sends a problem report.
2. Users keep the last known status, see that the update failed, and can open the courier's website.
3. Fix the parser and save the new response as a fixture, or mark the courier `UNSUPPORTED` until it can be fixed.
4. Release.

## 8. Notifications

`NotificationPolicy` compares old and new status and decides; `NotificationDispatcher` shows the result.

| Channel | Used for |
|---|---|
| `delivery_updates` | Normal progress |
| `exceptions` (high importance) | Problems |

They are grouped, can be turned off per package, by kind (`NotificationTopic`) or altogether, and hide details on the lock screen by default. Android shows the plain "Package update" version only on phones set to hide sensitive notifications. On phones set to show everything, the notification stays off the lock screen until you unlock.

## 9. Security

- Data sits in app-private storage, protected by Android's own file encryption. It is excluded from cloud backup and device transfer. [Why not SQLCipher](PRIVACY.md#encryption-at-rest).
- Release logs go through a redacting Timber tree. Tracking numbers are never logged.
- No crash reporter. Google Play's own vitals are the only crash data.

The threat model is in [PRIVACY.md](PRIVACY.md).

## 10. Speed

Targets on a mid-range phone: first list within 500 ms and usable within 1 second of a cold start. A baseline profile and R8 are in place. The targets have **not** been measured on a real phone yet; see [COLD_START.md](docs/play/COLD_START.md).

## 11. Decisions

| Decision | Why |
|---|---|
| Room is the single source of truth | Offline reading, and no screen depends on a request |
| No accounts or server history | Privacy; nothing to leak |
| WorkManager only | Battery, and Play's rules on background work |
| Few modules, many packages | One developer; build time isn't a problem yet |
| Kotlin Serialization, no image loader | Smaller app; courier icons are bundled, with initials as the fallback |
| No certificate pinning of couriers | A rotated certificate would break the app until an update |
| English text lives in code, not in resources | Simple for now; must change before the app is translated |
