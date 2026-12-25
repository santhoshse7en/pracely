# Pracely design system

The values live in code: [`PracelyTheme.kt`](core/src/main/kotlin/com/pracely/core/ui/theme/PracelyTheme.kt) and [`core/.../ui/component`](core/src/main/kotlin/com/pracely/core/ui/component). This page explains how to use them.

## 1. Principles

1. One job per screen.
2. The timeline is the product; the detail screen is built around it.
3. Calm: enough to act on, never a control panel.
4. Use Android's own patterns before inventing one.
5. Say plainly what leaves the phone, where it matters.
6. Show local data at once; avoid spinners.

Avoid: banners and promo chips, decorative cards, heavy shadows, emoji as buttons, and purple gradients.

## 2. Colour

- Teal brand palette. Primary is `#0F6E6A` in light and `#4DB6AC` in dark.
- Wallpaper colours (Android 12+) are a setting, **off by default**.
- Status colours are fixed. The wallpaper never changes what green or red means.

Status colours come from `StatusColors`: `created`, `transit`, `outForDelivery`, `delivered`, `delayed`, `failed`, `exception`, `returned`, `unknown` and `archived`. `StatusVisuals.kt` maps each status to its colour and icon; use it rather than picking a colour in a screen.

Always show a status as icon, words and colour together. `StatusColorContrastTest` fails if a status colour drops below 4.5:1 in either theme.

## 3. Spacing and shape

| `PracelySpacing` | dp |
|---|---|
| `xxs` | 4 |
| `xs` | 8 |
| `sm`, `cardPadding` | 12 |
| `md` | 16 |
| `lg` | 24 |
| `xxl`, `touchTarget` | 48 |

Corners, from extra small to extra large: 4, 8, 12, 16, 16 dp.

Screens keep 16 dp at the sides and respect the status bar, navigation bar and keyboard.

## 4. Type

Material 3's type scale, in two fonts:

- **Quicksand** for every display, headline and title style: screen titles, card headings and big numbers. Its round letters match the logo. The theme sets it, so there is nothing to add.
- **The phone's own font** for everything else. When a status, scan, place in a list, choice, button or tracking number uses a title style, add `.inPhoneFont()`.

Quicksand ships inside the app and is never downloaded. Its license is in [`brand/fonts`](brand/fonts/Quicksand-OFL.txt).

Use a named style, never a size in `sp`. Text must still fit at the largest system font size: let it wrap or scroll rather than cutting it off.

## 5. Shared components

| Component | Use |
|---|---|
| `PracelyCard` | The standard card |
| `PracelyEmptyState` | An empty list, with what to do next |
| `StatusVisuals` | Status colour, icon and progress |
| `JourneyMilestoneRail` | Progress along the journey |
| `CourierLogo` | Courier mark, drawn in code |
| `PackageKindAvatar` | Icon for what the package is |
| `IconText` | Small icon with text |
| `IdleMotion` | Gentle idle movement that holds still while a screen reader is on |

For everything else, use Material 3 directly.

## 6. Screens

| Screen | Rules |
|---|---|
| Home | Active, completed, favourite and archived lists, with search. One main button: add |
| Add | Tracking number first. Reads the clipboard only while this screen is open. Confirms the courier when unsure |
| Detail | Status, journey, timeline, map, notes. Rare actions go in the overflow menu |
| Insights | Worked out on the phone |
| Settings | Privacy at the top, then refresh, notifications, theme, export, import and delete |
| About | Version, couriers, licences and contact |

## 7. Motion

Short and purposeful, and easy to interrupt. Nothing important may depend on an animation, and it must stop when the user turns animations off in Android.

## 8. Accessibility

- Touch targets are at least 48 by 48 dp.
- Icon-only buttons have a description. Rows read out title, status and courier.
- Swipe actions are also available as TalkBack actions.
- Colour is never the only signal.
- Check new screens with TalkBack, at 200% font size, and in dark mode.

## 9. Words

Plain and calm. For an error, say what happened, what to do, and that saved data is still there. Notifications are one short sentence, never marketing.
