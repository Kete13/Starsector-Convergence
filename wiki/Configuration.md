# Configuration

Every gameplay value is in three JSON files in `data/config/convergence/`. With **LunaLib** installed, the same values appear in its in-game mod settings menu and **override the files**.

| File | LunaLib tabs | What it controls |
| --- | --- | --- |
| `spawning.json` | Encounters, Fleets, Impostors | Where and how often Convergence fleets appear, their size and stage mix, impostors, threat ratings, test mode |
| `research.json` | Academy | The Galatia Academy arc: chances, waits, costs, rehabilitation odds, Dormant Lattice Node drops |
| `lattice.json` | Lattice | Stage and Severed bonuses and penalties, the regeneration reserve, Convergence weapons, captains, Severed crew |

Comments in each file explain every key. Changes to stats apply to a ship the next time its stats are recalculated.

## spawning.json
| Key | Default | Meaning |
| --- | --- | --- |
| `minDistanceLY` / `fullDistanceLY` | 8 / 20 | Distance from settled space where spawns start, and where they reach full strength |
| `maxActiveFleets` | 12 | Convergence fleets in the world at once |
| `systems.remnantMultiplier`, `minCount`, `minSpacingLY` | 1.0, 2, 4 | How many Convergence systems (relative to active Remnant systems) and how far apart |
| `convergenceSystem.regrowDays` | 90 | Days before a cleared system repopulates |
| `systemEntry.chance`, `cooldownDays` | 0.03, 30 | Strays |
| `salvage.*` | 25% / 3%, ×0.9–1.3 player rating, 30 ships | Salvage ambushes |
| `salvage.mist`, `mistRadius`, `mistDays` | true, 840, 10 | The nebula ambushes emerge from |
| `impostor.detectChance`, `revealRange` | 0.15, 450 | Seeing through disguises |
| `impostor.disguiseFactions`, `names`, `factionDisguiseNames` | | Who impostors pretend to be, and their fleet names |
| `ratingSplits` | 0.333, 0.667 | Where ratings 2 and 3 begin, as a share of the way from `minDistanceLY` to the edge of known space |
| `ratings."1"`–`"3"` | | Per threat rating: sleepers, fleet points, impostor chance, max ships, stage mix |

## research.json
| Key | Default | Meaning |
| --- | --- | --- |
| `captainChance` | 0.35 | Chance of the first catatonic captain after a win |
| `researchDays` | 30 | The Academy's first study |
| `lostCaptainChance` | 0.6 | Captain pulled from an unrecovered wreck |
| `rehabDays`, `rehabCostPerCaptain` | 60, 20,000 | Rehabilitation |
| `rehabFitChance`, `lossWeightDeath` / `Madness` / `Despair` | 0.15; 0.4 / 0.3 / 0.3 | Rehabilitation outcomes |
| `captainsPerNode` | 7 | Captains per Dormant Lattice Node |
| `crewChancePerCaptain`, `crewChancePerSpareSlot` | 0.1, 0.6 | Severed crew (CCC) |
| `freedLevel`, `freedSkills` | 5, a list of 5 | Freed captain level; the list's length sets how many random skills |
| `hybridDays`, `hybridCostPerFP` | 45, 2,000 | Severing |
| `costMult*`, `nodes*` | 1/2/4/8 | Severing cost multipliers and nodes by hull size |
| `nodeDropConverged` / `Bound` / `Taken` | 0.45 / 0.14 / 0 | Node drop chance per ship lost |

## lattice.json
- **`stages.taken` / `bound` / `converged`**: per stage
  - regeneration: `hullRegenPerSecond`, `armorRegenPerSecond`, and `reserve` (as a fraction of max hull);
  - `repairRatePercent` (between battles);
  - rupture: `explosionDamageMult`, `explosionRadiusMult`;
  - untended penalties: `maxCRPenalty` (the cap is 0.7 minus this), `suppliesPercent`, `peakTimePercent`, `crDecayPercent`, `crewLossPercent`, `weaponMalfunctionChance`.
- **`hybrid`**: Severed ships' regeneration, `reserve`, `armorPercent`, `fluxDissipationPercent`.
- **`reserve`**:
  - `recoveryMult` (1.0): reserve recovery as a multiple of CR recovery;
  - `armorCost` (0.5): a full armour repair as a fraction of max hull;
  - `starvedBonusMult` (0.7).
- **`weapons`**: `hullArmorDamageMult` (1.25), `burnFraction` (0.4), `burnSeconds` (5), `burnStackCap` (4).
- **`stagePeakTimeBonusSeconds`** (300), **`npcShieldWeakness`** (0.25).
- **`captains`**: `personality` (`reckless`), `levelTaken` / `Bound` / `Converged` (1 / 3 / 5), `neverRetreat`, `freedMitigation` (0.4).
- **`severedCrew`**: department benefits (CCC).

## Test mode
Set `"testMode": true` in `spawning.json`. It isn't in the LunaLib menu. For playtesting only:
- **Encounters:** every spawn chance is 100%, cooldowns are skipped and the distance limit is 0, so fleets appear anywhere outside market systems. Every Convergence fleet includes at least one Onslaught.
- **Convergence systems:** on load, every unclaimed system (no markets; not core, Remnant, hidden or cut off) becomes a rated Convergence system, so beacons and sleepers can be tested anywhere. Turning test mode off hands those systems back on the next load.
- **The Academy:** the first catatonic captain is certain, every wait is 1 day, and severing and rehabilitation cost 1 credit and 1 node.
- **Loot:** every Dormant Lattice Node roll succeeds, and every experimental weapon and wing on a defeated Bound or Converged ship drops as an extracted item; restoring one costs 1 node.

A change takes effect the next time the game starts.
