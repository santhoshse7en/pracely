# DATA_MODEL.md

# Pracely — Data Model Contract

**Source of truth for entities, Room schema, domain models, DTOs, and mapping.**  
Aligned with `ARCHITECTURE.md`, `PRIVACY.md`, `STATUS_SYSTEM.md`.  
No business logic—contracts only.

**Schema version (Room):** `5` (current build `1.0.0`)

| Version | Migration | Adds |
|---------|-----------|------|
| v2 | `MIGRATION_1_2` | `merchant_id`, `order_id` (Order Inbox — user-owned; refresh never writes) |
| v3 | `MIGRATION_2_3` | `successor_tracking_number`, `previous_tracking_number` (AWB handoff) |
| v4 | `MIGRATION_3_4` | `archived_at` (soft archive) |
| v5 | `MIGRATION_4_5` | `last_known_location` (living package motion / journey) |

FTS virtual table for search is **not** implemented — Home search uses in-memory filtering.

---

## 1. Entity Relationship Overview

```
Courier (catalog, not a Room table of user data)
    │
    │ 1
    │
    ▼ N
Shipment ──────────────< TrackingEvent
    │                         (timeline spine)
    │ 0..N
    ▼
ShipmentLabel (V1; schema reserved)
    │
ShipmentNotificationPreference (per-shipment overrides)
    │
UserPreference (DataStore — not SQL)
    │
SyncState / RefreshState (hybrid: durable columns + ephemeral memory)
```

**Rules**

- Room is the **only** SSOT for shipments and events.
- UI never binds to courier DTOs.
- Couriers are **code catalog** entries (`CourierId` + `CourierProvider`), not user-owned rows.
- No cloud user graph in MVP.

---

## 2. Domain Models

### 2.1 `Courier` (catalog)

Not persisted as user data. Defined in code / registry.

| Field | Type | Notes |
|-------|------|-------|
| `id` | `CourierId` | Stable string slug (`delhivery`, `ekart`, …) |
| `displayName` | `String` | Localized later via string resources |
| `access` | `CourierAccess` | `DIRECT` \| `PROXY_REQUIRED` \| `UNSUPPORTED` |
| `capabilities` | `Set<CourierCapability>` | `TRACK`, `DETECT`, `ETA` |
| `trackingUrlTemplate` | `String?` | For “Open on website” (optional) |
| `detectionPatternsVersion` | `Int` | Bump when heuristics change |

### 2.2 `Shipment`

| Field | Type | Notes |
|-------|------|-------|
| `id` | `ShipmentId` | UUID string |
| `trackingNumber` | `TrackingNumber` | Trimmed; case policy per courier |
| `courierId` | `CourierId` | FK-like to catalog |
| `title` | `String?` | User title; default null |
| `merchantId` | `MerchantId?` | Shopping source (Nykaa, AJIO…); category derives from `MerchantRegistry`, never stored |
| `orderId` | `String?` | Merchant order number; display-only, never used for tracking |
| `status` | `CanonicalStatus` | See `STATUS_SYSTEM.md` |
| `etaAt` | `Instant?` | Nullable |
| `isFavorite` | `Boolean` | |
| `notes` | `String?` | Local only; never egress |
| `labelIds` | `List<LabelId>` | Empty in MVP; V1 |
| `lastRefreshedAt` | `Instant?` | Last **successful** refresh |
| `lastAttemptAt` | `Instant?` | Last attempt |
| `lastError` | `ShipmentError?` | User-safe code + message |
| `createdAt` / `updatedAt` | `Instant` | |
| `deliveredAt` | `Instant?` | Set on terminal deliver |
| `notificationEnabled` | `Boolean` | Default true |
| `manualDelivered` | `Boolean` | Local override |
| `contentFingerprint` | `String?` | Last snapshot fingerprint |

**Not on domain model (ephemeral):** `isRefreshing` — memory/`StateFlow` only.

### 2.3 `TrackingEvent`

| Field | Type | Notes |
|-------|------|-------|
| `id` | `String` | Local UUID or hash |
| `shipmentId` | `ShipmentId` | |
| `eventTime` | `Instant?` | Courier-reported |
| `receivedAt` | `Instant` | Device observe time |
| `status` | `CanonicalStatus` | Mapped |
| `rawStatus` | `String?` | Courier string retained for transparency |
| `description` | `String` | Display text (sanitized) |
| `location` | `String?` | Free text; no structured geo required MVP |
| `sortKey` | `Long` | Stable timeline order |
| `fingerprint` | `String` | Dedupe key within shipment |

### 2.4 `ShipmentLabel` (V1 — reserved)

| Field | Type |
|-------|------|
| `id` | `LabelId` |
| `name` | `String` |
| `colorToken` | `String` | Design token ref |
| `createdAt` | `Instant` |

Junction: `shipment_labels(shipment_id, label_id)`.

**MVP:** do not ship UI; schema may be omitted until V1 migration.

### 2.5 `NotificationPreference`

**Global** (DataStore) + **per-shipment** (columns on `shipments`).

| Scope | Fields |
|-------|--------|
| Global | master enabled, lock-screen mode (`SHOW_DETAILS` \| `REDACT`), quiet hours (V1) |
| Per shipment | `notificationEnabled` |

Channel importance is system-level (created in code), not user rows.

### 2.6 `UserPreference` (DataStore)

| Key | Type | Default |
|-----|------|---------|
| `themeMode` | SYSTEM/LIGHT/DARK | SYSTEM |
| `dynamicColor` | Boolean | false |
| `refreshPolicy` | BATTERY/BALANCED/FREQUENT | BALANCED |
| `notificationsEnabled` | Boolean | true |
| `lockScreenNotificationMode` | SHOW_DETAILS/REDACT | REDACT |
| `crashReportingOptIn` | Boolean | false |
| `privacyCenterAcknowledged` | Boolean | false |

### 2.7 `SyncState` / refresh freshness

**Not multi-device sync.** Local refresh state only.

| Layer | Fields |
|-------|--------|
| Durable (on `Shipment`) | `lastRefreshedAt`, `lastAttemptAt`, `lastError`, `contentFingerprint` |
| Ephemeral (memory) | `isRefreshing`, optional per-id progress |
| Coordinator | per-shipment mutex, global concurrency cap |

Future multi-device sync (V2) gets its own encrypted document—out of scope here.

---

## 3. Room Schema (v1)

### Table `shipments`

| Column | SQLite | Constraints |
|--------|--------|-------------|
| `id` | TEXT | PK |
| `tracking_number` | TEXT | NOT NULL |
| `courier_id` | TEXT | NOT NULL |
| `title` | TEXT | NULL |
| `merchant_id` | TEXT | NULL (v2) |
| `order_id` | TEXT | NULL (v2) |
| `canonical_status` | TEXT | NOT NULL |
| `eta_at` | INTEGER | NULL (epoch ms) |
| `is_favorite` | INTEGER | NOT NULL DEFAULT 0 |
| `notes` | TEXT | NULL |
| `last_refreshed_at` | INTEGER | NULL |
| `last_attempt_at` | INTEGER | NULL |
| `last_error_code` | TEXT | NULL |
| `last_error_message` | TEXT | NULL |
| `content_fingerprint` | TEXT | NULL |
| `created_at` | INTEGER | NOT NULL |
| `updated_at` | INTEGER | NOT NULL |
| `delivered_at` | INTEGER | NULL |
| `notification_enabled` | INTEGER | NOT NULL DEFAULT 1 |
| `manual_delivered` | INTEGER | NOT NULL DEFAULT 0 |

**Indexes**

| Name | Columns | Purpose |
|------|---------|---------|
| `index_shipments_tracking_number` | `tracking_number` | Lookup / duplicates |
| `index_shipments_canonical_status` | `canonical_status` | Filters |
| `index_shipments_is_favorite` | `is_favorite` | Favorites chip |
| `index_shipments_updated_at` | `updated_at` | Default sort |
| `index_shipments_courier_tracking` | `(courier_id, tracking_number)` UNIQUE optional | Strong duplicate guard (preferred) |

**Recommendation:** enforce `UNIQUE(courier_id, tracking_number)`.

### Table `tracking_events`

| Column | SQLite | Constraints |
|--------|--------|-------------|
| `id` | TEXT | PK |
| `shipment_id` | TEXT | FK → shipments.id ON DELETE CASCADE |
| `event_time` | INTEGER | NULL |
| `received_at` | INTEGER | NOT NULL |
| `canonical_status` | TEXT | NOT NULL |
| `raw_status` | TEXT | NULL |
| `description` | TEXT | NOT NULL |
| `location` | TEXT | NULL |
| `sort_key` | INTEGER | NOT NULL |
| `fingerprint` | TEXT | NOT NULL |

**Indexes**

| Name | Columns |
|------|---------|
| `index_events_shipment` | `shipment_id` |
| `index_events_shipment_fingerprint` | `(shipment_id, fingerprint)` **UNIQUE** |

### FTS (search)

Virtual table `shipments_fts` on `tracking_number`, `title`, `notes` (and optional denormalized courier name).  
Wire in first search implementation; LIKE fallback acceptable only as temporary scaffold.

### Reserved V1 tables (do not create until needed)

- `labels`
- `shipment_label_cross_ref`

---

## 4. DTOs (courier boundary)

Courier adapters emit **only** these DTOs (already mirrored as domain `TrackingSnapshot`—keep a single type in `:domain` to avoid dual stacks).

### `TrackingSnapshotDto` ≡ domain `TrackingSnapshot`

| Field | Required |
|-------|----------|
| `trackingNumber` | yes |
| `courierId` | yes |
| `status` | yes (`CanonicalStatus`) |
| `events` | yes (may be empty if status-only) |
| `etaEpochMillis` | no |
| `contentFingerprint` | yes |
| `fetchedAtEpochMillis` | yes |

### `TrackingSnapshotEventDto`

| Field | Required |
|-------|----------|
| `fingerprint` | yes |
| `description` | yes |
| `status` | yes |
| `rawStatus` | no |
| `location` | no |
| `eventTimeEpochMillis` | no |

### Forbidden in DTOs / persistence

- Raw HTML/PDF bodies (default)
- Recipient phone/address unless explicitly productized later
- Auth cookies
- Notes/labels (local only)

---

## 5. Mapping Strategy

```
Courier raw (JSON/HTML/text)
    → CourierProvider.track()
    → TrackingSnapshot (canonical)
    → RefreshCoordinator
    → Room transaction:
         upsert events by fingerprint
         update shipment status / eta / freshness / fingerprint
    → Flow → UI domain models
```

| Direction | Mapper location |
|-----------|-----------------|
| Entity ↔ Domain | `:core` `database/mapper` |
| Snapshot → Entity | `:core` RefreshCoordinator collaborators |
| Raw → Snapshot | `:courier/<name>` only |

**Rules**

1. Adapters never import Room/Compose.  
2. Prefer pure functions + fixture tests.  
3. Status mapping tables live beside each adapter; must target `STATUS_SYSTEM.md` only.  
4. `rawStatus` preserved; UI primary path uses `CanonicalStatus` + `description`.

---

## 6. Migrations

| Version | Change | Strategy |
|---------|--------|----------|
| 1 | Initial scaffold schema | Destructive OK **pre-beta only** |
| 1→2 | Likely: rename `INFO_RECEIVED`→`CREATED` if present in DB; add `content_fingerprint` if missing | `Migration` + status rewrite SQL |
| 2→3 | FTS virtual table | Add FTS + rebuild triggers |
| n→n+1 | Labels (V1) | Additive tables |

**Policies**

- Export schema JSON to `core/schemas/` (already configured).  
- Never ship silent destructive migration after external beta.  
- Include `fallbackToDestructiveMigration()` **only** in debug; remove for release candidates.  
- Versioned JSON export schema (V1 feature) must include `schemaVersion` integer.

---

## 7. Future Compatibility

| Future need | How current model survives |
|-------------|----------------------------|
| Multi-device E2E sync | Encrypt shipment+event bundles; same IDs |
| Collections | Labels / new junction tables |
| Insights | Read-only aggregates over local events |
| More couriers | New `CourierId` + provider; no schema change |
| Structured locations | Additive nullable columns later |
| Archive | Flag column or `archived_at` (V1) |

**Non-goals for schema:** user accounts, cloud shipment PK, advertising IDs.

---

## 8. Consistency Notes vs Scaffold Code

| Scaffold today | Locked contract |
|----------------|-----------------|
| `CanonicalStatus.INFO_RECEIVED` | Rename to **`CREATED`** at implementation (see `STATUS_SYSTEM.md`) |
| No `content_fingerprint` column yet | Add before first real refresh pipeline |
| Labels absent | Correct for MVP |

Update Kotlin enums/entities to match this document **when implementing first courier**—not before contracts are signed off.

---

## Document Control

| Field | Value |
|-------|--------|
| **Status** | Contract — lock before courier implementation |
| **Related** | `STATUS_SYSTEM.md`, `API_SPEC.md`, `ARCHITECTURE.md`, `PRIVACY.md` |
