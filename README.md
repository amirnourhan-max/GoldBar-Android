# ZAR PULSE 2.1

Persian RTL Android gold/FX dashboard and configurable home-screen widget. Android 8+; target SDK 35. Jetpack Compose, bundled Vazirmatn (OFL), SQLite history, Android Keystore AES-GCM secrets, native RemoteViews widget.

Latest changes, extraction limits and device evidence: [2.1.0 release report](docs/releases/2.1.0.md).

## Maintenance

For focused changes, start with [AGENTS.md](AGENTS.md) and the [development map](docs/DEVELOPMENT.md). Run `python3 tools/context.py` to select only the relevant files and tests.

## Build

JDK 17 and Android SDK 35:

```
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`. CI tests on API 33 and 35. `ci/debug.keystore` is an intentionally public **debug-only** identity for repeatable test upgrades, never a production release signing key. Older debug APKs signed by temporary runners may require uninstalling first (which removes local data).

## Data and refresh

- All sources start disabled. The dashboard retains its cards with `—` until valid data is available.
- JUST defaults to `https://t.me/s/abshdh`; its URL and Tala endpoint are editable. Tala requires a valid API key. Remote availability and extraction depend on the provider's current response.
- Source discovery starts with website URL and asset name. Public HTML candidates are verified before selection; exact names rank first. Unsupported JavaScript/login pages fail clearly. Custom assets keep their own names, units and precision.
- Advanced custom sources support regex capture, JSONPath, CSS selector, HTTPS, headers, Basic/Bearer/API credentials, an optional supplied OTP header, multiplier, and unit conversion. OTP is a supplied credential, not an automated login flow.
- Local prices are normalized to **toman**. Global ounce prices retain two USD decimals. Choose conversion explicitly when adding a source; do not aggregate incompatible units.
- Disabled/deleted sources invalidate current prices. Stored prices appear only with the cache opt-in, within maximum age, and with `Cached`. Failed refreshes preserve stored values without presenting them as live. Cache and history clear independently.
- Smart, mean, median and weighted aggregation support median-based outlier rejection and explicit fallback. Source priority affects Smart weighting.
- Manual mode never fetches on app launch, widget addition/update or reboot. Refresh buttons explicitly request a fetch.
- Custom intervals accept seconds/minutes, minimum 5 seconds. Under 15 minutes uses a foreground service started by a user action. Longer intervals use WorkManager; Android may defer background work.
- Change-only mode polls at the selected interval and suppresses unchanged widget prices. Cache/live transitions still render so a stale price cannot retain a live label.
- Live service stops on Manual/no sources/Android timeout; transient failures use capped backoff. No wake lock is held. Android power management can delay polling; continuous exact timing while asleep is not promised.
- After reboot, short-interval Live mode waits for user reactivation. Android 15 data-sync timeout is handled by stopping promptly and displaying a paused message.

## Screens

Market, chart, alerts, calculator and settings use a shared black/gold design, Material icons and full RTL. The chart stores real measurements in SQLite, supports custom date ranges and source comparison. Empty charts remain compact. Alerts include target crossings, percentage movement within a time window and source divergence, with Android notifications.

Calculator uses decimal arithmetic, 18K/24K/750/740/999 and mithqal (4.6083 g); 24K theoretical purity is distinct from 999. Manufacturing fees, profit and tax are not included in the estimate.

Widget Studio shares its actual bitmap renderer with the launcher widget. It supports asset ordering, rows, direct or aggregate prices, three themes, custom colors, opacity, radius, padding, text size and visibility options. Source/price fixtures in acceptance screenshots are explicitly labeled `QA fixture`; the application does not ship demo prices.

## Acceptance evidence

See `QA_REPORT.md` and the `ZAR PULSE acceptance` workflow. Device tests cover HTTP success/failure, offline retention, source disabling/deletion, legacy cache/secret migration, Manual events, 20-second polling, change-only widget rendering, real RemoteViews hosting, three widget themes and Android 15 timeout. A separate API 33 run excludes the API-35-only timeout case.
