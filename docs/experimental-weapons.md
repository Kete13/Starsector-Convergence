# Experimental weapons
Test-only; no campaign distribution until approved.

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
All ten weapons and all nine strikecraft wings are built. **Approved in game:** Recursion Cannon, Bifurcation Lance, Predatory Munitions, Dormant Swarm, Lattice Seeder. **Awaiting review:** Echo Cannon (new rhythm: light shot, then two strong, fast echoes at 1 s and 1.2 s), Implosion Mortar (sheet rings, made round), Entanglement Beam and Consumption Ray (the sheet's B1 and B2 beam textures: braided and slow; a flowing line that scrolls back toward the firing ship); not yet reviewed: Synaptic Discharge and all nine wings.
- *Convergence Experimental: Target Range* (`data/missions/conv_exp_range`): one unarmed Onslaught that can't move, turn, fire or die (`TargetRange`: 1,000,000 hull, armour restored every 5 seconds). Every 5 seconds each test ship shows the damage per second it dealt to it, and the target shows the total.
- *Convergence Experimental: Fleet Battle* (`data/missions/conv_exp_weapons`): against a mixed fleet with shielded, unshielded, fast and carrier ships.

Each test ship is named after its weapon or wings, and all are Converged so every effect starts at full strength. Each gets a Convergence captain (`LatticeCaptains.forMission`), as in the campaign: untended, a Converged lattice caps CR at 10%, triples CR loss and adds 7.5% weapon malfunctions. The ten Medusas carry two of their weapon in WS 006/007, on a test skin (`conv_exp_medusa_converged`) that leaves those two slots free of the Converged built-ins. Three Converged Herons carry the wings: Reflex, Antibody and Phage; Synapse, Mandible and Ganglion; Brood, Inoculator and Collapse. Add every new experimental weapon to both missions.

### Lattice reserve
Every experimental effect is powered by the firing ship's lattice reserve (`ExperimentalShots.potency`): 1 at a full reserve, falling linearly to 0.35 at empty. Ships without a reserve (Taken, unconverted) work at 0.5; fighters use their carrier's. The base shot is unaffected; what scales is the effect:

| Weapon | Effect | Scales with the reserve |
|---|---|---|
| Recursion Cannon | 4 fragments back into the impact, 15% damage each | fragment damage |
| Bifurcation Lance | forks at 25/45/65% of range (the shot carries on as one half, the halves bend apart over 0.3 s), total damage conserved | number of splits (3 → 1) |
| Echo Cannon | a light shot, then 2 faster echoes from the firing point 1 s and 1.2 s later, 200% each | echo damage |
| Predatory Munitions | from 60% of its flight a shot curves (110°/s at most) toward the nearest hostile within 900; at the end of its range it renews seamlessly and keeps curving | passes (3 → 1) |
| Synaptic Discharge | lightning to more hostiles within 450 of each other, 40% damage and EMP each | jumps (3 → 1) |
| Entanglement Beam | 4 s of contact slows speed, acceleration and turning | strongest slow (50% at full) |
| Consumption Ray | heals the firing ship from hull damage dealt | heal share (5% at full) |
| Lattice Seeder | hull hits seed nodes (20 dps for 8 s); the 5th node on a ship bursts all (90 each) | node damage and burst |
| Implosion Mortar | where the shell ends, pulls hostile fighters and missiles within 350 for 1.5 s, then crushes those within 140 (200 damage) | pull and crush |
| Dormant Swarm | shots go dormant after 0.45 s, wait 12 s, wake at a hostile within 450 | woken damage |

Experimental weapons don't get the Convergence weapons' hull and armour bonus or burn (`ConvergenceWeapons` skips `conv_exp_`), so their numbers compare cleanly.

| Weapon | Id | Stats (all medium energy) | Colour |
|---|---|---|---|
| Recursion Cannon | `conv_exp_recursion` | 700 range, 240 damage, 0.8 shots/s, 12 OP | crimson |
| Bifurcation Lance | `conv_exp_bifurcation` | 800 range, 400 damage split into 8 × 50, 0.67 shots/s, 12 OP | crimson |
| Echo Cannon | `conv_exp_echo` | 700 range, 80 damage + 2 echoes × 160 (speed 900, echoes 1600), one shot per 1.5 s, 10 OP | crimson |
| Predatory Munitions | `conv_exp_predatory` | 600 range, 150 damage, 2 shots/s, 10 OP | crimson |
| Synaptic Discharge | `conv_exp_synaptic` | 600 range, 200 damage + 200 EMP, 1 shot/s, 11 OP | crimson |
| Entanglement Beam | `conv_exp_entanglement` | beam, 700 range, 120 dps, 10 OP | crimson |
| Consumption Ray | `conv_exp_consumption` | beam, 600 range, 250 dps, 12 OP | crimson |
| Lattice Seeder | `conv_exp_seeder` | 650 range, 120 damage, 1.67 shots/s, 10 OP | crimson |
| Implosion Mortar | `conv_exp_implosion` | 900 range, 300 damage, 0.5 shots/s, 12 OP | crimson |
| Dormant Swarm | `conv_exp_swarm` | 700 range, bursts of 4 × 90, one burst per 2.45 s, 11 OP | crimson |

Projectile behaviours run in `ExperimentalShots`, one engine plugin. `onFireEffect` is declared in the **.proj** file: Starsector reads onFire hooks from the projectile spec, and ignores them in a .wpn. Projectiles it spawns never start a behaviour of their own (a `spawning` flag plus a weak set of spawned children); at most 300 behaviours run at once. Nodes (`LatticeNodes`, max 150, 5 per ship) and spores (`SwarmOnFire.Field`, max 60) are drawn effects, not entities. Children that need their own speed, sprite or guidance spawn from hidden weapons (`conv_exp_echo_ghost`, `conv_exp_swarm_wake`, `conv_exp_f_brood_seeker`); never spawn by projectile spec id alone, as such a shot has no speed or range and vanishes at once.

### Against base-game medium energy weapons
Sustained figures at full reserve, assuming every part lands (fragments, all splits, echoes, every arc jump); vanilla stats from 0.98 `weapon_data.csv`.

| Weapon | OP | Range | Damage per hit | DPS | Flux/s | Flux per damage |
|---|---|---|---|---|---|---|
| Heavy Blaster | 12 | 600 | 500 | 500 | 720 | 1.44 |
| Pulse Laser | 10 | 600 | 100 | 300 | 240 | 0.80 |
| Ion Pulser | 11 | 500 | 90 (+600 EMP) | 180 | 200 | 1.11 |
| Graviton Beam | 9 | 1000 | beam, kinetic | 100 | 75 | 0.75 |
| Recursion Cannon | 12 | 700 | 240, then 4 × 36 | 307 (192 without fragments) | 192 | 0.63 |
| Bifurcation Lance | 12 | 800 | 400 → 8 × 50 | 267 | 253 | 0.95 |
| Echo Cannon | 10 | 700 | 80, then 2 × 160 | 267 (53 without echoes) | 160 | 0.60 |
| Predatory Munitions | 10 | 600 | 150 | 300 | 300 | 1.00 |
| Synaptic Discharge | 11 | 600 | 200 (+200 EMP), then 3 × 80 | 440 with three jumps (200 alone) | 240 | 0.55 |
| Entanglement Beam | 10 | 700 | beam | 120 | 130 | 1.08 |
| Consumption Ray | 12 | 600 | beam | 250 | 275 | 1.10 |
| Lattice Seeder | 10 | 650 | 120, then nodes | about 400 on hull (200 on shields) | 217 | 0.54 on hull |
| Implosion Mortar | 12 | 900 | 300 | 150 | 165 | 1.10 |
| Dormant Swarm | 11 | 700 | 90 | 147 | 147 | 1.00 |

### Strikecraft
See docs/strikecraft.md. Built by `tools/make_experimental_wings.py` (hulls, `ship_data.csv`, `wing_data.csv`, variants) from the approved sprites; their weapons are hidden (`SYSTEM`) `conv_exp_f_*` rows. The shared mechanics in strikecraft.md (distributed consciousness, cannibalisation and so on) are not built yet.

Shared conventions, set by the Recursion Cannon:
- Ids start `conv_exp_`; tag `conv_experimental` (not `conv_weapon`, so the campaign weapon lock leaves them alone; the Convergence damage bonus skips the `conv_exp_` prefix), plus `no_sell, no_dealer, no_drop, no_drop_salvage`.
- Art is cut from the weapon effects sheet by `tools/cut_weapon_effects.py` into `graphics/weapons/convergence/experimental/`, registered in `settings.json` under `conv_exp`. Mount sprites reuse the existing Convergence weapon art for now.
- Effects live in `src/kete/convergence/combat/`, run through `Guard`, and cap how many run at once.
- Each weapon gets a test variant (`conv_exp_<weapon>_<hull>`), named after the weapon, in both test missions (`conv_exp_range`, `conv_exp_weapons`), on a Converged hull. Keep the sheet's crimson for every projectile, glow and effect (Severed versions would be green); weapons read apart by shape and behaviour. Test missions aren't in release packages.

## Mission plan
Recursion; Lattice Infection; Collective Intelligence; Predation; Anomalous Warfare; Combined Arms. Each should allow player control of the experimental weapons and include shielded and unshielded targets, fighters and moving ships as appropriate.

## Validation
Compile against 0.98.5a-RC8, rebuild committed jar, check mission loading, verify damage and flux balance, test AI and frame rate. No campaign changes before approval.
