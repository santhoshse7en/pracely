# PRODUCT.md

# Pracely — Product Foundation

**A local-first delivery tracker for India.**

**Local-first. India-first. Android-first. Lightweight.**  
Your delivery history stays on your phone. Not in our database.

**Status:** `1.0.0` — Play launch candidate; see `docs/play/LAUNCH_CHECKLIST.md`. See `README.md` for capability inventory. Category lock: [`POSITIONING.md`](./POSITIONING.md).

---

## 1. Product Vision

Pracely is a local-first delivery tracker Indian Android users keep on their home screen — not another cloud tracker racing for carrier count.

Today, tracking a package in India means bouncing between courier websites, marketplace apps, SMS links, and poorly designed third-party trackers. Those tools are often cluttered, ad-heavy, privacy-opaque, or built for global logistics rather than Indian courier networks and shopping habits.

Pracely unifies deliveries into one fast, clean, offline-capable Android app — without building a central database of users’ personal delivery history.

### Vision Statement

> Become India’s default local-first delivery tracker — and over time the personal delivery hub where history, insights, and records stay on the user’s device.

### Four pillars

Privacy is an **outcome** of Local-first.

| Pillar | Promise |
|--------|---------|
| **Local-first** | Delivery history stays on the device by default |
| **India-first** | Built for Indian couriers, shopping habits, and RTO/return clarity |
| **Android-first** | Material 3, notifications, share-to-track, offline history |
| **Lightweight** | No account required. No clutter. No unnecessary cloud dependency |

Proud metric: **100% of delivery history stored locally by default.**

### Non-goals

We are not trying to be: the tracker with the most carriers · a logistics platform · a merchant dashboard · a shipment marketplace · a cloud-first service.

We are building **the best local-first delivery tracker for Android users in India.** (Full list: `POSITIONING.md`.)

### Architecture is a feature

Local-first storage, offline history, fast startup, no account wall, honest egress, and battery-aware refresh are **product features** — not invisible plumbing.

---

## 2. Core Philosophy

### Principles

1. **Privacy is an engineering decision, not a marketing slogan.**
2. **Local-first by default.** Tracking numbers, history, notes, and preferences live on-device unless the user explicitly opts into a cloud feature.
3. **Minimal infrastructure, maximum trust.** Prefer device-side tracking. Treat any Pracely proxy as real infrastructure with scale and abuse constraints—not a casual footnote.
4. **Honest transparency.** No “zero servers,” “nothing ever leaves your device,” or “complete anonymity.”
5. **Android-native, not wrapped web.** Material You, edge-to-edge, Share, widgets (V1), accessibility, battery-aware work.
6. **Useful over noisy.** Milestone notifications; lock-screen redaction options.
7. **Built for how India shops.** Major domestic couriers, hub delays, COD/RTO language, returns clarity.

### What We Optimize For

- Trust and clarity over growth hacks
- Speed and offline reliability over feature sprawl
- User ownership of data over surveillance metrics
- **Courier reliability quality over integration vanity count**

### What We Explicitly Reject

- Advertising funded by personal delivery data
- Dark patterns that coerce account creation
- Centralized shipment history as a product default
- Bloated “super app” scope before core tracking is excellent
- Unrealistic privacy claims
- Root/tamper theater that harms enthusiasts without real security

---

## 3. Target Users

### Primary Persona: The Everyday Indian Online Shopper

| Attribute | Detail |
|-----------|--------|
| **Who** | Urban / semi-urban shoppers ordering from Amazon, Flipkart, Myntra, Meesho, Nykaa, and D2C brands |
| **Age** | ~18–45 |
| **Devices** | Mid-range to flagship Android phones (primary design target: mid-range) |
| **Pain** | Multiple courier apps/sites; lost tracking SMS; unclear ETAs; privacy unease with ad-heavy trackers |
| **Need** | One place for all packages; clear status; calm notifications |
| **Attitude** | Values speed, simplicity, and not having shopping habits harvested |

### Secondary Personas

- **Power organizer** — many packages; wants search, favorites, notes, completed history  
- **Privacy-conscious user** — reads prompts; may never create an account  
- **Return / RTO watcher** — needs exception/return clarity  
- **Family / household shopper** — benefits later from optional encrypted sync (not MVP)

### Non-Goals (Not Serving First)

- Enterprise logistics dashboards / seller tools  
- iOS day-one  
- Global courier breadth outside India in MVP  
- Wear OS / Desktop / CMP as commitments (seams only—see `ARCHITECTURE.md`)

---

## 4. Differentiators & Killer Features

### Why Pracely Wins

| Differentiator | In practice |
|----------------|-------------|
| **Local-first privacy** | No Pracely central DB of personal shipment history by default |
| **India-specific UX** | Status taxonomy includes RTO/return realities; domestic courier depth |
| **Android craft** | Material You, edge-to-edge, battery-aware refresh, offline SSOT |
| **Transparent egress** | Privacy Center explains every request category |
| **No ads** | Beautiful by default |
| **Honest failures** | Parse/network failure → keep local state + **Open on courier website** |

### Killer Features (Protect These)

1. Account-free local history that just works offline  
2. Fast add: manual + **clipboard assist on Add** + Share target + smart shipment detection (scanner deferred)  
3. Calm milestone notifications with **lock-screen privacy options**  
4. Honest degradation (copy tracking #, open courier site)  
5. (V1) Home widget for **today’s active / expected** packages *(not yet shipped)*  

**Not a killer feature for MVP:** AI summaries.

### Positioning Line

> Other apps race to support more couriers. Pracely races to be the app Indian users trust on their home screen.

---

## 5. Competitor Analysis

### Named Competitors

| Competitor | Strengths | Gaps Pracely exploits |
|------------|-----------|------------------------|
| **17TRACK** | Huge catalog; cross-border coverage; established brand | Cloud/account gravity; not India-UX-first; privacy opaque; Android craft uneven |
| **AfterShip** | Excellent B2B tracking infrastructure; broad carrier graph | Consumer India companion is not the center of gravity; not local-first privacy |
| **TrackParcel & similar India Play trackers** | Local courier awareness; sometimes vernacular | Ads, clutter, weak trust/privacy story, mediocre Material design |
| **Amazon / Flipkart apps** | Best accuracy for *their* orders | Siloed; useless as a cross-merchant home |
| **Courier native apps/sites** | Official status | One network only; inconsistent UX |

### Competitive Axes

```
                    Privacy / Local-first
                            ▲
                            │
              Pracely ★     │
                            │
     India-first ◄──────────┼──────────► Global catalog race
                            │
                            │   17TRACK / AfterShip consumer
                            │   Ad-heavy India trackers
                            ▼
                    Cloud-centric / ads
```

### Risks

| Risk | Mitigation |
|------|------------|
| Couriers change/block unofficial endpoints | Adapter isolation, fixtures, incident playbook, official APIs preferred |
| Legal/ToS risk of unofficial tracking | Risk register; degrade to “open website”; never store raw HTML by default |
| Marketplaces improve in-app tracking | Remain best *cross-merchant* home |
| Background battery complaints | Single batched WorkManager job; user policy; no FGS in MVP |
| Privacy claims invite scrutiny | Data Safety form aligned with `PRIVACY.md`; Privacy Center |

---

## 6. MVP Scope (Current Build)

### Thesis

> Indian users will prefer a beautiful, local-first Android tracker that consolidates **reliably supported** major couriers without an account or central history database.

### Shipped in current build

| Area | Capability |
|------|------------|
| **Tracking** | Add number; confirm courier (auto-detect); timeline; journey replay; Open in Maps |
| **Couriers** | 7 registered — **3 DIRECT** (Delhivery, Ekart, Blue Dart), **4 detect + website** (DTDC, Xpressbees, Shadowfax, India Post) |
| **Order Inbox** | Universal paste; Share target; merchant enrichment (~53 merchants); category chips; multi-field search |
| **Local data** | Shipments, events, favorites, archive, preferences |
| **Home** | Active / Completed / Favorites / **Archived**; in-memory search; weather-style header; pull-to-refresh |
| **Add UX** | Manual + clipboard chip on Add focus + Share prefill + duplicate detection |
| **Detail UX** | Timeline; copy/share; open courier website; notify toggle; mark delivered; rename; archive |
| **Delivery Insights** | On-device stats, courier breakdown, delivery-time estimates, journey preview (progressive unlock) |
| **Notifications** | Milestone + exception; grouping; lock-screen redaction |
| **Export** | JSON tracking history via share sheet (Settings) |
| **Offline** | Full local read; refresh when online |
| **Theming** | Light / Dark / Dynamic color toggle in Settings |
| **Privacy** | No account; backup exclusion; distributed privacy copy (Settings + About) |

### Still open for MVP launch

| Area | Gap |
|------|-----|
| **Scanner** | Not implemented (`CAMERA` not in manifest) |
| **Search** | In-memory filter — **not Room FTS** yet |
| **Widgets** | Glance widget not built |
| **Import** | Export only; no import round-trip |
| **Privacy Center** | No dedicated screen; Settings hero + About cover basics |
| **Refresh policy** | Stored in DataStore; not exposed in Settings UI |
| **Notes** | Repository supports notes; no Detail UI |
| **Ship gate QA** | DTDC/Xpressbees need proxy; adapter sampling incomplete |
| **FTS / theme picker / crash opt-in UI** | Deferred |

### Explicitly Out of Scope (unchanged)

| Item | Status |
|------|--------|
| User labels / collections | V1 (favorites + archive ship today) |
| Full archive IA | **Shipped** (Archived filter + swipe archive) |
| Widgets / QS tile | V1 — not yet |
| Share **target** | **Shipped** |
| Import/export + encrypted backup file | Export **shipped**; import V1 |
| Accounts / cloud sync / AI / SMS reading | V2+ |
| In-app maps | Not planned; external Maps from journey only |
| iOS / Wear / Desktop / CMP product | Long-term / non-goal until Android wins |
| Ads, referrals, seller tools | Never (ads/seller); referrals TBD later |

### MVP Success Criteria

| Signal | Success |
|--------|---------|
| **Activation** | First shipment shows a correct timeline |
| **Retention** | Reopened for later orders instead of courier sites |
| **Trust** | No account wall; users understand local-first |
| **Quality** | Ship-gate couriers reliable; failures explained + website fallback |
| **Craft** | Fast, polished, battery-respectful on mid-range devices |
| **Privacy** | Data Safety form matches reality; DB excluded from cloud backup |

### MVP Non-Functional Targets

See `ARCHITECTURE.md` performance budgets. Summary:

- Cold start to first list frame: **≤ 500 ms p50** on mid-range (goal)  
- Offline list/detail always from Room  
- Zero personal shipment history uploaded to Pracely servers  
- Release builds: R8 minify + shrink  

---

## 7. Future Roadmap (Summary)

| Phase | Theme |
|-------|--------|
| **MVP** | Reliable local unified tracking + privacy-aware notifications |
| **V1** | Widgets, import round-trip, labels, refresh-policy UI, more couriers, pinning for proxy hosts |
| **V2** | Optional E2E sync, cautious AI, notification-listener discovery, high-permission convenience (opt-in) |
| **Long-term** | India's default delivery companion |

*Note: Share target, export, archive IA, Delivery Insights, and journey replay shipped ahead of the original V1/V2 schedule. See `README.md`.*

Detail: `ROADMAP.md`.

---

## 8. Decision Filter

Before adding any feature:

1. Does this respect local-first defaults?  
2. New permission or egress? If yes—optional and explained?  
3. Improves tracking clarity, organization, or trust for Indian users?  
4. Ships without an account?  
5. Survives removing decorative chrome?  
6. Honest about infrastructure and data flow?  
7. Worth the battery / Play-policy / ToS risk?

Fail more than one → defer or opt-in only.

---

## Document Control

| Field | Value |
|-------|--------|
| **Product** | Pracely |
| **Status** | `1.0.0` — Play launch candidate |
| **Related** | `POSITIONING.md`, `ARCHITECTURE_REVIEW.md`, `ARCHITECTURE.md`, `DESIGN_SYSTEM.md`, `ROADMAP.md`, `PRIVACY.md`, `README.md` |
