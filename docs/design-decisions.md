# Design decisions

Decisions agreed on 26 November 2026. Earlier documents describe these areas as proposals; where they differ, this file takes precedence.

## Who the player meets
- The Convergence itself is a Domain-era entity, but almost everything the player encounters is **modern**: ships, crews and captains of the present-day Sector, taken recently.
- Assimilated ships are therefore based on existing Sector hulls (vanilla, and potentially other mods' hulls later), not on a separate Domain-era ship line.
- Encounters should feel personal and recent: missing ships, crews and captains with traceable origins.

## Bases
- The Convergence has **bases** with heavy defences, rather than original Domain-era warships.
- The defenders are mainly **Stage III (Converged)** victims.
- Bases are rare, hidden sites, consistent with the exploration-threat pillar, and are not ordinary markets.

## Ship stages: one hull per stage
- Each assimilated hull has one hull ID per stage, defined as a **skin** of the original hull, e.g. `conv_paragon_taken`, `conv_paragon_bound`, `conv_paragon_converged`.
- Skins inherit weapon slots, engines and collision bounds from the base hull. This meets the geometry rule automatically.
- Each stage skin has a non-removable **stage hullmod** (`conv_lattice_1` to `conv_lattice_3`) that holds that stage's buffs and penalties.
- The mapping from base hull to stage hulls is data-driven: `data/config/convergence/stage_hulls.csv`.
- **No cosmetic switching.** Stages are not selectable in refit. Transitions are made only by scripted gameplay: assimilation, purge, containment, voluntary spread, or failure. They keep weapons, D-mods, officer and name, and record a history on the ship.
- The player can cause some transitions, but each should carry cost, time or risk.

## Captains
- Captains carry a persistent **identity record**: original name, original portrait (if known), stage portraits, current stage and history.
- Captain stage is independent of ship stage.
- Identities and their portrait sets are mapped in `data/config/convergence/captain_identities.csv`.

## Piloting assimilated ships
- A captain the player has rehabilitated can command an assimilated ship.
- To confirm: whether ordinary officers and the player can also command them (possibly with penalties), or only rehabilitated captains; and whether the captain's stage must be compatible with the ship's.

## Weapons
- Each weapon has one Convergence version, drawn from the **Converged** column of its approved sheet. The Bound column art is not used.
- Taken ships carry **standard vanilla weapons**.
- Bound and Converged ships carry **Convergence weapons**.
- Weapon art: 15 approved sheets in `assets/concepts/approved-weapons/`. Ballistic weapons are silver with crimson nodes, energy weapons have red emissive chambers, and missiles are graphite with ivory payloads.
- Sprites are fitted to each vanilla weapon's turret and hardpoint frames. Growth outside the vanilla outline is trimmed, so mounts and arcs are unchanged.

## Technical
- Mod ID `convergence`; Java package `kete.convergence`; written in Java and compiled to `jars/convergence.jar`.
- Vanilla only for now. Libraries are added only when a feature needs one.
- Debug commands use Console Commands as an **optional** extra. The mod runs without it.

## Faction colours (sampled from the banner)
| Use | Colour |
| --- | --- |
| Primary | `#A92B28` crimson |
| Secondary | `#230405` near-black |
| Highlight / UI text | `#CE574F` |

## Still open
- Ship roster beyond Paragon, Legion and Champion; whether to keep the hunter, harvester, shepherd and reliquary roles.
- Stage buffs and penalties (the current values are placeholders).
- When capture, neural drones and weapon-disabling arrive.
- The first test encounter: its type and where it spawns.
- Whether the player's own ships and officers can be assimilated over time, and from which milestone.
- Base design: structure, defences, where bases spawn, and what destroying or entering one does.
- Recovery odds, rehabilitation, consent, memory loss and residual effects (Milestone 4).
