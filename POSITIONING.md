# POSITIONING.md

# Pracely — Category & Brand Positioning

**Locked marketing/product identity.** Prefer this file over ad-hoc slogans.  
If a claim here conflicts with `PRIVACY.md`, **privacy wins**.

---

## Category (not “another tracker”)

> **A local-first delivery tracker for India.**

**Support line**

> **Your delivery history stays on your phone. Not in our database.**

Why **delivery** (not parcel): Indian users say “track my delivery,” “where is my order?,” “delivery status.” Delivery covers packages, pharmacy, groceries, electronics, returns, and documents.

Why **local-first** (not privacy-first as the headline): privacy is the *outcome*; local-first is the *architecture* that makes it true.

Avoid **companion** in primary headlines. Prefer **delivery tracker**.

Do **not** lead with “India’s first …”, “the only …”, or category-ownership “the …” claims unless legal/marketing has verified them. Prefer **a** local-first tracker.

---

## Messaging hierarchy

### Homepage / store hero

> **A local-first delivery tracker for India.**  
> Your delivery history stays on your phone. Not in our database.

### Elevator pitch (one sentence)

> **Pracely is a local-first Android app that keeps your delivery history on your phone while tracking packages across India’s major couriers.**

### Three bullets

- Track deliveries across India’s leading couriers.
- Your delivery history stays on your device by default.
- Built with Material 3 for a fast, beautiful Android experience.

### Proud metric

> **100% of your delivery history is stored locally by default.**

Never lead with vanity carrier counts.

---

## Four pillars

Privacy is an **outcome** of Local-first — not a fifth competing pillar.

| Pillar | Message |
|--------|---------|
| **Local-first** | Your delivery history stays on your device by default. |
| **India-first** | Built around Indian courier networks and shopping habits. |
| **Android-first** | Material 3, notifications, share-to-track, offline history (widgets as they ship). |
| **Lightweight** | No account required. No clutter. No unnecessary cloud dependency. |

---

## Non-goals

We are **not** trying to be:

- The tracker with the most carriers  
- A logistics platform  
- A merchant dashboard  
- A shipment marketplace  
- A cloud-first service  

We are building **the best local-first delivery tracker for Android users in India.**

Every roadmap item should survive this list.

---

## Architecture is a feature

Engineering and product treat architecture as user-visible value:

| Architecture choice | User-facing feature |
|---------------------|---------------------|
| Local-first storage | History on your phone |
| Offline Room SSOT | Open the app without network |
| Fast cold start | Feels instant |
| No account required | Start tracking in seconds |
| Honest minimal egress | Trust (only AWB leaves for lookup) |
| Battery-aware WorkManager | Calm background updates |
| No ads SDK (today) | Clean experience |

Competitive advantage is not only UI polish — it is **design choices competitors with cloud-centric stacks cannot cheaply copy**.

---

## Moat

Competitors can copy QR scan, dark mode, timelines, courier detection.

They cannot easily become **local-first** if they already run cloud history, accounts, and quotas.

**Compete on trust + architecture. Do not race catalog size.**

---

## Long-term: personal delivery hub

Evolve from status checker → **the user’s personal record of deliveries** (still local-first):

| Now / near | Later (on-device by default) |
|------------|----------------------------|
| Track deliveries | Warranty / invoice attachments (local) |
| Delivery history | Smart reminders for returns & warranties |
| On-device Insights | Optional user-owned export / encrypted backup |
| Redacted notifications | Broader India carriers without abandoning local-first |

Theme: **the app stays valuable after the package arrives.**

---

## Strategy in one line

> **Pracely isn’t trying to track more couriers than everyone else. It’s building the most trusted, local-first delivery experience for Indian Android users.**

---

## Decision matrix (protect the positioning)

Use this when evaluating proposals — especially with more contributors.

| Proposal | Aligns? | Why |
|----------|:-------:|-----|
| Add another courier provider | ✅ | Improves core tracking without changing philosophy |
| Better offline timeline | ✅ | Reinforces local-first |
| Material 3 widgets | ✅ | Strengthens Android-first |
| Optional encrypted backup / export | ✅ | User owns their data; opt-in |
| On-device insights / reminders | ✅ | Personal delivery hub, still local |
| Mandatory account system | ❌ | Breaks “No account required” |
| Cloud-sync by default | ❌ | Weakens the local-first model |
| Ads or behavioral tracking | ❌ | Undermines trust and product identity |
| Carrier-count vanity features | ❌ | Catalog race — see non-goals |
| Merchant / seller dashboard | ❌ | Wrong product — see non-goals |

**Filter questions (every feature):**

1. Does this preserve local-first?  
2. Can this work without an account?  
3. Does this introduce unnecessary cloud state?  
4. Is there an on-device alternative?  
5. Does this respect battery and network usage?  

Fail the filter → defer, redesign as opt-in, or reject.

---

## Internal north star (not public marketing)

> **If Android built a first-party delivery tracker, Pracely should feel like it.**

That implies: native Material 3 · fast and battery-efficient · predictable · respect for privacy · no unnecessary friction · high polish in everyday interactions.

Ambitious benchmark — **no competitor named.**

---

## Claim discipline

| Prefer | Avoid |
|--------|--------|
| Local-first delivery tracker | Privacy-first companion (as sole headline); “India’s first / the only …” |
| Delivery history stays on your phone | Deliveries never leave your phone (overclaim) |
| No account required | Never login forever |
| Ad-free experience (today) | No ads forever |
| No central DB of users’ delivery history | No servers / nothing ever leaves the device |
| 100% history local by default | Unlimited / no rate limits forever |
| Supported carriers (named) | Vanity carrier counts |

---

## Document Control

| Field | Value |
|-------|--------|
| **Status** | Locked — stop iterating; execute against decision matrix |
| **Related** | `VISION.md`, `PRODUCT.md`, `COMPETITORS.md`, `PRIVACY.md`, `QUALITY.md`, `docs/play/STORE_LISTING.md` |
