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
| Weapon | State | Id | Test mission |
|---|---|---|---|
| Recursion Cannon | Built, untested in game | `conv_exp_recursion` (medium energy, 700 range, 240 damage, 0.8 shots/s, 12 OP) | *Convergence Experimental: Recursion Cannon* |
| Bifurcation Lance | Built, untested in game | `conv_exp_bifurcation` (medium energy, 800 range, 400 damage split into 8 × 50, 0.67 shots/s, 12 OP) | *Convergence Experimental: Batch 1* |
| Echo Cannon | Built, untested in game | `conv_exp_echo` (medium energy, 700 range, 200 damage + 2 echoes × 50, 1 shot/s, 10 OP) | *Convergence Experimental: Batch 1* |
| Predatory Munitions | Built, untested in game | `conv_exp_predatory` (medium energy, 600 range, 150 damage, 2 shots/s, up to 3 re-targeted passes, 10 OP) | *Convergence Experimental: Batch 1* |

Batch 1 weapons share `ExperimentalShots`, one engine plugin that follows their projectiles. Projectiles it spawns set a `spawning` flag, so they never start a behaviour of their own; at most 300 behaviours run at once. Remaining batches: 2 (Synaptic Discharge, Entanglement Beam, Consumption Ray) and 3 (Lattice Seeder, Implosion Mortar, Dormant Swarm), one test mission per batch.

Shared conventions, set by the Recursion Cannon:
- Ids start `conv_exp_`; tag `conv_experimental` (not `conv_weapon`, so the campaign weapon lock and Convergence damage bonus leave them alone), plus `no_sell, no_dealer, no_drop, no_drop_salvage`.
- Art is cut from the weapon effects sheet by `tools/cut_weapon_effects.py` into `graphics/weapons/convergence/experimental/`, registered in `settings.json` under `conv_exp`. Mount sprites reuse the existing Convergence weapon art for now.
- Effects live in `src/kete/convergence/combat/`, run through `Guard`, and cap how many run at once.
- Each weapon gets a test variant (`conv_exp_<weapon>_<hull>`; one player-controlled, one on AI) and its own mission `conv_exp_<weapon>` against shielded, unshielded, fast and carrier targets. Test missions aren't in release packages.

## Mission plan
Recursion; Lattice Infection; Collective Intelligence; Predation; Anomalous Warfare; Combined Arms. Each should allow player control of the experimental weapons and include shielded and unshielded targets, fighters and moving ships as appropriate.

## Validation
Compile against 0.98.5a-RC8, rebuild committed jar, check mission loading, verify damage and flux balance, test AI and frame rate. No campaign changes before approval.
