# ST Courier

Website-fallback provider for **ST Courier Pvt Ltd** (Tamil Nadu / South India network).

## Tracking

- Consumer page: https://www.stcourier.com/track/shipment  
- Unofficial track probe used by third parties: `POST https://stcourier.com/track/doCheck` (multipart `awb_no`, cookies, then HTML scrape). **Not used in-app** — fragile and undocumented.
- Deep link from Pracely: `https://www.stcourier.com/track/shipment?awb_no={AWB}`

## Detection

| Shape | Confidence | Notes |
|-------|------------|--------|
| `ST` + alnum | HIGH | Prefixed dockets |
| 10–12 digits | MEDIUM | Typical AWB; Blue Dart owns bare **11-digit HIGH** auto-detect |

SMS / share text that names “ST Courier” / “ST Couriers” wins via `ShipmentExtractor` aliases.

## Next

DIRECT mapper only after capturing a live success response as a fixture (cookie + HTML table or JSON). Prefer proxy if ST offers a contractual API later.
