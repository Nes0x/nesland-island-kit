# Translation contributions

Both Nesland and Tasker Island Integration use this inbox.

1. In the app, open Settings > Translations, change text, and export your changes as JSON.
2. Fork [Island Kit](https://github.com/Nes0x/nesland-island-kit/fork).
3. In your fork, upload the exported file to `translations/contributions/` with a unique filename, for example `pl-yourname-2026-12-29.json`.
4. Open **one pull request** to this repository. Do not edit source files, other contributions, or configuration in the same PR.
5. The maintainer reviews the wording and applies the changes to the correct app or shared Kit. There is no need to know which resource belongs to which repository.

Only edited resource strings, the language, their source and baseline text, and resource identifiers are exported. Review the file before sharing. Previous local edits are retained; after an app update, reopen and save an old edit to review it against the current English and bundled translation before submitting. XML exports from older versions remain accepted for manual review only.

## Maintainers

From three clean, up-to-date HTTPS checkouts, run:

```sh
python3 scripts/translation_contributions.py translations/contributions/example.json \
  --kit . --nesland ../Nesland --tasker ../TaskerIslandIntegration
```

This dry run rejects unknown keys, stale English/source paths, changed translations, invalid placeholders and non-text resources. The current effective host override takes precedence over Kit. All entries validate before any change is applied. Regional locale tags map to their exact Android resource folders. An ambiguous Android escape or reference is flagged for manual review instead of guessed.

After manually reviewing and merging the inbox-only PR, repeat with `--open-prs <merged PR number>` on a trusted maintainer checkout with existing `gh` authentication. The script verifies the merged contribution and author on GitHub, then opens separate draft PRs only for affected repositories. It preserves contributor credit in commits and links the original PR. No GitHub token is stored in either app. Never run this write-enabled step on untrusted PR code. Review and test each generated PR before merging; merge Kit changes first and update both app pins after shared changes. No app releases are published automatically.

For manual review, `--apply` writes only verified resource changes into clean local checkouts without publishing anything. If a submission contains conflicts, ask the contributor to review and re-export, or resolve them manually with attribution.
