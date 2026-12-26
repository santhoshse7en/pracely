# Changelog

What changed for people using Pracely. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [2.0.0] - 2026-12-26

### Added

- Home shows when each package arrives without opening it: out for delivery, needs attention, today, tomorrow, later. The next arrival is on a board at the top
- A package with no arrival date shows how long that courier usually takes to reach you, once you have enough finished deliveries
- On tablets and unfolded phones, Home and a package sit side by side
- "Notify me" on a package opens the right system page when Android is blocking notifications
- Undo after marking a package delivered or archiving it from Home, and "Not delivered yet" on the package screen
- Change courier, which keeps the package's name, notes and favorite
- Settings shows when Android is blocking notifications and links to the right system page
- Notes on a package, which search also finds
- A notification switch for each package
- Choose which delivery updates you get, such as only "Out for delivery" and "Delivered"
- Home offers to track a number or delivery message you just copied, with one tap when Pracely is certain of the courier
- A "Track package" tile for Quick Settings
- "Share timeline" shares every scan with its date and time
- Packages in a list offer their swipe actions, such as archive and delete, in the TalkBack actions menu
- "Report a problem" on the package screen opens an email you can read first, without your tracking number
- An occasional Google Play rating card after tracked deliveries
- Trackon packages are tracked inside the app
- Paste a Zopoxo tracking link and Pracely picks the courier carrying the parcel, such as Blue Dart. When the number doesn't show which courier it is, Pracely tracks it through Zopoxo
- Paste a delivery message, such as one about a Myntra order, and the package shows the arrival it promises, like "Today, by 11 PM", until the courier has news. Paste a newer message to move the date
- Myntra numbers starting with MYEP or MYSP are recognized as Ekart as you type them

### Changed

- A new design for every screen, based on a station arrivals board: dates lead, one panel marks what matters most, and everything else is plain rows
- A package shows its journey as one line, with each place's scans and times beside it, instead of repeating the current place in several cards
- Favorites, finished and archived packages moved from Home to "All packages", which also has search
- Every package in a list shows its courier's icon, with the date on the right
- "Insights" is now "Delivery times": how long each courier takes, without the counts of airports and hubs
- Swiping a package all the way to the left archives it instead of deleting it. Delete is still offered, with Undo
- You can name a package while adding it without opening "Advanced"
- Settings has plainer rows, and one page explains what stays on the phone, what couriers receive and what the map service receives
- Xpressbees packages open on the Xpressbees website instead of updating in the app, because their site blocks automated lookups. Saved packages keep their timeline
- A new package says where to track it, such as "Track on Xpressbees's website", or that it is waiting for the courier's first update, instead of "No status yet". The website opens over Pracely
- When Ekart can't find a number, the package page suggests checking the app you ordered from instead of opening Ekart's website, which can come up blank
- Pracely asks which courier it is when a tracking number could belong to several, instead of assuming one
- Arrival dates come only from the courier or a delivery message you add. Estimated percentages, times and return dates are gone
- A refresh reports how many packages updated, failed or were skipped, and shows how old a status is after a failure
- The last scanned place is labeled "Last seen" instead of "Next stop"
- New line icons, a full teal palette, more even spacing and smoother screen transitions
- Tracking numbers are always shown, saved and sent in capital letters, however you type or paste them
- Wallpaper colors are off by default. You can turn them on in Settings
- New logo: one flat shape that is a P, a map pin and a parcel, the same in the app icon, launch screen, notifications and app, with the name in matching rounded lettering
- Titles, headings and big numbers use Quicksand, a rounded font that matches the logo. It is built into the app
- About shows the Pracely logo on a delivery route, with the tagline "Track simply. Stay private."

### Fixed

- Ekart lookups work again, after Ekart moved its tracking service
- When a courier doesn't know a number, the package screen says so instead of blaming the connection
- Blue Dart's "Prohibited area" scan reads as a failed delivery, with the reason in plain words
- TalkBack no longer goes silent on the package screen or repeats packages on Home
- Labels, icons and package names on Home fit at large text sizes, and weak text has more contrast
- Backups are checked after saving, and rotating the phone during an export no longer leaves an empty file
- Opening the app no longer flashes the wrong theme when yours differs from the phone's
- Decorative looping animations are gone
- A double Back no longer ends on a blank screen
- Search shows how many packages it found in total, not only the ones loaded so far
- "Arriving today" moves on at midnight while the app stays open
- About lists every supported courier and the right open-source licenses
- The clock and battery stay readable on the full-screen map
- The journey map credits OpenFreeMap and OpenMapTiles as well as OpenStreetMap
- The journey map says when it couldn't load and offers to try again, instead of staying blank
- "Contact" no longer crashes the app on phones without an email app
- "Hide lock screen details" works on phones set to show all notification content. There, updates wait until you unlock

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
[2.0.0]: https://github.com/santhoshse7en/pracely/releases/tag/v2.0.0
[1.0.6]: https://github.com/santhoshse7en/pracely/commit/76a3cae
