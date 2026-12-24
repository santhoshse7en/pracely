# Play Console paste pack (v1.0.6)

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

**Descriptions, release notes and graphics:** copy from [`STORE_LISTING.md`](./STORE_LISTING.md).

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
| Feature graphic | 1024×500 | `docs/play/store/feature_graphic.png` |
| Phone screenshots | 6 | `docs/play/store/01_home.png` to `06_privacy.png` |

## 6. Release binary

1. Signing key: `~/Desktop/sdk/pracely-secrets/` (never commit)  
2. Local config: `keystore.properties` (gitignored)  
3. Build: `./gradlew :app:bundleRelease`  
4. Upload: `app/build/outputs/bundle/release/app-release.aab` → **Internal testing** first  

## 7. After Internal testing

Device QA: [`DEVICE_QA.md`](./DEVICE_QA.md) → Closed testing → Production.
