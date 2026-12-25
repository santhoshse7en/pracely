# Changelog

What changed for people using Pracely. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added

- Undo after marking a package delivered or archiving it from Home, and "Not delivered yet" on the package screen
- Change courier, which keeps the package's name, notes and favorite
- Settings shows when Android is blocking notifications and links to the right system page
- Both privacy screens say what stays on the phone, what couriers receive and what the map service receives
- Notes on a package, which search also finds
- A notification switch for each package
- Choose which delivery updates you get, such as only "Out for delivery" and "Delivered"
- Home offers to track a tracking number or delivery message you just copied
- A "Track package" tile for Quick Settings
- "Share timeline" shares every scan with its date and time
- Home cards offer their swipe actions, such as archive and delete, in the TalkBack actions menu
- "Report a problem" on the package screen opens an email you can read first, without your tracking number
- An occasional Google Play rating card after tracked deliveries
- Trackon packages are tracked inside the app

### Changed

- Xpressbees packages open on the Xpressbees website instead of updating in the app, because their site blocks automated lookups. Saved packages keep their timeline
- Pracely asks which courier it is when a tracking number could belong to several, instead of assuming one
- Arrival dates come only from the courier. Estimated percentages, times and return dates are gone
- A refresh reports how many packages updated, failed or were skipped, and shows how old a status is after a failure
- The last scanned place is labeled "Last seen" instead of "Next stop"
- New line icons, a full teal palette, more even spacing and smoother screen transitions
- Wallpaper colors are off by default. You can turn them on in Settings
- New logo: one flat shape that is a P, a map pin and a parcel, the same in the app icon, launch screen, notifications and app, with the name in matching rounded lettering
- Titles, headings and big numbers use Quicksand, a rounded font that matches the logo. It is built into the app
- About and the empty Home screen show the Pracely logo on a delivery route, and About shows the tagline "Track simply. Stay private."

### Fixed

- Ekart packages update in the app again, after Ekart moved its tracking service
- TalkBack no longer goes silent on the package screen or repeats Home cards
- Labels, icons and package names on Home fit at large text sizes, and weak text has more contrast
- Backups are checked after saving, and rotating the phone during an export no longer leaves an empty file
- Opening the app no longer flashes the wrong theme when yours differs from the phone's
- Decorative looping animations stay still while TalkBack is on
- A double Back no longer ends on a blank screen
- Search shows how many packages it found in total, not only the ones loaded so far
- "Arriving today" moves on at midnight while the app stays open
- About lists every supported courier and the right open-source licenses
- The clock and battery stay readable on the full-screen map
- The small journey map credits OpenFreeMap and OpenMapTiles as well as OpenStreetMap
- The journey map says when it couldn't load and offers to try again, instead of staying blank
- "Contact" no longer crashes the app on phones without an email app
- Insights no longer shows 100% as the share for every courier

## [1.0.6] - 2026-12-24

### Added

- Undo after deleting a package, which brings back its full timeline

### Changed

- Refreshing several deliveries is faster
- Search also finds delivered and archived packages
- Delivery statuses are easier to read

### Fixed

- A refresh no longer reverts a package you marked as delivered
- Auto-delete keeps favorites and archived packages
- Opening the app no longer cancels a background refresh
- Deleting a package while it refreshes no longer crashes the app
- The journey map title no longer sits under the status bar

### Privacy

- Removed location and Wi-Fi permissions that the app never used
- Clearer wording about what tracking and map requests send

[Unreleased]: https://github.com/santhoshse7en/pracely/commits/develop
[1.0.6]: https://github.com/santhoshse7en/pracely/commit/76a3cae
