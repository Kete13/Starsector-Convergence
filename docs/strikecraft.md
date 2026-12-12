# Approved Converged strikecraft
Original biomechanical craft, silver skeletal armour and crimson lattice. Test-only until approved in combat.
Sprites for all nine wings are in `graphics/ships/convergence/fighters/` (`conv_<wing>.png`).

**Status:** all nine wings are built (`conv_exp_<wing>_wing`) by `tools/make_experimental_wings.py` and approved. In the campaign every Bound and Converged carrier has its free bays built in with them (see experimental-weapons.md, *In the campaign*); in the experimental Target Range and Fleet Battle missions they fly from three Herons. Severed versions (`conv_sev_<wing>_wing`, green) come from extracted wings that Bound and Converged carriers drop, restored at the Galatia Academy (2 nodes each), and fit any carrier, at full strength only on one with a lattice reserve. The approved sprites are kept full size in `assets/concepts/strikecraft/`; the game sprites are half that (22–42 px, about vanilla fighter size), and the hulls' bounds, collision radius and engines are traced from the half-size sprites. Their effects scale with the carrier's lattice reserve (see experimental-weapons.md). Synapse fires a small Recursion gun; Mandible bites again for 60% on hull or armour hits and attacks from the side; Ganglion seeds lattice nodes, 50% stronger on ships already carrying some; Brood's torpedo opens into six seekers within 550 of a ship or after 2.5 s; Inoculator's torpedo plants three nodes; Collapse's torpedo implodes (1.3× the mortar's radius); Reflex has a fast pulse gun; Antibody adds a point-defence pulse and EMP missiles; a Phage that dies sends EMP arcs into up to three hostiles within 300. The shared mechanics below are not built yet.

| Wing | Role | Count | OP | Effect |
|---|---|---:|---:|---|
| Synapse | Heavy fighter | 3 | 14 | Miniature recursion cannon |
| Mandible | Assault | 4 | 10 | Close energy attack, flank shields |
| Ganglion | Support | 2 | 12 | Seed lattice nodes, prefer infected targets |
| Brood | Bomber | 2 | 18 | Torpedo splits into six seekers |
| Inoculator | Bomber | 2 | 16 | Parasite torpedo, periodic damage and nodes |
| Collapse | Siege bomber | 1 | 22 | Implosion torpedo |
| Reflex | Interceptor | 6 | 6 | Fast pulsed energy |
| Antibody | Defensive interceptor | 4 | 9 | EMP missile and fighter defence |
| Phage | Expendable interceptor | 5 | 8 | Terminal EMP discharge |

Shared mechanics to prototype: distributed consciousness, cannibalisation, collective targeting, emergency gestation, adaptive immunity, terminal aggression, wing reformation.

Ten main-menu missions: one per wing plus combined wings. Player carrier should carry the relevant wing, with suitable enemy targets. Test replacement rate, AI, OP and performance.

## Additional approved weapon proposals
See experimental-weapons.md for initial ten. Additional concepts: Collective Focus (coordinated simultaneous impacts), Parasitic Lance (flux pressure), Necrotic Bloom (spreading armour damage), Gestation Torpedo (embedded swarm), Resonance Cannon (repeat-hit bonus), Mimetic Organ (intercept and imitate hostile shots), Motor Override (thruster disruption), Death Bloom (marked target death releases fragments), Siphon Tendril (transfer flux). Lattice Resonance connects seeding, triggering, hunting, feeding and propagation. Severed weapons may retain individual behaviour but not collective resonance; green effects instead of crimson.
