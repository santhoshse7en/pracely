# Play Store pictures

**Upload the captioned set in [`store/`](./store/).** Every picture comes from made-up shipments in [`store_demo_data.py`](./store_demo_data.py), dated relative to today.

| Folder | What it is |
|--------|------------|
| [`store/`](./store/) | Six captioned phone pictures, `feature_graphic.png` (1024×500) and `icon.png` (512×512) |
| [`store/raw/`](./store/raw/) | The uncaptioned pictures those are made from |
| [`../screenshots/`](../screenshots/) | Plain 1080×2400 pictures for the docs |
| [`screenshots/`](./screenshots/) | The same plain pictures under numbered names |

## Take them again

Retake them whenever a screen in them changes. You need a 1080×2400 emulator in light mode. The script erases the debug app's data and refuses to run on a phone.

```bash
./gradlew :app:assembleDebug
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
ANDROID_SERIAL=emulator-5554 python3 docs/play/capture_screenshots.py
python3 docs/play/build_store_graphics.py
```

The map needs a network that doesn't inspect traffic. Where one does, the script keeps the old map picture and says so.

The last command needs macOS, Google Chrome and Pillow. With `--icon` it rebuilds only `icon.png`, which also works on Windows with Edge.

## Play Console

1. Main store listing → Phone screenshots → upload `store/01_home.png` to `store/06_privacy.png` in order
2. Feature graphic → `store/feature_graphic.png`
3. High-res icon → `store/icon.png`
