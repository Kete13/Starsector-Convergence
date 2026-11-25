# Captain portrait asset register

This register tracks the portrait files committed from the supplied portraits.zip archive. All 33 PNG binaries are now included at the paths below, preserving the supplied resolution and contents. See [the asset inventory](../assets/README.md) and [checksummed manifest](../assets/manifest.json).

## Previously grouped sets

| Identity | Taken | Bound | Converged | Status |
| --- | --- | --- | --- | --- |
| captain_black_woman | stage_1 | stage_2 | stage_3 | Existing archive grouping; verify visual continuity |
| captain_east_asian_man | stage_1 | stage_2 | stage_3 | Existing archive grouping; verify visual continuity |
| captain_dark_haired_woman | stage_1 | stage_2 | stage_3 | Existing archive grouping; verify visual continuity |
| captain_bearded_man | stage_1 | stage_2 | stage_3 | Existing archive grouping; verify visual continuity |
| sudanese_woman_revised | taken | bound | converged | Revised candidate; awaiting explicit approval |
| sudanese_man_revised | taken | bound | converged | Revised candidate; awaiting explicit approval |

The source archive also contains **15 unmatched individual portraits**. Do not arbitrarily match them to an identity or invent missing stages.

## Repository paths

- `graphics/portraits/convergence/complete/<identity>/{taken,bound,converged}.png`
- `graphics/portraits/convergence/candidates/<identity>/{taken,bound,converged}.png`
- `graphics/portraits/convergence/unmatched/<source_name>.png`

## Rules

1. Preserve recognisable identity across stages.
2. Expressions should be disturbed, lost, exhausted, devastated, or hollow — **not exaggerated terror**.
3. Plain solid-black background; square portraits; painterly Starsector aesthetic.
4. No original (unassimilated) portrait is required in this delivery, but preserve originals if later recovered.
5. Keep candidates and unmatched portraits out of active faction portrait lists until approved.
6. Export validated game-ready assets at 256×256; the organised archive retains source-resolution crops.
7. Track captain and ship assimilation independently.
