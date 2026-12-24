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

Optional Macrobenchmark: `:baselineprofile` module — generate Baseline Profile before Production for a more stable cold start.

## Pass / fail

- [ ] p50 cold → interactive ≤ 1.0 s on a mid-range phone (e.g. 6–8 GB RAM, last 3 years)
- [ ] Home list scrolls without obvious jank after first frame
- [ ] Result recorded in release notes / checklist note

This is a **manual ship gate**, not an automated CI assert yet.
