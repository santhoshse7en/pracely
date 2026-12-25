# Contributing to Pracely

Thanks for helping. Bug reports, courier fixes and small improvements are all welcome.

## Before you start

- **Bug or courier problem?** [Open an issue](https://github.com/santhoshse7en/pracely/issues/new/choose).
- **Security problem?** Report it privately. See [SECURITY.md](SECURITY.md).
- **Large change?** Open an issue first, so we can agree on the approach before you write code. [`PRODUCT_PRINCIPLES.md`](PRODUCT_PRINCIPLES.md) explains what fits.

**Never post a real tracking number, name, address or phone number** in an issue, commit, screenshot or test fixture. A tracking number is enough to see where someone's package is going. Replace them with made-up values.

## Set up

You need JDK 17 and the Android SDK with platform 37.

```bash
cp local.properties.example local.properties
```

Set `sdk.dir` in that file, then build:

```bash
./gradlew :app:assembleDebug
```

The [proxy](proxy/README.md) is optional. You only need it to track DTDC inside the app.

## Make a change

1. Branch from `develop`, and open your pull request against `develop`.
2. Follow the contract for the area you're changing: [statuses](STATUS_SYSTEM.md), [data model](DATA_MODEL.md), [courier API](API_SPEC.md), [design](DESIGN_SYSTEM.md) or [privacy](PRIVACY.md).
3. Add or update tests. A bug fix needs a test that fails without the fix.
4. If people using the app will notice the change, add a line under **Unreleased** in [`CHANGELOG.md`](CHANGELOG.md).

Three rules have no exceptions:

- Tracking numbers never go into logs.
- A new permission, or any new data leaving the phone, needs an update to [`PRIVACY.md`](PRIVACY.md) and the in-app privacy screens in the same pull request.
- Merchant credentials and API keys never go into the app.

To add a courier, follow [Adding a courier](README.md#adding-a-courier).

## Check your work

Format the code, then run the same checks as CI:

```bash
./gradlew spotlessApply
```

```bash
./gradlew spotlessCheck test detekt :app:lintRelease :app:assembleDebug :app:assembleRelease
```

Run the device tests with an emulator or phone connected:

```bash
./gradlew :app:connectedDebugAndroidTest
```

For proxy changes, run this in `proxy/`:

```bash
npm ci && npm run typecheck && npm test
```

### Check the couriers

This asks each courier's website for a made-up number and checks that the answer still has the shape the app expects:

```bash
PRACELY_LIVE_COURIER_CHECK=true ./gradlew :courier:testDebugUnitTest --tests '*LiveCourierFormatTest' --rerun
```

It needs the internet and also runs every day on GitHub. A failure names the courier: open its website, see what changed, then update the parser and its fixture.

The full definition of done is in [`QUALITY.md`](QUALITY.md).

## AI tools

You can use them; much of Pracely was built that way. You are still responsible for the change: read it, run it and be able to explain it.

## License

Contributions are accepted under the [Apache License 2.0](LICENSE), the same as the rest of the project. By taking part you also agree to the [Code of Conduct](CODE_OF_CONDUCT.md).
