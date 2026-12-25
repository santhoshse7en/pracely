#!/usr/bin/env python3
"""Build the Play Store icon and captioned graphics in docs/play/store.

Needs macOS (Avenir Next), Google Chrome and Pillow. Refresh store/raw first,
using store_demo_data.py for the shipments.
"""

from __future__ import annotations

import subprocess
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from PIL import Image, ImageChops

CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
PLAY = Path(__file__).resolve().parent
OUT = PLAY / "store"
RAW = OUT / "raw"
BRAND = PLAY.parent.parent / "brand/icon"
LOGO = BRAND / "pracely_symbol_light.png"

LIGHT = ("#E9F7F3", "#CFEAE3", "#14306A", "#3F5478")
NAVY = ("#1B3B7D", "#10264F", "#FFFFFF", "#C9D6F0")

# file, capture, headline, supporting line, palette
SCREENS = [
    ("01_home", "home", "Every delivery<br>in one place", "Built for couriers across India", NAVY),
    ("02_detail", "detail", "See where your<br>package is", "Status, location and expected delivery", LIGHT),
    ("03_timeline", "timeline", "Follow the<br>whole journey", "Every facility scan, in plain language", LIGHT),
    ("04_add", "add", "Paste or share<br>to track", "Pracely finds the courier for you", LIGHT),
    ("05_insights", "insights", "Know how long<br>deliveries take", "Insights worked out on your phone", LIGHT),
    ("06_privacy", "privacy", "Your history stays<br>on your phone", "No account. No ads. No analytics.", NAVY),
]

BASE = """*{margin:0;box-sizing:border-box}body{overflow:hidden;position:relative;
font-family:'Avenir Next',sans-serif;-webkit-font-smoothing:antialiased}
.phone{position:absolute;background:#0B1220;overflow:hidden}.phone img{display:block;width:100%}"""


def screen_html(capture, headline, line, colours):
    top, bottom, ink, soft = colours
    return f"""<meta charset=utf-8><style>{BASE}
body{{width:1080px;height:1920px;background:linear-gradient(170deg,{top},{bottom});text-align:center}}
h1{{padding-top:104px;font-size:92px;line-height:1.08;font-weight:700;letter-spacing:-2px;color:{ink}}}
p{{margin-top:26px;font-size:40px;font-weight:500;color:{soft}}}
.phone{{left:130px;top:470px;width:820px;padding:14px;border-radius:84px;
box-shadow:0 40px 90px rgba(10,28,64,.32)}}.phone img{{border-radius:70px}}</style>
<h1>{headline}</h1><p>{line}</p>
<div class=phone><img src="{(RAW / capture).as_uri()}.png"></div>"""


def feature_html():
    top, bottom, ink, soft = LIGHT
    return f"""<meta charset=utf-8><style>{BASE}
body{{width:1024px;height:500px;background:linear-gradient(120deg,{top},{bottom})}}
.copy{{position:absolute;left:72px;top:96px}}.brand{{display:flex;align-items:center;gap:16px;
font-size:40px;font-weight:700;color:{ink}}}.brand img{{height:72px}}
h1{{margin-top:30px;font-size:58px;line-height:1.1;font-weight:700;letter-spacing:-1px;color:{ink}}}
p{{margin-top:20px;font-size:25px;font-weight:500;color:{soft}}}
.phone{{padding:7px;border-radius:40px;box-shadow:0 24px 50px rgba(10,28,64,.28)}}
.phone img{{border-radius:33px}}.a{{width:250px;left:730px;top:62px}}.b{{width:220px;left:600px;top:150px}}</style>
<div class=copy><div class=brand><img src="{LOGO.as_uri()}">Pracely</div>
<h1>Every delivery<br>in one place</h1><p>Private package tracking for India</p></div>
<div class="phone b"><img src="{(RAW / 'detail').as_uri()}.png"></div>
<div class="phone a"><img src="{(RAW / 'home').as_uri()}.png"></div>"""


def render(name, html, width, height):
    with tempfile.TemporaryDirectory() as tmp:
        page, shot = Path(tmp) / "page.html", Path(tmp) / "shot.png"
        page.write_text(html, encoding="utf-8")
        subprocess.run(
            [CHROME, "--headless=new", f"--user-data-dir={tmp}/profile", "--no-first-run",
             "--allow-file-access-from-files", "--hide-scrollbars", "--force-device-scale-factor=1",
             f"--window-size={width},{height + 200}", f"--screenshot={shot}", page.as_uri()],
            check=True, capture_output=True, timeout=50,
        )
        # Play rejects transparency, so save as RGB.
        Image.open(shot).convert("RGB").crop((0, 0, width, height)).save(OUT / f"{name}.png", optimize=True)


def build_icon():
    """Put the mark on a plain full square: Play adds its own rounded corners and shadow."""
    art = Image.open(BRAND / "pracely_launcher_light.png").convert("RGB")
    left, top, right, bottom = 221, 154, 836, 883  # the mark, without the painted tile
    pad = 24  # keeps the mark's own soft shadow
    box = (left - pad, top - pad, right + pad, bottom + pad)
    mark = art.crop(box)
    # Lift only the off-white background to white, so the mark keeps its exact colours.
    red, green, blue = mark.split()
    lift = ImageChops.darker(ImageChops.darker(red, green), blue).point(lambda v: max(0, (v - 200) // 8))
    mark = ImageChops.add(mark, Image.merge("RGB", (lift, lift, lift)))
    side = round((bottom - top) / 0.78)  # mark fills 78% of the height
    icon = Image.new("RGB", (side, side), "white")
    icon.paste(mark, ((side - mark.width) // 2, (side - mark.height) // 2))
    icon.resize((512, 512), Image.LANCZOS).save(OUT / "icon.png", optimize=True)


if __name__ == "__main__":
    build_icon()
    jobs = [(n, screen_html(c, h, p, k), 1080, 1920) for n, c, h, p, k in SCREENS]
    jobs.append(("feature_graphic", feature_html(), 1024, 500))
    with ThreadPoolExecutor(3) as pool:
        list(pool.map(lambda job: render(*job), jobs))
    print(f"Wrote the icon and {len(jobs)} graphics to {OUT}")
