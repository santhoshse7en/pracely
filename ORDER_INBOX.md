# ORDER_INBOX.md — Smart shipment detection (Order Inbox)

> **Pracely is not a "tracking number app." It is an Order Inbox.**
> The promise: *share or paste once — never retype another AWB.*

**Marketing name (Play / store / UI):** **Smart shipment detection (on-device)** — never “SMS intelligence.”  
That phrase implies inbox scanning / `READ_SMS`. We only process text the user **explicitly** pastes or shares.

This document locks the Order Inbox direction: what shipped in the first slice,
the full pipeline design, and the phased path to automatic delivery discovery —
all without compromising the privacy contract in `PRIVACY.md`.

**Positioning in one sentence:** *Pracely automatically recognizes where your
package came from, but always tracks it directly through the courier — no
accounts, no merchant logins, no cloud history.*

**Privacy line for Share/paste:**

> No SMS permission required. Pracely only processes text that you explicitly paste or share. Your inbox is never scanned.
---

## 0. The architecture rule: courier is the source of truth

Pracely is a **Courier Intelligence Platform with merchant enrichment** — not a
merchant ecosystem. The dependency direction is fixed:

```text
Tracking
   │
Courier          ← the only data source; authoritative for status & timeline
   │
Merchant enrichment   ← on-device decoration: name, emoji, category, brand color
   │
Beautiful UI
```

What this rules out, permanently:

- **No merchant integrations.** We never call AJIO/Myntra/Nykaa/Amazon APIs or
  scrape order pages. Merchant sites require logins, cookies, and unstable
  endpoints — all of which break the privacy contract and the maintenance
  budget. `Merchant` in code is a static catalog entry, never a client.
- **Merchant data never influences tracking data.** It can suggest a courier
  for an ambiguous AWB (tie-break only), label a card, or tint an avatar. It
  can never add, remove, or reinterpret timeline events.
- **Courier quality over merchant count.** We integrate couriers that track
  without login; merchant coverage grows only as catalog entries.

Merchant intelligence exists to make tracking *nicer*, not to replace the
courier as the authority. If a feature requires a merchant account or a
merchant API, the feature is out of scope.

---

## 1. The shift

| Tracking app (before) | Order Inbox (now) |
| --- | --- |
| "Add Tracking Number" | Paste anything — SMS, URL, order text — and it just works |
| AWB `195042583128342` on a card | 💄 **Nykaa** · Vitamin C Serum · Out for Delivery |
| Courier-centric grouping | Shopping categories: Beauty, Fashion, Groceries… |
| "Shipment Updated" notification | "💄 Nykaa · Out for Delivery" |
| User does the parsing | The extraction engine does the parsing |

TrackParcel and 17TRACK help *after* you have a tracking number.
Pracely helps *before you even think about tracking*.

---

## 2. The extraction pipeline (shipped)

Every input source funnels through one engine — `ShipmentExtractor` in `:domain`:

```text
Clipboard ─┐
Shared SMS ─┤                                   ┌─ Merchant (registry keyword match)
Courier URL ─┼──► ShipmentExtractor ──► evidence ┼─ Courier (registry detection)
Manual paste ┘        (pure Kotlin,              ├─ Tracking number (URL > label > token)
                       fully on-device)          ├─ Order ID
                                                 └─ Status hint ("out for delivery…")
                              │
                              ▼
                     ShipmentCandidate
                              │
                              ▼
              Add screen (user confirms) ──► Room ──► Home / Detail / Notifications
```

Design rules:

- **Evidence order is fixed**: a courier URL beats a labeled "AWB:", which beats
  a bare token scored by courier-detection heuristics. Strongest wins.
- **The user always confirms.** Extraction pre-fills the Add screen; it never
  silently writes to the database.
- **Everything is on-device.** The engine is pure Kotlin with zero I/O. Pasted
  or shared text is never transmitted, logged, or persisted beyond the fields
  the user chooses to save.

### What each input does today

| Input | Behavior |
| --- | --- |
| Bare AWB pasted | Courier detected, no dropdown needed |
| Courier tracking URL | AWB extracted from path/query, courier locked to HIGH confidence |
| Whole SMS pasted or shared | Merchant + order ID + AWB + courier + status hint extracted |
| "Share to Pracely" from Messages | Opens Add screen fully pre-filled (ACTION_SEND text/plain) |
| Clipboard on Add screen | Visible "Paste…" chip — never silent autofill (privacy contract) |

---

## 3. Merchant intelligence (shipped)

**Merchant-first visually, courier-first architecturally.** People remember
"my Nykaa order", not who carries it — so the UI leads with the merchant. But
the merchant is presentation only (see §0); every status and timeline event
comes from the courier.

The layer has two parts, split so growth never touches logic:

- **`MerchantCatalog`** — India's shopping ecosystem as pure data. ~53 merchants
  across Beauty (Nykaa, Purplle, Tira, Maccaron, Kindlife, Smytten, The Derma Co,
  Minimalist, Foxtale, Dot & Key, Plum, Mamaearth, MCaffeine), Fashion (Myntra,
  AJIO, Nykaa Fashion, Zara, H&M, Lifestyle, Westside, Tata CLiQ, Libas, Biba,
  Bewakoof, Snitch), Electronics (Croma, Reliance Digital, Apple, Samsung, boAt,
  Noise, OnePlus, Xiaomi), Grocery (Blinkit, Zepto, BigBasket, Instamart,
  Flipkart Minutes), Pharmacy (1mg, Apollo, PharmEasy, NetMeds), Food (Swiggy,
  Zomato), Furniture (IKEA, Pepperfry, Urban Ladder), Baby (FirstCry), Books
  (Crossword), and marketplaces (Amazon, Flipkart, Meesho).
  Each entry carries: display name, emoji identity, **shopping category**,
  lowercase **aliases**, **brand color**, **website**, and **typical couriers**.
  Adding a merchant = adding one definition. Parsing logic never changes.
- **`MerchantRegistry`** — word-bounded, longest-first keyword matching
  ("Nykaa Fashion" ≠ "Nykaa"; "shatira" never matches Tira; generic words like
  "noise"/"plum"/"lifestyle" only match via branded aliases).

**Typical-courier tie-break:** when a tracking number is ambiguous across
carriers (detection below HIGH), the extractor prefers a courier the merchant
actually ships with — e.g. a 10-digit AWB in a The Derma Co SMS resolves to
Blue Dart. A HIGH-confidence detection is never overridden.

Merchant identity flows through the whole app:

- **Home card**: brand-tinted merchant avatar, merchant label, "Nykaa order" as
  the default title; footer reads "💄 Beauty" left and "Today • Delhivery" right —
  the tracking number lives on the detail screen only.
- **Home browsing**: shopping-category chips with live counts ("💄 Beauty (4)"),
  shown only for categories the user actually has and only once deliveries span
  two or more categories — below that the row is visual noise and stays hidden.
  The search field matches merchant, product title, category, courier, order ID,
  and tracking number ("nykaa" → all Nykaa orders; "beauty" → all beauty
  deliveries).
- **Detail hero**: brand-tinted avatar, merchant name above the title, order ID
  in the meta line.
- **Notifications**: "💄 Nykaa · Out for Delivery" — with the lock-screen
  redacted face still showing only "Package update" (no merchant, no courier).

Data model: `shipments` gained nullable `merchant_id` and `order_id` columns
(Room schema v2, migration `MIGRATION_1_2`). Schema is now **v5** (successor AWB,
archive, `last_known_location` — see `DATA_MODEL.md`). Category, brand color, website,
and typical couriers are derived from the catalog, never stored — one source
of truth, updatable in an app release without migrations.

---

## 4. Policy-safe ladder (Share / paste — not SMS read)

Google Play restricts `READ_SMS`/`RECEIVE_SMS` to default-SMS-handler apps and a
short list of exempt use cases. A parcel tracker does not qualify. We therefore
climb this ladder instead — each rung is opt-in, on-device, and reversible:

1. **Share integration (shipped).** Messages → Share → Pracely needs zero permissions
   and works on every Android version. This is the front door.
2. **Clipboard suggestion (shipped).** Copied tracking numbers or delivery message
   bodies surface as a tappable paste chip on the Add screen.
3. **Notification listener (planned, V2).** `NotificationListenerService` with
   explicit consent can read courier/merchant app notifications on-device. This
   is Play-policy-compatible and catches deliveries the user never copies.
4. **Broad SMS scanning: not planned.** Unless Play policy changes or Pracely
   qualifies for an exemption, we will not request `READ_SMS`. Do not market
   this feature as “SMS intelligence.”

Privacy commitments for every rung (mirrors `PRIVACY.md`):

- Explicitly opt-in, one tap to disable.
- Parsing happens entirely on-device; source text is never uploaded or logged.
- Only the extracted fields the user confirms are persisted.
- The Privacy Center in Settings explains exactly what is read and kept.

---

## 5. Roadmap

**Shipped**

- [x] `ShipmentExtractor` — universal extraction engine with tests
- [x] `MerchantCatalog` + `MerchantRegistry` — ~53 merchants, 10 shopping
      categories, aliases, brand colors, websites, typical couriers
- [x] Typical-courier tie-break for ambiguous tracking numbers
- [x] Universal input on Add screen (SMS/URL/AWB in one field)
- [x] Share-sheet target ("Share SMS to Pracely")
- [x] Clipboard paste chip accepts full messages
- [x] Merchant identity on Home cards, Detail hero, notifications
- [x] Merchant-first Home: category chips + multi-field search
      (merchant / product / category / courier / order ID / tracking number)
- [x] Brand-color avatar tinting across Home, Add, Detail
- [x] Room v2+ migrations (`merchant_id`, `order_id`; now schema v5)
- [x] `PackageIntelligence` — smart package titles (card, Amazon, Apple, govt docs)
- [x] Journey replay on Detail (`JourneyPanel`) + Open in Maps (external intent)
- [x] **Delivery Insights** — on-device stats, courier breakdown, journey route preview
- [x] Courier brand logos (bundled assets for ship-gate couriers)

**Next (V1.x)**

- [ ] Clipboard suggestion on Home ("Track copied shipment?"), UPI-app style
- [ ] Merchant edit/override on the detail screen
- [ ] Product-name heuristics (quoted item names, "your <product> is…")
- [ ] "Open store" action on detail (merchant website / installed app deep link)
- [ ] Import round-trip for JSON export

**Later (V2+)**

- [ ] Notification listener discovery (opt-in, on-device)
- [ ] In-app map view on detail (optional Timeline/Map toggle — today: external Maps only)
- [ ] Shopping analytics, computed locally (expanded beyond Delivery Insights)
- [ ] Return reminders, warranty notes, invoice attachments (all local)

---

## 6. Contract updates

- `DATA_MODEL.md`: `shipments` v2 columns `merchant_id TEXT NULL`,
  `order_id TEXT NULL`; both are user-owned, refresh never touches them.
- `PRIVACY.md`: pasted/shared text is processed in memory only; the extraction
  engine performs no network calls; share-sheet text is never persisted raw.
- `FEATURE_SPEC.md`: Add flow accepts universal input; extraction preview card
  shows merchant + order ID before saving.
