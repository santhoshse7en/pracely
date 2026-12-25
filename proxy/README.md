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

The app never sees `x-access-token`. No `/token` endpoint. No client cache of merchant secrets. No CORS headers, because only the app calls it.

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

| `RATE_LIMIT_PER_CLIENT` | Optional | Requests per minute from one address (default 60) |
| `RATE_LIMIT_TOTAL` | Optional | Requests per minute from everyone (default 600) |
| `TRUSTED_PROXY_HOPS` | Behind a load balancer | How many reverse proxies you run in front (default 0) |

### Run it in Docker

```bash
docker build -t pracely-proxy .
docker run --env-file .env -p 8787:8787 pracely-proxy
```

Put HTTPS in front of it, then set `TRUSTED_PROXY_HOPS` to match. The rate limit is kept in memory, so each running copy counts separately.

### Point the Android app at it

**Emulator:**

```properties
# local.properties
pracely.proxy.baseUrl=http://10.0.2.2:8787
```

Or `adb reverse tcp:8787 tcp:8787` + `http://127.0.0.1:8787`.

## Contract

**Success (HTTP 200)** — normalized timeline (`status` = `CanonicalStatus` name).  
**Failure** — `{ "ok": false, "error": "…", "message": "…" }`. Too many requests get a 429 with `Retry-After`.

See fixtures under `fixtures/` and Android mapper tests under `courier/.../dtdc/`.
