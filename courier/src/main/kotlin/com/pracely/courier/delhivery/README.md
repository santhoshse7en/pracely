# Delhivery E2E — Implementation Notes

## Path

```
Tracking number
 → AddShipmentViewModel
 → ShipmentWriteRepository (Room insert)
 → RefreshCoordinator
 → DelhiveryCourierProvider (OkHttp GET dlv-web-api…/v3/track?wbn=)
 → DelhiveryResponseMapper + DelhiveryStatusMapper
 → Room upsert (shipment + events)
 → Flows → Home / Detail Compose UI
 → NotificationPolicy → NotificationDispatcher (on meaningful status change)
```

## Endpoint

- **DIRECT** public web API: `https://dlv-api.delhivery.com/v3/unified-tracking-new?wbn={awb}`
- **AuthMode:** NONE (no secrets in APK; requires `Origin` + `Referer` headers)
- **Website fallback:** `https://www.delhivery.com/track-v2/package/{wbn}`
- Legacy host `dlv-web-api.delhivery.com` was retired (NXDOMAIN as of 2026)
- Official merchant API (`track.delhivery.com/...&token=`) is **not** used (requires client tokens)

## Fixtures

`courier/src/test/resources/delhivery/`

## Adding the next courier

1. Copy Delhivery package pattern  
2. Status mapper + response mapper + provider  
3. Register in `CourierBindingModule`  
4. Fixtures + unit tests  

No UI changes required beyond courier picker when multi-courier UX expands.
