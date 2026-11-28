# ZAR PULSE — focused maintenance

Android app: `com.amirnourhan.zarpulse`; working branch: `zar-pulse`.

## Start small

1. Run `git status --short`. Preserve existing user edits.
2. Run `python3 tools/context.py TOPIC` to locate the relevant files and checks.
   With no topic it lists the available topics. It prints paths, not file contents.
3. Read only the selected implementation and its direct callers/contracts. Use
   `rg -n` within those paths; expand scope only when evidence requires it.
4. Do not dump the whole tree, all sources, logs, screenshots or old QA reports.
   `QA_REPORT.md` describes a historical release, not current test status.
5. Update the topic map when moving or adding a feature entry point. Do not
   append session transcripts or duplicate source code in documentation.

## Product contracts

- Persian RTL, Vazirmatn, AMOLED/black and gold. Preserve approved visual design.
- Missing/disabled sources never make old prices current. Cached is opt-in,
  age-limited and explicitly labeled. Failed requests preserve stored values.
- Manual mode has no implicit network refresh. Sub-15-minute polling uses the
  foreground service; timeout must stop safely. No source means no polling.
- Local currency uses toman; ounce uses USD with two decimals. Keep conversion
  explicit. Secrets belong in Android Keystore-backed encrypted storage.
- Widget Studio and launcher share the same renderer. No fabricated live prices.

## Validate and report

Use the topic's checks, then `assembleDebug` for Kotlin/resource changes.
Run device tests for lifecycle, storage, widget or notification changes.
For UI changes inspect actual emulator screenshots; compilation is insufficient.
Documentation-only changes need map/link checks, not a fresh APK or emulator run.
Report only checks actually performed. Keep the summary short with changed files,
verification and material limitations. Do not claim a fixed token-saving percentage.
