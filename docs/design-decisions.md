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
- Stage mix per fleet type: impostors are half Taken, the rest Bound and some Converged; ambushes and sleepers include Bound and a little Converged. Stage III remains rare away from bases. Every fleet has at least one Converged ship (`minConvergedPerFleet` in spawning.json), picked first from what fits its budget, else the cheapest Converged hull even over budget; a disguised fleet's one wears a look-alike that suits its disguise where possible.
- Captains are modern victims: an ordinary independent person bound to a captain identity, so they can be tracked and later recovered.
- `testMode` makes every chance 100%, removes cooldowns and the distance limit, for playtesting.

## Getting hold of Convergence ships: the Galatia Academy arc
Values are in `data/config/convergence/research.json`.

1. **Unrecoverable at first.** Convergence fleets carry `$noShipRecovery` and leave no derelicts after battle, so their ships can't be recovered or salvaged as hulls.
2. **The catatonic captain.** After a battle the player wins against a Convergence fleet with at least one stage ship, there's a chance (`captainChance`, 35%) that the boarding crews find a captain wired into a bridge: alive, breathing, unresponsive. If the defeated fleet's commander is known, it's them. A dialog follows: the ship's medical staff can't explain it, and nobody in the fleet knows what to do with it. The obvious people to ask are the Galatia Academy. The player can bring the captain aboard or leave them. Leaving them means it can happen again after a later battle. This only happens until the first captain is found.
3. **The hand-over.** At the Galatia Academy, a new option hands the captain to the Academy's researchers, who ask the player to come back in `researchDays` (30). An intel entry tracks the arc and points to the Academy.
4. **The answer.** Coming back after that, the player learns the captain died, but not before the researchers mapped how the lattice holds its hosts. They can "calm" it: from now on, Convergence ships can be recovered after battle like any other, though they keep their stage hull and its drawbacks. Fleets already in the world become recoverable too.
5. **Woven captains.** Every Convergence ship recovered from then on comes with the captain woven into it: catatonic, kept in the medical bay, and listed in the intel. They aren't officers yet. Ships the player destroys and doesn't recover can give one up too: once the lattice is calmed, each defeated Convergence ship that isn't recovered has a `lostCaptainChance` (60%) chance that the salvage crews pulled its captain out of the wreck, added after the salvage dialog closes. Catatonic captains aboard are mirrored as a cargo item, `conv_catatonic_captain` (`CaptainCargo`): one per captain, no cargo space, and it only reflects the research state, so selling or dumping it changes nothing. Its icon, `graphics/icons/cargo/conv_catatonic_captain.png`, is a placeholder.
6. **Rehabilitation (repeatable).** The Academy takes woven captains for `rehabDays` (60) at `rehabCostPerCaptain` each. They come back as **freed captains**: officers with their original names, residual implants (their Stage I portrait where they have a portrait set), level `freedLevel` with `freedSkills`, and **Lattice Rapport**. Lattice Rapport means that on a Convergence stage ship they remove the stage hullmod's combat readiness penalty outright and reduce its other drawbacks by `freedMitigation` (40%); a native Convergence captain still cancels all of them. On a hybrid they also strengthen its Symbiotic Lattice. This follows the earlier decision that rehabilitated captains can command infested ships.
7. **Hybridisation (repeatable).** The Academy takes recovered Convergence ships for `hybridDays` (45) at `hybridCostPerFP` credits per fleet point. Each comes back as a **hybrid** of its hull (`conv_<hull>_hybrid`), keeping its weapons, name and D-mods. The stage hullmod is replaced by **Symbiotic Lattice**, which gives in-combat hull regeneration up to 60% and +25% peak performance time, with no drawbacks. Placeholder values.
8. Finished work is collected at the Academy. Hybrid sprites use `graphics/ships/convergence/<sprite>/hybrid.png` where one exists, otherwise the Bound sprite as a placeholder.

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

## Combat, captains and the lattice (December 2026)

- **Weapon groups autofire.** Generated loadouts used manual groups, so the AI only fired one group at a time. Every group now autofires.
- **Every Convergence ship has a captain.** Officers (level 1/3/5 by stage, random combat skills), personality `reckless` (shown as Fearless on AI cores), with the face of their ship's stage and a gender that matches the portrait set. Impostor captains keep their own faces and faction until the fleet is revealed. Older saves: existing fleets are crewed on load.
- **Never retreat.** Ships under a Convergence captain cancel retreat orders and their side can't order a full retreat (`neverRetreat`).
- **Lattice hullmods.** Bonuses are regeneration (hull and armour in combat, faster repairs between battles). Penalties are much harsher (max CR, supplies, peak time, CR decay, crew losses, weapon malfunctions) and apply only when the captain doesn't tend the lattice. Convergence captains and freed captains tend it, so NPC fleets never suffer them. Destroyed lattice ships explode harder and wider by stage. Values: `data/config/convergence/lattice.json` and the LunaLib Lattice tab.
- **Academy-rebuilt ships** (Symbiotic Lattice): minor hull and armour regeneration, +5 armour percent, +25 flux dissipation percent.
- **Naming.** Rebuilt ships are called "Severed" (`HYBRID_NAME` in `tools/generate_stage_hulls.py`). Code and file names still say hybrid.
- **Academy text** lives in `data/strings/convergence_text.json`. Captains are always "they".
- **Rehabilitation** takes any number of the captains aboard; each batch has its own timer. The intel entry always shows how many catatonic captains are aboard and lists them.

## Rehabilitation deaths and severing costs (December 2026)

- **Rehabilitation rarely works.** Only 15 percent of captains (`rehabFitChance`) come back fit for duty. The rest are lost to death, madness or despair (weights 0.4/0.3/0.3); the mad and the broken stay with the Academy. Rolled when they're handed over, so reloading at collection doesn't change it. The Academy explains the odds up front.
- **Rehabilitation uses nodes.** One Dormant Lattice Node per 7 captains handed over, rounded up (`captainsPerNode`): with 1 in 7 fit for duty, about one freed captain per node.
- **Severing is expensive, and doubles with each hull size.** Credits: fleet points x 2,000 x 1/2/4/8 (frigate/destroyer/cruiser/capital). Dormant Lattice Nodes: 1/2/4/8. Tuned so about 100 Convergence kills (average stage mix) yield about 12 nodes: one capital and one cruiser. Severing a capital is meant to be a serious decision.
- **Untended ships are nearly unusable.** Max CR penalty 45/55/65 points (Taken/Bound/Converged), leaving about 25/15/5 percent: a recovered Convergence ship needs a freed captain or severing to be worth flying.
- **Dormant Lattice Node** (`conv_lattice_node`, special item, not in markets or random salvage): rolled into battle loot for every Convergence ship the enemy loses, 45 percent per Converged, 14 percent per Bound, 0 per Taken. Test mode makes every roll succeed. The intel entry shows how many you carry.
- **Severed portraits.** A freed captain leaves the Academy with a severed face: their identity's own (`severed` column in captain_identities.csv; so far only the dark-haired woman), otherwise one from `severed_portraits.csv` with `use` = captain that matches their gender, preferring faces no other officer has. Severed command crew (with CCC) draw from the `use` = crew faces. Captain faces: 26 (Hegemony veteran, the batch 4 and command portraits chosen as captains, and command batches 2 and 3) plus the dark-haired woman; crew faces: 29 (including crew batch 1). Game copies are 512px in `graphics/portraits/convergence/severed/`; sources in `assets/concepts/rehabilitated-captains/`.
- **Weapons by stage.** Taken ships use ordinary (vanilla) weapons in ordinary mounts. Bound and Converged ships have every weapon slot built in with a Convergence weapon (`builtInWeapons` in the stage skins, chosen per hull in `tools/convergence_loadout.py`, the same for both stages), at least half of them experimental weapons (docs/experimental-weapons.md, *In the campaign*), so their variants spend all their OP on hullmods and vents. Severed ships have ordinary mounts, and severing removes every weapon. Severed ships never have D-mods: severing removes any the ship had, `Symbiotic Lattice` sets their chance of taking D-mods when disabled to zero (`dmod_acquire_prob_mod`), and any that get on anyway (recovery, older saves) are stripped in the campaign, D hull and all (`Hybrids.keepPristine`). Taken, Bound and Converged hulls are `codex_unlockable`: locked in the Codex until the player meets one, which also keeps them off the campaign (Esc) menu's background until then, as that only shows Codex-unlocked ships. Every Severed hull has a goal variant (`<hull>_Standard`, by `tools/make_severed_variants.py`), so the refit screen offers a quick refit for it. It is armed predominantly with Severed experimental weapons (about 80% of fitted weapons across all hulls; ballistic slots get ballistic ones, energy slots energy ones; medium and large mounts first, up to 70% of each hull's weapon slots), its free bays with Severed wings; missiles and leftover slots keep vanilla weapons, and all of it fits the hull's ordnance points. Autofit swaps in what the player actually has. Once the Academy's research is done, Bound and Converged ships drop extracted experimental weapons at vanilla's salvage odds, and the Academy restores them as Severed weapons (1/2/3 nodes for small/medium/large, wings as medium): mountable on any ship but only fully effective with a lattice reserve (docs/experimental-weapons.md, *Severed weapons*). Every Convergence weapon (the Convergence versions of vanilla weapons, the experimental and Severed weapons, and the experimental wings' weapons) has 10% more range than it was designed with, set in `weapon_data.csv`; missiles fly 10% further with it, as their flight time comes from that range. Convergence weapons never drop and markets never sell them (`no_drop, no_drop_salvage, no_sell, no_dealer`); `WeaponLock` removes any loose ones from older saves. The stage skins also set each of those slots' type to `BUILT_IN` (`weaponSlotChanges`); without that the game treats the slot as an ordinary mount and `WeaponLock` strips the weapon. The three stage hullmods give +5 minutes of peak performance time (`stagePeakTimeBonusSeconds`, untended or not), and Bound and Converged ships' Convergence weapons deal +25% damage to armour and hull (not shields) and burn their target for 40% of that damage over 5 seconds (`ConvergenceWeapons`, values under `weapons` in `lattice.json`). In combat the lattice tints Bound ships' engine flames dark red and Converged ships' deep crimson (`LatticeStageHullmod`). The glow masks (`tools/make_lattice_glow.py`) fall back to a looser colour test where a sprite's lattice is small or dim, and for Severed hulls to the lattice of the same hull's Converged sprite; a hull with no lattice at all gets no mask and shows the outline glow. With test mode on (`testMode` in spawning.json; not in the mod menu), every Convergence fleet is built with at least one Onslaught. Untended maximum CR is 30%, 20% and 0% for Taken, Bound and Converged (reductions of 0.40, 0.50, 0.70 from a base of 0.7): a recovered Converged ship is unusable until a captain freed at the Academy commands it, and for it nothing lifts that cap, not skills, hullmods or Severed Science crew.

## Severed crew (with Captains, Crews & Consciousness)

- **Optional.** Only when CCC (`legendary_hero_hulls`) with its `CrewApi` is installed; otherwise nothing triggers. Reached through method handles (no compile-time dependency; Starsector blocks `java.lang.reflect`).
- **Recovery.** Rolled when captains are handed over for rehabilitation: 10 percent per captain, plus 60 percent per unused captain place in the Dormant Lattice Nodes used (4 captains in one 7-captain node: 3 places). They join at collection, whatever happens to the captains.
- **Crew.** Ordinary CCC crew (CCC's role odds, ship bonuses, traits, advancement), tagged `convergence_severed`, with a Severed portrait matching their gender. They don't give CCC's standard role fleet benefit.
- **Fleet benefit, by CCC department.** The strongest active Severed crew member in each department gives Severed and Convergence ships in the player's fleet: Command +3 percent weapon damage; Engineering +10 percent hull and armour regeneration; Science untended penalties reduced by 10 percent; Navigation +3 percent speed and manoeuvrability; Operations -5 percent supply use; Personnel -10 percent crew casualties and +5 percent CR recovery. Scaled by CCC's fleet-benefit strength. Values in `lattice.json` ("severedCrew") and LunaLib.

## The Onslaught lead (Captain Ilyra Sable)

How a loss is recognised: the battle's own fleet snapshots hold copies of the fleets whose ships have different ids, so they can't be compared with the real ships. `ResearchState` instead keeps each live Convergence fleet's roster, refreshed only while no dialog is open (and not for 3 s after one closes), and treats whatever has gone from a fleet when the battle finishes as lost. As a fallback, recovering a Convergence Onslaught (or finding one already in the fleet) while the lead is armed completes it and gives the signal if it hasn't been given, so an Onslaught that was recovered can never be left without the Academy scene.

Design record in the Captains, Crews & Consciousness repo (`documentation/Ilyra_Sable_Unbroken_Vigil_Design.md`). This is the first step only: the clue and the guaranteed recovery. The severing scene and the captain herself are not built yet.

- **Armed** once the Academy's research is done (stage UNLOCKED, when Convergence ships become recoverable) and until an Onslaught has been recovered after the signal (`onslaughtArmed`). Not at hand-over: before the research the recovery lock stays untouched.
- **Guaranteed recovery.** While armed, every Onslaught of any stage (not the XIV or other variants) in a Convergence fleet gets `always_recoverable` on its variant. Fleets are tagged at spawn, when the research unlocks, and every half day (covers older saves). The recovery lock is not touched.
- **The signal.** After a battle the player wins, if one of those Onslaughts was in the enemy fleets at the start and is gone at the end, a message is shown once ("Our readings on the Onslaught are going wild..."). Text key `onslaught_signal`.
- **Done** when the first Onslaught is recovered after the signal (`onslaughtRecovered`, `onslaughtMemberId`); the tags are removed. Fields are plain booleans and a string, so older saves load with the lead unfinished.
- Not yet: converting that ship (severing) releasing the captain, the intel entry, a setting to turn it off.
- **Collecting the Onslaught.** When the Onslaught from the lead (`onslaughtMemberId`) comes back from severing, and CCC's notable-captain API reports her AVAILABLE, the Academy's engineer explains what they found (deep in the bowels, partly subsumed by the lattice but, unlike every other recovered captain, still in her own mind) and she joins through `CrewApi.recruitHero("convergence_severed")` (`SeveredHero`). If CCC is missing, too old, or has not defined her yet, nothing is shown and the ship converts like any other. Text keys `academy_vigil_found`, `academy_vigil_joins` (drafts). She joins in addition to the ship's own woven captain and brings no ship; Convergence adds CCC's `lh_sealed_compartments` hullmod to the ship she was found in.
- **Converged hulls can't be sold.** The game has no sale restriction for ships, so `NoSale` undoes any sale of a Converged hull as it completes (ship back in the fleet, credits taken back, a message). Storage is a free transfer and is unaffected.

## Challenge ratings, ambushes and warning beacons
- **Challenge rating.** Each Convergence system gets a rating of 1 to 3 when the systems are chosen (older saves get theirs on first load), spread as evenly as possible: every new system takes the least-used rating, ties at random. It lives in the system's memory (`$conv_rating`). Under `ratings` in `spawning.json`, a rating sets how many sleeper fleets sit in the system (`sleepers`), the chance of an impostor as well, how big they are (`sleeperFleetPoints`, `impostorFleetPoints`, scaling with remoteness as before, and `maxShips`) and how far along their ships are (`stageMix`). Rating 1 is mostly Taken, rating 3 mostly Bound and Converged.
- **Ambushes.** A salvage ambush is sized against the player: a fresh uniform random multiplier between `fleetRatingMin` (0.9) and `fleetRatingMax` (1.3) times the fleet points of the player's warships (civilian ships don't count), with no fixed minimum budget, and up to `maxShips` (30) ships. In a Convergence system its stage mix follows that system's rating; elsewhere it uses the ambush mix.
- **Warning beacons.** Once a Convergence fleet has been identified (an impostor revealed) or met (comms or a battle) in a rated Convergence system, the game's own warning beacon (`warning_beacon`) is placed in hyperspace 550-800 units from the system's star, one per system, and a message says so. Strays and ambushes outside Convergence systems raise none.
- **Test mode** also sets the Academy's credit and Lattice Node costs for severing ships and rehabilitating captains to 1.


## Freed captain skills and unsellable hulls

Freed captains get randomly chosen combat officer skills (count = length of `freedSkills`, which now sets how many rather than which). All four stage hulls (Taken, Bound, Converged, Hybrid) are unsellable; the sale is reversed after the transaction.
## Onslaught signal in the dialog

The "readings going wild" line is a highlighted paragraph written into the post-battle fleet dialog (above the recovery/continue options), not a campaign-screen message. It triggers while the dialog is open when an Onslaught is missing from its fleet's frozen roster; the "aboard" variant is queued and written to whichever dialog is open. Exact placement relative to the vanilla options is unverified in game.

## Vigil trigger, regeneration, NPC shields

The Ilyra scene at hybrid collection no longer relies on the recovered Onslaught keeping its member id: any Convergence Onslaught being hybridised counts once the lead is complete (the remembered one is preferred). Entering the hybrid ship picker with such an Onslaught shows a highlighted note. Regeneration rates (hull and armour per second, all stages and hybrids) are cut by 40%; caps unchanged. NPC fleets' Convergence ships take 25% more shield damage (`npcShieldWeakness`, lattice.json); the player's ships are unaffected.

## Restricted Convergence hulls

Taken, Bound and Converged hulls are restricted like AI ships: open and military markets won't take them, black markets will. The game's only ship sale restriction is `BaseSubmarketPlugin.isIllegalOnSubmarket`, which refuses automated ships (`Misc.isAutomated`: the `automated` hullmod or tag) outside black markets. Permanently automated hulls would bring the automated-ship rules (AI-core captains only, the Automated Ships skill), so `NoSale` tags the Convergence hull specs (and their d-modded versions) `automated` only while the player is at a market, and removes it on leaving, or whenever no dialog or screen is open. Hull specs aren't saved, so the tag can't outlive a session. A sale outside a black market that still gets through is undone as a backup. Replacing the vanilla submarket plugins was rejected: Nexerelin replaces the same rows.

## Failure handling (Guard)

Everything the game calls into runs through `Guard`: per-frame scripts (fleet manager, research, cargo item, weapon lock, market lifter), listeners (battles, comms, recovery, loot, market), the lattice hullmods (stats and combat), Convergence weapon effects, and each step of `onApplicationLoad` / `onGameLoad`. An exception is logged (stack traces for the first three) instead of crashing the game; after 10 failures a feature is switched off for the session with a one-time notice. Saved state is untouched, so the next session tries again. Quiet failures get a one-time notice too: a data file or config that didn't load (`Guard.load`), CCC installed but its crew or hero interface unusable, the Galatia Academy or the Convergence faction missing, no Convergence ships loadable (fleet building returns null and spawning skips). Faction disguise names fall back to "Patrol".

## Lattice reserve and glow

Lattice regeneration (hull and armour) is paid from a finite reserve per ship: Taken 33%, Bound 66%, Converged and Severed 100% of maximum hull; a full armour-grid repair costs 50% of maximum hull. It replaces the old hull regeneration cap. The reserve doesn't refill in battle; afterwards it recovers at the ship's CR recovery rate (lattice.json `reserve.recoveryMult`). Only depleted ships are saved (level and timestamp in sector persistent data); recovery is computed when read, so nothing runs between battles. Empty, the lattice starves: no regeneration, and its other combat bonuses (Convergence weapon damage and burn, the peak time bonus, Severed flux and armour bonuses) are 30% weaker. It applies to every fleet. Simulator runs and missions always start full and save nothing.

The reserve shows on the ship (`LatticeGlow`, Bound, Converged and Severed only). Above 50% a glow mask (`<sprite>_glow.png`, half resolution) is drawn additively in red (stages) or green (Severed), brighter and pulsing faster the fuller the reserve, with an extra pass near full. At 50% the ship looks like its plain sprite. Below 50% a grey copy of its coloured pixels (`<sprite>_dead.png`, full resolution; uncoloured metal and its damage decals are left alone) fades in, until an empty ship is grey. Both are built by `tools/make_lattice_glow.py`. Sprites with no detectable lattice get a faint coloured outline above 50%. Textures load the first time a hull appears in battle. Taken ships have no regeneration, reserve or glow. Test mode makes every unclaimed system a Convergence system on load, and hands them back once it is off.

## Ambush mist

A salvage ambush emerges from a nebula: real nebula terrain (`Mist`, built the way vanilla builds nebulae from its PNG maps, 400-unit tiles in a ragged circle) with radius `mistRadius` (840), centred on the player; the ambush fleet intercepts out of it. Fleets inside are hard to see, and battles there get nebula clouds. Each cloud is saved with the fleet manager and removed after `mistDays` (10). None in hyperspace. Settings under `salvage` in spawning.json and in LunaLib.

## Threat rating by distance

A Convergence system's rating (1-3) follows its distance from the nearest settled system: from `minDistanceLY` to the edge of known space (the furthest reachable, non-hidden system), split at `ratingSplits` (thirds). Systems are rated once and keep it (`$conv_ratedByDistance`); saves rated the old way (spread evenly) are re-rated once on load, and a beacon already raised is replaced at the new level (`WarningBeacons.relevel`).
## Nobody else builds Convergence ships

Skins inherit their base hull's tags, so every stage and Severed hull carried its original's blueprint tags (`base_bp`, `lowtech_bp`, `pirate_bp`, `rare_bp`, ...) and any faction knowing those knew it: Convergence ships appeared in pirate custom production, faction markets and blueprint drops. `Blueprints.stripTags()` removes every `*_bp` tag from these hull specs at startup, and `Blueprints.forget()` removes the hulls from every faction but the Convergence (known, priority and import lists) on every load and new game, since known ships are saved.
