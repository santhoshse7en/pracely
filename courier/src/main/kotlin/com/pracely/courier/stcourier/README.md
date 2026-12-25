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

## Why it isn't tracked in the app yet

Checked on 25 December 2026 with a made-up number:

1. `POST https://stcourier.com/track/doCheck` (`awb_no`) answers
   `{"code":200,"msg":"Track Shipment"}` even when the number doesn't exist, so
   the reply says nothing about the package.
2. `GET /track/shipment` with the same `ci_session` cookie then shows the result.
   For an unknown number that is "Sorry, Invalid AWB Number..!".

The website's own form accepts exactly 11 digits.

What a **successful** result looks like is still unknown, and nothing in the page
describes it. A parser written now would be a guess.

## Next

Save the result page for a real package, change every personal detail and number
in it, add it under `courier/src/test/resources/stcourier/`, then build the
mapper from it and switch this provider to `DIRECT`.
