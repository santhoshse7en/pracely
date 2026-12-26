# Cold-start measurement (mid-range)

Budget from [`QUALITY.md`](../../QUALITY.md):

| Metric | Target |
|--------|--------|
| Cold → first Home list frame (warm DB) | ≤ **500 ms** p50 |
| Cold → interactive | ≤ **1.0 s** p50 |

## How to measure (device)

1. Install **release** (or benchmark) build — not debug.
2. Force-stop Pracely.
3. Clear recent apps.
4. Start with:

```bash
adb shell am start-activity -W -n com.pracely.android/.MainActivity
```

Note `TotalTime` / `WaitTime` from the output. Repeat 5× after the first (discard cold JIT warmup if needed); record p50.

The Baseline Profile covers launch, adding a package and reading it. It is checked in under `app/src/release/generated/baselineProfiles/`. Generate it again before a release that changes those screens, on a phone or emulator running Android 13 or later, with no DTDC proxy set in `local.properties`:

```bash
./gradlew :app:generateReleaseBaselineProfile
```

## Emulator results

Measured before the redesign, with the profile of that time. Not a pass: the target is for a phone. These only show the direction.

25 December 2026, benchmark build, Android 15 arm64 emulator on a Mac, no packages saved, `TotalTime` over 10 cold starts after one discarded:

| Baseline Profile | p50 | Range |
|---|---|---|
| Not compiled | 416 ms | 355–724 ms |
| Compiled | 350 ms | 276–373 ms |

`TotalTime` stops at the first frame, so it doesn't cover "interactive".

## Pass / fail

- [ ] p50 cold → interactive ≤ 1.0 s on a mid-range phone (e.g. 6–8 GB RAM, last 3 years)
- [ ] Home list scrolls without obvious jank after first frame
- [ ] Result recorded in release notes / checklist note

This is a **manual ship gate**, not an automated CI assert yet.
