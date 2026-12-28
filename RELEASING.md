# Island Kit 1.0.0

## Release notes

The first shared release includes the provider SDK and Compose helpers, element validation and storage contracts, a shared editor with local translation tools, and Tasker/Locale plugin routing for Tasker, MacroDroid and Automate. Existing SDK packages, AIDL and provider discovery stay unchanged.

## First release

1. Review licenses and the resolved dependency graph for all five artifacts. Keep the two MIT SDK notices separate from the three GPL-3.0-only modules. Include source, wrapper, scripts and license texts.
2. With Java 21 and Android SDK 37.1 run `bash gradlew testDebugUnitTest assembleDebug assembleRelease`. Check generated POMs and sources before any Maven distribution. This project has no application or Performance variant.
3. Review the clean source revision. After owner approval and a clean local commit, preview both pins with `python scripts/pin_consumers.py`. Use `--write` to record the full ID in both consumers. Build each app against exactly that revision. Run all three plugin hosts against both applications and the standalone provider against original Essentials.
4. Keep release publication manual. Both apps use a sibling checkout. No Maven upload is required.
