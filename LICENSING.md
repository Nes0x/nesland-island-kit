# Licensing obligations

This is an engineering analysis, not legal advice. Re-check before the first public release.

## Components and licenses

| Part | Origin | License |
| --- | --- | --- |
| `island-sdk`, `island-sdk-compose` | `Nes0x/essentials`, Copyright (c) 2025 Sameera Sandakelum | MIT |
| `island-cards-core` | `Nes0x/TaskerIslandIntegration`, Copyright (c) 2026 Nes0x | GPL-3.0-only |
| `island-cards-ui` | `Nes0x/TaskerIslandIntegration`, Copyright (c) 2026 Nes0x | GPL-3.0-only |
| `island-tasker-plugin` | `Nes0x/TaskerIslandIntegration`, Copyright (c) 2026 Nes0x | GPL-3.0-only |
| Third-party (Gson, AndroidX, Compose, Kotlin) | upstream | Apache-2.0 |

## Consequences of combining MIT and GPL-3.0

- MIT code may be included in a GPL-3.0-only work. Each SDK artifact keeps its MIT license and original notice; card core, card UI and Tasker plugin artifacts are GPL-3.0-only.
- Consumers that combine the GPL card or Tasker artifacts (including Nesland and TaskerIslandIntegration) must comply with GPL-3.0-only. The SDK artifacts do not link those GPL modules and remain usable under their MIT terms.
- Apache-2.0 dependencies are compatible with GPL-3.0 (version 3 only).

## Obligations before publishing

1. Keep `licenses/LICENSE-MIT-essentials` and the original copyright lines in every source distribution and binary notice.
2. Ship the GPL-3.0 text (`LICENSE`) and offer complete corresponding source (sources jar, build scripts) with every published artifact.
3. Declare the license per artifact in each POM (`island-sdk*`: MIT; `island-cards-core`, `island-cards-ui` and `island-tasker-plugin`: GPL-3.0-only).
4. Keep the author attribution of Sameera Sandakelum and Nes0x.
5. Verify the full resolved runtime dependency licenses (Gradle dependency report) and `com.joaomgcd:taskerpluginlibrary` terms (GPLv3 upstream) before the first release.
6. Nesland and TaskerIslandIntegration remain `GPL-3.0-only`. Do not relicense either to MIT or Apache-2.0 while they link GPL parts.
