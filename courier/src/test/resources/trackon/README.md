# Trackon fixtures

`not_found.html` and `invalid_number.html` are trimmed copies of real answers to made-up numbers (December 2026).

`in_transit.html` and `delivered.html` are **not captured**. They are built from the result layout that Trackon's own
`/assets/js/track.js` reads: the `data-status` and `data-due` attributes, and `.trk-table` rows of date, transaction
number, location and event, newest first. The date format and status wording are assumptions. Replace both files with a
redacted real answer when one is available.
