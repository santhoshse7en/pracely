# PRODUCT_PRINCIPLES.md

# Pracely — Product Principles (v1 immutable)

**Discipline over ideation.**  
Positioning, architecture, and ship criteria are locked. This file is the everyday filter for PRs and feature proposals.

Related: [`POSITIONING.md`](./POSITIONING.md) · [`VISION.md`](./VISION.md) · [`docs/play/SHIP_CRITERIA.md`](./docs/play/SHIP_CRITERIA.md) · [`QUALITY.md`](./QUALITY.md)

---

## The three non-negotiables

### 1. Reliability > Coverage

Never merge a new courier if it risks degrading the experience for existing ones.

Prefer:

- Delhivery ⭐⭐⭐⭐⭐  
- Blue Dart ⭐⭐⭐⭐⭐  
- Ekart ⭐⭐⭐⭐⭐  

Over fifteen couriers with inconsistent mappings, stale statuses, and broken notifications.

**Reputation is earned on the first shipment the user adds** — not on the length of the carrier list.

### 2. Native > Clever

If Android provides a native pattern, use it.

Examples: Material 3 · Predictive Back · Dynamic Color · system Sharesheet · Document / Photo Picker · WorkManager · Notification Channels · edge-to-edge.

Users rarely notice native patterns consciously — they immediately notice when an app feels “off.”

### 3. Explainable > Magical

Privacy is central; the UI must be transparent.

Examples of trust cues:

- “Last refreshed 2 minutes ago”  
- “Next refresh in ~15 minutes”  
- “Tracking directly with Blue Dart”  
- “History stored only on this device”  

Small, honest cues — no friction, no theater.

---

## Seven principles (point here in reviews)

```text
1. Reliability over coverage.
2. Native over custom.
3. Local-first over cloud-first.
4. Simplicity over configuration.
5. Transparency over magic.
6. Performance is a feature.
7. Privacy is the default.
```

When a feature is proposed, map it to a principle — or reject it.

---

## What we compete on

Not feature-box count. Everyday qualities:

| Quality | User feels |
|---------|------------|
| Trust | History on my phone; no account wall |
| Reliability | Refresh just works |
| Speed | Fast, light, calm |
| Simplicity | Few decisions, clear defaults |
| Native polish | Feels like it belongs on a Pixel |

Harder to market as bullets. Harder for cloud-first competitors to copy — these are **many consistent decisions**, not one feature.

---

## Success (six months after launch)

If someone says:

> “It’s the Android app I use to track all my deliveries. It just works, doesn’t ask me to sign in, and keeps everything on my phone.”

…that beats the longest carrier list.

---

## Do not reopen

Do **not** change for v1:

- Vision (`VISION.md`)  
- Positioning (`POSITIONING.md`)  
- Ship criteria (`docs/play/SHIP_CRITERIA.md`)  

**Focus entirely on execution** and validating that real users perceive Pracely as:

> **A local-first delivery tracker for India.**

---

## Document Control

| Field | Value |
|-------|--------|
| **Status** | Immutable for v1 |
| **Amendments** | Explicit human approval only; never silent drift |
