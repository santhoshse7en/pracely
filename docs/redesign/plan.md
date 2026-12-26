# Pracely redesign

Working plan for branch `feature/redesign`. Checked against the code at `de8f3fe`.

## Why the app exists

People in India who shop online get packages from many couriers. Each courier has its own website, its own message format and its own words for the same event. Pracely puts those packages in one list, on the phone, with no account.

**Who it is for:** someone waiting for one to five packages, who opens the app for a few seconds.

**The jobs it must do well, in order:**

1. **When does it arrive, and is anything wrong?** Answered on opening, without a tap.
2. **Follow this package.** From a copied number, link or message to a tracked package.
3. **Where has it been, and what happens next?** One readable story in place of courier jargon.
4. **Tell me when it matters.** Notifications for milestones only.
5. **Keep it mine.** History stays on the phone. It can be exported, imported and deleted.

What the code adds to that: nine couriers are tracked in the app and four open their website, so "open the courier's site" is a main path, not an error. Couriers often send no arrival date, so "no date" is a normal state. Locations are scans, never live positions.

## What was wrong

- Home never showed an arrival date unless it was already late. Job 1 needed one tap per package.
- Every package had the same card, whether it was arriving today or had a failed delivery.
- Home showed the same packages twice: as cards, then as "Recent activity".
- Detail gave the current location five times (status, route chips, "Your package is in", "Latest facility", timeline). The real scans, with times, were collapsed at the bottom.
- Adding a copied package took two confirmations, and its name was hidden under "Advanced".
- Insights was mostly counts (airports, hubs) that answer no question.
- Nothing used the width of a tablet or an unfolded phone.

## Every feature, judged

| Feature | Verdict | Why |
|---|---|---|
| Home list of active packages | **Replace** | Becomes an arrivals board, grouped by when a package arrives |
| "Deliveries" header, "Last seen", travel progress | **Merge** | The first package on the board says all of it |
| Recent activity | **Remove** | Repeated the list above it |
| Active / Completed / Favorites / Archive chips | **Move** | Home is only what is coming. The rest is in All packages |
| Category chips | **Move** | A filter for history, not for arrivals |
| Search | **Merge** | Search and filters become one screen, All packages |
| Recent searches, popular couriers | **Remove / keep** | Recent searches lived only until the app closed. Courier shortcuts stay |
| Floating "Track package" button and clipboard banner | **Merge** | One dock at the bottom. It becomes a one-tap offer when a number was copied |
| Swipe, long-press and screen-reader actions, Undo | **Keep** | Fast, and already accessible. A full swipe left now archives, where it used to delete |
| Pull to refresh | **Improve** | Also a visible button, for people who can't pull |
| Wobbling cards during a refresh | **Remove** | Decoration that moved text while it was being read |
| Add screen | **Improve** | Field first, name visible, courier choices inline |
| Share target, Quick Settings tile, app links | **Keep** | The fastest ways in |
| Detail hero, route chips, "Your package is in", journey summary, timeline, scan history | **Merge** | One board and one line: places, with their scans under them |
| Replay on the timeline | **Remove** | 15 seconds to repeat what is on screen. The map keeps its replay |
| Map | **Keep** | One tap away, with its "scans, not live GPS" note |
| Return reason, redirect hand-off, website couriers, refresh errors | **Keep** | Real situations, restyled as one kind of notice |
| Note, per-package notifications, mark as delivered, rename, change courier, report a problem | **Keep** | Each serves jobs 3 to 5 |
| Insights | **Replace** | "Delivery times": how long each courier takes for you |
| Typical time on a package with no date | **Add** | Uses the user's own history to answer job 1 when the courier won't |
| Settings | **Improve** | Plain rows, fewer boxes, the same options |
| Privacy card, privacy sheet, privacy dialog, privacy footers | **Merge** | One place, in Settings, plus one line where a number is entered |
| About | **Improve** | Shorter; same links |
| Two panes on wide screens | **Add** | Board on the left, package on the right |
| Backup, import, auto-delete, delete all | **Keep** | Job 5. The file format and behaviour don't change |

Not touched: couriers, refresh rules, notifications, database, preferences, backup format, brand assets.

## How it works now

- **Home: arrivals.** Sections in order: Out for delivery, Needs attention, Today, Tomorrow, Later, No date yet, Going back. The first package is the board. The others are ruled rows with the courier's mark on the left and the date, when there is one, on the right. After them, up to three packages that arrived in the last week, then one row each for All packages and Delivery times.
- **The dock.** Always at the bottom: "Track package". After copying a number it reads "Found Delhivery tracking number" with **Track it**, which saves and opens the package in one tap when the courier is certain. Otherwise it opens Add with the number filled in. On a phone held sideways the button moves to the top bar, so the list keeps the height.
- **Package.** The board says when. Below it is any notice that needs action. Then one line: what comes next, where it is now, where it has been, each place with its scans and times. Then the map, the number, the courier, and your note and alert. "Mark as delivered" is offered when the courier says it is out for delivery, or can't say it has arrived.
- **All packages.** Search on top; All, Finished, Favorites, Archived below.
- **Delivery times.** One scale, one bar per courier.
- **Wide screens (840 dp and up).** Board and package side by side. Other screens keep a readable width.

## Visual direction: the arrivals board

A station arrivals board answers "when, and where from?" at a glance, for anyone, from a distance. That is this app's first job, so the board is the design and not a theme on top of it.

- **Time leads.** The date is the largest thing on the screen, and in a list it always sits at the right edge.
- **One board.** A solid deep-teal panel marks the package that matters most. There is one per screen, so it always means the same thing.
- **Rules, not cards.** Everything else sits on a plain field, separated by hairlines and space. Boxes are for things that need action.
- **One line.** The route is drawn like a transit line: solid behind, hollow ahead, one filled stop for now.
- **Colour is status.** Teal is the brand and the action. Orange, green and red only ever mean a status, and never without words.
- **Two voices.** Quicksand, from the logo, for dates, places and names. The phone's own font for facts, with figures that line up.
- **Motion explains.** One small set of springs (`PracelyMotion`), and only for a change of place or state. No loops. "Remove animations" is respected.

Avoided on purpose: gradients, glass, glows, tile grids, illustration as filler.

No new font: Quicksand is already in the app and belongs to the logo.

## Order of work

1. Tokens and shared components in `core/ui`; arrival grouping in `domain`, with tests.
2. Home, Add, Package.
3. All packages, Delivery times, Settings, About, map sheet, dialogs, empty, loading and error states.
4. Two panes.
5. Every journey at 360, 411, 600 and 840+ dp, in light, dark and 200% text.
6. Full check, release build, comparison with the old version (below).

## Compared with the old version

Both versions were run on the same emulator with the same made-up packages.

| Job | Before | Now |
|---|---|---|
| See when a package arrives | Open the package: 1 tap each. Home showed a date only when it was late | On Home: no taps |
| See which package has a problem | Read every card | "Needs attention" is its own section, above the dates |
| Track a number you just copied | 2 taps: the banner, then "Track package" on a filled-in form | 1 tap, "Track it", when the courier is certain. Otherwise the filled-in form |
| Name a package while adding it | Open "Advanced" first | The field is on the screen |
| Find where a package is | The same place given five times, and the scans with their times folded away at the bottom | Once on the board, once on the line, with times beside every place |
| Find an old package | Search, or one of several rows of chips on Home | One screen, from the search icon or "All packages" |
| Know how long a courier takes | Among counts of airports and hubs | The only thing on the screen. It also fills in on packages with no date |
| Full swipe to the left | Deleted the package | Archives it. Delete is one tap after a short swipe. Both can be undone |
| Tablet, unfolded or sideways | A stretched phone screen | Board and package side by side from 840 dp |

**Costs.** Favorites, archived and finished packages are one tap further away than before, because Home now holds only what is coming. Delete takes a short swipe and a tap, a long press, or the package's menu.

## Not proven yet

- Live courier updates and map streets: the network used for this work blocks both.
- TalkBack was checked through the labels it reads, not by ear.
- A real phone. Everything ran on an emulator.
