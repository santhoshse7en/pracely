# FEATURE_SPEC.md

# Pracely — MVP Feature Specifications

Contracts for every MVP user-facing feature.  
Aligned with `PRODUCT.md`, `STATUS_SYSTEM.md`, `PRIVACY.md`, `DATA_MODEL.md`.

**Implementation status:** `1.0.0` — see status column per feature below.  
**Analytics note:** MVP ships **no third-party analytics SDK**. Events below are a **privacy-preserving taxonomy** for optional future first-party/local diagnostics—record enums only, never tracking numbers.

### Shipped beyond original MVP scope

Share target · Archive filter + swipe archive · JSON export · Delivery Insights · Journey replay · Order Inbox extraction · Merchant/category Home · Full-screen search (in-memory, not FTS).

### Not yet implemented

Scanner · Room FTS · Notes UI · Refresh-policy Settings UI · Theme picker UI · Dedicated Privacy Center · Import round-trip · Glance widget · Home clipboard suggestion.

---

## Shared Cross-Cutting Rules

| Concern | Rule |
|---------|------|
| Offline read | Always from Room when data exists |
| Account | Never required |
| Primary UI status | Canonical only |
| Lock-screen notifications | Default **REDACT** |
| Camera / notifications | Optional; never block viewing history |

---

## F1 — Home: Shipment List

**Status:** ✅ Shipped (Archived filter, category chips, full-screen search, weather header, pull-to-refresh added)

### Purpose
Glance all packages; open detail; jump to add.

### User flow
1. Open app → Home.  
2. See Active (default) / Completed / Favorites chips.  
3. Tap row → Detail.  
4. FAB → Add.  
5. Settings icon → Settings.

### Edge cases
- Zero shipments → empty state + CTA  
- Large history → Paging 3  
- Duplicate favorites filter empty → empty state  

### Loading
- First frame from Room (no blocking spinner for cached data)  
- Soft indicator if background refresh running (optional subtle)

### Offline
- Full list from cache  
- No error banner unless user pulls to refresh

### Errors
- Pull-to-refresh failure → snackbar; list unchanged

### Accessibility
- Row contentDescription: title, status, courier, relative time  
- Chips announced as selected/unselected  
- FAB labeled “Add shipment”

### Notifications
N/A (list doesn’t notify)

### Analytics (privacy-preserving)
`home_open`, `home_filter_change(filter_enum)`, `home_refresh_user`

---

## F2 — Add Shipment

**Status:** ✅ Shipped (universal paste, Share target prefill, merchant preview; scanner deferred)

### Purpose
Create a local shipment with courier identity.

### User flow
1. Enter/paste tracking number.  
2. Optional clipboard suggest **only while Add focused**.  
3. Auto-detect suggestions → user **confirms** courier.  
4. Or manual courier picker.  
5. Save → insert local row → enqueue refresh → navigate Detail.

### Edge cases
- Empty input → validation  
- Duplicate `(courier, tracking)` → offer open existing  
- Ambiguous detect → force picker  
- Unsupported courier → explain + website option  

### Loading
- Save button progress while insert+enqueue  
- Detection is sync/local (no spinner)

### Offline
- Allow save locally  
- Refresh fails soft; detail shows error freshness

### Errors
- Validation inline  
- Initial refresh failure ≠ delete shipment

### Accessibility
- Text field labels; error announced  
- Courier list searchable / focusable  

### Notifications
None until later status change

### Analytics
`add_open`, `add_clipboard_suggest_shown`, `add_detect_confidence(max_enum)`, `add_save_success`, `add_save_duplicate`

---

## F3 — Scanner (Optional Path)

**Status:** ❌ Not implemented (`CAMERA` not in manifest)

### Purpose
Fill tracking field via barcode/QR.

### User flow
1. From Add → Scanner.  
2. Grant camera (rationale first).  
3. Scan → return number to Add.  
4. Deny → remain on manual entry.

### Edge cases
- No camera hardware → hide entry  
- Unreadable code → hint retry  
- Permission denied permanently → settings deep link optional  

### Loading
Viewfinder only; no network

### Offline
Works fully offline

### Errors
Decode failure message; no crash

### Accessibility
- Announced “Camera scanner”  
- Torch toggle labeled  
- Not the only add path  

### Notifications
N/A

### Analytics
`scanner_open`, `scanner_success`, `scanner_permission_denied` (booleans/enums only)

---

## F4 — Shipment Detail + Timeline

**Status:** ✅ Shipped (+ journey replay, Open in Maps, rename, archive, package intelligence)

### Purpose
Understand package journey; act (copy, share, open site, notify toggle, notes, mark delivered).

### User flow
1. Open from list.  
2. Read header status + freshness.  
3. Scroll timeline.  
4. Optional actions.

### Edge cases
- Empty events but status present  
- Stale TTL → soft refresh on open  
- Manual delivered vs courier delivered  
- Parse failure → keep last timeline + “Open website”  

### Loading
- Instant from Room  
- Refresh indicator in FreshnessBar  

### Offline
Full detail; refresh disabled with explanation

### Errors
FreshnessBar error + retry; never blank out cached timeline

### Accessibility
- Timeline as ordered list  
- Actions have text labels  
- Status not color-only  

### Notifications
Per-shipment toggle on this screen

### Analytics
`detail_open`, `detail_refresh`, `detail_open_website`, `detail_mark_delivered`, `detail_copy_tracking` (no payload IDs)

---

## F5 — Search & Filters

**Status:** ⚠️ Partial — chips + in-memory multi-field search; **Room FTS not implemented**

### Purpose
Find shipments locally.

### User flow
- Chips: Active / Completed / Favorites  
- Search field filters via FTS/LIKE  

### Edge cases
- Query with no hits  
- Special characters  

### Loading
Debounced local query (≤150–300 ms)

### Offline
Fully local

### Errors
N/A beyond empty

### Accessibility
Search field labeled; results count announced when practical

### Analytics
`search_used` (boolean), `filter_enum`

---

## F6 — Favorites & Notes

**Status:** ⚠️ Partial — favorites shipped; **notes backend only, no Detail UI**

### Purpose
Light organization without labels (labels = V1).

### User flow
- Star on row/detail  
- Notes editor on detail  

### Edge cases
- Huge notes → max length (e.g. 2k chars)  
- Notes never synced/egressed  

### Loading
Optimistic local update

### Offline
Works

### Errors
DB write failure snackbar (rare)

### Accessibility
Favorite as Switch/ToggleButton with state

### Analytics
`favorite_toggle`, `notes_saved` (no content)

---

## F7 — Copy / Share-Out / Open Website

**Status:** ✅ Shipped

### Purpose
Escape hatches when tracking UX fails or user needs to share.

### User flow
- Copy tracking number  
- Share status text (courier + status + number—user initiated)  
- Open courier website via Custom Tabs  

### Edge cases
- No URL template → hide open  
- Share sheet cancel  

### Offline
Copy/share work; open website needs net

### Errors
Activity not found → snackbar

### Accessibility
All actions labeled

### Analytics
`action_copy`, `action_share`, `action_open_website`

---

## F8 — Mark Delivered (Local)

**Status:** ✅ Shipped (+ archive / unarchive)

### Purpose
User closes loops when courier data wrong/stale.

### User flow
Confirm → `manualDelivered=true` → appears Completed; refresh slows

### Edge cases
Later courier `DELIVERED` → reconcile quietly  
Undo? Optional snackbar undo MVP-nice

### Offline
Works

### Accessibility
Confirm dialog clear

### Analytics
`mark_delivered_local`

---

## F9 — Notifications

**Status:** ✅ Shipped (merchant-first copy, lock-screen redaction)

### Purpose
Milestone awareness without spam.

### User flow
- OS permission when enabling  
- Channels: delivery / exceptions  
- Lock-screen redaction mode in Settings  
- Per-shipment mute  

### Edge cases
- Permission denied → app works; explain in Settings  
- Duplicate transition → fingerprint suppress  
- Quiet hours → V1  

### Loading
N/A

### Offline
No new notifies without refresh; local only

### Errors
Notification post failure ignored softly

### Accessibility
Notification content meaningful when not redacted; redacted still understandable (“Package update”)

### Notification behavior (default)
See `STATUS_SYSTEM.md` notify-worthy transitions.  
Deep link → Detail.

### Analytics
`notif_permission_result(enum)`, `notif_posted(status_enum)` — local only if ever

---

## F10 — Background Refresh

**Status:** ⚠️ Partial — WorkManager + RefreshCoordinator shipped; **refresh policy pref not in Settings UI**

### Purpose
Keep active shipments reasonably fresh with battery respect.

### User flow
Invisible; Settings policy: Battery / Balanced / Frequent

### Edge cases
- Doze delays  
- Quotas → degrade to manual  
- Terminal shipments skipped  

### Loading
N/A

### Offline
Worker no-ops / retries per WM

### Errors
Per-shipment `lastError`; no alarming UI storm

### Accessibility
N/A

### Analytics
`refresh_batch_completed(count_bucket)` where buckets are `0|1-5|6-20|20+` — never IDs

---

## F11 — Settings + Privacy Center

**Status:** ⚠️ Partial — Settings hero, export, delete-all, notification privacy; **no dedicated Privacy Center screen**

### Purpose
Trust, theme, refresh, notification privacy, crash opt-in, clear data.

### User flow
Answer Privacy Center questions in plain language; toggles for prefs; Clear all with confirm.

### Edge cases
- Clear all irreversible  
- Crash opt-in default off  

### Offline
Fully local

### Accessibility
ListItems with switches; announcements

### Analytics
`privacy_center_open`, `crash_opt_in_change(boolean)`, `clear_all_confirm`

---

## F12 — Theme / Dynamic Color / Dark Mode

**Status:** ⚠️ Partial — dynamic color toggle; **no Light/Dark/System picker UI**

### Purpose
Native Material You comfort.

### User flow
Follow system by default; overrides in Settings.

### Edge cases
- Dynamic unavailable → fallback brand  
- Status colors unchanged  

### Analytics
`theme_mode_change(enum)`, `dynamic_color_change(boolean)`

---

## F13 — Delivery Insights (shipped early)

**Status:** ✅ Shipped — on-device stats, courier breakdown, typical delivery time, journey route preview; progressive unlock at sample thresholds. Entry: Home toolbar Insights icon.

---

## F14 — Share Target (shipped early)

**Status:** ✅ Shipped — `ACTION_SEND` `text/plain` opens Add with `ShipmentExtractor` prefill.

---

## F15 — Export (shipped early)

**Status:** ✅ Shipped — JSON tracking history via Settings share sheet. Import round-trip deferred to V1.

---

## Explicitly Not MVP (Specs deferred)

Widgets, labels, import, SMS, AI, accounts, in-app maps, analytics SDK, scanner, Home clipboard suggestion.

---

## Document Control

| Field | Value |
|-------|--------|
| **Status** | Contract + implementation tracker (`1.0.0`) |
| **Related** | `PRODUCT.md`, `ROADMAP.md`, `STATUS_SYSTEM.md`, `PRIVACY.md` |
