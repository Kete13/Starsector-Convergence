# Modding Guide

How the mod's data is laid out, and how to extend it. Mod id `convergence`, Java package `kete.convergence`.

## Building
`jars/convergence.jar` is committed, so you only need to rebuild after changing `src/`:

```
STARSECTOR_CORE=/path/to/starsector-core LUNALIB_JAR=/path/to/LunaLib.jar ./build.sh
```

This needs a JDK 17+ and compiles to Java 8 bytecode. It uses the game's `starfarer.api.jar`, `json.jar`, `log4j-1.2.9.jar`, and the LWJGL jars. LunaLib and Console Commands are optional at build time: compile-only stand-ins in `tools/compile-stubs` are used when their jars aren't found, and never go into the jar. The debug commands are always compiled.

Starsector blocks `java.lang.reflect` in mods. Optional integrations (CCC) use `MethodHandles.publicLookup()` instead.

## Data layout
| Path | What |
| --- | --- |
| `data/config/convergence/stage_hulls.csv` | Base hull → Taken, Bound, Converged and Severed (`hybrid`) hull ids. 113 hulls and faction variants |
| `data/hulls/skins/conv_<hull>_<stage>.skin` | The stage and Severed skins, each with its lattice hullmod built in. Bound and Converged skins also build in their Convergence weapons |
| `graphics/ships/convergence/<sprite>/` | `taken.png`, `bound.png`, `converged.png`, `hybrid.png`, plus the generated `*_glow.png` and `*_dead.png` |
| `data/config/convergence/reskins.csv` | Other mods' reskins that count as a vanilla base hull, and the faction whose livery they carry |
| `data/config/convergence/captain_identities.csv` | Captain identities: gender and portraits per stage (`original`, `taken`, `bound`, `converged`, `severed`) |
| `data/config/convergence/severed_portraits.csv` | The Severed portrait pool: `gender`, `use` (`captain` or `crew`), `portrait` |
| `data/weapons/conv_*.wpn`, `weapon_data.csv` | The 23 Convergence weapons |
| `data/strings/convergence_text.json` | All Academy, intel and lead text. Edit freely. Don't use `%`; prefixes `!h`, `!good`, `!bad` colour a paragraph |
| `data/campaign/rules.csv` | The Academy option and the warning beacon text |
| `data/config/LunaSettings.csv` | Generated LunaLib menu. Don't edit by hand |

## Tools (`tools/`)
| Script | Does |
| --- | --- |
| `generate_stage_hulls.py <vanilla data/hulls>` | Regenerates every stage and Severed skin, `stage_hulls.csv` and the faction's known-ship list |
| `convert_sheets.py` | Cuts stage sprites from approved art sheets onto each vanilla sprite's exact alpha channel |
| `convert_hybrids.py` | Builds Severed sprites |
| `convergence_loadout.py` | Picks each hull's built-in Convergence weapons |
| `generate_weapons.py`, `convert_weapons.py` | Convergence weapon data and sprites (tone per weapon in `weapon_tone.json`) |
| `generate_reskins.py <mod folder> …` | Rebuilds `reskins.csv` from other mods |
| `generate_luna_settings.py` | Rebuilds the LunaLib menu from the three JSON files. Run it after changing a default; `LunaOverrides.java` must read any new key |
| `make_lattice_glow.py [--force]` | Builds the glow and greyed layers for every Bound, Converged and Severed sprite. `--preview out.png <skin ids>` renders a check sheet |
| `generate_test_variants.py` | Test loadouts for the *Convergence: Stage Test* mission |

## Adding a hull
1. Add the four sprites to `graphics/ships/convergence/<sprite>/`. Keep the vanilla silhouette, so that weapon mounts, engines and collision stay right.
2. Run `generate_stage_hulls.py` and `convergence_loadout.py`.
3. Run `make_lattice_glow.py` for the new sprites.
4. Check the hull in the *Convergence: Stage Test* mission.

## Adding portraits
- **A new captain identity:** add a row to `captain_identities.csv`, with the portrait for each stage.
- **A Severed face:** add a row to `severed_portraits.csv`. Use `captain` for freed captains or `crew` for CCC crew. Game copies are 512 px.

## Code map (`src/kete/convergence/`)
| Package | Contents |
| --- | --- |
| `world/` | Convergence systems, ratings, spawning, impostors, ambushes, beacons (`ConvergenceFleetManager`, `FleetBuilder`, `WarningBeacons`) |
| `research/` | The Academy arc, rehabilitation, severing, nodes, CCC bridges (`SeveredCrew`, `SeveredHero`) |
| `hullmods/` | Lattice hullmods, Symbiotic Lattice, the reserve (`LatticeReserve`), the glow (`LatticeGlow`), Convergence weapon effects |
| `campaign/` | Captains, stage changes, the sale restriction (`NoSale`), the weapon lock |
| Top level | The mod plugin, stage tables, config loaders, `Guard` (error isolation), `Text` |

Every entry point the game calls is wrapped in `Guard.run`. Do the same for new scripts, listeners and hullmod hooks. See [[Debugging-and-Troubleshooting]].
