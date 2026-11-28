# ZAR PULSE acceptance — 2026-11-28

Implementation baseline: e79692085e6b7d1bbeeb26a9d09f737157652ded. Follow-up 4fc8721 preserves screenshots before Android test uninstall and uses a stable debug signing certificate.

## Verified baseline

GitHub Actions run 46114652932:

- `testDebugUnitTest`: 34 passed, zero failures (30 engine regressions, 2 aggregation, 2 Telegram parsing).
- `lintDebug`: passed; non-blocking warnings remain, including synchronous persistence and deprecated icons.
- `assembleDebug` and `assembleDebugAndroidTest`: passed.
- `apksigner verify --verbose`: passed.
- API 35 emulator: all 10 device tests passed, including forced foreground-service timeout without crash.
- API 33 emulator: 9 passed; Android-15-only timeout test skipped by version guard.
- Both device jobs originally failed **after tests passed**, while collecting screenshots because the test runner had removed app data. The follow-up copies screenshots into shell-owned temporary storage before uninstall.

## Scenario mapping

| Requirement | Evidence |
|---|---|
| Clean install without source | Empty dashboard Compose/device assertions |
| Upgrade with old cache | Seeded legacy cache and plaintext-secret migration on device; not an APK-to-APK upgrade from every older signature |
| JUST enabled/disabled | Real loopback HTTP Telegram fixture and toggle assertions |
| Tala without API key | Explicit failed test result |
| Valid/broken custom source | HTTP 200 / 500 with extraction and status assertions |
| Offline | Failed request retains cache and marks Cached |
| Manual refresh | Widget/update/boot events make zero requests; explicit refresh makes one |
| 20-second refresh | Real foreground service makes at least two polls |
| Change-only | Equal prices preserve widget render timestamp |
| Widget themes and colors | Actual shared renderer outputs AMOLED, Dark, Light and custom opacity/font/color bitmaps |
| Last source removal | Deleted source cannot supply a current quote |
| Restart/reboot logic | Fresh activity per device test; boot receiver pauses short-interval Live mode |
| Android 13 / 15 | Real CI emulator runs |

## Provider and platform limitations

Live JUST access can be blocked by the network/provider; controlled fixtures verify the parser and URL handling, not guaranteed public endpoint availability. No paid Tala API credential was supplied. OTP is a user-supplied request field. Android background limits prevent a guarantee of unlimited exact sub-minute polling. Existing debug installations with another signing key cannot be upgraded in place with this debug certificate.

Visual review is recorded after the screenshot-preservation workflow completes; no claim of pixel-perfect mockup parity is made before that review.
