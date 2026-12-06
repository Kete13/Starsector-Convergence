# Lattice Reserve and Glow

## The reserve
Lattice regeneration isn't free. Every hull and armour point a lattice repairs in combat is paid from a **reserve**, a fraction of the ship's maximum hull:

| Ship | Reserve |
| --- | --- |
| Taken | none (no regeneration) |
| Bound | 66% of max hull |
| Converged | 100% of max hull |
| Severed | 100% of max hull |

- A hull point costs one point of reserve. Repairing the **entire armour grid** costs 50% of max hull, so a frame of armour repair costs its share of that.
- When the reserve can't pay for a full frame's repair, the repair shrinks to what's left.
- The reserve **doesn't refill during a battle**, even if the ship retreats and redeploys.
- **Between battles it recovers like combat readiness**, at the ship's own CR recovery rate.
- It applies to **every fleet**, the Convergence's own included. Grinding a Converged fleet down across several engagements works.
- Simulator runs and missions always start full and change nothing.

### Starving
When the reserve hits zero, the lattice **starves**:
- regeneration stops;
- the lattice's other combat bonuses are **30% weaker**: Convergence weapon damage and burn, the +5 minutes of peak time, and on Severed ships the flux dissipation and armour bonuses.

A ship that starts a battle with an empty reserve starts it starving.

### Where to see it
- **In combat:** your own ship's status list shows *Lattice reserve X% left* or *Lattice starving*.
- **In refit:** the lattice hullmod's tooltip shows that ship's current reserve.

## The glow
You can read any lattice ship's reserve, friend or foe, from its sprite:

![A Converged and a Severed Onslaught at 100, 75, 50, 25 and 0 percent reserve](images/reserve_levels.png)

| Reserve | What you see |
| --- | --- |
| **100%** | The lattice burns: a strong glow, red on Convergence stages and green on Severed ships, pulsing quickly |
| **50–100%** | The glow fades and the pulse slows as the reserve drains |
| **50%** | The plain sprite |
| **0–50%** | The colour drains out of the lattice |
| **0%** | Grey and lifeless |

In battle: Convergence ships with full reserves burn along their lattice, while the drained one at the top right has gone grey.

![Convergence ships in battle, glowing and drained](images/glow_in_battle.jpg)

Damage decals on plain metal stay visible throughout. Taken ships don't glow. A few small sprites with no lattice the mod could detect get a faint coloured outline above 50% instead.
