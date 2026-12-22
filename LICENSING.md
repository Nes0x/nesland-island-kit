# Licensing obligations

This is an engineering analysis, not legal advice. Re-check before the first public release.

## Components and licenses

| Part | Origin | License |
| --- | --- | --- |
| `island-sdk`, `island-sdk-compose` | `Nes0x/essentials`, Copyright (c) 2025 Sameera Sandakelum | MIT |
| `island-cards-core` | `Nes0x/TaskerIslandIntegration`, Copyright (c) 2026 Nes0x | GPL-3.0-only |
| Third-party (Gson, AndroidX, Compose, Kotlin) | upstream | Apache-2.0 |

## Consequences of combining MIT and GPL-3.0

- MIT code may be included in a GPL-3.0-only work. The combined kit is GPL-3.0-only. The MIT code stays MIT and keeps its own notice.
- `island-sdk` and `island-sdk-compose` stay MIT-licensed in origin, but `island-sdk-compose` and any artifact that links `island-cards-core` is distributed under GPL-3.0-only terms. Consumers that link `island-cards-core` (Nesland, TaskerIslandIntegration) must be GPL-3.0-only.
- `island-sdk` alone does not link GPL code. A third-party provider could use it under the MIT terms, but this repository publishes it as part of a GPL-3.0-only build, so the published POM must state the license of each artifact accurately.
- Apache-2.0 dependencies are compatible with GPL-3.0 (version 3 only).

## Obligations before publishing

1. Keep `licenses/LICENSE-MIT-essentials` and the original copyright lines in every source distribution and binary notice.
2. Ship the GPL-3.0 text (`LICENSE`) and offer complete corresponding source (sources jar, build scripts) with every published artifact.
3. Declare the license per artifact in each POM (`island-sdk*`: MIT origin, distributed under GPL-3.0-only; `island-cards-core`: GPL-3.0-only).
4. Keep the author attribution of Sameera Sandakelum and Nes0x.
5. Verify the full resolved runtime dependency licenses (Gradle dependency report) and `com.joaomgcd:taskerpluginlibrary` terms (GPLv3 upstream) before the first release.
6. Nesland and TaskerIslandIntegration remain `GPL-3.0-only`. Do not relicense either to MIT or Apache-2.0 while they link GPL parts.
