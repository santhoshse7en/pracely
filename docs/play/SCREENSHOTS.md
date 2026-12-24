# Play Store phone screenshots

**For the store listing, upload the captioned set in [`store/`](./store/).** Its unedited captures are in `store/raw/`, taken with [`store_demo_data.py`](./store_demo_data.py), and [`build_store_graphics.py`](./build_store_graphics.py) adds the captions. The older plain captures below are for docs only.

All images are **1080×2400** (phone). Upload order recommended for Main store listing.

**Canonical latest copies:** [`../screenshots/`](../screenshots/)  
**Play-prefixed copies:** [`screenshots/`](./screenshots/)

| # | Canonical (`docs/screenshots/`) | Play copy | Feature shown |
|---|---------------------------------|-----------|----------------|
| 1 | `home.png` | `play_01_home.png` | Home — multi-courier cards, progress rails, next-stop brief |
| 2 | `detail.png` | `play_02_detail.png` | Detail — status hero (“Your package is in…”), journey summary, AWB change |
| 3 | `detail_timeline.png` | `play_03_timeline.png` | Timeline — Latest facility, replay, Tracking history / facility scans |
| 4 | `journey_map.png` | `play_07_map.png` | Facility journey map (hubs only — not live GPS) |
| 5 | `add.png` | `play_06_add.png` | Add / follow a package — private-by-default |
| 6 | `insights.png` | `play_04_insights.png` | Insights — calculated on-device |
| 7 | `settings.png` | `play_05_settings.png` | Settings — local-first privacy, notifications |

Also ready:

- Feature graphic: [`feature-graphic.png`](./feature-graphic.png) (1024×500)
- High-res icon: [`store/icon.png`](./store/icon.png) (512×512)

## Regenerate

```bash
# Emulator `pracely_test` running; debug APK installed
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm clear com.pracely.android.debug
python3 docs/play/capture_screenshots.py
```

Uses debug-only seed (`--ez pracely_seed_screenshots true` + `app/src/debug/assets/screenshot_seed_backup.json`) so captures stay stable when courier HTTPS is flaky. Source of truth for seed data: [`screenshot_seed_backup.json`](./screenshot_seed_backup.json).

## Play Console

1. Main store listing → Phone screenshots → upload **at least 2**, preferably all 7 above in order.  
2. Feature graphic → `feature-graphic.png`  
3. High-res icon → `store/icon.png`
