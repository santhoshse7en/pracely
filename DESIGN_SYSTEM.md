# DESIGN_SYSTEM.md

# Pracely — Design System

**Beautiful by default. Material You. Android-native. Calm and fast.**

Post–architecture review. Compose + Material 3 implementation must follow these tokens and contracts.

---

## 1. Design Principles

1. **One job per screen** — Track, inspect, or organize—not a dashboard of widgets.  
2. **Timeline is the product** — Detail centers on a status spine, not card stacks.  
3. **Calm density** — Enough to act; never a control panel.  
4. **Material You, not generic Material** — Dynamic color for brand surfaces; **fixed semantic status colors**.  
5. **Privacy-visible craft** — Permission and egress copy are first-class UX.  
6. **Fast perceived performance** — Local-first UI; no gratuitous spinners.  
7. **Accessible by default** — Contrast, 48 dp targets, TalkBack, large text.  
8. **System-native** — Edge-to-edge, predictive back, insets-correct.

### Anti-Patterns

- Ad-like banners / promo chips on primary screens  
- Stats dashboard heroes in MVP  
- Purple-glow “AI startup” aesthetics  
- Overuse of cards, pills, multi-layer shadows  
- Emoji as chrome icons  
- Letting wallpaper dynamic color recolor **Delivered/Exception** semantics  

---

## 2. Material You

### Foundation

- Material 3 (Compose Material3)  
- **Dynamic color** on Android 12+ (toggle; default OFF, so the teal brand palette shows) applies to **primary/secondary/tertiary/surface** roles  
- **Status colors are semantic and fixed** (not wallpaper-driven)  
- Light / Dark; follow system by default  
- **Edge-to-edge** from MVP; handle `WindowInsets`  
- **Predictive back** enabled  

### Brand Personality

| Trait | Expression |
|-------|------------|
| Trustworthy | Honest empty states; no dark patterns |
| Precise | Clear timeline typography; unambiguous statuses |
| Warmly modern | Tonal surfaces; restrained motion |
| India-ready | Culturally clear metaphors; string-resource ready |

### Color Roles (Fallback Brand)

Hex locked in brand pass; roles fixed:

| Role | Usage |
|------|--------|
| `primary` / `onPrimary` | Primary CTAs |
| `secondary` | Subtle accents (favorite) |
| `tertiary` | Rare emphasis |
| `surface*` / `outline*` | Surfaces and borders |
| `error` | Hard failures |
| `status.*` | **Fixed** semantic shipment colors |

**Brand direction:** Distinctive India-friendly palette (e.g. deep teal/ink)—avoid purple-on-white and terracotta-cream clichés.

### Semantic Status Colors (Fixed)

| Status | Token | Notes |
|--------|-------|-------|
| In transit | `statusTransit` | Informational |
| Out for delivery | `statusOfd` | Higher energy, AA contrast |
| Delivered | `statusDelivered` | Success |
| Delayed / Exception | `statusException` | Warning/error family |
| Returned | `statusReturned` | Neutral-warning |
| Unknown | `statusUnknown` | Muted |

Always pair **icon + text + color**.

### Elevation

- Tonal M3 surfaces over heavy shadows  
- Cards only for interactive groupings; timeline is **rail + content**, not stacked cards  

---

## 3. Spacing

Base unit: **4 dp**

| Token | Value |
|-------|-------|
| `space1`–`space4` | 4 / 8 / 12 / 16 |
| `space6` / `space8` | 24 / 32 |
| `space12` / `space16` | 48 / 64 |

### Layout Rules

- Horizontal padding 16 dp (20–24 on large phones if needed)  
- List row min height 64 dp  
- FAB 16 dp from edges / nav  
- Timeline node column ~40–48 dp  
- Respect IME, status, nav insets  

### Adaptive Layout (MVP-ready, phone-first)

| Width class | Behavior |
|-------------|----------|
| Compact | Single column (default) |
| Medium | Optional list + detail side-by-side **when trivial**; else single column OK for MVP |
| Expanded | List/detail supporting pane pattern targeted for V1 polish |

Use `WindowSizeClass`. **Foldables:** avoid critical controls in hinge; no special fold UI in MVP beyond not breaking.

---

## 4. Typography

Material 3 type scale. Brand fonts locked in brand pass; scaffold may use M3 defaults temporarily.

| Token | Usage |
|-------|--------|
| `headlineSmall` / `titleLarge` | Detail headers / shipment title |
| `titleMedium` | Row titles |
| `bodyMedium` / `bodySmall` | Timeline / meta |
| `label*` | Buttons, chips |

Rules:

- Tracking numbers: tabular / monospace styling  
- Relative time on lists; absolute on detail  
- Max ~2 weights per screen  
- Scale with system font size; truncate gracefully  

---

## 5. Components

| Component | Purpose |
|-----------|---------|
| `ShipmentListRow` | Status, title, courier, freshness; favorite |
| `StatusBadge` | Icon + label + color |
| `TrackingTimeline` | Vertical spine |
| `FreshnessBar` | Updated / offline / error + retry |
| `AddShipmentField` | Entry + validation + clipboard affordance |
| `CourierPicker` | Confirm / manual select |
| `EmptyState` | Strong copy + CTA |
| `SearchBar` | Local FTS |
| `FilterChips` | Active / Completed / Favorites |
| `NoteEditor` | Plain notes |
| `PrivacyDisclosure` | Egress & permission explainers |
| `ScanFrame` | High-contrast viewfinder |
| `NotificationPrivacyRow` | Lock-screen redaction setting |

### M3 Primitives

Scaffold, TopAppBar, FAB (Add), Filled/Tonal/Text buttons, Snackbar, sparse Dialogs, Settings `ListItem` + Switch.

### Navigation (MVP)

```
Home
├─ Add (sheet/screen) ± Scanner
├─ Detail
└─ Settings (Privacy Center)
```

One primary FAB. No bottom-nav overload.

### Cards Policy

Default: no decorative cards. Surface rows OK. No card wrapping the whole timeline.

---

## 6. Motion

Purposeful, interruptible; respect reduced motion.

| Motion | Where |
|--------|-------|
| List → detail container transform | Navigation continuity |
| Timeline node appear | New events |
| Status color crossfade | Header/row |
| FAB / sheet scrim | Add flow |
| Pull-to-refresh | Home/Detail |

Durations: micro 100–150 ms · standard 200–300 · shared 300–400 · ≤500 emphasized.

Avoid decorative infinite Lottie on Home.

---

## 7. Icons

- Material Symbols Rounded  
- Distinctive launcher + monochrome themed icon  
- Notification small icon monochrome  

Status mapping: inventory → package → shipping → hub → OFD (moped-clear) → check → warning → error → undo → help.

24 dp default; never icon-only status.

---

## 8. Accessibility

| Area | Bar |
|------|-----|
| Touch targets | ≥ 48 × 48 dp |
| Contrast | WCAG AA text & critical icons (including status on dynamic surfaces) |
| TalkBack | Rows announce title + status + courier; icon-only labeled |
| Focus | Logical order; scanner controls reachable |
| Font scale | Layout must not break at large sizes |
| Reduced motion | Disable non-essential motion |
| Color blindness | Icon + text + color |
| RTL | Structure RTL-safe |

Error copy pattern: what happened + what to do + local data still available.

QA: TalkBack, large font, dark contrast before MVP exit.

---

## 9. Screen Contracts

### Home

- List + FAB + chip filters (Active / Completed / Favorites)  
- No metrics dashboard  
- Paging-friendly list  

### Detail

- Header: title, courier, status, freshness  
- Timeline body  
- Actions: favorite, notify, copy, share-out, open website, notes, mark delivered  
- No fake maps  

### Add

- Primary: tracking field  
- Clipboard suggest when screen focused (not background sniffer)  
- Detect → confirm courier  
- Scanner entry visible  

### Settings

- Privacy Center prominent  
- Theme, dynamic color, refresh policy  
- Notification channels + **lock-screen redaction**  
- Crash reporting opt-in  
- Clear all data  
- No account wall  

---

## 10. Dark Mode

First-class. Validate fixed status colors on dark surfaces. Use M3 dark surface roles (avoid featureless pure black if elevation vanishes).

---

## 11. Notifications (UX)

- Milestone wording short and plain  
- Group updates per shipment  
- Deep link to detail  
- Modes: show tracking number on lock screen **or** redact to “Package update”  
- No marketing channel  

---

## 12. Widgets & System UI (V1 Preview)

- Glance widget: next active / expected-today package  
- Adaptive + monochrome launcher icons (MVP launcher; widget V1)  
- Share **target** in V1; share-**out** in MVP  

Design so MVP navigation IDs remain deep-link stable for widgets.

---

## 13. Implementation Handoff

1. `PracelyTheme` = M3 `ColorScheme` + extended `StatusColors` (fixed)  
2. Central spacing/type tokens  
3. `core` UI components before feature sprawl  
4. Screenshot tests: Light/Dark + dynamic on/off + status samples  
5. Edge-to-edge + predictive back in Activity scaffold  

---

## Document Control

| Field | Value |
|-------|--------|
| **Product** | Pracely |
| **Status** | Foundation — post-review |
| **Related** | `ARCHITECTURE_REVIEW.md`, `PRODUCT.md`, `ARCHITECTURE.md`, `ROADMAP.md`, `README.md` |
