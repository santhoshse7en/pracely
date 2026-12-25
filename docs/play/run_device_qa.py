#!/usr/bin/env python3
"""Smoke Device QA for Delhivery / Ekart / Blue Dart on a connected Android device."""

from __future__ import annotations

import json
import os
import re
import shutil
import subprocess
import time
from dataclasses import asdict, dataclass
from pathlib import Path

ADB = shutil.which("adb") or os.path.join(os.environ.get("ANDROID_HOME", ""), "platform-tools", "adb")
PKG = "com.pracely.android.debug"
ACTIVITY = f"{PKG}/com.pracely.android.MainActivity"
UI = Path("/tmp/pracely-qa-ui.xml")
OUT = Path(__file__).resolve().parent / "DEVICE_QA_RESULTS.json"

# A real tracking number reveals someone's delivery, so none are kept in this repo.
# Pass live ones in the environment; couriers without one are skipped.
CASES = [
    {"courier": courier, "tracking": os.environ[var].strip(), "title": title}
    for courier, var, title in (
        ("Blue Dart", "PRACELY_QA_BLUEDART", "QA%ssBlueDart"),
        ("Delhivery", "PRACELY_QA_DELHIVERY", "QA%ssDelhivery"),
        ("Ekart", "PRACELY_QA_EKART", "QA%ssEkart"),
    )
    if os.environ.get(var, "").strip()
]


@dataclass
class CourierResult:
    courier: str
    tracking: str
    detect_ok: bool
    refresh_timeline_ok: bool
    detail_ok: bool
    notes: str


def adb(*args: str, check: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        [ADB, *args],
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
    adb("shell", "input", "text", value)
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


def find(xml: str, needle: str, *, exact: bool = False, prefer_lowest: bool = False):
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
        cands.append(n)
    if not cands:
        return None
    if prefer_lowest:
        cands.sort(key=lambda n: n["y1"])
        return cands[-1]
    cands.sort(key=lambda n: (n["click"], n["area"]), reverse=True)
    return cands[0]


def dismiss_notification_prompt(xml: str | None = None) -> str:
    xml = xml or dump()
    for label in ("Don't allow", "Don’t allow", "No thanks", "Not now"):
        n = find(xml, label)
        if n:
            tap(n["cx"], n["cy"], wait=1.0)
            return dump()
    # Fallback coords for standard Android permission dialog on 1080x2400
    if "send you notifications" in xml.lower() or "Allow Pracely" in xml:
        tap(540, 1480, wait=1.0)  # often Don't allow / secondary
        xml2 = dump()
        if "send you notifications" in xml2.lower():
            tap(540, 1360, wait=1.0)
            return dump()
        return xml2
    return xml


def ensure_home() -> str:
    adb("shell", "am", "start", "-n", ACTIVITY, check=False)
    sleep(2)
    xml = dismiss_notification_prompt()
    for _ in range(4):
        if 'text="Deliveries"' in xml or "No deliveries yet" in xml:
            return xml
        adb("shell", "input", "keyevent", "4")
        sleep(1)
        xml = dismiss_notification_prompt()
    adb("shell", "am", "start", "-n", ACTIVITY)
    sleep(2)
    return dismiss_notification_prompt()


def open_add() -> None:
    xml = ensure_home()
    btn = find(xml, "Track package", prefer_lowest=True) or find(xml, "Track a package")
    if btn:
        tap(btn["cx"], btn["cy"])
    else:
        tap(850, 2180)
    sleep(1.5)


def add_and_open(case: dict) -> CourierResult:
    courier = case["courier"]
    tracking = case["tracking"]
    title = case["title"]
    notes: list[str] = []

    print(f"\n=== {courier} ({tracking}) ===")
    open_add()
    xml = dump()
    field = find(xml, "Tracking number")
    if not field:
        return CourierResult(courier, tracking, False, False, False, "Add screen missing tracking field")
    tap(540, min(field["cy"] + 40, 780))
    sleep(0.4)
    text(tracking)
    sleep(1.0)

    xml = dump()
    if tracking.upper() not in xml.upper():
        tap(540, 780)
        text(tracking)
        sleep(1.0)
        xml = dump()

    # Optional name
    name = find(xml, "Package name")
    if name:
        tap(540, name["cy"] + 40)
        text(title)

    # Prefer auto-detect; tap courier chip if visible
    xml = dump()
    chip = find(xml, courier, exact=True)
    if chip:
        tap(chip["cx"], chip["cy"], wait=0.8)
        notes.append("tapped courier chip")
    else:
        notes.append("courier chip not tapped (auto-detect)")

    xml = dismiss_notification_prompt()
    cta = find(xml, "Track package", prefer_lowest=True)
    if not cta:
        return CourierResult(courier, tracking, False, False, False, "Track CTA missing")
    tap(cta["cx"], cta["cy"], wait=2)
    xml = dismiss_notification_prompt()
    # Permission can appear after tapping Track — dismiss and tap CTA again if still on Add
    if "Follow a package" in xml or "Tracking number" in xml:
        cta2 = find(xml, "Track package", prefer_lowest=True)
        if cta2:
            tap(cta2["cx"], cta2["cy"], wait=8)
        else:
            sleep(6)
    else:
        sleep(6)

    xml = dismiss_notification_prompt()
    # Wait extra if still loading
    for _ in range(6):
        if "How it travels" in xml or "Tracking ID" in xml or "In transit" in xml or "Delivered" in xml:
            break
        if "couldn't" in xml.lower() or "not found" in xml.lower() or "Try again" in xml:
            break
        sleep(3)
        xml = dismiss_notification_prompt()

    lower = xml.lower()
    detect_ok = courier.lower() in lower or tracking[-4:] in xml or tracking.upper() in xml
    detail_ok = (
        "How it travels" in xml
        or "Tracking ID" in xml
        or "Timeline" in xml
        or "scans" in lower
    )
    # Refresh timeline: pull events present / status not empty-error
    error_like = any(
        s in lower
        for s in (
            "not found",
            "couldn't find",
            "could not",
            "something went wrong",
            "no tracking",
            "invalid tracking",
        )
    )
    refresh_ok = detail_ok and not error_like and (
        "In transit" in xml
        or "Delivered" in xml
        or "Returning" in xml
        or "Picked" in xml
        or "Timeline" in xml
        or "scans" in lower
        or "Updated" in xml
    )

    # Capture evidence screenshot
    shot = Path(f"/tmp/pracely-qa-{courier.replace(' ', '_').lower()}.png")
    proc = subprocess.run(
        [ADB, "exec-out", "screencap", "-p"],
        check=True,
        capture_output=True,
    )
    shot.write_bytes(proc.stdout)
    notes.append(f"screenshot={shot}")

    # Back home for next
    adb("shell", "input", "keyevent", "4")
    sleep(1.2)
    ensure_home()

    result = CourierResult(
        courier=courier,
        tracking=tracking,
        detect_ok=detect_ok,
        refresh_timeline_ok=refresh_ok,
        detail_ok=detail_ok,
        notes="; ".join(notes),
    )
    print(
        f"  detect={detect_ok} detail={detail_ok} refresh={refresh_ok} notes={result.notes}"
    )
    return result


def main() -> None:
    if not CASES:
        raise SystemExit(
            "Set at least one of PRACELY_QA_BLUEDART, PRACELY_QA_DELHIVERY, PRACELY_QA_EKART"
        )
    # Prefer whatever device is connected
    devices = adb("devices").stdout.strip().splitlines()[1:]
    serials = [d.split()[0] for d in devices if d.strip() and "device" in d and "offline" not in d]
    if not serials:
        raise SystemExit("No Android device/emulator connected")
    print("Using device(s):", serials)
    print("NOTE: DEVICE_QA prefers a physical phone; current run uses:", serials[0])

    # Fresh data for clean detect path
    adb("shell", "am", "force-stop", PKG, check=False)
    adb("shell", "pm", "clear", PKG, check=False)
    sleep(1)
    # Avoid system notification dialog blocking Track CTA after clear
    adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS", check=False)
    adb("shell", "am", "start", "-n", ACTIVITY)
    sleep(3)
    dismiss_notification_prompt()

    results = [add_and_open(c) for c in CASES]
    payload = {
        "device": serials[0],
        "package": PKG,
        "build_note": "debug build (Internal AAB not installed yet)",
        "results": [{**asdict(r), "tracking": "redacted"} for r in results],
        "all_pass": all(r.detect_ok and r.refresh_timeline_ok and r.detail_ok for r in results),
    }
    OUT.write_text(json.dumps(payload, indent=2) + "\n")
    print("\nWrote", OUT)
    print("ALL_PASS=", payload["all_pass"])
    for r in results:
        status = "PASS" if (r.detect_ok and r.refresh_timeline_ok and r.detail_ok) else "FAIL"
        print(f"  {status}  {r.courier}")


if __name__ == "__main__":
    main()
