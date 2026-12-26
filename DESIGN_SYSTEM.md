# Pracely design system

The values live in code: [`PracelyTheme.kt`](core/src/main/kotlin/com/pracely/core/ui/theme/PracelyTheme.kt) and [`core/.../ui/component`](core/src/main/kotlin/com/pracely/core/ui/component). This page explains how to use them.

## 1. Principles

1. One job per screen.
2. "When does it arrive?" comes first. Home answers it without a tap, and a package opens with it.
3. Calm: enough to act on, never a control panel.
4. Use Android's own patterns before inventing one.
5. Say plainly what leaves the phone, where it matters.
6. Show local data at once; avoid spinners.

Avoid: banners and promo chips, decorative cards, heavy shadows, emoji as buttons, gradients, glass and glows.

### The arrivals board

The look comes from a station arrivals board, because it answers "when, and from where?" at a glance.

- **Time leads.** Dates are the largest text and sit in the same column on every row.
- **One board per screen.** The deep teal panel (`Board`) marks what matters most. Two would mean nothing.
- **Rules, not cards.** Everything else sits on the plain background, separated by thin lines and space. Only a `Notice`, which needs action, gets a box.
- **One line.** A route is a transit line: solid behind, hollow ahead, one filled stop for now.

The reasons are in [`docs/redesign/plan.md`](docs/redesign/plan.md).

## 2. Colour

- Teal brand palette. Primary is `#0F6E6A` in light and `#4DB6AC` in dark.
- Wallpaper colours (Android 12+) are a setting, **off by default**.
- Status colours are fixed. The wallpaper never changes what green or red means.

Status colours come from `StatusColors`: `created`, `transit`, `outForDelivery`, `delivered`, `delayed`, `failed`, `exception`, `returned`, `unknown` and `archived`. `StatusVisuals.kt` maps each status to its colour; use it rather than picking a colour in a screen.

Always show a status in words as well as colour. `StatusColorContrastTest` fails if a status colour drops below 4.5:1 in either theme.

## 3. Spacing and shape

| `PracelySpacing` | dp |
|---|---|
| `xxs` | 4 |
| `xs` | 8 |
| `sm` | 12 |
| `md` | 16 |
| `lg` | 24 |
| `xl` | 32 |
| `xxl`, `touchTarget` | 48 |
| `screen`, the space at a screen's sides | 20 |
| `leadingColumn`, the date column | 64 |
| `readableWidth`, the widest a single column gets | 640 |
| `twoPaneWidth`, where two panes start | 840 |

Corners, from extra small to extra large: 4, 8, 12, 16, 16 dp.

Screens keep `screen` at the sides and respect the status bar, navigation bar and keyboard.

## 4. Type

Material 3's type scale, in two fonts:

- **Quicksand** for every display, headline and title style: screen titles, card headings and big numbers. Its round letters match the logo. The theme sets it, so there is nothing to add.
- **The phone's own font** for everything else. When a status, scan, place in a list, choice, button or tracking number uses a title style, add `.inPhoneFont()`.

Quicksand ships inside the app and is never downloaded. Its license is in [`brand/fonts`](brand/fonts/Quicksand-OFL.txt).

Use a named style, never a size in `sp`. Text must still fit at the largest system font size: let it wrap or scroll rather than cutting it off.

## 5. Shared components

| Component | Use |
|---|---|
| `Board` | The one deep teal panel for what matters most |
| `RouteLine` | Progress along the journey, as stops on a line |
| `Rows` | `ReadableColumn`, `SectionHeading`, `Rule`, `ActionRow`, `ToggleRow`: everything below the board |
| `Notice` | Something that needs action: a problem, a return, a failed refresh |
| `ChoiceChip` | One choice out of a few |
| `Dock`, `MainButton` | The main action, always at the bottom |
| `PracelyEmptyState` | An empty list, with what to do next |
| `SlowLoading` | Loading that only appears when it takes long enough to notice |
| `StatusVisuals` | Status colour |
| `CourierLogo` | Courier icon, bundled in the app and never downloaded; initials when there is none |

For everything else, use Material 3 directly.

## 6. Screens

| Screen | Rules |
|---|---|
| Home | Only what is coming, grouped by when, and the last few arrivals. The first package is the board. One main button: track |
| All packages | Search, then All, Finished, Favorites and Archived |
| Add | Tracking number first, then the courier and a name. Confirms the courier when unsure |
| Package | When, then anything that needs action, then the journey, then this package's settings. Rare actions go in the overflow menu |
| Delivery times | How long each courier takes. Worked out on the phone |
| Settings | Updates, appearance, your data, about |
| About | Version, couriers, licences and contact |

## 7. Motion

Short and purposeful, and easy to interrupt. Use the springs in `PracelyMotion`: `spatial` for position and size, `spatialSlow` for whole screens, `effects` for colour and opacity. Don't write a new timing, and don't loop. Nothing important may depend on an animation, and it must stop when the user turns animations off in Android.

## 8. Accessibility

- Touch targets are at least 48 by 48 dp.
- Icon-only buttons have a description. Rows read out title, status and courier.
- Swipe actions are also available as TalkBack actions.
- Colour is never the only signal.
- Check new screens with TalkBack, at 200% font size, and in dark mode.

## 9. Words

Plain and calm. For an error, say what happened, what to do, and that saved data is still there. Notifications are one short sentence, never marketing.
