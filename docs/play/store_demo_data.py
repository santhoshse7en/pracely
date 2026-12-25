#!/usr/bin/env python3
"""Write demo shipments for Play Store screenshots, dated relative to now.

Tracking numbers are made up. Keep the emulator in airplane mode while the data
is loaded, so the app never looks them up with a real courier.

Usage: store_demo_data.py OUTPUT.json
"""

from __future__ import annotations

import json
import sys
import time
from datetime import datetime, timedelta

HOUR = 3_600_000
NOW = int(time.time() * 1000)


def day_at(days, hour):
    """`hour` o'clock on the day `days` from today."""
    day = datetime.now().replace(hour=hour, minute=0, second=0, microsecond=0) + timedelta(days=days)
    return int(day.timestamp() * 1000)


def shipment(number, courier, title, status, scans, *, eta=None, favorite=False):
    """`scans` is [(hours ago, status, description, location)], oldest first."""
    events = [
        {
            "event_time": NOW - int(ago * HOUR),
            "received_at": NOW - int(ago * HOUR),
            "status": st,
            "description": text,
            "location": place,
            "raw_status": text,
            "sort_key": i,
            "fingerprint": f"{number}-{i}",
        }
        for i, (ago, st, text, place) in enumerate(scans)
    ]
    last = events[-1]
    return {
        "tracking_number": number,
        "courier_id": courier,
        "title": title,
        "status": status,
        "is_favorite": favorite,
        "eta_at": eta,
        "created_at": events[0]["event_time"],
        "updated_at": last["event_time"],
        "delivered_at": last["event_time"] if status == "DELIVERED" else None,
        "last_refreshed_at": NOW,
        "last_known_location": last["location"],
        "events": events,
    }


def delivered(number, courier, title, ago_h, took_h, start, middle, end):
    begin = ago_h + took_h
    return shipment(number, courier, title, "DELIVERED", [
        (begin, "PICKED_UP", "Shipment picked up", start),
        (ago_h + took_h * 0.5, "AT_HUB", "Arrived at facility", middle),
        (ago_h + 5, "OUT_FOR_DELIVERY", "Out for delivery", end),
        (ago_h, "DELIVERED", "Delivered", end),
    ])


SHIPMENTS = [
    shipment("10020030040", "bluedart", "Wireless headphones", "AT_HUB", [
        (46, "PICKED_UP", "Shipment picked up", "Mumbai"),
        (40, "AT_HUB", "Arrived at facility", "Mumbai"),
        (30, "IN_TRANSIT", "Departed facility", "Pune"),
        (16, "AT_HUB", "Arrived at facility", "Hyderabad"),
        (2, "AT_HUB", "Arrived at facility", "Bengaluru"),
    ], eta=day_at(1, 18), favorite=True),
    shipment("100200300400500", "delhivery", "Running shoes", "OUT_FOR_DELIVERY", [
        (50, "PICKED_UP", "Shipment picked up", "Delhi"),
        (28, "AT_HUB", "Arrived at facility", "Nagpur"),
        (9, "AT_HUB", "Arrived at facility", "Bengaluru"),
        (1.2, "OUT_FOR_DELIVERY", "Out for delivery", "Bengaluru"),
    ], eta=day_at(0, 21)),
    shipment("SF10020030040KA", "shadowfax", "Coffee beans", "IN_TRANSIT", [
        (20, "PICKED_UP", "Shipment picked up", "Coimbatore"),
        (5, "IN_TRANSIT", "Departed facility", "Coimbatore"),
    ], eta=day_at(2, 18)),
    delivered("100200300400501", "delhivery", "Desk lamp", 30, 52, "Delhi", "Nagpur", "Bengaluru"),
    delivered("100200300400502", "delhivery", "Backpack", 98, 71, "Jaipur", "Mumbai", "Bengaluru"),
    delivered("10020030041", "bluedart", "Phone case", 150, 27, "Chennai", "Chennai Airport", "Bengaluru"),
    delivered("10020030042", "bluedart", "Mechanical keyboard", 220, 47, "Mumbai", "Pune", "Bengaluru"),
    delivered("SF10020030041KA", "shadowfax", "Water bottle", 300, 76, "Ahmedabad", "Hyderabad", "Bengaluru"),
    delivered("100200300400503", "delhivery", "Notebook set", 380, 60, "Kolkata", "Hyderabad", "Bengaluru"),
]

if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    with open(sys.argv[1], "w", encoding="utf-8") as out:
        json.dump({"version": 1, "exported_at": NOW, "app_version": "1.0.4", "shipments": SHIPMENTS}, out, indent=2)
