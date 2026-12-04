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

## Convergence fleets in the world (first implementation)
- Spawns happen only away from settled space: at least `minDistanceLY` from the nearest system with a non-hidden market of size 3+, with chance and fleet strength rising to full at `fullDistanceLY`. Values are in `data/config/convergence/spawning.json`.
- **Frequency matches the Remnant.** Each save has a set of remote **Convergence systems**, as many as its active Remnant systems (`systems.remnantMultiplier`, at least 2). They're chosen on the first frame, spread at least 4 LY apart, and prefer systems with derelicts, ruins and salvage sites. Like Remnant systems, the Convergence is always there: entering one populates it with 1-2 sleepers, and sometimes an impostor, unless its fleets are already present. A cleared system regrows on a visit 90+ days later. The systems carry the tag `conv_system`.
- **Salvage ambush:** after the salvage action on a derelict ship, station, probe, survey ship or similar site (anything used up by salvaging; debris fields don't count), a revealed, hostile Convergence fleet may appear nearby and close in. It's 25% in a Convergence system and 3% in any other unclaimed system or in hyperspace, rising to 6% at full remoteness. It never happens in Remnant systems or in systems with a market.
- **Strays:** elsewhere in remote space, encounters are rare (3% × remoteness on entering a system, 30-day cooldown) and take one of two forms:
  - **Sleeper:** a dormant fleet parked at a derelict or salvage site, guarding it.
  - **Impostor:** a fleet that looks like an ordinary fleet and moves towards the player. It poses as independents, or sometimes as a major faction ("Hegemony Patrol"), with a plausible name and the captain's own face. Until it is revealed its ships are the original vanilla hulls with vanilla weapons, so nothing on the map or in its composition gives it away. On reveal, each ship is swapped in place for its real stage hull and loadout, so impostors can hide any stage. When its ships first become visible there is a small chance (`detectChance`) that sensors see through it. Otherwise the disguise drops when it gets within `revealRange`, or as soon as the player opens comms with it. On reveal it becomes Convergence, its ships change into their stage hulls, it turns hostile and attacks, and its captain's portrait changes to their assimilated stage. Attacking an unrevealed impostor costs no reputation with the faction it was posing as. A disguise only uses ships that faction would field: its own liveries (preferred, e.g. XIV and Hegemony hulls for a "Hegemony Patrol") and plain hulls it knows, and never another faction's livery.
- **Other mods' reskins** (His Voice and Persean League Expansion for now) are eligible when those mods are installed, but their unique hulls are not. A reskin assimilates into its vanilla base hull's stages, and impostors posing as its faction can wear it (His Voice reskins for His Voice disguises, PLE liveries for Persean League ones), revealing into the base hull's stage. The list is `data/config/convergence/reskins.csv`, generated by `tools/generate_reskins.py`. Rows are used only if the hull exists, so both mods stay optional.
- Stage mix per fleet type: impostors are half Taken, the rest Bound and some Converged; ambushes and sleepers include Bound and a little Converged. Stage III remains rare away from bases.
- Captains are modern victims: an ordinary independent person bound to a captain identity, so they can be tracked and later recovered.
- `testMode` makes every chance 100%, removes cooldowns and the distance limit, for playtesting.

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
