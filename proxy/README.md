# Pracely thin proxy

Stateless Node server for `PROXY_REQUIRED` couriers.

**Privacy rules:** no shipment history DB · no user IDs · **merchant tokens never leave the server** · AWB in → normalized timeline JSON out.

## Architecture

```text
App ── AWB only ──► Pracely Proxy
                       │
                       ├─ TokenManager (memory cache)
                       │    ├─ valid → reuse
                       │    └─ missing/expired/401 → authenticate → cache → retry once
                       │
                       └─ DTDC merchant track API
                              → normalize → JSON back to app
```

The app never sees `x-access-token`. No `/token` endpoint. No client cache of merchant secrets.

## Setup

```bash
cd proxy
cp .env.example .env
# set DTDC_USERNAME + DTDC_PASSWORD (preferred)

npm install
npm run dev          # http://127.0.0.1:8787
npm test
```

| Env var | Required | Notes |
|---------|----------|-------|
| `DTDC_USERNAME` + `DTDC_PASSWORD` | Prefer | Proxy mints short-lived tokens via `/api/dtdc/authenticate` |
| `DTDC_API_KEY` | Optional | Some accounts need `api-key` on track |
| `DTDC_X_ACCESS_TOKEN` | Fallback | Static merchant token if auth credentials unavailable (still server-only) |

### Point the Android app at it

**Emulator:**

```properties
# local.properties
pracely.proxy.baseUrl=http://10.0.2.2:8787
```

Or `adb reverse tcp:8787 tcp:8787` + `http://127.0.0.1:8787`.

## Contract

**Success (HTTP 200)** — normalized timeline (`status` = `CanonicalStatus` name).  
**Failure** — `{ "ok": false, "error": "…", "message": "…" }`.

See fixtures under `fixtures/` and Android mapper tests under `courier/.../dtdc/`.
