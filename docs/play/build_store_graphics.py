#!/usr/bin/env python3
"""Build the Play Store icon and captioned graphics in docs/play/store.

Headlines use the app's Quicksand. Needs macOS (Avenir Next), Google Chrome and Pillow. Refresh store/raw first,
using store_demo_data.py for the shipments. With --icon it builds only the icon,
which has no text and so also works on Windows with Edge.
"""

from __future__ import annotations

import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from PIL import Image

BROWSERS = (
    "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
    "C:/Program Files/Google/Chrome/Application/chrome.exe",
    "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe",
)
BROWSER = next((path for path in BROWSERS if Path(path).exists()), BROWSERS[0])
PLAY = Path(__file__).resolve().parent
OUT = PLAY / "store"
RAW = OUT / "raw"
BRAND = PLAY.parent.parent / "brand"
QUICKSAND = PLAY.parent.parent / "core/src/main/res/font/quicksand.ttf"

LIGHT = ("#E9F7F3", "#CFEAE3", "#0B3937", "#3E5F5C")
TEAL = ("#0F6E6A", "#0A4643", "#FFFFFF", "#CFEAE3")

# file, capture, headline, supporting line, palette
SCREENS = [
    ("01_home", "home", "Every delivery<br>in one place", "Built for couriers across India", TEAL),
    ("02_detail", "detail", "See where your<br>package is", "Status, location and expected delivery", LIGHT),
    ("03_timeline", "timeline", "Follow the<br>whole journey", "Every scan, in plain language", LIGHT),
    ("04_add", "add", "Paste or share<br>to track", "Pracely finds the courier for you", LIGHT),
    ("05_insights", "insights", "Know how long<br>deliveries take", "For each courier, worked out on your phone", LIGHT),
    ("06_privacy", "privacy", "Your history stays<br>on your phone", "No account. No ads. No analytics.", TEAL),
]

BASE = "@font-face{font-family:Quicksand;font-weight:300 700;src:url(%s)}" % QUICKSAND.as_uri() + """
*{margin:0;box-sizing:border-box}body{overflow:hidden;position:relative;
font-family:'Avenir Next',sans-serif;-webkit-font-smoothing:antialiased}h1{font-family:Quicksand}
.phone{position:absolute;background:#0A1716;overflow:hidden}.phone img{display:block;width:100%}"""


def screen_html(capture, headline, line, colours):
    top, bottom, ink, soft = colours
    return f"""<meta charset=utf-8><style>{BASE}
body{{width:1080px;height:1920px;background:linear-gradient(170deg,{top},{bottom});text-align:center}}
h1{{padding-top:104px;font-size:92px;line-height:1.08;font-weight:700;letter-spacing:-2px;color:{ink}}}
p{{margin-top:26px;font-size:40px;font-weight:500;color:{soft}}}
.phone{{left:130px;top:470px;width:820px;padding:14px;border-radius:84px;
box-shadow:0 40px 90px rgba(6,40,38,.32)}}.phone img{{border-radius:70px}}</style>
<h1>{headline}</h1><p>{line}</p>
<div class=phone><img src="{(RAW / capture).as_uri()}.png"></div>"""


def feature_html():
    """The tagline, with the logo's pin on a delivery route that leads to the app."""
    top, bottom, ink, soft = LIGHT
    teal = "#0F6E6A"
    return f"""<meta charset=utf-8><style>{BASE}
body{{width:1024px;height:500px;background:linear-gradient(120deg,{top},{bottom})}}
svg{{position:absolute;left:0;top:0}}.logo{{position:absolute;left:105px;top:26px;height:132px}}
.name{{position:absolute;left:236px;top:58px;height:62px}}
h1{{position:absolute;left:72px;top:216px;font-size:70px;line-height:1.06;font-weight:700;
letter-spacing:-1.5px;color:{ink}}}h1 b{{color:{teal};font-weight:inherit}}
p{{position:absolute;left:74px;top:388px;font-size:25px;font-weight:500;color:{soft}}}
.phone{{padding:7px;border-radius:40px;box-shadow:0 24px 50px rgba(6,40,38,.28)}}
.phone img{{border-radius:33px}}.a{{width:250px;left:738px;top:62px}}.b{{width:220px;left:608px;top:150px}}</style>
<svg width=1024 height=500 fill=none stroke="{teal}" stroke-width=4 stroke-linecap=round>
<path d="M-10 118C40 118 70 172 132 151"/>
<path d="M132 151C240 116 290 200 420 170S540 40 700 70S900 60 1040 20" stroke-dasharray="9 12" opacity=.6 />
<g fill="{top}"><circle cx=420 cy=170 r=8 /><circle cx=572 cy=88 r=8 /></g></svg>
<img class=logo src="{(BRAND / 'pracely_mark.svg').as_uri()}">
<img class=name src="{(BRAND / 'pracely_wordmark.svg').as_uri()}">
<h1>Track simply.<br><b>Stay private.</b></h1><p>Every delivery in one place, across India</p>
<div class="phone b"><img src="{(RAW / 'detail').as_uri()}.png"></div>
<div class="phone a"><img src="{(RAW / 'home').as_uri()}.png"></div>"""


def render(name, html, width, height):
    with tempfile.TemporaryDirectory() as tmp:
        page, shot = Path(tmp) / "page.html", Path(tmp) / "shot.png"
        page.write_text(html, encoding="utf-8")
        subprocess.run(
            [BROWSER, "--headless=new", f"--user-data-dir={tmp}/profile", "--no-first-run",
             "--allow-file-access-from-files", "--hide-scrollbars", "--force-device-scale-factor=1",
             f"--window-size={width},{height + 200}", f"--screenshot={shot}", page.as_uri()],
            check=True, capture_output=True, timeout=50,
        )
        # Play rejects transparency, so save as RGB.
        Image.open(shot).convert("RGB").crop((0, 0, width, height)).save(OUT / f"{name}.png", optimize=True)


def icon_html():
    """The white mark on a plain full square: Play adds its own rounded corners and shadow."""
    mark = (BRAND / "pracely_mark_white.svg").as_uri()
    return f"""<meta charset=utf-8><style>{BASE}
body{{width:512px;height:512px;background:#0F6E6A}}img{{display:block;width:368px;margin:72px}}</style>
<img src="{mark}">"""


def main():
    jobs = [("icon", icon_html(), 512, 512)]
    if "--icon" not in sys.argv[1:]:
        jobs += [(n, screen_html(c, h, p, k), 1080, 1920) for n, c, h, p, k in SCREENS]
        jobs.append(("feature_graphic", feature_html(), 1024, 500))
    with ThreadPoolExecutor(3) as pool:
        list(pool.map(lambda job: render(*job), jobs))
    print(f"Wrote {len(jobs)} graphics to {OUT}")


if __name__ == "__main__":
    main()
