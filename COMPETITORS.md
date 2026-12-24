# COMPETITORS.md

# Pracely — Competitor Landscape

**Living document.** Update when competitors ship material changes or we learn new facts from research/store listings.  
Last structured pass: **2026-07-22** (defensible marketing language). Re-verify pricing/features before store claims.

---

## Positioning (locked)

**Category** — see also [`POSITIONING.md`](./POSITIONING.md)

> A local-first delivery tracker for India.

**Support line**

> Your delivery history stays on your phone. Not in our database.

**Not competing on:** 3000 carriers · global catalog · enterprise logistics · feature checkbox races · cloud-first history.

**Competing on (architecture moat):** Local-first history · India-first courier UX · Android-first craft · lightweight (no account wall).

**Strategy line**

> Pracely isn’t trying to track more couriers than everyone else. It’s building the most trusted, local-first delivery experience for Indian Android users.

### Claim discipline (never overclaim)

| Prefer | Avoid |
|--------|--------|
| Local-first delivery tracker | Privacy-first companion (as sole headline) |
| A local-first delivery tracker for India | India’s first / the only / category “the …” |
| Delivery history stays on your phone | Deliveries never leave your phone |
| No account required | Never login / never will |
| Ad-free experience (today) | No ads forever |
| No central database of users' delivery history | No servers / zero egress |
| Local history with no cloud storage of shipments | Unlimited tracking forever |
| 100% history local by default | Carrier-count vanity metrics |
| Not publicly documented | Likely / assume / typical servers |
| Supported carriers (list them) | “5 registered” / vanity counts |

---

## How to Use This Doc

- Product decisions → **Positioning** + **Differentiation rows** first  
- Courier vanity claims → **Supported carriers** honesty  
- Privacy marketing → only promise what `PRIVACY.md` can defend  

---

## Differentiation rows (killer table)

These are the comparisons that communicate the philosophy in seconds:

| | **Pracely** | Typical web / freemium trackers |
|--|-------------|-------------------------------|
| **Who owns your delivery history?** | **You** (on-device) | Usually the service |
| **Data ownership** | User owns shipment history | Stored with provider |
| **Works offline** | Prior history available on device | Usually needs the web |
| **Privacy-friendly notifications** | Tracking number can be redacted | Rarely configurable |
| **Account** | No account required | Often login / freemium wall |
| **Ads (today)** | Ad-free experience | Ads or upsell common |

---

## Snapshot vs named alternatives

Honest matrix for marketing and internal decisions. Competitor cells use only public positioning or **Not publicly documented** — no speculation.

| | **Pracely** | TrackParcel.in | Shiprocket Tracking | 17track.net | AfterShip | ParcelsApp | Track24.net | Trackon |
|--|-------------|----------------|---------------------|-------------|-----------|------------|-------------|---------|
| **Product** | Native Android app | Web tracker | Web (Shiprocket network) | Web / apps, global | B2B + consumer portal | Multi-parcel tracker | Web tracker | Single-courier site |
| **Best for** | Everyday delivery tracking for Indian Android users | Indian domestic web tracking without an account | Parcels booked via Shiprocket | Cross-border / AliExpress-style tracking | Merchants / branded pages | Heavy multi-parcel (esp. intl) | Free global postal-style checks | Trackon shipments only |
| **India-first** | Yes | Yes | Seller logistics (India-heavy) | No (global) | No (merchant platform) | No | Weak India focus | One India carrier |
| **Account** | No account required | No login (public claim) | No login (public claim) | Login required | Guest capped; login for more | Freemium; signup common | No login (public claim) | No login |
| **Pricing posture** | Free core; local history with no cloud shipment store | Free (verify ads/monetization on site) | Free for those shipments | Freemium; free credits capped | Freemium; guest ≈3 shipments | Freemium; free tier capped | Free | Free |
| **Ads (today)** | Ad-free experience | Not publicly documented as ad-free | Platform tool | Freemium friction | Seller product | Freemium | Utility site | Courier site |
| **Shipment history** | On device (Room); no central DB of users' delivery history | Web-based / session experience | Provider platform | Cloud account history | Cloud | Cloud norms | Web-based | N/A |
| **Works offline** | Yes — prior history on phone | Needs web | Needs web | Needs account/cloud | Needs web/account | Needs app/cloud | Needs web | Needs web |
| **Who owns history?** | **You** | Service / browser session | Shiprocket / seller stack | 17track account | AfterShip | ParcelsApp | Service | N/A |
| **Supported carriers** | Delhivery, Blue Dart, Ekart in-app; DTDC, Xpressbees, Shadowfax & India Post web fallback | ~15 India carriers (their list) | ~42 — **only if via Shiprocket** | Major India + 3000+ global | Major India + 1300+ | Several India + intl | Broad global; India set thinner | Trackon only |
| **Android experience** | Material 3 · rich notifications · share-to-track · clipboard assist on Add · offline history | Browser | Browser | Mixed | Portal / secondary | App varies | Dated web UI | Browser |
| **Notable extras** | Delivery timeline · on-device Insights · redacted lock-screen notifs · export / delete | Multi-carrier web | Seller logistics graph | Intl depth | Branded tracking pages | Multi-parcel workflows | Broad postal coverage | Official Trackon status |
| **Main limitation** | Smaller carrier set than web giants | Not a local-first Android companion | Useless outside Shiprocket | Login + quotas | Not buyer-first | Free-tier caps | Weaker India polish | One carrier only |

---

## One-line vs each

| vs | Pracely difference (defensible) |
|----|----------------------------------|
| **TrackParcel** | Same “India + no account” space — Pracely is an **Android companion** with **on-device history**, not a web multi-carrier page |
| **Shiprocket** | Tracks **your** AWB across supported couriers — not only parcels on one booking platform |
| **17track / AfterShip / ParcelsApp** | **No account required** for core use; no monthly credit wall for local history |
| **Track24** | India-first product craft + privacy architecture, not a generic global postal site |
| **Trackon** | Multi-courier personal home, not a single courier’s website |

---

## Supported carriers (say it this way)

**Current support**

- Delhivery, Ekart, Blue Dart, Xpressbees, Shadowfax, Valmo, Gati, Allcargo, Shree Maruti — in-app  
- DTDC — in-app via thin proxy when configured; otherwise web fallback  
- Trackon, India Post, ST Courier — web fallback  

Do **not** market vanity carrier counts. Quality of in-app adapters beats list length.

---

## Named competitor notes (detail)

### TrackParcel.in
- **Strengths:** India domestic set; free; no login (their claim); practical AWB tool.  
- **Gaps vs Pracely:** Web session product, not local-first Android companion; privacy architecture not positioned as on-device SSOT.  
- **Do not claim:** “Their servers store all history” unless they document it → say **web-based / session experience**.

### Shiprocket Tracking
- **Strengths:** Wide India network **inside Shiprocket**.  
- **Hard limit:** Only Shiprocket-routed parcels — wrong tool for arbitrary marketplace AWBs.

### 17track.net
- **Strengths:** Global catalog; cross-border.  
- **Gaps:** Login + free credit quotas; not India companion-first.

### AfterShip
- **Strengths:** Merchant / B2B tracking infrastructure.  
- **Gaps:** Consumer India home-screen companion is not the core product; guest caps.

### ParcelsApp
- **Strengths:** Multi-parcel workflows; some India carriers.  
- **Gaps:** Freemium caps; global product DNA.

### Track24.net
- **Strengths:** Free, no login (claim); broad carrier count.  
- **Gaps:** Weaker India focus / polish; not privacy-local Android.

### Trackon Courier
- Single-carrier official tracking — not a multi-courier category competitor.

---

## Strategic takeaways

1. **Do not win on catalog size** against 17track / AfterShip / TrackParcel’s longer lists.  
2. **Win on ownership + offline + Android craft + India everyday UX.**  
3. Soften forever-claims: account, ads, and polling limits can evolve — market **today’s** guarantees.  
4. Keep ship-gate courier **quality** above marketing count.  
5. Share-to-track ships; widget remains a habit gap vs some global apps.

---

## Update Log

| Date | Change |
|------|--------|
| 2026-07-22 | Decision matrix + internal “first-party Android” north star; positioning locked — execute |
| 2026-07-22 | Defensible comparison language; killer ownership/offline/notif rows; named web trackers matrix |
| 2026-07-22 | Capability note: Share target, Order Inbox, Insights, 3 DIRECT + 2 web fallback |
| 2026-07-21 | Initial competitor contract from foundation lock |

*When updating: date the change, cite store listing or site, avoid rumor. Prefer “Not publicly documented” over “likely.”*

---

## Document Control

| Field | Value |
|-------|--------|
| **Status** | Living |
| **Related** | `PRODUCT.md`, `VISION.md`, `PRIVACY.md`, `ROADMAP.md`, `docs/play/STORE_LISTING.md` |
