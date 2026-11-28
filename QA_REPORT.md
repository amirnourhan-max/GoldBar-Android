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

## Final visual review and delivery

APK source commit: `774a822213dd607254981ae71de72ffbf48aaefc`.
CI: https://github.com/amirnourhan-max/GoldBar-Android/actions/runs/46176921071
APK SHA-256: `ed26c686dd26eb8d6fdaed29edd8a2a7c6dfb2ad0c9736a36398e24568fdbef5`
APK size: 17,346,074 bytes; signature verified by apksigner (v2).

Actual API 35 screenshots were opened and reviewed against the supplied mockups. Review found black inherited text on dark cards, excessive caption line height and default purple selected chips. These were corrected and rebuilt; final screenshots confirm white readable card content, gold selections, RTL navigation, populated and empty dashboards, real chart rendering, calculator input/result, source settings, alert editor and Widget Studio. All screenshots are in `qa/screenshots/`.

The implemented visual style uses vector gold bars instead of the mockups' photographic jewelry, and scrolls on shorter displays; it is not a pixel-for-pixel reproduction. The launcher host test deliberately fills its test activity, so its stretched full-screen image is not a recommended widget size. Theme screenshots use the actual shared renderer at normal widget dimensions.

Final API 35: 10/10 passed. Final build, 34 unit tests, lint and signature verification passed. Final API 33: 9 passed, 1 API-35-only test skipped. All three final workflow jobs succeeded.

