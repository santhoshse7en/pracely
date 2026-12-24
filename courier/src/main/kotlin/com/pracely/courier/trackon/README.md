# Trackon

## Status

**Website deep link** (`CourierAccess.UNSUPPORTED`) — detect + open
`https://www.trackon.in/courier-tracking?awb=`.

## Why not DIRECT yet

Public tracking is a CSRF form POST (no JSON):

1. `GET /courier-tracking` → `__RequestVerificationToken` + session cookie
2. `POST /courier-tracking-Multi` with
   `awbMultiTrackingId`, `btnMulAwbTrack=Track`, token

Unknown / old AWBs render:

```text
Error ! Request Failed due to reason,
• Not a Trackon AWB No / • Invalid Reference No / • Old Shipment.
```

A live **success** HTML body is still needed to pin the timeline mapper
(Blue Dart–style fixtures). Capture one response, drop it under
`courier/src/test/resources/trackon/`, then flip this provider to `DIRECT`.

## Detect

| Shape | Confidence |
|-------|------------|
| 7–9 digits | HIGH |
| 7–12 alphanumeric | MEDIUM (yields to Blue Dart 10–11 / Delhivery 12+) |

## Website

`https://www.trackon.in/courier-tracking?awb={AWB}`
