# Play Console — Store listing

Use these strings in Play Console → Main store listing.
Graphics: upload everything in [`store/`](./store/). To rebuild them, run `python3 docs/play/build_store_graphics.py`.

---

## App name (≤30 characters)

```text
Pracely: Parcel Tracker
```

Store title only. The name under the icon on the phone stays `Pracely`.

## Short description (≤80 characters)

```text
Track parcels from Indian couriers in one app. No account. No ads.
```

## Full description

```text
Pracely keeps all your deliveries in one place. Add a tracking number once, then follow the package from pickup to your door without switching between courier websites.

It is built for India, works without an account, and shows no ads.

TRACK IN SECONDS
• Paste a tracking number or link, or share a delivery message to Pracely
• The courier is detected for you
• Name each package so it is easy to recognise

FOLLOW EVERY STEP
• See the current status, latest location and expected delivery date when the courier or your delivery message gives one
• Read a clear timeline of every facility scan
• View the journey on a map, based on courier scans (not live GPS)
• Get notified when a delivery moves, with an option to hide details on the lock screen

STAY ORGANISED
• See what arrives today, tomorrow and later as soon as you open the app
• Find finished, favourite and archived packages in one list
• Search across all your deliveries
• See how long each courier usually takes to reach you
• Light, dark and system themes

PRIVATE BY DESIGN
• Your delivery history is stored on your phone, not on our servers
• No SMS permission: Pracely only reads text you paste or share
• No analytics or advertising trackers
• Export or delete your data at any time

To fetch updates, Pracely sends the tracking number to the courier. Opening the map loads map images from OpenFreeMap.

SUPPORTED COURIERS
Track in the app: Delhivery, Ekart, Blue Dart, Shadowfax, Valmo, Gati, Allcargo, Shree Maruti, Trackon and Zopoxo.
Save in the app and check on the courier's website: DTDC, India Post, ST Courier and Xpressbees.

Pracely is an independent app and is not affiliated with any courier. Courier names belong to their owners.

Questions or feedback: santhoshse7en@gmail.com
```

## Category

```text
Tools
```

(or Productivity — pick one and keep consistent)

## Contact email

```text
santhoshse7en@gmail.com
```

## Privacy policy URL

```text
https://santhoshse7en.github.io/pracely-pages/privacy/
```

Website (About):

```text
https://santhoshse7en.github.io/pracely-pages/
```

Developer / GitHub:

```text
https://github.com/santhoshse7en
```

Must return HTTP 200 before submitting for review. See [`../legal/DEPLOY.md`](../legal/DEPLOY.md).

## Content rating

Answer the IARC questionnaire honestly:

- No user-generated public content
- No gambling / violence / mature themes
- Utility / tools app

## Graphic assets checklist

| Asset | Size | File |
|-------|------|------|
| App icon | 512×512 | `store/icon.png` |
| Feature graphic | 1024×500 | `store/feature_graphic.png` |
| Phone screenshots, in this order | 1080×1920 | `store/01_home.png` to `store/06_privacy.png` |

## What’s new (2.0.0 draft, ≤500 characters)

Use this when 2.0.0 is uploaded, not before. If Trackon still hasn't updated with a real package, leave it out here and in the description above.

```text
A new Pracely, built around one question: when does it arrive?

• Home shows what comes today, tomorrow and later
• Paste a delivery message to add a package with its arrival date
• Track a number you just copied with one tap
• The full journey on one clear line
• Add notes and choose which updates you get
• More couriers: Trackon and Zopoxo in the app
• New logo and design, with two panes on tablets

Xpressbees packages now open on their website. Your saved packages stay.
```

## What’s new (1.0.6, live now)

```text
• Refreshing several deliveries is faster
• Search now finds delivered and archived packages
• Deleted a package by mistake? You can undo it
• Delivery statuses are easier to read
• Removed location permissions the app never needed
• Clearer privacy wording, plus fixes for refresh and the journey map
```
