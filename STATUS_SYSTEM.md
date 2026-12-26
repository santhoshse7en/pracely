# STATUS_SYSTEM.md

# Pracely — Canonical Status System

**One status model for the entire product.**  
UI, notifications and filters speak **only** this enum.  
The courier's own words are kept as `rawStatus` for transparency, never as the main status.

The code is [`CanonicalStatus.kt`](domain/src/main/kotlin/com/pracely/domain/model/CanonicalStatus.kt).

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
REROUTED
ATTEMPT_MISSED
RESCHEDULED
RETURN_IN_PROGRESS
RETURNED
LOST
CANCELLED
```

**Do not** add courier-branded statuses to this enum.

---

## 2. Definitions (User-Facing Meaning)

| Status | Meaning | Typical user copy |
|--------|---------|-------------------|
| `UNKNOWN` | Unmapped or insufficient data | “Waiting for the first update”; “Track on *courier*'s website” when it is website only |
| `CREATED` | Label/info registered; not yet picked up | “Shipment created” |
| `PICKED_UP` | Carrier has the package | “Picked up” |
| `IN_TRANSIT` | Moving between facilities | “In transit” |
| `AT_HUB` | At sorting / destination hub | “At hub” |
| `OUT_FOR_DELIVERY` | With delivery agent today | “Out for delivery” |
| `DELIVERED` | Successfully delivered | “Delivered” |
| `FAILED` | Delivery attempt failed / undelivered | “Delivery failed” |
| `DELAYED` | Explicit delay signal | “Delayed” |
| `EXCEPTION` | Hold, address issue, customs-like problem | “Attention needed” |
| `REROUTED` | Moved to a new tracking number or destination on the way | “Shipment rerouted” |
| `ATTEMPT_MISSED` | Went out for delivery but wasn't handed over; will be tried again | “Delivery attempt missed” |
| `RESCHEDULED` | Pulled back to a hub; delivery postponed | “Delivery rescheduled” |
| `RETURN_IN_PROGRESS` | Returning to shipper (RTO path) | “Returning to sender” |
| `RETURNED` | Back to shipper | “Returned to sender” |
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
OUT_FOR_DELIVERY → ATTEMPT_MISSED or RESCHEDULED → OUT_FOR_DELIVERY
* → REROUTED → IN_TRANSIT
* → RETURN_IN_PROGRESS → RETURNED
* → LOST
CREATED / PICKED_UP → CANCELLED
```

### Terminal statuses

| Status | Terminal? | Background refresh |
|--------|-----------|--------------------|
| `DELIVERED` | Yes | Stop |
| `RETURNED` | Yes | Stop |
| `LOST` | Yes | Stop |
| `CANCELLED` | Yes | Stop |
| `FAILED` | **No** (retries common) | Continue |
| Others | No | Continue |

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

Keep the table beside the courier's mapper.

`REROUTED`, `ATTEMPT_MISSED` and `RESCHEDULED` usually come from `ShipmentIntelligence`, which reads the pattern of recent scans, rather than from a single courier code.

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
| Notifications | Fire on **canonical** transitions (section 7) |

**Forbidden:** branching UI on `rawStatus` or `courierId` for core chrome (courier name/logo OK).

### Status → design tokens

See [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md#2-colour). Color is never the only signal.

---

## 7. Notification-Worthy Transitions (Default)

Notify on change **into**:

- `PICKED_UP`
- `OUT_FOR_DELIVERY`
- `DELIVERED`
- `FAILED`
- `DELAYED`
- `EXCEPTION`
- `REROUTED`
- `ATTEMPT_MISSED`
- `RESCHEDULED`
- `RETURN_IN_PROGRESS`
- `RETURNED`
- `LOST`
- `CANCELLED`

`IN_TRANSIT` and `AT_HUB` notify only when the status changes and the scan names a place, so the message can say where the package is. Repeated scans with the same status never notify.

---

Related: [data model](DATA_MODEL.md) · [courier API](API_SPEC.md) · [design system](DESIGN_SYSTEM.md)
