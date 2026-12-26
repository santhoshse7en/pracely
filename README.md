<p align="center">
  <img src="docs/play/store/feature_graphic.png" alt="Pracely: every delivery in one place. Private package tracking for India." width="100%">
</p>

<h1 align="center">Pracely</h1>

<p align="center">
  <strong>A local-first delivery tracker for India.</strong><br>
  Your delivery history stays on your phone. Not in our database.
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.pracely.android"><img alt="Get it on Google Play" src="https://img.shields.io/badge/Google_Play-Download-0F766E?logo=googleplay&logoColor=white"></a>
  <img alt="Version 1.0.6" src="https://img.shields.io/badge/version-1.0.6-1E3A8A">
  <img alt="Android 8.0 and later" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin 2.4" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white">
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.pracely.android">Google Play</a> ·
  <a href="https://santhoshse7en.github.io/pracely-pages/">Website</a> ·
  <a href="https://santhoshse7en.github.io/pracely-pages/privacy/">Privacy policy</a> ·
  <a href="ROADMAP.md">Roadmap</a>
</p>

---

Shop online in India and your packages end up spread across half a dozen courier websites. Pracely puts them in one Android app: paste a tracking number, and follow the package to your door. No account, no ads, no analytics.

It is designed, built and maintained by one independent developer, with AI coding tools doing a lot of the typing. [More on that below](#how-its-built).

<p align="center">
  <img src="docs/play/store/01_home.png" alt="Home screen with today's arrival first" width="24%">
  <img src="docs/play/store/02_detail.png" alt="A package, with its arrival day and journey" width="24%">
  <img src="docs/play/store/03_timeline.png" alt="Tracking timeline" width="24%">
  <img src="docs/play/store/05_insights.png" alt="Delivery times by courier" width="24%">
</p>

## Features

- **Paste or share to track.** Drop in a tracking number, a link or a whole delivery message. Pracely finds the courier, merchant and order ID on the device, and the arrival date when the message promises one.
- **A timeline you can read.** Raw courier scans become plain language, with a journey replay and a map of the facilities your package passed through.
- **Quiet notifications.** Updates when a delivery moves, with details hidden on the lock screen by default.
- **Arrivals first.** Home answers "when?" without a tap: today, tomorrow, later, and anything that needs attention.
- **Easy to organise.** Everything finished, favourite or archived is in one searchable list, with swipe actions.
- **Delivery times.** How long each courier usually takes to reach you, worked out on the phone.
- **Your data, portable.** Export and import as JSON, or delete everything from Settings.

## Privacy by architecture

| | |
|---|---|
| **Stored on your phone** | Your full delivery history, in a local database excluded from cloud backup |
| **Sent to fetch an update** | The tracking number, to the courier |
| **Sent when you open the map** | Map tile requests, to OpenFreeMap |
| **Never requested** | SMS, contacts, location or camera permission |

The full contract is in [`PRIVACY.md`](PRIVACY.md).

## Supported couriers

Pracely recognises 14 couriers and tracks 10 of them inside the app.

| Support | Couriers |
|---|---|
| **Tracks in the app** | Delhivery, Ekart, Blue Dart, Shadowfax, Valmo, Gati, Allcargo, Shree Maruti, Trackon, Zopoxo |
| **Opens the courier's website** | DTDC, India Post, ST Courier, Xpressbees |

DTDC can also track in the app through the optional [proxy](proxy/README.md), which keeps merchant credentials on the server and out of the APK.

Pracely is not affiliated with any courier. Courier names belong to their owners.

## How it's built

Pracely is vibe-coded, with guardrails. AI tools make it possible for one person to move quickly; these keep the result dependable:

- **Written contracts first.** Statuses, data model, courier API and privacy rules live in this repo, and code has to follow them.
- **Real tests.** Courier parsers run against saved response fixtures, and database upgrades are tested from every past version.
- **CI on every pull request.** Unit and device tests, formatting, Detekt, Android Lint, proxy checks, secret scanning, and debug and release builds.
- **A daily courier check.** It warns when a courier's website stops answering the way the app expects.
- **A short list of principles.** Reliability beats courier count. See [`PRODUCT_PRINCIPLES.md`](PRODUCT_PRINCIPLES.md).

### Stack

Kotlin · Jetpack Compose · Material 3 · Hilt · Room · DataStore · Paging 3 · WorkManager · OkHttp · MapLibre

### Modules

| Module | Responsibility |
|---|---|
| [`:app`](app) | Screens, view models and navigation |
| [`:core`](core) | Database, preferences, networking, notifications, background refresh and shared UI |
| [`:domain`](domain) | Models, message extraction, insights and user-facing copy, with no Android framework dependency |
| [`:courier`](courier) | One provider per courier, behind a shared contract |
| [`:baselineprofile`](baselineprofile) | Startup benchmark and baseline profile |

The optional [`proxy/`](proxy) is a separate, stateless Node service.

## Getting started

You need JDK 17 and the Android SDK with platform 37.

```bash
cp local.properties.example local.properties
```

Set `sdk.dir` in that file to your Android SDK path, then build:

```bash
./gradlew :app:assembleDebug
```

Run the tests and static analysis:

```bash
./gradlew spotlessCheck test detekt
```

For in-app DTDC tracking, run the [proxy](proxy/README.md) and set `pracely.proxy.baseUrl` in `local.properties`. For signed release builds, follow [`RELEASE_SIGNING.md`](docs/play/RELEASE_SIGNING.md).

### Adding a courier

1. Read the provider contract in [`API_SPEC.md`](API_SPEC.md) and the statuses in [`STATUS_SYSTEM.md`](STATUS_SYSTEM.md).
2. Use the [Delhivery provider](courier/src/main/kotlin/com/pracely/courier/delhivery) as the reference.
3. Add a provider, a status mapper, and tests with saved response fixtures.
4. Never put merchant secrets in the app.

## What's next

- Home screen widget
- Barcode scanner
- Encrypted backup
- In-app tracking for more couriers

Details are in [`ROADMAP.md`](ROADMAP.md).

## Contributing

Bug reports, courier fixes and pull requests are welcome. Start with [`CONTRIBUTING.md`](CONTRIBUTING.md), and please follow the [Code of Conduct](CODE_OF_CONDUCT.md). Report security problems privately, as described in [`SECURITY.md`](SECURITY.md).

**Never post a real tracking number**, because it can reveal someone's delivery.

## Documentation

| Topic | Documents |
|---|---|
| **Product** | [Principles](PRODUCT_PRINCIPLES.md) · [Roadmap](ROADMAP.md) · [Privacy](PRIVACY.md) |
| **Contracts** | [Architecture](ARCHITECTURE.md) · [Statuses](STATUS_SYSTEM.md) · [Data model](DATA_MODEL.md) · [Courier API](API_SPEC.md) · [Quality](QUALITY.md) |
| **Design** | [Design system](DESIGN_SYSTEM.md) · [Brand assets](brand/README.md) |
| **Release** | [Changelog](CHANGELOG.md) · [Release signing](docs/play/RELEASE_SIGNING.md) · [Play Store pack](docs/play/README.md) · [Launch checklist](docs/play/LAUNCH_CHECKLIST.md) · [Legal pages](docs/legal/DEPLOY.md) |
| **History** | [Archived plans and reviews](docs/archive/README.md), no longer maintained |

## License

Copyright 2026 M Santhosh Kumar. Licensed under the [Apache License 2.0](LICENSE).

Courier names and logos belong to their owners and are not covered by this license, nor are the
Pracely name and logo. They are here only to identify the services and the app.

Third-party notices are on the [licenses page](https://santhoshse7en.github.io/pracely-pages/licenses/).

---

<p align="center">
  Built with care in India by <a href="https://github.com/santhoshse7en">M Santhosh Kumar</a>, independent Android developer.
</p>
