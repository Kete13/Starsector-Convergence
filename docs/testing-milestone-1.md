# Milestone 1: in-game test plan

Offline checks (`dev/verify.sh`) cover compilation and the stage model. Only the game itself can confirm the acceptance criteria in issue #1. Run this checklist on **Starsector 0.98.5a-RC8** before closing the issue.

## Setup
1. Copy this repository into `Starsector/mods/` (any folder name, e.g. `The Convergence`). The `dev/` and `docs/` folders are ignored by the game.
2. Enable **The Convergence** in the launcher.
3. *Optional, for debug commands:* enable **Console Commands** and **LazyLib**. The mod does not depend on them; everything below except the console steps works without them.
4. Do **not** enable Captains, Crews & Consciousness for this pass (to prove there is no dependency).

## Checklist

| # | Step | Expected | Covers |
|---|------|----------|--------|
| 1 | Launch the game. | No crash. `starsector.log` has `[Convergence] Loaded 1 captain portrait set(s).` | Skeleton, loose scripts compile |
| 2 | Start a new game and finish character creation. | Log: `[Convergence] Spawned test encounter in <system> ...` followed by `Game loaded (newGame=true)`. | Encounter creation |
| 3 | Console: `convergencestatus` | Lists the system, 1 captain (Vera Okonkwo, **Stage I - The Taken**) and 1 ship (ISS Long Vigil, champion, **Stage III - The Converged**). | Independent stages, identity |
| 4 | Console: `convergencespawn here`, then fly to the "Unidentified Signal" and open comms. | Comm shows Vera's **Taken** portrait and the frightened greeting. The fleet is hostile. | Encounter, portrait mapping |
| 5 | Console: `convergencestage captain bound`, then hail again. | **Bound** portrait and greeting. `convergencestatus` still shows the ship as **Converged**. | Captain changes alone |
| 6 | Console: `convergencestage ship taken` | Ship shows **Taken**. Captain is still **Bound**. | Ship changes alone |
| 7 | Save, exit to the main menu, quit the game, relaunch, load the save. | `convergencestatus` is identical to step 6. Fleet is where you left it, and hailing shows the Bound portrait. | **Save/load** |
| 8 | Console: `convergencestage captain converged`, then `convergencestage captain original`. | Converged portrait, then the **original** portrait comes back. Name unchanged throughout. | **Original identity retained** |
| 9 | Save and load again after step 8. | Captain is Original, ship is Taken. | Save/load after several transitions |
| 10 | Engage the fleet in combat. | A standard Champion. Weapons, engines and collision behave exactly as vanilla. | Hardpoints untouched |
| 11 | On an **existing** save made without the mod, enable it and load. | The encounter is created on load (log line from step 2). | Mid-campaign install |
| 12 | Without Console Commands enabled, repeat steps 1–2. | Same result; no errors about missing classes. | No hard dependencies |

Disable the automatic spawn with `"convergence_spawnTestEncounter":false` in `data/config/settings.json`. Set `"convergence_verboseLogging":true` for extra log output.

## Report back
For any failure, attach the relevant lines of `starsector.log` (search for `Convergence`) and the step number.
