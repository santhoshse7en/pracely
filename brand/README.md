# Pracely brand assets

Assets are **not interchangeable**. Match the variant to the surface — same rule as Google / GitHub / Notion.

## Lockups (mark + wordmark + tagline)

| Asset | Surface | Never on |
|-------|---------|----------|
| [`logo/pracely_logo_light.png`](./logo/pracely_logo_light.png) | White / Material light | Dark fields |
| [`logo/pracely_logo_dark.png`](./logo/pracely_logo_dark.png) | Material dark / near-black | Light fields |

Tagline: **Track simply. Stay private.**

Every logo file, here and in the app, is drawn by [`build_logo.py`](./build_logo.py). To change
the logo, edit the shapes there and run `python3 brand/build_logo.py`, then rebuild the store
graphics. Don't edit the images by hand.

**Android:** About shows `PracelyRouteArt` (the transparent `pracely_symbol_*` on a
delivery route, drawn in theme colors) with the name and `PracelyTagline`. The empty
Home screen uses the same route art. Full lockups stay for surfaces where a plate is
intentional. No Compose splash overlay (system splash only).

**Google Play:** the feature graphic uses the same route and tagline. Build it with
[`docs/play/build_store_graphics.py`](../docs/play/build_store_graphics.py).

## Adaptive launcher icons (app icon only — no text)

| Asset | Use |
|-------|-----|
| [`icon/pracely_launcher_light.png`](./icon/pracely_launcher_light.png) | Reference / Play Store |
| [`icon/pracely_launcher_dark.png`](./icon/pracely_launcher_dark.png) | Reference / dark previews |
| [`icon/pracely_symbol_light.png`](./icon/pracely_symbol_light.png) | Symbol only (light) |
| [`icon/pracely_symbol_dark.png`](./icon/pracely_symbol_dark.png) | Symbol only (dark) |
| `icon/pracely_symbol_{light,dark,mono}.svg` | The same symbol as a vector, plus one color |

**Android wiring**

| Resource | Light | Dark |
|----------|-------|------|
| `@mipmap/ic_launcher` | White plate + light mark (home screen / Play Store) |
| `@mipmap/ic_launcher_dark` | Dark plate + dark mark (previews / optional assets) |

Home-screen icon stays on `@mipmap/ic_launcher`. Runtime alias switching was removed — it broke debug launches and could kill the process on theme changes.

**Do not** use launcher icons as logos in Splash, About, README, or marketing lockups.

## Rules

1. Light lockup ↔ light surfaces only; dark lockup ↔ dark surfaces only.
2. Launcher = P + box + pin only; respect adaptive safe zone.
3. Do not recolor, crop, or add glow outside the icon plate.
4. Prefer symbol-only for notifications / favicons / shortcuts when a tiny glyph is needed.
