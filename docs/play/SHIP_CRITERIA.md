# Ship Criteria — Pracely

**Product lead bar:** trust · reliability · polish — **not** feature count.  
The principles are in [`PRODUCT_PRINCIPLES.md`](../../PRODUCT_PRINCIPLES.md). Execution must **earn** that trust.

Operator checklist: [`LAUNCH_CHECKLIST.md`](./LAUNCH_CHECKLIST.md).

---

## North star for the release

> Become the **default Android home for a person’s deliveries** — not the biggest delivery platform.

Primary reliability metric (prefer over courier count):

> **Percentage of shipments successfully refreshed without user intervention.**

If users rarely manual-refresh or troubleshoot, the product feels reliable even with a small carrier set.

---

## 🔒 Trust

| Criterion | Bar |
|-----------|-----|
| Privacy policy | Public HTTPS (`https://santhoshse7en.github.io/pracely-pages/privacy/`) |
| Data Safety | Accurate vs `PRIVACY.md` / [`DATA_SAFETY.md`](./DATA_SAFETY.md) |
| Account | No account required |
| History storage | No central database of users’ delivery history |
| User control | Export + delete local data |
| Permissions | Clear in-app / store explanation for every requested permission |

---

## 📦 Reliability

**Consistency over breadth.** Three excellent integrations beat fifteen unreliable ones.

| Courier | Bar |
|---------|----------------|
| Delhivery | Production quality (in-app) |
| Blue Dart | Production quality (in-app) |
| Ekart | Production quality (in-app) — **not confirmed**: moved to Ekart's new address, needs a check with a real package |
| Shadowfax | Production quality (in-app) |
| Valmo / Gati / Allcargo / Shree Maruti / Zopoxo | Works in the app |
| Trackon | Works in the app — **not confirmed**: needs a check with a real package |
| DTDC / India Post / ST Courier / Xpressbees | Honest website fallback — not claimed as in-app |

For each **in-app** courier:

- [ ] High detection accuracy  
- [ ] Correct status mapping  
- [ ] Stable refresh behavior  
- [ ] Graceful delays / exceptions  
- [ ] Meaningful notifications (no spam)  

---

## Android quality

The app should feel like it belongs on a Pixel (*If Android built a first-party delivery tracker…*).

| Area | Bar |
|------|-----|
| Design | Material 3 throughout |
| System | Predictive Back, Dynamic Color, edge-to-edge |
| Motion | Smooth scrolling (60/120 Hz capable devices) |
| Startup | Fast cold start ([`COLD_START.md`](./COLD_START.md)) |
| Offline | Prior history readable without network |
| A11y | Typography, 48 dp targets, TalkBack smoke |
| Battery | WorkManager; no abusive wakeups |

---

## ⚡ Performance (measure, don’t guess)

Record on a mid-range device before Production:

| Metric | Note |
|--------|------|
| Cold start | See budget in `QUALITY.md` / `COLD_START.md` |
| Warm start | Note p50 |
| Memory | Home with a few shipments |
| AAB size | Track regressions |
| Battery | Periodic refresh impact |
| Network | Requests per refresh cycle |

A “lightweight” product must be **demonstrably** lightweight.

---

## Privacy QA (same rigor as functional tests)

| Step | Pass? |
|------|:-----:|
| Fresh install | [ ] |
| Add shipments | [ ] |
| Airplane mode → history still opens | [ ] |
| Reboot device → data intact | [ ] |
| Clear cache → data intact (DB not in cache) | [ ] |
| Backup / restore → shipment DB **excluded** | [ ] |
| Export / delete all | [ ] |
| Network inspection on refresh → only expected courier/relay traffic | [ ] |
| Notification redaction | [ ] |
| Logcat free of tracking numbers | [ ] |

If privacy is the brand, it gets its own test plan.

---

## Explicitly **not** required

Postpone if they dilute the core experience:

- 50+ courier integrations  
- AI features  
- Social / community  
- Cloud sync by default  
- Merchant accounts  
- Rewards / affiliate programs  
- Overly complex analytics  

See also [`PRODUCT_PRINCIPLES.md`](../../PRODUCT_PRINCIPLES.md).

---

## Ambition

> Become the **default Android home for a person’s deliveries** — not the biggest delivery platform.

The positioning is locked. The architecture is defined. **Earn the trust the messaging promises.**

---

## Promote to Production when

1. Trust row is green (policy live + Data Safety accurate)  
2. Three DIRECT couriers pass real-device reliability  
3. Android quality + privacy QA smoke pass  
4. Performance numbers recorded (even if imperfect — known, not guessed)  
5. [`LAUNCH_CHECKLIST.md`](./LAUNCH_CHECKLIST.md) A–F complete  

Then: Internal → Closed → Production.
