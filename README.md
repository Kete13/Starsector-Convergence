# Starsector: The Convergence

An ancient, hidden Domain-era biomechanical collective that assimilates ships and people. A Starsector faction mod.

**Status:** Milestone 1 prototype (persistent stages + one test encounter), awaiting in-game verification  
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
- [Faction and encounters](docs/faction-and-encounters.md)
- [Assimilation and assets](docs/assimilation-and-assets.md)
- [Recovery and rehabilitation](docs/recovery-and-rehabilitation.md)
- [Implementation roadmap](docs/implementation-roadmap.md)
- [Milestone 1 in-game test plan](docs/testing-milestone-1.md)

## Installing (Milestone 1 prototype)
Copy this repository into `Starsector/mods/` and enable **The Convergence**. No other mods are required. To use the `convergencestatus`, `convergencespawn` and `convergencestage` debug commands, also enable Console Commands (and LazyLib).

Scripts are loose Java sources under `data/scripts/`, which Starsector compiles at launch, so no build step is needed.

## Layout
| Path | Contents |
| --- | --- |
| `data/scripts/convergence/core/` | Game-independent model: stages, captain identity, ship/captain records, portrait mapping |
| `data/scripts/convergence/campaign/` | Persistence, faction hostility, the test encounter, applying stages to live objects |
| `data/console/` | Optional Console Commands debug commands |
| `data/config/convergence/portrait_sets.csv` | Captain stage → portrait mapping |
| `data/campaign/rules.csv` | Captain-stage comm greetings |
| `dev/` | Offline compile checks and tests (not shipped; see `dev/README.md`) |

## Art
Concept art is reference material, **not** finished Starsector assets. The test captain's four 128×128 portraits are crops of the approved captain progression sheet, used as placeholders until Milestone 2. The faction logo and crest are simple generated placeholders. No ship sprites have been added: the test ship uses the vanilla Champion, so hardpoints and collision bounds are unchanged.
