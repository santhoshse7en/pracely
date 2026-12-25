# VISION.md

# Pracely — North Star

**Permanent guide for every contributor and AI agent.**  
If a proposal conflicts with this document, **this document wins** until explicitly amended.

---

## Why does this app exist?

Because tracking a package in India is fragmented, noisy, and often disrespectful of personal data.

People bounce between Amazon, Flipkart, Delhivery, Ekart, Blue Dart, DTDC, Xpressbees, India Post, SMS links, and ad-heavy “universal” trackers. The tools that claim to unify everything usually do it by collecting histories into someone else’s cloud—or by burying the user in clutter.

**Pracely exists to be the opposite:** a **local-first delivery tracker** for India — one calm Android home for deliveries, where history stays on your device by default, and privacy is an engineering property (architecture), not a slogan.

---

## Who is it for?

**Primary:** Everyday Indian online shoppers on Android (mid-range phones welcome)—people who order often enough to hate courier-site hopping, but who shouldn’t need an account to know where a package is.

**Also:** Privacy-conscious users; people managing returns/RTO; household organizers who want favorites, notes, and clear timelines.

**Not first:** Enterprise logistics teams, sellers’ bulk dashboards, iOS-first audiences, global catalog maximalists.

---

## What problems are we solving?

1. **Fragmentation** — Many couriers, many UIs, one human attention span  
2. **Opacity** — Unclear status language; weak RTO/exception clarity  
3. **Distrust** — Trackers that monetize attention or harvest delivery habits  
4. **Poor Android craft** — Wrappers, ads, laggy lists, reckless background work  
5. **Dishonest privacy** — “We don’t store anything” claims that can’t survive a refresh  

---

## What principles can never be compromised?

1. **Local-first by default** — Personal shipment history lives on-device unless the user opts into a clearly explained cloud feature.  
2. **No central personal history database** as a product default.  
3. **Honest egress** — Tracking numbers leave the device to query status; we say so. No fantasy anonymity.  
4. **Canonical status only in UI** — Couriers map into `STATUS_SYSTEM.md`; chrome never depends on raw courier strings.  
5. **No ads funded by personal delivery data.**  
6. **No account wall for core tracking.**  
7. **Battery-respectful refresh** — WorkManager, batched, user-controllable; no abusive wakeups.  
8. **Accessibility and clarity** — Status is never color-only; errors explain what to do.  
9. **Courier quality over vanity count.**  
10. **Minimal infrastructure** — Prefer device→courier; any proxy is constrained and transparent (`PRIVACY.md`).  
11. **Courier is the only tracking data source** — Merchant intelligence is on-device enrichment (names, categories, colors). We never integrate merchant APIs, accounts, or logins; the pipeline is always *Tracking → Courier → Merchant enrichment → UI* (`ORDER_INBOX.md` §0).  

If a growth idea violates these, **kill the idea**.

**Positioning in one sentence:** see `POSITIONING.md`. Short form: *local-first Android delivery tracker for India — history on your phone, track via couriers, no account wall.*

**Architecture is a feature** — local-first, offline history, no account, honest egress, and battery-aware refresh are product features, not invisible plumbing (`POSITIONING.md`, `QUALITY.md`).

---

## What should the app become in 3–5 years?

**India’s default local-first delivery tracker**—and over time a **personal delivery hub** people keep because history, insights, and records live on their phone:

- Track every order across merchants and couriers  
- Understand delays and returns without panic-refreshing websites  
- Keep years of **local** delivery history (optional encrypted backup only if the user chooses)  
- On-device insights, returns/warranty reminders, local attachments — still no forced cloud history  
- Enjoy a premium, fast, trustworthy Android experience  

Not a logistics SaaS. Not an ad network. Not a global catalog arms race.  
See **non-goals** in [`POSITIONING.md`](./POSITIONING.md).

**The standard others are compared to for local-first personal delivery tracking in India.**

---

## How agents and contributors should decide

Before building anything, ask:

1. Does this strengthen local-first trust?  
2. Does it help an Indian shopper track or understand a package better?  
3. Can it ship without an account?  
4. Is the status model still canonical?  
5. Would we be comfortable explaining the data flow in Privacy Center?  
6. Is this MVP-necessary, or vanity?

Read, in order, when unsure:

`VISION.md` → `PRODUCT.md` → `PRIVACY.md` → `STATUS_SYSTEM.md` → `API_SPEC.md` → `FEATURE_SPEC.md` → `ARCHITECTURE.md` → `QUALITY.md`

---

## One sentence

> **Pracely is a local-first Android app that keeps your delivery history on your phone while tracking packages across India’s major couriers.**

Support line: **Your delivery history stays on your phone. Not in our database.**

**Internal bar (not a public slogan):** *If Android built a first-party delivery tracker, Pracely should feel like it.*

Full category lock + decision matrix: [`POSITIONING.md`](./POSITIONING.md).  
Everyday filter: [`PRODUCT_PRINCIPLES.md`](../../PRODUCT_PRINCIPLES.md) (reliability > coverage · native · explainable).

**Stop iterating positioning. Execute:** [`EXECUTION.md`](./EXECUTION.md) — reliable couriers · excellent Android UX · trustworthy reputation.

---

## Document Control

| Field | Value |
|-------|--------|
| **Status** | Permanent North Star |
| **Amendments** | Require explicit human approval; never silent drift |
| **Related** | All foundation and contract docs · `POSITIONING.md` |
