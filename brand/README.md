# Pracely brand assets

The mark is one flat shape that says three things: a **P** for Pracely, a **map pin** for where
the package is, and a **parcel** cut out of the middle.

| Asset | Use |
|-------|-----|
| [`pracely_mark.svg`](./pracely_mark.svg) | The mark, on light backgrounds |
| [`pracely_mark_white.svg`](./pracely_mark_white.svg) | The mark, on teal or dark backgrounds |
| [`pracely_logo.svg`](./pracely_logo.svg) | Mark and name, on light backgrounds |
| [`pracely_logo_white.svg`](./pracely_logo_white.svg) | Mark and name, on teal or dark backgrounds |
| [`pracely_wordmark.svg`](./pracely_wordmark.svg) | The name alone, on light backgrounds |
| [`pracely_wordmark_white.svg`](./pracely_wordmark_white.svg) | The name alone, on teal or dark backgrounds |

The name is lowercase and drawn in round strokes that echo the mark. It isn't a font: use it only as the
logo, and write "Pracely" in the normal typeface in sentences and headings.

Teal is `#0F6E6A`, the app's primary color. The tagline is **Track simply. Stay private.**

## Changing it

[`build_logo.py`](./build_logo.py) holds the shape and writes the files above and the app's
vectors. Edit the numbers there, never the files, then run:

```bash
python3 brand/build_logo.py
python3 docs/play/build_store_graphics.py
```

## In the app

The mark is one vector, `ic_pracely_mark` in `:core`, `ic_pracely_logo` is the mark beside the name and
`ic_pracely_wordmark` is the name alone. There are no light and dark copies.

| Place | How it's colored |
|-------|------------------|
| App icon | White on teal, in light and dark. Themed icons take the wallpaper's color |
| Launch screen | The app icon in a circle, on the light or dark page color |
| Notifications and the Quick Settings tile | Android's own tint |
| Home, About (`PracelyLogo`, `PracelyWordmark`, `PracelyRouteArt`) | The theme's primary color |

## Rules

1. One color at a time: no gradients, shadows, outlines or second color.
2. Don't tilt, stretch or crop it, and don't fill in the parcel.
3. Leave clear space around it of at least half the parcel's width.
4. Below 24 px, use the mark without the name.
