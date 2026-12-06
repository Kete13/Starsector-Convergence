# Installation and Compatibility

## Requirements
- **Starsector 0.98.5a** (RC8).
- Nothing else is required.

## Install
1. Download or clone the repository into `Starsector/mods/`. The folder holds `mod_info.json`.
2. Enable **The Convergence** in the launcher.

`jars/convergence.jar` is committed, so the mod runs straight from a clone with no build step.

## Optional mods
| Mod | What it adds |
| --- | --- |
| **LunaLib** | An in-game settings menu with every value from the config files, in five tabs: Encounters, Fleets, Impostors, Academy, Lattice. Its values override the JSON files. See [[Configuration]]. |
| **Captains, Crews & Consciousness** (CCC) | Severed command crew recovered at the Academy, and the notable captain **Ilyra Sable**. See [[Captains-Crews-and-Consciousness]]. |
| **Console Commands** | Three debug commands. See [[Debugging-and-Troubleshooting]]. |
| **His Voice**, **Persean League Expansion** | Their reskins of vanilla hulls can be assimilated, and impostors posing as those factions use them. Their unique hulls can't. |

The mod has no hard dependency on any of them. If CCC is installed but too old to use, you get a one-time in-game notice instead of a crash.

## Nexerelin
Compatible. The mod never replaces vanilla submarket plugins (Nexerelin replaces the same rows). The sale restriction on Convergence ships uses the game's own automated-ship rule instead. See [Severed Ships](Severed-Ships#selling).

## Adding the mod to an existing save
Works. On the first frame after loading, the mod:
- picks the save's Convergence systems and gives each a threat rating;
- crews any Convergence fleets already present.

The Galatia Academy arc starts at the beginning for that save.

## Removing the mod mid-save
Not supported. The save holds Convergence fleets, hulls and campaign scripts.
