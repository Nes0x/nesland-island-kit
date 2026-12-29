# Shared locale coverage

Nesland and Tasker Island Integration use the same editor translations in 41 locales. Each locale covers 273 entries in `island-cards-core` and 383 in `island-cards-ui`, including the icon count plural. Six JSON templates are excluded because they contain Tasker commands.

English and Polish are the primary languages. The other 39 locales combine community contributions and machine-assisted translations. Coverage measures the presence of resources. Native speaker review and on-device layout checks are still useful.

Edit `localized.xml` or the relevant feature file in each language folder. The import script keeps these translations and writes compatible matches from Nesland to `shared_compatible_strings.xml`. Only those imported entries are counted below.

| Module | Imported entries across community languages |
| --- | ---: |
| island-cards-core | 150 |
| island-cards-ui | 227 |
| island-tasker-plugin | 0 |
| TaskerIslandIntegration | 102 |
