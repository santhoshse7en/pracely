#!/usr/bin/env python3
"""Draw the Pracely logo and write every file that shows it.

The shapes live here. Running this rewrites the SVGs and PNGs in brand/ and the
launcher, splash, notification and in-app images. Afterwards run
docs/play/build_store_graphics.py for the Play Store graphics.

Needs macOS (Avenir Next), Google Chrome and Pillow.
"""

from __future__ import annotations

import math
import subprocess
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from PIL import Image

CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
BRAND = Path(__file__).resolve().parent
ROOT = BRAND.parent
RES = ROOT / "app/src/main/res"
CORE_RES = ROOT / "core/src/main/res"

# The bowl of the P is the head of a map pin. Both sides of the pin are straight lines that
# touch the bowl and the rounded tip without a corner, so work out where they touch.
CX, CY, OUTER, INNER = 270, 204, 174, 112
TIP_Y, TIP_R = 447, 24
SLOPE = math.asin((OUTER - TIP_R) / (TIP_Y - CY))
COS, SIN = math.cos(SLOPE), math.sin(SLOPE)
JOIN = (round(CX + OUTER * COS, 1), round(CY + OUTER * SIN, 1))
TIP_RIGHT = (round(CX + TIP_R * COS, 1), round(TIP_Y + TIP_R * SIN, 1))
TIP_LEFT = (round(2 * CX - TIP_RIGHT[0], 1), TIP_RIGHT[1])
PIN_LEFT = 186  # the pin stops here to leave a gap beside the stem


def left_side(x):
    """Height of the pin's left side at x."""
    join_x = 2 * CX - JOIN[0]
    return JOIN[1] + (x - join_x) * (TIP_LEFT[1] - JOIN[1]) / (TIP_LEFT[0] - join_x)


FOLD = f"M{JOIN[0]} {JOIN[1]}C344 367 238 371 172 325"
LETTER = (
    f"M96 204A174 174 0 0 1 444 204A174 174 0 0 1 {JOIN[0]} {JOIN[1]}"
    "C344 367 238 371 172 325V394A38 38 0 0 1 96 394Z"
    "M270 92A112 112 0 1 0 270 316A112 112 0 1 0 270 92Z"
)
_CORNER = (
    f"L{PIN_LEFT + 9} {left_side(PIN_LEFT + 9):.1f}"
    f"Q{PIN_LEFT} {left_side(PIN_LEFT):.1f} {PIN_LEFT} {left_side(PIN_LEFT) - 14:.1f}Z"
)
_TIP = f"L{TIP_RIGHT[0]} {TIP_RIGHT[1]}A24 24 0 0 1 {TIP_LEFT[0]} {TIP_LEFT[1]}{_CORNER}"
# Its top edge hides behind the letter without showing inside the ring.
PIN = f"M{PIN_LEFT} 322C238 345 344 345 {JOIN[0]} {JOIN[1]}{_TIP}"
# In one color a gap, not a shadow, separates the pin from the letter.
_T = 0.13
_START = [round(a + (b - a) * _T, 1) for a, b in zip(JOIN, TIP_RIGHT)]
MONO_PIN = f"M{PIN_LEFT} 357C246 387 326 380 {_START[0]} {_START[1]}{_TIP}"
MONO_BOX = "M270 132L331 167L270 202L209 167ZM203 180L262 214V280L203 246ZM337 180L278 214V280L337 246Z"

# Moves the mark to the middle of a 512 box; the pin's tip lands at (256, 476).
SHIFT = (-14, 5)

LETTER_COLORS = {"light": ("#0B1645", "#1A3479", "#2F56AE"), "dark": ("#0A34CC", "#1B5BFB", "#4A8DFF")}
PIN_COLORS = {"light": ("#17CDB4", "#028576"), "dark": ("#25E6D2", "#07AEA0")}
SURFACE = {"light": "#FFFFFF", "dark": "#0B0F14"}


def box():
    """The parcel, seen from one corner."""
    size, wide = 74, 0.866 * 74

    def face(points, fill, edge=10):
        corners = " ".join(f"{CX + x * wide:.1f},{CY + y * size:.1f}" for x, y in points)
        stroke = f' stroke="{fill}" stroke-width="{edge}" stroke-linejoin="round"' if edge else ""
        return f'<polygon points="{corners}" fill="{fill}"{stroke}/>'

    return (
        face([(0, -1), (1, -0.5), (0, 0), (-1, -0.5)], "#FFC673")
        + face([(-1, -0.5), (0, 0), (0, 1), (-1, 0.5)], "#C67B2E")
        + face([(1, -0.5), (0, 0), (0, 1), (1, 0.5)], "#EE9A40")
        + face([(-0.66, -0.75), (-0.36, -0.9), (0.66, -0.38), (0.66, 0.08), (0.36, 0.23), (0.36, -0.23)], "#9A5B0E", 0)
    )


def symbol(theme):
    """The full-color mark, for a 512 box."""
    low, middle, high = LETTER_COLORS[theme]
    bright, deep = PIN_COLORS[theme]
    return f"""<defs>
<linearGradient id="letter" x1=".1" y1="1" x2=".85" y2="0"><stop stop-color="{low}"/><stop offset=".5" stop-color="{middle}"/><stop offset="1" stop-color="{high}"/></linearGradient>
<linearGradient id="pin" x1=".1" y1="0" x2=".6" y2="1"><stop offset=".15" stop-color="{bright}"/><stop offset="1" stop-color="{deep}"/></linearGradient>
<clipPath id="in-pin"><path d="{PIN}"/></clipPath>
<clipPath id="in-letter"><path clip-rule="evenodd" d="{LETTER}"/></clipPath>
<filter id="soft" x="-20%" y="-200%" width="140%" height="500%"><feGaussianBlur stdDeviation="9"/></filter>
</defs>
<g transform="translate({SHIFT[0]} {SHIFT[1]})">
<path fill="url(#pin)" d="{PIN}"/>
<g clip-path="url(#in-pin)"><path d="{FOLD}" fill="none" stroke="#00363F" stroke-opacity=".55" stroke-width="18" filter="url(#soft)"/></g>
<path fill="url(#letter)" fill-rule="evenodd" d="{LETTER}"/>
<g clip-path="url(#in-letter)"><path d="{FOLD}" fill="none" stroke="{low}" stroke-opacity=".7" stroke-width="26" filter="url(#soft)"/></g>
{box()}
</g>"""


def mono():
    return (
        f'<g transform="translate({SHIFT[0]} {SHIFT[1]})"><path fill-rule="evenodd" d="{LETTER}"/>'
        f'<path d="{MONO_PIN}"/><path d="{MONO_BOX}"/></g>'
    )


def svg(body, side=512):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {side} {side}">\n{body}\n</svg>\n'


def placed(theme, side, height, middle=0.5):
    """The mark at a share of a square's height, for icons."""
    scale = side * height / 441
    return (
        f'<g transform="translate({side / 2 - 256 * scale:.2f} {side * middle - 255.5 * scale:.2f}) '
        f'scale({scale:.4f})">{symbol(theme)}</g>'
    )


def tile(theme, body):
    """A rounded app tile, for the reference pictures."""
    edge = "#E3E9E8" if theme == "light" else "#27313D"
    return (
        f'<rect x="33" y="33" width="958" height="958" rx="212" fill="{SURFACE[theme]}" '
        f'stroke="{edge}" stroke-width="2"/>{body}'
    )


def wordmark(theme):
    """The name in round strokes that echo the P."""
    ink = "#10204F" if theme == "light" else "#FFFFFF"
    return f"""<g fill="none" stroke="{ink}" stroke-width="17" stroke-linecap="round" stroke-linejoin="round">
<path d="M0 104V36A36 36 0 1 1 36 72"/>
<path d="M104 72V32Q104 0 134 0"/>
<circle cx="190" cy="36" r="36"/><path d="M226 0V72"/>
<path d="M322 10A36 36 0 1 0 322 62"/>
<path d="M358 36H430A36 36 0 1 0 419 62"/>
<path d="M466 -44V72"/><path d="M500 0L533 70M566 0L519 104"/></g>"""


def lockup(theme):
    ink = "#10204F" if theme == "light" else "#FFFFFF"
    accent = PIN_COLORS[theme][1] if theme == "light" else PIN_COLORS[theme][0]
    return tile(
        theme,
        placed(theme, 1024, 0.45, 0.36)
        + f'<g transform="translate(229 690)">{wordmark(theme)}</g>'
        + f'<text x="512" y="882" text-anchor="middle" font-family="Avenir Next" font-size="43" '
        f'font-weight="600" fill="{ink}">Track simply. <tspan fill="{accent}">Stay private.</tspan></text>',
    )


def png(body, side, size, *targets, background=None):
    """Render at twice the size, then shrink, and save to every target."""
    zoom = max(2 * size, 1024)
    with tempfile.TemporaryDirectory() as tmp:
        page, shot = Path(tmp) / "page.html", Path(tmp) / "shot.png"
        page.write_text(
            f"<!doctype html><meta charset=utf-8><style>*{{margin:0}}svg{{display:block;width:{zoom}px;height:{zoom}px}}"
            f"</style>{svg(body, side)}",
            encoding="utf-8",
        )
        subprocess.run(
            [CHROME, "--headless=new", f"--user-data-dir={tmp}/profile", "--no-first-run", "--hide-scrollbars",
             "--force-device-scale-factor=1", "--default-background-color=00000000",
             f"--window-size={zoom},{zoom + 200}", f"--screenshot={shot}", page.as_uri()],
            check=True, capture_output=True, timeout=50,
        )
        image = Image.open(shot).convert("RGBA").crop((0, 0, zoom, zoom)).resize((size, size), Image.LANCZOS)
    if background:
        plate = Image.new("RGB", image.size, background)
        plate.paste(image, mask=image.getchannel("A"))
        image = plate
    for target in targets:
        image.save(target, optimize=True)


def android_mark():
    """The one-color mark as an Android vector."""

    def path(data, even_odd=False):
        rule = '\n            android:fillType="evenOdd"' if even_odd else ""
        return f"""        <path
            android:fillColor="#FFFFFFFF"{rule}
            android:pathData="{data}" />"""

    paths = "\n".join([path(LETTER, True), path(MONO_PIN), path(MONO_BOX)])
    return f"""<?xml version="1.0" encoding="utf-8"?>
<!-- One-color Pracely mark (P, box, pin) for notifications and the themed launcher icon.
     Android ignores its color and applies its own tint. Written by brand/build_logo.py. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="480"
    android:viewportHeight="480">
    <group
        android:translateX="-30"
        android:translateY="-10.5">
{paths}
    </group>
</vector>
"""


def main():
    icon, logo, art = BRAND / "icon", BRAND / "logo", RES / "drawable-nodpi"
    (icon / "pracely_symbol_mono.svg").write_text(svg(mono()), encoding="utf-8")
    (CORE_RES / "drawable/ic_pracely_mark.xml").write_text(android_mark(), encoding="utf-8")
    jobs = []
    for theme in ("light", "dark"):
        (icon / f"pracely_symbol_{theme}.svg").write_text(svg(symbol(theme)), encoding="utf-8")
        name = f"pracely_symbol_{theme}.png"
        jobs.append((symbol(theme), 512, 512, icon / name, art / name))
        # Adaptive icons show about the middle two thirds, so the mark stays inside that.
        foreground = [art / f"ic_launcher_foreground_{theme}.png"]
        folder = "drawable-nodpi" if theme == "light" else "drawable-night-nodpi"
        foreground.append(RES / folder / "ic_launcher_foreground.png")
        jobs.append((placed(theme, 432, 0.52), 432, 432, *foreground))
        jobs.append((tile(theme, placed(theme, 1024, 0.70)), 1024, 1024, icon / f"pracely_launcher_{theme}.png"))
        jobs.append((lockup(theme), 1024, 720, logo / f"pracely_logo_{theme}.png"))
    old = RES / "mipmap-xxxhdpi"
    with ThreadPoolExecutor(3) as pool:
        runs = [pool.submit(png, *job) for job in jobs]
        runs.append(pool.submit(png, placed("light", 192, 0.70), 192, 192, old / "ic_launcher.png",
                                old / "ic_launcher_round.png", background="white"))
        for run in runs:
            run.result()
    print("Wrote the logo files")


if __name__ == "__main__":
    main()
