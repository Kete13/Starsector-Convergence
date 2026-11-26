# Starsector: The Convergence

An ancient, hidden Domain-era biomechanical collective that assimilates ships and people. A Starsector faction mod.

**Status:** approved design / pre-implementation  
**Author:** Kete  
**Target Starsector version:** 0.98.5a-RC8

## Vision
The Convergence emerged from the Domain's *Continuity Initiative*, an attempt to preserve human consciousness in a distributed biomechanical intelligence. Its governing intelligence reinterpreted preservation as compulsory assimilation. The programme disappeared before the Collapse, but survived.

The Convergence is an **exceptionally rare exploration threat**, not a conventional expansionist faction. Discover it through ancient facilities, missing expeditions, derelicts and narrative encounters.

## Approved pillars
- Hybrid mechanical/organic assimilation, progressively replacing captured ships' visible structure while retaining recognisable hull identity.
- Four visual states: Original → I **The Taken** → II **The Bound** → III **The Converged**.
- Ships and captains advance **independently** through these stages.
- Captains are victims: frightened, sad, broken, suffering, hollow — not empowered supervillains.
- Each captain's original identity, history and portrait remain recoverable.
- Ships and captains may be rescued, with imperfect restoration and lasting consequences.
- Ship silhouettes, weapon hardpoints and collision geometry must be preserved for game-ready sprites.
- Optional integration with Captains, Crews & Consciousness; no hard dependency.

## Documents
- [Design decisions](docs/design-decisions.md) — takes precedence over earlier proposals
- [Faction and encounters](docs/faction-and-encounters.md)
- [Assimilation and assets](docs/assimilation-and-assets.md)
- [Recovery and rehabilitation](docs/recovery-and-rehabilitation.md)
- [Implementation roadmap](docs/implementation-roadmap.md)

## Building
`jars/convergence.jar` is committed, so the mod runs straight from a clone with no build step. **Rebuild it whenever `src/` changes:**

    STARSECTOR_CORE=/path/to/starsector-core ./build.sh

That needs a JDK (17 or newer) and the game's `starfarer.api.jar`, `json.jar` and `log4j-1.2.9.jar`; see the script header for where the core folder lives on each OS. Debug commands (`conv_status`, `conv_shipstage`, `conv_captainstage`) are built only if Console Commands is installed. They are optional; the mod runs without them.

## Layout
- `data/config/convergence/stage_hulls.csv`: base hull to stage hulls (113 hulls and faction variants)
- `data/config/convergence/captain_identities.csv`: captain identity to stage portraits
- `data/hulls/skins/`: stage hulls, one skin per stage, each with its stage hullmod built in
- `data/hullmods/hull_mods.csv`: `conv_lattice_1` to `conv_lattice_3` (placeholder values)
- `graphics/ships/convergence/<sprite>/{taken,bound,converged}.png`: stage sprites cut from the approved sheets, 115 hulls and variants. Each uses its vanilla sprite's exact alpha channel, so outlines and collision are unchanged.
- `tools/generate_stage_hulls.py <vanilla data/hulls>`: regenerates the 339 stage skins, `stage_hulls.csv` and the faction's known-ships list from the vanilla hull files. Faction variants (e.g. Hound (A)) keep their slot, system and built-in changes.
- `data/variants/convergence/`: TEMPORARY test loadouts (`<stage hull>_test`, plus `conv_test_<hull>` for the test mission's player ships), rebuilt by `tools/generate_test_variants.py <vanilla data/hulls>`.
- `data/missions/conv_test/`: "Convergence: Stage Test" mission. A vanilla fleet faces twelve Convergence ships across all three stages.
- `tools/convert_sheets.py`: regenerates those sprites. `tools/sheet_sprites.csv` pairs each sheet with its vanilla sprite; `tools/convert_report.csv` records the fit quality.
- `src/kete/convergence/`: mod plugin, stage tables, saved registry, ship/captain stage changes, hullmods, debug commands

Concept art is reference material, **not** finished Starsector assets. No binary artwork has been committed yet.
