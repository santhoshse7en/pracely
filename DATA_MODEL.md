# Pracely data model

What is stored, and where. The code is in `core/.../database`; Room's exported schemas are in [`core/schemas`](core/schemas).

Related: [statuses](STATUS_SYSTEM.md) · [courier API](API_SPEC.md) · [privacy](PRIVACY.md)

## 1. Overview

```
Courier (code, not a table)
   └─< Shipment (Room) ──< TrackingEvent (Room)
Preferences (DataStore)
```

- Room is the only source of truth for shipments and events.
- Couriers and merchants are lists in code. Adding one needs no schema change.
- Nothing here is linked to a person or an account.
- Whether a refresh is running is kept in memory, never stored.

## 2. `shipments`

| Column | Type | Notes |
|---|---|---|
| `id` | TEXT, primary key | UUID |
| `tracking_number` | TEXT | Saved in capitals. Numbers from older versions are matched ignoring case |
| `courier_id` | TEXT | For example `delhivery` |
| `title` | TEXT, null | The user's name for it, up to 120 characters |
| `merchant_id` | TEXT, null | Where it was bought; the category comes from code |
| `order_id` | TEXT, null | Shop's order number. Shown only, never used for tracking |
| `successor_tracking_number` | TEXT, null | Replacement number issued by the courier |
| `previous_tracking_number` | TEXT, null | The number before that handover |
| `canonical_status` | TEXT | A name from [STATUS_SYSTEM.md](STATUS_SYSTEM.md) |
| `eta_at` | INTEGER, null | The courier's date, or the one a pasted delivery message promises until the courier gives its own |
| `is_favorite` | INTEGER | |
| `notes` | TEXT, null | Never leaves the phone except in the user's own backup file |
| `last_refreshed_at` | INTEGER, null | Last success |
| `last_attempt_at` | INTEGER, null | Last try |
| `last_error_code`, `last_error_message` | TEXT, null | |
| `content_fingerprint` | TEXT, null | Tells whether the last answer differs |
| `created_at`, `updated_at` | INTEGER | |
| `delivered_at` | INTEGER, null | The courier's delivery scan, or when we noticed |
| `notification_enabled` | INTEGER | |
| `manual_delivered` | INTEGER | The user marked it delivered |
| `archived_at` | INTEGER, null | Set while archived |
| `last_known_location` | TEXT, null | Tidied place name from the latest scan |

Times are milliseconds since 1970. Indexes: `tracking_number`, `canonical_status`, `is_favorite`, `updated_at`, and `(courier_id, tracking_number)`.

## 3. `tracking_events`

| Column | Type | Notes |
|---|---|---|
| `id` | TEXT, primary key | Derived from the shipment and fingerprint |
| `shipment_id` | TEXT | Deleted with its shipment |
| `event_time` | INTEGER, null | The courier's time |
| `received_at` | INTEGER | When the phone first saw it |
| `canonical_status` | TEXT | |
| `raw_status` | TEXT, null | The courier's own words |
| `description` | TEXT | |
| `location` | TEXT, null | |
| `sort_key` | INTEGER | Orders events that have no time |
| `fingerprint` | TEXT | Avoids storing the same scan twice |

Indexes: `shipment_id` and `(shipment_id, fingerprint)`.

## 4. Schema history

The schema is at **version 5**.

| Migration | Added |
|---|---|
| 1 → 2 | `merchant_id`, `order_id` |
| 2 → 3 | `successor_tracking_number`, `previous_tracking_number` |
| 3 → 4 | `archived_at` |
| 4 → 5 | `last_known_location` |

To change the schema: raise the version, write a migration, add it to `PracelyDatabase.ALL_MIGRATIONS`, commit the exported JSON, and extend the migration test. A release build never deletes data to upgrade; only debug builds may, when a migration is missing.

## 5. Preferences

| Key | Values | Default |
|---|---|---|
| `theme_mode` | `SYSTEM`, `LIGHT`, `DARK` | `SYSTEM` |
| `dynamic_color` | on or off | off |
| `refresh_policy` | `EVERY_15_MIN`, `EVERY_30_MIN`, `HOURLY`, `MANUAL` | `EVERY_30_MIN` |
| `auto_delete_policy` | `NEVER`, `DAYS_30`, `DAYS_90`, `YEAR_1` | `NEVER` |
| `notifications_enabled` | on or off | on |
| `muted_notification_topics` | set of update types turned off | none |
| `lock_screen_notification_mode` | `SHOW_DETAILS`, `REDACT` | `REDACT` |
| `last_review_prompt_at` | time | none |

## 6. From a courier to the screen

```
courier's answer → CourierProvider.track() → TrackingSnapshot
   → RefreshCoordinator → one Room transaction → Flow → screen
```

A refresh updates only the columns it owns. It never writes the title, notes, favourite, merchant or order number.

Never stored: raw HTML, cookies, or a recipient's phone number or address.

## 7. Backup file

Export writes a versioned JSON file with shipments and their events; import reads it back. The format is in `PracelyBackup.kt`. The file is plain text, so the user should keep it somewhere safe.
