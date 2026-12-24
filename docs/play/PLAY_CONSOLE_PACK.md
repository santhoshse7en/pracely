# Play Console paste pack (v1.0.0)

Use this while creating the Play listing. Privacy pages are live.

## 1. Privacy policy URL

```text
https://santhoshse7en.github.io/pracely-pages/privacy/
```

App website:

```text
https://santhoshse7en.github.io/pracely-pages/
```

## 2. App content → Data safety (summary)

| Question | Answer |
|----------|--------|
| Collects user data? | **Yes** (tracking numbers processed for lookups) |
| Encrypted in transit? | **Yes** (TLS) |
| Users can request deletion? | **Yes** (in-app delete / delete all — local) |
| Sold / used for ads? | **No** |
| Advertising ID? | **No** |
| Location / SMS / contacts / photos? | **No** |

**Declare:** identifiers used for app functionality (tracking number) → purpose **App functionality** → shared with **courier services** to retrieve status (not advertising) → not stored in a Pracely cloud history.

Full worksheet: [`DATA_SAFETY.md`](./DATA_SAFETY.md)

## 3. Main store listing

**App name**

```text
Pracely
```

**Short description**

```text
Local-first delivery tracker for India. History on your phone. No account.
```

**Full description**

```text
Pracely is a local-first delivery tracker for India.

Track every delivery in one Android app. Your delivery history stays on your phone — not in our database. No account required. Ad-free experience.

WHY PRACELY
• Local-first: 100% of your delivery history stored on-device by default
• India-first: built for Indian couriers and shopping habits
• Android-first: Material 3, share-to-track, clipboard assist, offline history
• Lightweight: no account wall, no clutter, no unnecessary cloud

WHAT YOU GET
• One home for active, completed, favorite, and archived packages
• Smart shipment detection: share or paste any delivery message, email, or tracking link — courier, AWB, merchant, and order ID extracted on-device
• No SMS permission. Your inbox is never scanned — only text you explicitly paste or share
• Clear delivery timelines with human-readable scan stories
• Delivery Insights calculated locally on your phone
• Calm notifications with lock-screen redaction
• Export or delete your data anytime

SUPPORTED CARRIERS
• In-app: Delhivery, Ekart, Blue Dart, Xpressbees, Shadowfax, Valmo, Gati, Allcargo, Shree Maruti
• Web fallback: DTDC, India Post, Trackon, ST Courier

Your delivery history stays on your phone. Not in our database.

Contact: santhoshse7en@gmail.com
```

**Category:** Tools (or Productivity)  
**Contact email:** `santhoshse7en@gmail.com`

## 4. Content rating (IARC)

- No user-generated public content  
- No gambling / violence / mature themes  
- Utility / tools app  

## 5. Graphics

| Asset | Size | Where |
|-------|------|-------|
| High-res icon | 512×512 | Export from adaptive launcher / `brand/icon/` |
| Feature graphic | 1024×500 | `docs/play/feature-graphic.png` |
| Phone screenshots | 2–8 | Home, Add, Detail, Insights, Settings |

## 6. Release binary

1. Signing key: `~/Desktop/sdk/pracely-secrets/` (never commit)  
2. Local config: `keystore.properties` (gitignored)  
3. Build: `./gradlew :app:bundleRelease`  
4. Upload: `app/build/outputs/bundle/release/app-release.aab` → **Internal testing** first  

## 7. After Internal testing

Device QA: [`DEVICE_QA.md`](./DEVICE_QA.md) → Closed testing → Production.
