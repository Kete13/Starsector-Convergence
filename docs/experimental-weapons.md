# Experimental weapons
All ten weapons and all nine strikecraft wings are in the campaign, built into Bound and Converged hulls (see *In the campaign*); everything is approved except the Implosion Mortar's latest ripple, which awaits review. Their Severed versions come from extracted weapons those ships drop, restored at the Galatia Academy (see *Severed weapons*).

| Weapon | Mechanic | Initial tuning |
|---|---|---|
| Recursion Cannon | Four fragments arc back toward impact target | 15% damage each |
| Bifurcation Lance | Split in flight | 3 generations, conserve damage |
| Predatory Munitions | Reacquire after miss | 3 passes |
| Lattice Seeder | Attach nodes to hull | 5 nodes, 8s expiry |
| Echo Cannon | Delayed shots | 2 echoes, 25% each |
| Synaptic Discharge | Chain to nearby hostiles | 3 secondary targets |
| Entanglement Beam | Sustained contact disrupts movement | 4s ramp |
| Implosion Mortar | Pull fighters and missiles inward | 350 radius |
| Consumption Ray | Heal attacker on hull damage | 5% |
| Dormant Swarm | Wake near hostile | 12s lifetime |

Use separate weapon IDs and test variants; stage hulls have built-in weapons, so use vanilla test hulls initially or dedicated test skins. Never let child projectiles trigger recursive effects. Respect shields, ownership, phase state and target death. Cap active fragments and nodes. Preserve baseline mission and generators.

## Status
All ten weapons and all nine strikecraft wings are built. **Approved in game:** Recursion Cannon, Bifurcation Lance, Echo Cannon, Predatory Munitions, Dormant Swarm, Lattice Seeder, Entanglement Beam, Consumption Ray, Synaptic Discharge. **Awaiting review:** Implosion Mortar (slower spiral; after the snap, four clean, evenly spaced wavefronts run outward at a steady speed, like a sound wave). All nine wings approved. **Balance:** rebalanced to be top tier against vanilla (see the comparison below), awaiting testing.
- *Convergence Experimental: Target Range* (`data/missions/conv_exp_range`): one unarmed Onslaught that can't move, turn, fire or die (`TargetRange`: 1,000,000 hull, armour restored every 5 seconds). Every 5 seconds each test ship shows the damage per second it dealt to it, and the target shows the total.
- *Convergence Experimental: Fleet Battle* (`data/missions/conv_exp_weapons`): against a mixed fleet with shielded, unshielded, fast and carrier ships.

Each test ship is named after its weapon or wings, and all are Converged so every effect starts at full strength. Each gets a Convergence captain (`LatticeCaptains.forMission`), as in the campaign: untended, a Converged lattice caps CR at 10%, triples CR loss and adds 7.5% weapon malfunctions. The ten Medusas carry two of their weapon in WS 006/007, on a test skin (`conv_exp_medusa_converged`) that leaves those two slots free of the Converged built-ins. Three Converged Herons carry the wings: Reflex, Antibody and Phage; Synapse, Mandible and Ganglion; Brood, Inoculator and Collapse. Add every new experimental weapon to both missions.

### Lattice reserve
Every experimental effect is powered by the firing ship's lattice reserve (`ExperimentalShots.potency`): 1 at a full reserve, falling linearly to 0.35 at empty. Ships without a reserve (Taken, unconverted) work at 0.5; fighters use their carrier's. The base shot is unaffected; what scales is the effect:

| Weapon | Effect | Scales with the reserve |
|---|---|---|
| Recursion Cannon | 4 fragments back into the impact, 15% damage each | fragment damage |
| Bifurcation Lance | forks at 25/45/65% of range (the shot carries on as one half, the halves bend apart over 0.3 s), total damage conserved | number of splits (3 → 1) |
| Echo Cannon | a light shot, then 2 faster echoes from the firing point 0.75 s and 0.95 s later, 200% each | echo damage |
| Predatory Munitions | from 60% of its flight a shot curves (110°/s at most) toward the nearest hostile within 900; at the end of its range it renews seamlessly and keeps curving | passes (3 → 1) |
| Synaptic Discharge | lightning to more hostiles within 450 of each other, 40% damage and EMP each | jumps (3 → 1) |
| Entanglement Beam | 4 s of contact slows speed, acceleration and turning | strongest slow (50% at full) |
| Consumption Ray | heals the firing ship from hull damage dealt | heal share (10% at full) |
| Lattice Seeder | hull hits seed nodes (30 dps for 8 s); the 5th node on a ship bursts all (120 each) | node damage and burst |
| Implosion Mortar | where the shell ends, pulls hostile fighters and missiles within 350 for 1.5 s, then crushes those within 140 (300 damage) | pull and crush |
| Dormant Swarm | shots go dormant after 0.45 s, wait 12 s, wake at a hostile within 450 | woken damage |

Experimental weapons don't get the Convergence weapons' hull and armour bonus or burn (`ConvergenceWeapons` skips `conv_exp_`), so their numbers compare cleanly.

| Weapon | Id | Stats (all medium energy) | Colour |
|---|---|---|---|
| Recursion Cannon | `conv_exp_recursion` | 825 range, 350 damage, 1 shot/s, 13 OP | crimson |
| Bifurcation Lance | `conv_exp_bifurcation` | 990 range, 600 damage split into 8 × 75, 0.8 shots/s, 13 OP | crimson |
| Echo Cannon | `conv_exp_echo` | 825 range, 150 damage + 2 echoes × 300 (speed 900, echoes 1600), one shot per 1.5 s, 12 OP | crimson |
| Predatory Munitions | `conv_exp_predatory` | 770 range, 220 damage, 2.2 shots/s, 12 OP | crimson |
| Synaptic Discharge | `conv_exp_synaptic` | 770 range, 300 damage + 300 EMP, 1 shot/s, 13 OP | crimson |
| Entanglement Beam | `conv_exp_entanglement` | beam, 990 range, 250 dps, 12 OP | crimson |
| Consumption Ray | `conv_exp_consumption` | beam, 770 range, 400 dps, 14 OP | crimson |
| Lattice Seeder | `conv_exp_seeder` | 825 range, 180 damage, 1.67 shots/s, 12 OP | crimson |
| Implosion Mortar | `conv_exp_implosion` | 1100 range, 600 damage, one shot per 1.6 s, 13 OP | crimson |
| Dormant Swarm | `conv_exp_swarm` | 880 range, bursts of 4 × 160, one burst per 2.05 s, 12 OP | crimson |

**Impacts.** Every experimental and Severed projectile ends in a small burst in its own colours (`ShotImpacts`, hooked in as each projectile weapon's `everyFrameEffect`): a hit bursts where it struck, and a shot that ends without hitting (end of range, or removed by an effect, like the Bifurcation's split shots at the weapon's range) fizzles in a smaller one as it fades, so no sprite just vanishes. Bursts scale with damage. The Implosion Mortar and Dormant Swarm keep their own endings, and fighters' guns are left out.

**Barrels.** The large Bifurcation and Recursion fire from two barrels in turn (the Bifurcation's twin prongs, the Recursion's twin muzzles); damage and rate of fire are unchanged.

**Mounts.** Half are ballistic, half energy, at every size: ballistic are Recursion (medium, large), Echo (small, medium), Predatory (small, medium), Implosion (medium, large) and Dormant Swarm (medium); energy are Bifurcation (medium, large), Synaptic (small, medium), Lattice Seeder (small, medium), Entanglement (medium) and Consumption (medium, large), the two beams among them. On Bound and Converged ships they are built in, so the type only decides which slots their Severed versions fit and which ballistic or energy bonuses apply. Damage follows the type, as in vanilla: Recursion, Echo and Predatory deal kinetic damage (Recursion's fragments too), Implosion and Dormant Swarm high explosive (Implosion's crush too); the energy weapons stay energy.

Projectile behaviours run in `ExperimentalShots`, one engine plugin. `onFireEffect` is declared in the **.proj** file: Starsector reads onFire hooks from the projectile spec, and ignores them in a .wpn. Projectiles it spawns never start a behaviour of their own (a `spawning` flag plus a weak set of spawned children); at most 300 behaviours run at once. Nodes (`LatticeNodes`, max 150, 5 per ship) and spores (`SwarmOnFire.Field`, max 60) are drawn effects, not entities. Children that need their own speed, sprite or guidance spawn from hidden weapons (`conv_exp_echo_ghost`, `conv_exp_swarm_wake`, `conv_exp_f_brood_seeker`); never spawn by projectile spec id alone, as such a shot has no speed or range and vanishes at once.

### Against base-game medium energy weapons
Balanced to be top tier: every one out-damages the Pulse Laser, and most match or beat the Heavy Blaster at around half its flux per damage, while staying below the restricted Omega weapons (Cryoblaster, Cryoflamer). Sustained figures at full reserve; "with effect" assumes every part lands (fragments, all splits, echoes, every arc jump, nodes). Vanilla from 0.98 `weapon_data.csv`, burst beams and ammo weapons averaged over their cycle.

| Weapon | OP | Range | Damage per hit | DPS | With effect | Flux/s | Flux per damage |
|---|---|---|---|---|---|---|---|
| Heavy Blaster | 12 | 600 | 500 | 500 | | 720 | 1.44 |
| Pulse Laser | 10 | 600 | 100 | 300 | | 240 | 0.80 |
| Phase Lance | 10 | 600 | beam, bursts | about 175 | | 157 | 0.90 |
| Heavy Burst Laser | 9 | 600 | beam, bursts | about 120 | | 80 | 0.67 |
| Ion Pulser | 11 | 500 | 90 (+600 EMP) | 180 | | 200 | 1.11 |
| Graviton Beam | 9 | 1000 | beam, kinetic | 100 | | 75 | 0.75 |
| *Cryoblaster (Omega)* | 16 | 600 | 1400 | 1400 | | 500 | 0.36 |
| Recursion Cannon | 13 | 750 | 350 + 4 × 53 | 350 | 560 | 420 | 0.75 |
| Bifurcation Lance | 13 | 900 | 600 → 8 × 75 | 480 | 480 | 360 | 0.75 |
| Echo Cannon | 12 | 750 | 150 + 2 × 300 | 100 | 500 | 300 | 0.60 |
| Predatory Munitions | 12 | 700 | 220 | 489 | 489 | 400 | 0.82 |
| Synaptic Discharge | 13 | 700 | 300 (+300 EMP) + 3 × 120 | 300 | 660 | 330 | 0.50 |
| Lattice Seeder | 12 | 750 | 180 + nodes | 300 | about 590 on hull | 300 | 0.51 |
| Implosion Mortar | 13 | 1000 | 600, crush 300 | 375 | 375 + crush | 300 | 0.80 |
| Dormant Swarm | 12 | 800 | 4 × 160 | 312 | 312 | 273 | 0.87 |
| Entanglement Beam | 12 | 900 | beam, 50% slow | 250 | 250 | 200 | 0.80 |
| Consumption Ray | 14 | 700 | beam, 10% heal | 400 | 400 | 360 | 0.90 |

### Wings against vanilla
Each beats its nearest vanilla equivalent on cost, durability or both, before its effect:

| Wing | Role | Fighters | OP | Refit | Hull / armour / speed | Vanilla equivalent |
|---|---|---|---|---|---|---|
| Synapse | Heavy fighter | 3 | 12 | 10 | 800 / 150 / 240 | Warthog 12 OP, 750 / 200 / 130; Broadsword 8 OP, 750 / 100 / 200 |
| Mandible | Assault | 4 | 9 | 8 | 500 / 75 / 300 | Lux 10 OP, 4 × 400 / 60 / 220 |
| Ganglion | Support | 3 | 12 | 12 | 500 / 75 / 220 | Sarissa 12 OP, 3 × 750 / 200 / 140 |
| Brood | Bomber | 2 | 16 | 15 | 550 / 75 / 200 | Dagger 18 OP, 3 × 300 / 10 / 175 |
| Inoculator | Bomber | 2 | 14 | 15 | 500 / 75 / 210 | Perdition 18 OP, 3 × 400 / 50 / 140 |
| Collapse | Siege bomber | 1 | 18 | 20 | 1200 / 200 / 170 | Trident 20 OP, 2 × 500 / 25 / 130 |
| Reflex | Interceptor | 6 | 5 | 4 | 180 / 15 / 360 | Wasp 5 OP, 6 × 100 / 10 / 325 |
| Antibody | Defensive interceptor | 4 | 8 | 8 | 300 / 30 / 330 | Spark 8 OP, 5 × 300 / 20 / 335 |
| Phage | Expendable | 5 | 6 | 4 | 150 / 10 / 380 | Talon 2 OP, 4 × 200 / 25 / 325 |

Their weapons: Synapse 100-damage Recursion gun; Mandible 60 per bite (+60% on hull); Ganglion 50 + nodes (15 dps, 70 burst); Brood 1200 torpedo into six seekers; Inoculator 700 torpedo planting three nodes (40 dps, 160 burst); Collapse 2500 implosion torpedo; Reflex 35 pulse; Antibody 30 point-defence pulse and 100 + 500 EMP missiles; Phage 35 pulse and a 150 + 600 EMP death discharge.

### Strikecraft
See docs/strikecraft.md. Built by `tools/make_experimental_wings.py` (hulls, `ship_data.csv`, `wing_data.csv`, variants) from the approved sprites; their weapons are hidden (`SYSTEM`) `conv_exp_f_*` rows. The shared mechanics in strikecraft.md (distributed consciousness, cannibalisation and so on) are not built yet.

Shared conventions, set by the Recursion Cannon:
- Ids start `conv_exp_`; tag `conv_experimental` (not `conv_weapon`, so the campaign weapon lock leaves them alone; the Convergence damage bonus skips the `conv_exp_` prefix), plus `no_sell, no_dealer, no_drop, no_drop_salvage`.
- Art is cut from the weapon effects sheet by `tools/cut_weapon_effects.py` into `graphics/weapons/convergence/experimental/`, registered in `settings.json` under `conv_exp`. Mount sprites reuse the existing Convergence weapon art for now.
- Effects live in `src/kete/convergence/combat/`, run through `Guard`, and cap how many run at once.
- Each weapon gets a test variant (`conv_exp_<weapon>_<hull>`), named after the weapon, in both test missions (`conv_exp_range`, `conv_exp_weapons`), on a Converged hull. Keep the sheet's crimson for every projectile, glow and effect (Severed versions would be green); weapons read apart by shape and behaviour. Test missions aren't in release packages.

## Mission plan
Recursion; Lattice Infection; Collective Intelligence; Predation; Anomalous Warfare; Combined Arms. Each should allow player control of the experimental weapons and include shielded and unshielded targets, fighters and moving ships as appropriate.

## In the campaign
Bound and Converged hulls carry the experimental weapons as built-ins. `tools/convergence_loadout.py` (`with_experimental`) swaps whole groups of matching slots (every slot that got the same Convergence weapon) for experimental ones until at least half of each hull's built-in weapons are experimental: medium groups first, then large, then small, larger groups first, so the fewest and biggest mounts change and small point-defence mounts are kept where they can be. Different groups of one size get different weapons where there are enough. Across the 226 Bound and Converged hulls the share runs from 50% to 100% (median 75%), and every experimental weapon appears. Taken hulls keep vanilla weapons; Severed hulls have ordinary mounts.

Because the medium weapons don't fit every slot, four have **small** versions (Echo, Predatory, Seeder, Synaptic: about 40% of the medium's damage, 660 range, 6 OP; the small Seeder's nodes are half strength) and four have **large** ones (Recursion, Bifurcation, Implosion, Consumption: about 2.3× the damage, 990–1320 range, 25–26 OP; the large Implosion's fold is 1.4× the radius). Ids end `_s` and `_l`.

Bound and Converged **carriers** have every free bay built in with an experimental wing (`builtInWings`, `experimental_wings`: no OP, no refit choice), cycling fighter, bomber and interceptor from a per-hull start, so a two-bay carrier fields two roles and a three-bay one all three. No vanilla fighters fly from a Bound or Converged ship: wings the vanilla hull builds in (the Tempest's Terminator, the Venture's mining drone) are removed (`removeBuiltInWings`) and their bays get experimental wings too, and a ship that advances to Bound or Converged loses any fitted wings (`ShipAssimilation.setStage`). Their variants list no wings. 24 carriers, every wing used; Taken carriers keep ordinary wings. The test missions' Herons use a test skin (`conv_exp_heron_converged`) with free bays, so they keep their hand-picked wings.

`generate_stage_hulls.py` and `generate_test_variants.py` apply these rules when regenerating; `tools/apply_experimental_builtins.py <vanilla data/hulls>` applies them in place to the existing skins and their variants (keeping hand edits; the test missions' ships are skipped) and changes nothing when run again. Experimental weapons don't get the Convergence weapons' +25% armour and hull damage or burn.

## Art
Turrets: the eighteen approved designs (`assets/concepts/experimental-turrets/converged/`), exported by `tools/export_experimental_turrets.py` to `graphics/weapons/convergence/experimental/turret_<weapon>_<size>.png` with glow masks and Severed green copies; each weapon's barrel offset is its sprite's tip, and hardpoints use the turret sprite. Extracted items: every experimental weapon and wing has its own approved icon (`assets/concepts/broken-weapons/`, `broken-fighters/`; exported to `graphics/icons/cargo/broken/` and registered under `conv_broken` in settings.json), drawn by `BrokenWeaponItem`. An id without art would fall back to the generic icon with its turret or fighter drawn over it; the tool makes a drained-turret interim icon for any weapon still without art.

## Severed weapons
The experimental weapons and wings also exist **Severed** (`conv_sev_*`): the same stats, effects and art in the Severed green (110, 255, 150), as ordinary weapons and fighter LPCs any ship can mount. They are never sold, stocked or dropped (`conv_severed, no_sell, no_dealer, no_drop, no_drop_salvage`); the only way to get them is the Galatia Academy.

**Extracted weapons.** Once the Galatia Academy's research is complete, the experimental weapons and wings on Bound and Converged ships the player defeats can drop as extracted items (special item `conv_broken_weapon`, an id kept for saves; its data is the experimental id): one roll per weapon and per wing on each destroyed or disabled ship, at vanilla's weapon and wing salvage odds (`salvageWeaponProb`, `salvageWingProb`; `salvageOwn…` for the player's own lost ships), so they turn up in the post-battle loot like ordinary weapons (`BrokenWeapons.Loot`). Each shows as "Extracted <weapon>" with its own icon (`BrokenWeaponItem`).

**Scrapping ships.** The Academy also scraps the player's Taken, Bound and Converged ships (not the flagship, nor the lead's Onslaught until its story is done; `Scrapyard`). Each gives what it would have given destroyed in battle: a roll for a Dormant Lattice Node by stage (`nodeDrop*`; a Taken ship gives exactly one, `scrapNodesTaken`, whatever its size) and a roll for each built-in experimental weapon and wing at vanilla's (enemy) salvage odds. Weapons and wings the player fitted go back to cargo. The ships are picked in a ship picker and confirmed.

**Restoring them.** The Academy restores extracted weapons into their Severed versions (`AcademyDialog`): a cargo screen holds the extracted weapons in cargo, the player moves the ones to restore onto the yard's bench (the side panel shows the nodes needed and the wait; confirm is off while there are too few nodes), and collects the Severed weapons and wings after `recoverDays` (20). Cost in Dormant Lattice Nodes by size: `brokenNodeCost` (1) for small, twice for medium and for every wing, three times for large. No credits, no failure. Values in `data/config/convergence/research.json`; test mode makes every drop certain, each restore 1 node and the wait 1 day. (An earlier test build stripped whole ships instead; any ship left in its breaking dock is handed back.)

**Autofit.** Quick refit only fits weapons and wings that carry an autofit category tag, as vanilla's do (`kinetic18`, `energy20`, `beam18`, `LR`; `fighter6`, `bomber6`, `interceptor6` for wings). The experimental weapons have them in `weapon_data.csv` (high numbers, so autofit prefers them over vanilla weapons of the same kind) and `make_severed_weapons.py` carries them over to the Severed ones; without them autofit left those slots empty.

**Powered by the lattice.** On a ship with a lattice reserve (Severed, Bound or Converged) a Severed weapon works exactly like its experimental twin, its effects following the reserve (100% full, 35% empty). On any other ship it is much weaker: effects at 10% (`ExperimentalShots.OFF_LATTICE`) and every shot or beam at 50% damage (`OFF_LATTICE_DAMAGE`). Projectiles get it from their onFire hook (`SeveredOnFire` where they had none), beams from their beam effect. Fighters use their carrier's reserve. The weapons' tooltips say so.

**How it's built.** `tools/cut_weapon_effects.py` makes a green copy (`*_sev.png`) of every effect sprite; `tools/make_severed_weapons.py` makes the 31 Severed weapons (18 ship weapons, the 2 hidden helpers, the 11 fighter weapons) from the experimental files; `tools/make_experimental_wings.py` makes the 9 Severed wings alongside the experimental ones, with green copies of the fighter sprites. The effects pick colours, sprites and helper weapons by family (`ExperimentalShots.severed`, `tint`, `sprite`, `sibling`). Severed weapons skip the Convergence weapons' bonus and burn, as the experimental ones do.

## Validation
Compile against 0.98.5a-RC8, rebuild committed jar, check mission loading, verify damage and flux balance, test AI and frame rate.
