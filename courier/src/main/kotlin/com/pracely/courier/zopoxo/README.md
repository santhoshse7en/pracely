# Zopoxo

## Status

**Tracked in the app** (`CourierAccess.DIRECT`). Checked with one real, delivered
package on 26 December 2026.

Zopoxo isn't a courier. Shops book parcels through it, and a partner courier
carries them. The package we checked was a Blue Dart parcel, and Blue Dart's own
site knew the same number.

## The lookups

These are the calls `https://zopoxo.com/track-order/` and the page it opens make.
None needs a key, session or sign-in.

| # | `GET` | Gives |
|---|-------|-------|
| 1 | `adminapi.zopoxo.com/api/services/app/OpenApis/GetOrderDetails?awbnumber=` | A link that carries the shop's code (`guid`). Empty for an unknown number |
| 2 | `api.zopoxo.com/api/services/app/OpenApis/GetBrandTrackingDetails?tenantid={guid}` | The shop's number (`tenantID`) |
| 3 | `api.zopoxo.com/api/services/app/OpenApis/GetTrackingWithAwbOrOrderName?awbororderID=&tenantID=` | The scans, newest first |

- The link from step 1 is only read for its `guid`. The app never opens it.
- `activityDate` is in UTC. `createAt` is the same on every scan, so it's ignored.
- Zopoxo has other lookups that return what was ordered. Don't call them: tracking
  doesn't need it.

| Part | How we know |
|------|-------------|
| Unknown number, scan fields, dates, Blue Dart wording | Seen live |
| Other partner couriers' wording | **Assumed.** Unfamiliar wording shows as it was written, with an unknown status |
| No scans yet (`result` is `null`) means booked but not moving | **Assumed** |

## Detect

Never from the number, because it has the partner courier's shape.

A Zopoxo link, or a message that names Zopoxo, gives the number. If that number
clearly belongs to a courier, the package is added to that courier, so a Blue Dart
parcel is tracked as Blue Dart. Zopoxo is used only when the number doesn't settle
it, or when it's picked by hand.

## Website

`https://zopoxo.com/track-order/`. The number has to be typed in, because a link
straight to a package only works with the shop's code.
