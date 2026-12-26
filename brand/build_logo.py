#!/usr/bin/env python3
"""Draw the Pracely mark and write every file that holds it.

The mark is one flat shape: a P whose stem narrows to the point of a map pin, with a parcel
cut out of its bowl. Change the numbers below and run this from anywhere. It needs only
Python. Then run docs/play/build_store_graphics.py for the Play Store graphics.
"""

from __future__ import annotations

from math import cos, hypot, radians, sin, sqrt
from pathlib import Path

BRAND = Path(__file__).resolve().parent
DRAWABLE = BRAND.parent / "core/src/main/res/drawable"

TEAL = "#0F6E6A"  # the light theme's primary color
WHITE = "#FFFFFF"

# Everything sits in a 512 box, centered on the shape's outer edges.
BOX = 512
LEFT, TOP, BOTTOM = 84, 26, 486
BOWL = 172  # radius
TIP = 18  # radius of the rounded point
LEAN = radians(30)  # how far the stem's right side leans away from its left
CURVE = 90  # radius of the curve joining the stem to the bowl
PARCEL = 104  # from the parcel's center to a corner
SEAM = 26  # width of the lines between the parcel's faces


def n(value):
    return f"{value:.1f}".removesuffix(".0")


def outline():
    """The P. Every join is a tangent, so the edge has no corners."""
    cx, cy = LEFT + BOWL, TOP + BOWL
    tip_x, tip_y = LEFT + TIP, BOTTOM - TIP
    out_x, out_y = cos(LEAN), sin(LEAN)  # points away from the stem's right side
    up_x, up_y = sin(LEAN), -cos(LEAN)  # points along it, towards the bowl
    start = (tip_x + TIP * out_x, tip_y + TIP * out_y)

    # Slide a circle up the stem's side until it touches the bowl.
    from_bowl = (start[0] + CURVE * out_x - cx, start[1] + CURVE * out_y - cy)
    along = from_bowl[0] * up_x + from_bowl[1] * up_y
    travel = -along - sqrt(along**2 - hypot(*from_bowl) ** 2 + (BOWL + CURVE) ** 2)
    end = (start[0] + travel * up_x, start[1] + travel * up_y)
    share = BOWL / (BOWL + CURVE)
    touch = (cx + (from_bowl[0] + travel * up_x) * share, cy + (from_bowl[1] + travel * up_y) * share)

    return (
        f"M{LEFT} {cy}A{BOWL} {BOWL} 0 1 1 {n(touch[0])} {n(touch[1])}"
        f"A{CURVE} {CURVE} 0 0 0 {n(end[0])} {n(end[1])}L{n(start[0])} {n(start[1])}"
        f"A{TIP} {TIP} 0 0 1 {LEFT} {tip_y}Z"
    )


def parcel():
    """Three faces of a box seen from one corner, with a seam between them."""
    cx, cy = LEFT + BOWL, TOP + BOWL
    side, half = PARCEL * sqrt(3) / 2, SEAM / 2
    rise = half / sqrt(3)  # how far a slanted edge climbs across half a seam

    def face(*points):
        return "M" + "L".join(f"{n(cx + x)} {n(cy + y)}" for x, y in points) + "Z"

    top = face(
        (0, -PARCEL), (side - half, -PARCEL / 2 - rise), (0, -2 * rise), (half - side, -PARCEL / 2 - rise)
    )
    fronts = [
        face(
            (s * side, 2 * rise - PARCEL / 2), (s * half, rise), (s * half, PARCEL - rise), (s * side, PARCEL / 2)
        )
        for s in (-1, 1)
    ]
    return top + "".join(fronts)


MARK = outline() + parcel()

# The name in round strokes that echo the bowl. Letters are 72 tall, starting at 0, 0.
WORDMARK = (
    "M0 36A36 36 0 1 1 72 36A36 36 0 1 1 0 36V108"
    "M112 72V34Q112 0 142 0"
    "M234 36A36 36 0 1 1 162 36A36 36 0 1 1 234 36M234 0V72"
    "M330 10A36 36 0 1 0 330 62"
    "M366 36H438A36 36 0 1 0 427 62"
    "M474 -44V72"
    "M506 0L539 70M572 0L522 108"
)
STROKE = 17
# The name's box, out to the edges of its strokes: left, top, width, height.
WORD_BOX = (-STROKE / 2, -44 - STROKE / 2, 572 + STROKE, 152 + STROKE)

# Where the mark and the name sit beside each other in the logo.
MARK_X, MARK_Y, MARK_SCALE = -14, 12, 0.42
NAME_X, NAME_Y = 232, 84


def mark_svg(color):
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {BOX} {BOX}">'
        f'<path fill="{color}" fill-rule="evenodd" d="{MARK}"/></svg>\n'
    )


def logo_svg(color):
    """The mark beside the name."""
    return (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 860 240">'
        f'<path transform="translate({MARK_X} {MARK_Y}) scale({MARK_SCALE})" fill="{color}" fill-rule="evenodd" d="{MARK}"/>'
        f'<path transform="translate({NAME_X} {NAME_Y})" fill="none" stroke="{color}" stroke-width="{STROKE}" '
        f'stroke-linecap="round" stroke-linejoin="round" d="{WORDMARK}"/></svg>\n'
    )


def wordmark_svg(color):
    """The name alone, for places that already show the mark."""
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{" ".join(map(n, WORD_BOX))}">'
        f'<path fill="none" stroke="{color}" stroke-width="{STROKE}" '
        f'stroke-linecap="round" stroke-linejoin="round" d="{WORDMARK}"/></svg>\n'
    )


def android_vector():
    return f"""<?xml version="1.0" encoding="utf-8"?>
<!-- The Pracely mark, for every place the app shows it. Written by brand/build_logo.py. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="{BOX}"
    android:viewportHeight="{BOX}">
    <path
        android:fillColor="#FFFFFFFF"
        android:fillType="evenOdd"
        android:pathData="{MARK}" />
</vector>
"""


def android_name(left, top):
    """The name's strokes, with its first letter's corner at left, top."""
    return f"""    <group
        android:translateX="{n(left)}"
        android:translateY="{n(top)}">
        <path
            android:pathData="{WORDMARK}"
            android:strokeWidth="{STROKE}"
            android:strokeColor="#FFFFFFFF"
            android:strokeLineCap="round"
            android:strokeLineJoin="round" />
    </group>
"""


def android_wide(note, width, height, body):
    return f"""<?xml version="1.0" encoding="utf-8"?>
<!-- {note} Written by brand/build_logo.py. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{n(width / 4)}dp"
    android:height="{n(height / 4)}dp"
    android:viewportWidth="{n(width)}"
    android:viewportHeight="{n(height)}">
{body}</vector>
"""


def android_wordmark():
    left, top, width, height = WORD_BOX
    return android_wide("The Pracely name in the logo's lettering.", width, height, android_name(-left, -top))


def android_logo():
    """The same lockup as logo_svg, cropped to the shapes so it lines up with text."""
    left, top = MARK_X + LEFT * MARK_SCALE, MARK_Y + TOP * MARK_SCALE
    width = NAME_X + WORD_BOX[0] + WORD_BOX[2] - left
    mark = f"""    <group
        android:scaleX="{MARK_SCALE}"
        android:scaleY="{MARK_SCALE}"
        android:translateX="{n(MARK_X - left)}"
        android:translateY="{n(MARK_Y - top)}">
        <path
            android:fillColor="#FFFFFFFF"
            android:fillType="evenOdd"
            android:pathData="{MARK}" />
    </group>
"""
    return android_wide(
        "The Pracely mark beside the name.",
        width,
        (BOTTOM - TOP) * MARK_SCALE,
        mark + android_name(NAME_X - left, NAME_Y - top),
    )


def main():
    files = {
        BRAND / "pracely_mark.svg": mark_svg(TEAL),
        BRAND / "pracely_mark_white.svg": mark_svg(WHITE),
        BRAND / "pracely_logo.svg": logo_svg(TEAL),
        BRAND / "pracely_logo_white.svg": logo_svg(WHITE),
        BRAND / "pracely_wordmark.svg": wordmark_svg(TEAL),
        BRAND / "pracely_wordmark_white.svg": wordmark_svg(WHITE),
        DRAWABLE / "ic_pracely_mark.xml": android_vector(),
        DRAWABLE / "ic_pracely_logo.xml": android_logo(),
        DRAWABLE / "ic_pracely_wordmark.xml": android_wordmark(),
    }
    for path, text in files.items():
        path.write_text(text, encoding="utf-8", newline="\n")
    print(f"Wrote {len(files)} logo files")


if __name__ == "__main__":
    main()
