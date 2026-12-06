# Assimilation Stages

Every assimilated hull has one hull per stage, a skin of the original: e.g. `conv_onslaught_taken`, `conv_onslaught_bound`, `conv_onslaught_converged`. Weapon slots, engines and collision stay the same as the original. Each stage hull has a built-in, non-removable **lattice hullmod**:

| Stage | Hullmod |
| --- | --- |
| I. Taken | Neural Lattice I (Taken), `conv_lattice_1` |
| II. Bound | Neural Lattice II (Bound), `conv_lattice_2` |
| III. Converged | Neural Lattice III (Converged), `conv_lattice_3` |

Stages aren't selectable in refit. They only change through gameplay.

## Bonuses (always)
| | Taken | Bound | Converged |
| --- | --- | --- | --- |
| Hull regeneration in combat | none | 0.36% of max per second | 0.6% of max per second |
| Armour regeneration in combat | none | 1.2% of each cell's max per second | 1.8% of each cell's max per second |
| Regeneration reserve | none | 66% of max hull | 100% of max hull |
| Hull and CR repair between battles | +25% | +50% | +100% |
| Peak performance time | +5 minutes | +5 minutes | +5 minutes |
| Minimum crew | −50% | −50% | −50% |
| Weapons | ordinary (vanilla) | built-in [Convergence weapons](Convergence-Weapons) | built-in [Convergence weapons](Convergence-Weapons) |

Regeneration is paid from a finite reserve that doesn't refill in battle; see [[Lattice-Reserve-and-Glow]].

## Rupture (always)
When a lattice ship is destroyed, the lattice ruptures:

| | Taken | Bound | Converged |
| --- | --- | --- | --- |
| Explosion damage | ×1.5 | ×2.5 | ×4 |
| Explosion radius | ×1.25 | ×1.5 | ×2 |

## Untended lattice (penalties)
The penalties apply only when the ship's captain **doesn't tend the lattice**:
- **Convergence captains** tend it, so the Convergence's own fleets never suffer them.
- **[Freed captains](Freed-Captains)** half-tend it: Lattice Rapport removes the CR cap outright and 40% of every other penalty.
- **Anyone else**, you and your ordinary officers included, gets the full penalties.

| Untended | Taken | Bound | Converged |
| --- | --- | --- | --- |
| Maximum CR capped at | 30% | 20% | 10% |
| Supply use | +75% | +150% | +300% |
| Peak performance time | −30% | −52.5% | −75% |
| CR loss after peak | +75% | +150% | +300% |
| Crew casualties | +37.5% | +75% | +150% |
| Weapon malfunction chance | +1.5% | +4.5% | +7.5% |

The CR limit is a hard cap: skills and hullmods can't lift the ship above it. In practice, a recovered Convergence ship is barely usable until it has a freed captain or is [severed](Severed-Ships).

## Selling
Taken, Bound and Converged ships can't be sold on open or military markets, like AI-core ships. Black markets will take them. See [Severed Ships](Severed-Ships#selling).
