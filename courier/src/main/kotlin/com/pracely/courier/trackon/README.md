# Trackon

## Status

**Tracked in the app** (`CourierAccess.DIRECT`). **Not yet confirmed with a real
package.**

`GET https://www.trackon.in/courier-tracking?awb={AWB}` returns a page rendered on
the server. It needs no key, session, form token or JavaScript. Checked on
25 December 2026 with made-up numbers.

The older form post (`POST /courier-tracking-Multi`) now answers with an empty
redirect. Don't use it.

## What the page contains

One `data-card` per number, with `data-awb`, `data-status` and `data-due`, and a
`trk-table` whose rows are date, transaction number, location and event, newest
first.

| Part | How we know |
|------|-------------|
| "No tracking information" and "enter a valid AWB" messages | Seen live |
| Card attributes, table columns and their order | Read from Trackon's `/assets/js/track.js` |
| Date format and status wording | **Assumed** |

If the assumptions are wrong the app doesn't guess: an unreadable date is left
out, unfamiliar wording shows as Trackon wrote it with an unknown status, and an
unfamiliar page fails as `Parse`, which leaves the website link.

To confirm it, track a real package, then compare the timeline with the website.
Replace the constructed samples in `courier/src/test/resources/trackon/` with a
real page that has every personal detail and number changed.

## Detect

| Shape | Confidence |
|-------|------------|
| 7–9 digits | HIGH |
| 7–12 alphanumeric | MEDIUM (yields to Blue Dart 10–11 / Delhivery 12+) |

## Website

The same page: `https://www.trackon.in/courier-tracking?awb={AWB}`
