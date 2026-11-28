# Maintenance entry points

Start with `python3 tools/context.py` and select one topic. The executable map in
`tools/context-map.json` is the single source of truth for file ownership and
recommended checks. Paths are repository-relative; it does not depend on old
chat history, scratch paths, remembered commits or uploaded files.

## Boundaries

- `ui/`: Compose presentation. `ZarPulseApp` owns navigation and snapshot updates;
  `MarketScreen` owns market cards; `PremiumUi` and `ui/theme` own shared styling.
- Settings are split into routing/source list, source editor, source health,
  reusable fields, general controls and Widget Studio. Same package, no behavior
  change or storage migration is required for this split.
- `data/`: source fetching → extraction → aggregation → repository persistence.
  `CachePolicy` determines visibility; `MarketStore` stores snapshots;
  `PriceHistoryDb` stores history independently.
- Refresh flows through `RefreshController` and `RefreshPolicy` to either worker
  or live service. App/widget/boot entry points must preserve Manual semantics.
- `widget/MarketWidget.kt`: launcher receiver, rendering and change detection.
  Both preview and launcher use `WidgetRenderer`.

## Commands

```
python3 tools/context.py cache
python3 tools/context.py sources --symbols
python3 tools/context.py --check
./gradlew testDebugUnitTest assembleDebug
./gradlew connectedDebugAndroidTest
```

`--symbols` prints only top-level Kotlin declaration names and line numbers,
not their bodies. Read the target range directly after locating it. No network,
third-party Python packages or generated index is needed.

## Evidence and binaries

`qa/screenshots/` and `QA_REPORT.md` are retained release evidence. Open only the
screens relevant to a UI change. They are excluded from broad ripgrep scans,
but remain tracked and can be opened explicitly. Build outputs, Gradle caches,
local SDK settings and captures stay ignored. Never commit credentials or a
production signing key; the existing public key is debug-only.

The root README documents use/build; this file documents maintenance. Avoid
copying either into every feature folder. Refresh the topic map when boundaries
change and use `--check` to catch missing paths.
