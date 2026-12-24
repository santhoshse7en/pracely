# DESIGN_TOKENS.md

# Pracely — Design Tokens (Frozen for MVP)

**Numeric freeze for implementation.** Visual brand hex for primary brand may refine slightly, but **roles and spacing scale are locked**.  
Extends `DESIGN_SYSTEM.md`. Status colors are **not** dynamic-color-driven.

---

## 1. Spacing (4 dp base)

| Token | dp | Usage |
|-------|----|-------|
| `space0` | 0 | |
| `space1` | 4 | Icon gaps |
| `space2` | 8 | Compact inline |
| `space3` | 12 | Related cluster |
| `space4` | 16 | Default screen padding / list inset |
| `space5` | 20 | Comfortable padding |
| `space6` | 24 | Section padding |
| `space8` | 32 | Section breaks |
| `space10` | 40 | |
| `space12` | 48 | Large inset |
| `space16` | 64 | Rare |

**Screen horizontal padding:** `space4` (16).  
**List row vertical padding:** `space3`–`space4`.  
**FAB margin:** `space4`.

---

## 2. Corner Radius

| Token | dp | Usage |
|-------|----|-------|
| `radiusNone` | 0 | |
| `radiusXs` | 4 | Tiny chips |
| `radiusSm` | 8 | Text fields, small containers |
| `radiusMd` | 12 | Sheets light rounding |
| `radiusLg` | 16 | Dialogs / large surfaces |
| `radiusFull` | 999 | Avoid for primary chrome; FAB/system only |

**Policy:** Prefer tonal surfaces over pill-heavy UI. No decorative mega-radius cards in hero/list.

---

## 3. Typography

Material 3 type scale — locked roles:

| Token | Size / Line (sp) | Weight | Usage |
|-------|------------------|--------|-------|
| `displaySmall` | 36 / 44 | Medium | Rare empty hero |
| `headlineSmall` | 24 / 32 | Regular | Detail titles |
| `titleLarge` | 22 / 28 | Medium | Shipment title |
| `titleMedium` | 16 / 24 | Medium | Row title |
| `titleSmall` | 14 / 20 | Medium | Section |
| `bodyLarge` | 16 / 24 | Regular | Primary reading |
| `bodyMedium` | 14 / 20 | Regular | Timeline body |
| `bodySmall` | 12 / 16 | Regular | Meta / time |
| `labelLarge` | 14 / 20 | Medium | Buttons |
| `labelMedium` | 12 / 16 | Medium | Chips / badges |
| `labelSmall` | 11 / 16 | Medium | Overlines |

**Tracking numbers:** `bodyMedium` + tabular/monospace face.  
**Max weights per screen:** ~2.  
**Font:** M3 defaults until brand font lock; then swap via `Typography` only—no ad-hoc faces.

---

## 4. Colors

### 4.1 Brand fallback (when dynamic color off / pre-12)

| Role | Light hex | Dark hex |
|------|-----------|----------|
| `primary` | `#0F6E6A` | `#4DB6AC` |
| `onPrimary` | `#FFFFFF` | `#003735` |
| `secondary` | `#4A6361` | `#B0CCCA` |
| `tertiary` | `#4B607C` | `#B3C8E8` |
| `error` | `#B3261E` | `#F2B8B5` |

Surfaces/outlines: use Material3 generated roles from seed; do not hand-paint every surface.

### 4.2 Semantic status (FIXED — never from wallpaper)

| Token | Light | Dark | Maps to statuses |
|-------|-------|------|------------------|
| `created` | `#445963` | `#A4B4BD` | `CREATED` |
| `transit` | `#115794` | `#68B7F6` | `PICKED_UP`, `IN_TRANSIT`, `AT_HUB`, `REROUTED` |
| `outForDelivery` | `#8B3F00` | `#FFB74D` | `OUT_FOR_DELIVERY` |
| `delivered` | `#246227` | `#81C784` | `DELIVERED` |
| `delayed` | `#695000` | `#FFD54F` | `DELAYED`, `RESCHEDULED` |
| `failed` | `#A12020` | `#EC9B9B` | `FAILED`, `ATTEMPT_MISSED`, `LOST` |
| `exception` | `#992F0F` | `#FF9371` | `EXCEPTION` |
| `returned` | `#6A1B9A` | `#D39FDC` | `RETURN_IN_PROGRESS`, `RETURNED` |
| `unknown` | `#445963` | `#A4B4BD` | `UNKNOWN`, `CANCELLED` |
| `archived` | `#565656` | `#BDBDBD` | Any archived shipment |

These are used as text, so each one keeps 4.5:1 contrast on cards and on chips tinted
with up to 18% of itself (`StatusColorContrastTest`).

Always pair with icon + text (a11y).

### 4.3 Dynamic color

Applies to **primary/secondary/tertiary/surface** only.  
`status.*` remain fixed via `LocalStatusColors`.

---

## 5. Elevation & Surfaces

| Token | Usage |
|-------|--------|
| `elev0` | Flat list background |
| `elev1` | Subtle surface container for rows (tonal, not drop shadow) |
| `elev2` | FAB / sheets (M3 defaults) |

**Prefer tonal layering** (`surfaceContainer*`) over multi-shadow stacks.  
Timeline: no card stack—rail + text.

---

## 6. Iconography

| Item | Spec |
|------|------|
| System set | Material Symbols **Rounded** |
| Default size | **24 dp** |
| Dense timeline | **20 dp** allowed |
| Touch target | **48×48 dp** min |
| Notification | Monochrome small icon |

### Status icons (concept → symbol)

| Status | Icon concept |
|--------|--------------|
| CREATED | Inventory / label |
| PICKED_UP | Package |
| IN_TRANSIT | Local shipping |
| AT_HUB | Warehouse |
| OUT_FOR_DELIVERY | Moped / delivery dining |
| DELIVERED | Check circle |
| FAILED / EXCEPTION / LOST | Error / report |
| DELAYED | Schedule |
| RETURN_* / CANCELLED | Undo / cancel |

---

## 7. Component Sizing

| Component | Spec |
|-----------|------|
| List row min height | **64 dp** |
| Top app bar | M3 medium/small standard |
| FAB | Default M3 FAB |
| Filter chip height | M3 Assist/Filter chip |
| Text field | M3 outlined; min height 56 dp |
| Timeline node column | **40–48 dp** width |
| Bottom spacer for FAB | ≥ 72 dp content padding |

---

## 8. Motion

### Durations (ms)

| Token | ms |
|-------|----|
| `motionMicro` | 100–150 |
| `motionStandard` | 200–300 |
| `motionShared` | 300–400 |
| `motionEmphasizedMax` | ≤ 500 |

### Easing

M3 standard / emphasized decelerate curves.

### Locked MVP motions

1. List → detail container transform  
2. Timeline node appear  
3. Status color crossfade  
4. FAB / add sheet scrim  
5. Pull-to-refresh  

Respect reduced-motion: disable 1–3 non-essential.

---

## 9. Opacity / Scrim

| Token | Value |
|-------|-------|
| `scrim` | 32% black (light) / M3 scrim role |
| `disabled` | M3 onSurface 38% |

---

## 10. Implementation Hook

```text
core/ui/theme/
  Color.kt / Type.kt / Spacing.kt / Shape.kt / StatusColors.kt
  PracelyTheme.kt
```

All feature UI consumes tokens—**no magic numbers** in feature files except via tokens.

---

## Document Control

| Field | Value |
|-------|--------|
| **Status** | **Frozen for MVP** |
| **Related** | `DESIGN_SYSTEM.md`, `STATUS_SYSTEM.md`, `FEATURE_SPEC.md` |
