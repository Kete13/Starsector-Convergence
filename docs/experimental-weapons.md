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

## Mission plan
Recursion; Lattice Infection; Collective Intelligence; Predation; Anomalous Warfare; Combined Arms. Each should allow player control of the experimental weapons and include shielded and unshielded targets, fighters and moving ships as appropriate.

## Validation
Compile against 0.98.5a-RC8, rebuild committed jar, check mission loading, verify damage and flux balance, test AI and frame rate. No campaign changes before approval.
