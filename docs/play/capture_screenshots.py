#!/usr/bin/env python3
"""Take every Pracely screenshot from made-up shipments on an emulator.

Writes docs/screenshots (docs), docs/play/screenshots (the same pictures under
Play names) and docs/play/store/raw (used by build_store_graphics.py).

Needs a 1080x2400 emulator with the debug app installed. The debug app's data is
erased first, so this refuses to run on a phone. Airplane mode is on except for
the map, so the made-up numbers are never looked up with a courier.

With --no-map the emulator stays in airplane mode, also afterwards, and keeps the old map picture.

Usage: [ANDROID_SERIAL=emulator-5554] capture_screenshots.py [--no-map]
"""

from __future__ import annotations

import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PLAY = Path(__file__).resolve().parent
DOCS = PLAY.parent / "screenshots"
COPIES = PLAY / "screenshots"
RAW = PLAY / "store/raw"

ADB = shutil.which("adb") or os.path.join(os.environ.get("ANDROID_HOME", ""), "platform-tools", "adb")
SERIAL = os.environ.get("ANDROID_SERIAL", "emulator-5554")
PKG = "com.pracely.android.debug"
ACTIVITY = f"{PKG}/com.pracely.android.MainActivity"
PACKAGE = "Wireless headphones"


def adb(*args: str, stdin: bytes | None = None) -> bytes:
    return subprocess.run([ADB, "-s", SERIAL, *args], check=True, capture_output=True, input=stdin).stdout


def shell(command: str, wait: float = 0.0) -> str:
    out = adb("shell", command).decode(errors="ignore")
    time.sleep(wait)
    return out


def labels() -> list[tuple[str, int, int]]:
    """Every text or description on screen, with its centre."""
    shell("uiautomator dump /sdcard/ui.xml")
    found = []
    for node in ET.fromstring(adb("exec-out", "cat", "/sdcard/ui.xml")).iter("node"):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
        for label in (node.get("text"), node.get("content-desc")):
            if label:
                found.append((label, (x1 + x2) // 2, (y1 + y2) // 2))
    return found


def wait_for(label: str, timeout: float = 20) -> tuple[int, int]:
    end = time.time() + timeout
    while time.time() < end:
        for text, x, y in labels():
            if text == label:
                return x, y
        time.sleep(0.5)
    raise RuntimeError(f"Not on screen: {label!r}")


def tap(label: str, wait: float = 1.5) -> None:
    x, y = wait_for(label)
    shell(f"input tap {x} {y}", wait)


def back() -> None:
    shell("input keyevent 4", 1.5)


def scroll_to_top_of_screen(label: str, target: int) -> None:
    """Drag slowly, so the list stops where the finger does."""
    _, y = wait_for(label)
    # Android ignores the first few pixels of a drag.
    shell(f"input swipe 1040 {y} 1040 {target - 20} 1500", 1.5)


def shot(*targets: Path) -> None:
    png = adb("exec-out", "screencap", "-p")
    for target in targets:
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(png)
        print(f"  {target.relative_to(PLAY.parent)}")


def airplane(on: bool) -> None:
    shell(f"cmd connectivity airplane-mode {'enable' if on else 'disable'}", 1)


def clean_status_bar(on: bool) -> None:
    demo = "am broadcast -a com.android.systemui.demo -e command"
    if not on:
        shell(f"{demo} exit")
        return
    shell("settings put global sysui_demo_allowed 1")
    for command in (
        "enter",
        "clock -e hhmm 1000",
        "battery -e level 100 -e plugged false",
        "network -e wifi hide -e mobile hide -e airplane hide",
        "notifications -e visible false",
    ):
        shell(f"{demo} {command}")


def load_demo_data() -> None:
    shell(f"pm clear {PKG}")
    if "POST_NOTIFICATIONS" in shell(f"dumpsys package {PKG}"):
        shell(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS")
    with tempfile.TemporaryDirectory() as folder:
        data = Path(folder) / "demo.json"
        subprocess.run([sys.executable, str(PLAY / "store_demo_data.py"), str(data)], check=True)
        adb("shell", f"run-as {PKG} sh -c 'mkdir -p files && cat > files/demo.json'", stdin=data.read_bytes())
    shell(f"am start -n {ACTIVITY} --es pracely_import_backup /data/data/{PKG}/files/demo.json", 3)
    # The first start may show an introduction.
    for label, *_ in labels():
        if label in ("Skip", "Get started"):
            tap(label)
            break
    wait_for(PACKAGE)
    # Start again, so the list is not still moving from the import.
    shell(f"am force-stop {PKG}")
    shell(f"am start -n {ACTIVITY}", 4)
    wait_for(PACKAGE)


def scroll_until(label: str) -> None:
    for _ in range(6):
        # Stay above the button at the bottom, which covers the end of the list.
        if any(text == label and y < 2050 for text, _, y in labels()):
            return
        shell("input swipe 1040 1600 1040 900 600", 1.5)
    raise RuntimeError(f"Not in the list: {label!r}")


def capture_map() -> None:
    airplane(False)
    time.sleep(5)
    tap("See on map", 12)  # time for the map to load
    if any(text == "The map couldn't load" for text, *_ in labels()):
        print("  The map didn't load, so its old picture stays. Try a network that doesn't inspect traffic.")
    else:
        shot(DOCS / "journey_map.png", COPIES / "play_07_map.png")
    airplane(True)
    back()


def capture(with_map: bool) -> None:
    # A number copied earlier would change the button at the bottom.
    if any(text == "Dismiss" for text, *_ in labels()):
        tap("Dismiss")
    shot(DOCS / "home.png", COPIES / "play_01_home.png", RAW / "home.png")

    tap(PACKAGE, 3)
    wait_for("Journey")
    shot(DOCS / "detail.png", COPIES / "play_02_detail.png", RAW / "detail.png")
    scroll_to_top_of_screen("Journey", 380)
    shot(DOCS / "detail_timeline.png", COPIES / "play_03_timeline.png", RAW / "timeline.png")

    if with_map:
        capture_map()
    back()

    tap("Settings")
    shot(DOCS / "settings.png", COPIES / "play_05_settings.png")
    scroll_until("On this phone only")
    tap("On this phone only", 2)
    shot(RAW / "privacy.png")
    back()
    back()

    scroll_until("Delivery times")
    tap("Delivery times", 2)
    shot(DOCS / "insights.png", COPIES / "play_04_insights.png", RAW / "insights.png")
    back()

    tap("Track package", 2)
    tap("Tracking number")
    shell("input text 100200300400504", 2)
    back()  # close the keyboard
    shot(DOCS / "add.png", COPIES / "play_06_add.png", RAW / "add.png")


def main() -> None:
    if not SERIAL.startswith("emulator-"):
        sys.exit(f"{SERIAL} is not an emulator, and this erases the debug app's data.")
    with_map = "--no-map" not in sys.argv[1:]
    airplane(True)
    clean_status_bar(True)
    try:
        load_demo_data()
        capture(with_map)
    finally:
        clean_status_bar(False)
        if with_map:
            airplane(False)


if __name__ == "__main__":
    main()
