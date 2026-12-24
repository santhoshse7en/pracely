#!/usr/bin/env python3
"""Capture Pracely Play Store screenshots from scratch into docs/screenshots + docs/play/screenshots."""

from __future__ import annotations

import re
import subprocess
import time
from pathlib import Path

ADB = "/Users/santhosh.kumar/Library/Android/sdk/platform-tools/adb"
DEV = "emulator-5554"
PKG = "com.pracely.android.debug"
ACTIVITY = f"{PKG}/com.pracely.android.MainActivity"
ROOT = Path("/Users/santhosh.kumar/Desktop/sdk/pracely")
PLAY = ROOT / "docs/play/screenshots"
CANON = ROOT / "docs/screenshots"
UI = Path("/tmp/pracely-capture-ui.xml")


def adb(*args: str, check: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        [ADB, "-s", DEV, *args],
        check=check,
        text=True,
        capture_output=True,
    )


def sleep(s: float) -> None:
    time.sleep(s)


def tap(x: int, y: int, wait: float = 1.2) -> None:
    adb("shell", "input", "tap", str(x), str(y))
    sleep(wait)


def text(value: str) -> None:
    # adb input text: spaces as %s
    adb("shell", "input", "text", value.replace(" ", "%s"))
    sleep(0.7)


def dump() -> str:
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    adb("pull", "/sdcard/ui.xml", str(UI))
    return UI.read_text(encoding="utf-8", errors="ignore")


def nodes(xml: str) -> list[dict]:
    out = []
    for m in re.finditer(r"<node([^>]+)/?>", xml):
        a = m.group(1)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', a)
        if not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        t = re.search(r'\btext="([^"]*)"', a)
        d = re.search(r'content-desc="([^"]*)"', a)
        out.append(
            {
                "text": t.group(1) if t else "",
                "desc": d.group(1) if d else "",
                "click": 'clickable="true"' in a,
                "cx": (x1 + x2) // 2,
                "cy": (y1 + y2) // 2,
                "y1": y1,
                "area": (x2 - x1) * (y2 - y1),
            }
        )
    return out


def find(
    xml: str,
    needle: str,
    *,
    clickable_only: bool = False,
    prefer_lowest: bool = False,
    exact: bool = False,
):
    needle_l = needle.lower()
    cands = []
    for n in nodes(xml):
        label = f"{n['text']} {n['desc']}".strip().lower()
        text_l = n["text"].lower()
        if exact:
            if text_l != needle_l and n["desc"].lower() != needle_l:
                continue
        elif needle_l not in label:
            continue
        if clickable_only and not n["click"]:
            continue
        cands.append(n)
    if not cands:
        return None
    if prefer_lowest:
        cands.sort(key=lambda n: n["y1"])
        return cands[-1]
    cands.sort(key=lambda n: (n["click"], n["area"]), reverse=True)
    return cands[0]


def must_find(xml: str, needle: str, **kwargs):
    n = find(xml, needle, **kwargs)
    if not n:
        raise RuntimeError(f"UI node not found: {needle!r}")
    return n


def shot(name: str) -> Path:
    path = PLAY / f"{name}.png"
    raw = adb("exec-out", "screencap", "-p")
    path.write_bytes(raw.stdout.encode("latin1") if isinstance(raw.stdout, str) else raw.stdout)
    # Fix: capture_output with text=True mangled binary. Use binary mode.
    return path


def shot_bin(name: str) -> Path:
    path = PLAY / f"{name}.png"
    proc = subprocess.run(
        [ADB, "-s", DEV, "exec-out", "screencap", "-p"],
        check=True,
        capture_output=True,
    )
    path.write_bytes(proc.stdout)
    print(f"  captured {name} ({len(proc.stdout)} bytes)")
    return path


def ensure_home() -> str:
    adb("shell", "am", "start", "-n", ACTIVITY, check=False)
    sleep(2)
    xml = dump()
    if 'text="Deliveries"' not in xml:
        adb("shell", "input", "keyevent", "4")
        sleep(1)
        adb("shell", "am", "start", "-n", ACTIVITY)
        sleep(2)
        xml = dump()
    return xml


def tap_edit_text(xml: str) -> None:
    for m in re.finditer(r"<node([^>]+)/?>", xml):
        a = m.group(1)
        if 'class="android.widget.EditText"' not in a:
            continue
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', a)
        if not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        tap((x1 + x2) // 2, (y1 + y2) // 2, wait=0.5)
        return
    field = find(xml, "Tracking number")
    if field:
        tap(540, min(field["cy"] + 40, 780), wait=0.5)
    else:
        tap(540, 663, wait=0.5)


def add_shipment(tracking: str, title: str) -> None:
    print(f"Adding {tracking} ({title})…")
    xml = ensure_home()
    btn = (
        find(xml, "Track package", prefer_lowest=True)
        or find(xml, "Track Package", prefer_lowest=True)
        or find(xml, "Track a package")
    )
    if not btn:
        tap(850, 2180)
    else:
        tap(btn["cx"], btn["cy"])
    sleep(1.5)
    xml = dump()
    # Dismiss clipboard suggestion if it steals focus / overlays the field
    dismiss = find(xml, "Dismiss")
    if dismiss:
        tap(dismiss["cx"], dismiss["cy"], wait=0.8)
        xml = dump()

    tap_edit_text(xml)
    sleep(0.4)
    # Clear any existing text
    adb("shell", "input", "keyevent", "KEYCODE_MOVE_END")
    for _ in range(24):
        adb("shell", "input", "keyevent", "KEYCODE_DEL")
    sleep(0.2)
    text(tracking)
    sleep(1.0)
    xml = dump()
    if tracking not in xml:
        tap_edit_text(xml)
        text(tracking)
        sleep(1.0)
        xml = dump()
    if tracking not in xml:
        raise RuntimeError(f"Failed to enter tracking number {tracking}")
    # optional title — expand Advanced if needed
    name = find(xml, "Package name")
    if not name:
        adv = find(xml, "Advanced")
        if adv:
            tap(adv["cx"], adv["cy"], wait=0.8)
            xml = dump()
            name = find(xml, "Package name")
    if name:
        tap(540, name["cy"] + 40)
        text(title.replace("%s", " "))
    xml = dump()
    cta = must_find(xml, "Track package", prefer_lowest=True)
    tap(cta["cx"], cta["cy"], wait=7)
    xml = dump()
    # Expect detail or home with shipment (new hero / history copy included)
    detail_markers = (
        "How it travels",
        "Tracking history",
        "Your package is",
        "Journey summary",
        "Latest facility",
        "In transit",
        "Returning",
    )
    if tracking[-4:] not in xml and not any(m in xml for m in detail_markers):
        # maybe still on add — wait more
        sleep(4)
        xml = dump()
    # Back to home
    adb("shell", "input", "keyevent", "4")
    sleep(1.5)
    xml = ensure_home()
    print("  home now has:", "Active (" in xml or "No deliveries" in xml)


def seed_from_backup() -> None:
    """Import debug asset screenshot_seed_backup.json (offline, deterministic UI)."""
    # Keep courier HTTPS from overwriting the seed mid-capture.
    adb("shell", "cmd", "connectivity", "airplane-mode", "enable", check=False)
    sleep(0.5)
    adb("shell", "am", "force-stop", PKG, check=False)
    sleep(0.5)
    adb(
        "shell",
        "am",
        "start",
        "-n",
        ACTIVITY,
        "--ez",
        "pracely_seed_screenshots",
        "true",
    )
    sleep(5)
    xml = dump()
    if "Active (" not in xml and "Laptop" not in xml and "Blue Dart" not in xml:
        sleep(3)
        xml = dump()
    if "Active (" not in xml and "Blue Dart" not in xml and "Delhivery" not in xml:
        adb("shell", "cmd", "connectivity", "airplane-mode", "disable", check=False)
        raise RuntimeError("Seed backup did not appear on home")
    print("Seeded from debug asset screenshot_seed_backup.json (airplane mode on)")


def restore_network() -> None:
    adb("shell", "cmd", "connectivity", "airplane-mode", "disable", check=False)
    sleep(0.5)


def find_card_tap(xml: str, *needles: str) -> tuple[int, int] | None:
    """Home cards are clickable wrappers with empty labels — tap via child text bounds."""
    needle_l = [n.lower() for n in needles]
    text_hits = []
    for n in nodes(xml):
        label = f"{n['text']} {n['desc']}".strip().lower()
        if any(needle in label for needle in needle_l):
            text_hits.append(n)
    if not text_hits:
        return None
    # Prefer the text node closest to a large clickable card
    cards = []
    for m in re.finditer(r"<node([^>]+)/?>", xml):
        a = m.group(1)
        if 'clickable="true"' not in a:
            continue
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', a)
        if not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        area = (x2 - x1) * (y2 - y1)
        if area < 100_000 or y1 < 400:
            continue
        cards.append((area, x1, y1, x2, y2, (x1 + x2) // 2, (y1 + y2) // 2))
    cards.sort(reverse=True)
    for hit in text_hits:
        for _area, x1, y1, x2, y2, cx, cy in cards:
            if x1 <= hit["cx"] <= x2 and y1 <= hit["cy"] <= y2:
                return cx, cy
    # Fallback: tap near the text itself
    hit = text_hits[0]
    return hit["cx"], hit["cy"] + 40


def main() -> None:
    PLAY.mkdir(parents=True, exist_ok=True)
    CANON.mkdir(parents=True, exist_ok=True)

    print("Launching app…")
    adb("shell", "am", "force-stop", PKG, check=False)
    sleep(0.5)
    adb("shell", "am", "start", "-n", ACTIVITY)
    sleep(3)

    xml = dump()
    if "No deliveries yet" in xml or "Nothing to track yet" in xml or "Active (" not in xml:
        # Prefer offline seed — emulator courier HTTPS is often blocked/flaky.
        try:
            seed_from_backup()
        except Exception as seed_err:
            print(f"Seed backup failed ({seed_err}); falling back to live AWBs…")
            add_shipment("18051676204", "Laptop%scase")
            add_shipment("195042583128342", "Running%sshoes")
            xml = ensure_home()
            if "Active (2)" not in xml and "Active (1)" not in xml:
                print(xml[0:500])
                raise RuntimeError("Shipments not present on home after seeding")

    print("Capturing screens…")
    try:
        ensure_home()
        shot_bin("play_01_home")

        # Open Blue Dart card (richer journey UI for store listing)
        xml = dump()
        tap_xy = find_card_tap(xml, "Laptop case", "Left Chennai", "Blue Dart", "Chennai Airport")
        if tap_xy:
            tap(tap_xy[0], tap_xy[1], wait=1.0)
        else:
            # Lower card in seed order is Blue Dart
            tap(540, 1517, wait=1.0)
        xml = dump()
        detail_ok = any(
            m in xml
            for m in (
                "How it travels",
                "Tracking history",
                "Your package is",
                "Journey summary",
                "Latest facility",
                "Tracking ID",
                "Chennai Airport",
                "Return journey",
                "Laptop case",
            )
        )
        if not detail_ok:
            raise RuntimeError("Detail screen did not open")
        # Shoot immediately — before the offline refresh snackbar appears.
        shot_bin("play_02_detail")

        # Scroll to show Latest facility + Tracking history
        adb("shell", "input", "swipe", "540", "1800", "540", "700", "400")
        sleep(1.0)
        adb("shell", "input", "swipe", "540", "2280", "900", "2280", "250")
        sleep(0.4)
        shot_bin("play_03_timeline")

        # MapLibre tiles need network — briefly leave airplane mode for the map shot.
        restore_network()
        sleep(1.0)

        # Open Map tab, scroll to embedded map, tap expand for full-screen facility map.
        adb("shell", "input", "swipe", "540", "900", "540", "1800", "300")
        sleep(1.0)
        xml = dump()
        map_tab = find(xml, "Map", exact=True) or find(xml, "Journey", exact=True)
        if map_tab:
            tap(map_tab["cx"], map_tab["cy"], wait=2.0)
        else:
            tap(782, 1433, wait=2.0)
        adb("shell", "input", "swipe", "540", "1700", "540", "900", "350")
        sleep(1.2)
        xml = dump()
        expand = find(xml, "Open facility journey")
        if expand:
            tap(expand["cx"], expand["cy"], wait=2.0)
        else:
            tap(980, 1580, wait=2.0)  # top-right expand affordance on embedded map
        sleep(5.0)  # tile fetch
        shot_bin("play_07_map")
        adb("shell", "input", "keyevent", "4")
        sleep(1.0)
        adb("shell", "input", "keyevent", "4")
        sleep(1.2)

        # Re-enable airplane so remaining chrome shots stay offline / stable
        adb("shell", "cmd", "connectivity", "airplane-mode", "enable", check=False)
        sleep(0.5)

        ensure_home()
        xml = dump()
        settings = must_find(xml, "Settings")
        tap(settings["cx"], settings["cy"], wait=2)
        xml = dump()
        if 'text="Settings"' not in xml:
            raise RuntimeError("Settings did not open")
        shot_bin("play_05_settings")
        adb("shell", "input", "keyevent", "4")
        sleep(1.2)

        ensure_home()
        xml = dump()
        more = must_find(xml, "More options")
        tap(more["cx"], more["cy"], wait=1.2)
        xml = dump()
        insights = must_find(xml, "Insight")
        tap(insights["cx"], insights["cy"], wait=2.5)
        xml = dump()
        if "insight" not in xml.lower():
            raise RuntimeError("Insights did not open")
        shot_bin("play_04_insights")
        adb("shell", "input", "keyevent", "4")
        sleep(1.2)

        ensure_home()
        xml = dump()
        add = find(xml, "Track package", prefer_lowest=True)
        if add:
            tap(add["cx"], add["cy"], wait=2)
        else:
            tap(850, 2180, wait=2)
        xml = dump()
        if "Follow a package" not in xml:
            raise RuntimeError("Add screen did not open")
        dismiss = find(xml, "Dismiss")
        if dismiss:
            tap(dismiss["cx"], dismiss["cy"], wait=0.8)
        shot_bin("play_06_add")

        mapping = {
            "play_01_home.png": "home.png",
            "play_02_detail.png": "detail.png",
            "play_03_timeline.png": "detail_timeline.png",
            "play_07_map.png": "journey_map.png",
            "play_06_add.png": "add.png",
            "play_04_insights.png": "insights.png",
            "play_05_settings.png": "settings.png",
        }
        print("Syncing to docs/screenshots…")
        for src_name, dst_name in mapping.items():
            src = PLAY / src_name
            dst = CANON / dst_name
            dst.write_bytes(src.read_bytes())
            print(f"  {dst_name} <- {src_name} ({dst.stat().st_size} bytes)")

        print("Done.")
    finally:
        restore_network()


if __name__ == "__main__":
    main()
