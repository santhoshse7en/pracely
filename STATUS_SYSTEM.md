# STATUS_SYSTEM.md

# Pracely — Canonical Status System

**One status model for the entire product.**  
UI, notifications, filters, widgets, and analytics speak **only** this enum.  
Courier-specific strings are stored as `rawStatus` for transparency—never as primary UI state.

---

## 1. Locked Canonical Enum

```text
UNKNOWN
CREATED
PICKED_UP
IN_TRANSIT
AT_HUB
OUT_FOR_DELIVERY
DELIVERED
FAILED
DELAYED
EXCEPTION
RETURN_IN_PROGRESS
RETURNED
LOST
CANCELLED
```

### Why this set (vs scaffold / vs minimal list)

| Source | Decision |
|--------|----------|
| Product request (`CREATED`, `FAILED`, `LOST`, `CANCELLED`) | **Accepted** |
| Architecture India needs (`DELAYED`, `EXCEPTION`, `RETURN_IN_PROGRESS`) | **Kept** — RTO/COD reality |
| Scaffold `INFO_RECEIVED` | **Renamed → `CREATED`** |

**Do not** add courier-branded statuses to this enum.

---

## 2. Definitions (User-Facing Meaning)

| Status | Meaning | Typical user copy |
|--------|---------|-------------------|
| `UNKNOWN` | Unmapped or insufficient data | “Status unavailable” |
| `CREATED` | Label/info registered; not yet picked up | “Shipment created” |
| `PICKED_UP` | Carrier has the package | “Picked up” |
| `IN_TRANSIT` | Moving between facilities | “In transit” |
| `AT_HUB` | At sorting / destination hub | “At hub” |
| `OUT_FOR_DELIVERY` | With delivery agent today | “Out for delivery” |
| `DELIVERED` | Successfully delivered | “Delivered” |
| `FAILED` | Delivery attempt failed / undelivered | “Delivery failed” |
| `DELAYED` | Explicit delay signal | “Delayed” |
| `EXCEPTION` | Hold, address issue, customs-like problem | “Attention needed” |
| `RETURN_IN_PROGRESS` | Returning to shipper (RTO path) | “Return in progress” |
| `RETURNED` | Back to shipper | “Returned” |
| `LOST` | Declared lost / irreparably missing | “Reported lost” |
| `CANCELLED` | Cancelled before completion | “Cancelled” |

---

## 3. Lifecycle & Transitions

### Happy path (typical)

```text
CREATED → PICKED_UP → IN_TRANSIT → AT_HUB → OUT_FOR_DELIVERY → DELIVERED
```

### Exceptional paths

```text
* → DELAYED
* → EXCEPTION
OUT_FOR_DELIVERY → FAILED → OUT_FOR_DELIVERY (retry) → DELIVERED
* → RETURN_IN_PROGRESS → RETURNED
* → LOST
CREATED / PICKED_UP → CANCELLED
```

### Terminal statuses

| Status | Terminal? | Background refresh |
|--------|-----------|--------------------|
| `DELIVERED` | Yes | Stop / rare |
| `RETURNED` | Yes | Stop / rare |
| `LOST` | Yes | Stop |
| `CANCELLED` | Yes | Stop |
| `FAILED` | **No** (retries common) | Continue |
| Others | No | Active policy |

`manualDelivered` (local) treats shipment as completed for filters even if courier status differs.

---

## 4. Mapping Rules (Every Provider)

1. Map every raw status string into **exactly one** `CanonicalStatus`.  
2. If unsure → `UNKNOWN` + keep `rawStatus` + best-effort `description`.  
3. Prefer **specific** over generic (`AT_HUB` > `IN_TRANSIT` when clear).  
4. Indian RTO language (“RTO”, “return to origin”, “undelivered returning”) → `RETURN_IN_PROGRESS` / `RETURNED`.  
5. “Out for delivery” / “OFD” / “with courier executive” → `OUT_FOR_DELIVERY`.  
6. Never invent ETA from status alone without courier signal.  
7. Mapping tables must be **unit-tested with fixtures**.

### Mapping table template (per courier)

| Raw pattern / code | CanonicalStatus | Notes |
|--------------------|-----------------|-------|
| … | … | … |

Store beside adapter; reviewed in PR checklist.

---

## 5. Shipment-Level Status vs Event Status

| Concept | Rule |
|---------|------|
| **Event.status** | Status implied by that timeline row |
| **Shipment.status** | Latest meaningful status (usually last event’s status, or provider rollup) |
| Conflict | Prefer provider rollup if present; else last event by `sortKey` |

---

## 6. UI Contracts

| Surface | Uses |
|---------|------|
| List row badge | `Shipment.status` + icon + label |
| Detail header | Same |
| Timeline nodes | `TrackingEvent.status` |
| Filters | Active = non-terminal (and not `manualDelivered`); Completed = terminal or manual |
| Notifications | Fire on **canonical** transitions (see `FEATURE_SPEC.md`) |
| Widgets (V1) | Canonical only |

**Forbidden:** branching UI on `rawStatus` or `courierId` for core chrome (courier name/logo OK).

### Status → design tokens

See `DESIGN_TOKENS.md` `status.*` colors and icon mapping. Color is never the only signal.

---

## 7. Notification-Worthy Transitions (Default)

Notify on change **into**:

- `PICKED_UP`
- `OUT_FOR_DELIVERY`
- `DELIVERED`
- `FAILED`
- `DELAYED`
- `EXCEPTION`
- `RETURN_IN_PROGRESS`
- `RETURNED`
- `LOST`
- `CANCELLED`

Generally **do not** notify every `IN_TRANSIT` / `AT_HUB` hop (noise). Optional V1 fine-grained prefs.

---

## 8. Analytics (Privacy-Preserving)

If local diagnostics or opt-in telemetry ever records status:

- Record **canonical enum name only**
- Never tracking number, city, or raw status blobs
- Prefer on-device counters

MVP: no third-party analytics SDK (`ARCHITECTURE.md`).

---

## 9. Migration from Scaffold Enum

| Old (scaffold) | New (locked) |
|----------------|--------------|
| `INFO_RECEIVED` | `CREATED` |
| `EXCEPTION` | `EXCEPTION` (unchanged) |
| — | add `FAILED`, `LOST`, `CANCELLED` |

Apply when implementing first courier + Room migration if any rows exist.

---

## Document Control

| Field | Value |
|-------|--------|
| **Status** | **Locked** |
| **Related** | `DATA_MODEL.md`, `API_SPEC.md`, `DESIGN_TOKENS.md`, `FEATURE_SPEC.md` |
