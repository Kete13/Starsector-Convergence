# Encounters

Convergence fleets appear only **away from settled space**: at least 8 light years from the nearest system with a non-hidden market of size 3 or more. Chances and fleet strength rise to full at 20 LY. They never appear in Remnant systems or in systems with a market. At most 12 Convergence fleets exist at once.

## Convergence systems
Like the Remnant, each save has a set of remote systems where the Convergence is always present.
- **How many:** as many as the save's active Remnant systems, and at least 2.
- **Where:** at least 4 LY apart, preferring systems with derelicts, ruins and salvage sites.
- **Populated on entry.** Entering one fills it with sleeper fleets (and sometimes an impostor) unless its fleets are already there. A cleared system regrows on a visit at least 90 days after it was last seeded. Sleepers drift off after about a year.

### Threat ratings
Each Convergence system gets a rating from 1 to 3 by how far it is from the core worlds. Systems just past where the Convergence starts appearing (8 LY out) are **low (1)**, those at the **edge of known space** are **high (3)**, and those in between are medium (2): the distance from 8 LY to the furthest reachable system is split into thirds. A system keeps its rating once given, so a colony founded nearby later doesn't change it. The rating sets what lives there:

| Rating | Sleeper fleets | Sleeper size (FP) | Impostor chance | Max ships | Stage mix (Taken / Bound / Converged) |
| --- | --- | --- | --- | --- | --- |
| 1 | 1 | 40–80 | 25% | 8 | 70 / 25 / 5 |
| 2 | 1–2 | 80–160 | 40% | 12 | 40 / 40 / 20 |
| 3 | 2–3 | 140–260 | 60% | 16 | 15 / 40 / 45 |

Fleet size also rises with distance from settled space.

## Fleet types

### Sleepers
Dormant fleets parked at a derelict or salvage site, guarding it. They're openly Convergence and hostile.

### Impostors
Fleets that look like ordinary fleets and move towards you:
- They pose as **independents** ("Survey Expedition", "Salvage Fleet", …) or, less often, as a **major faction** ("Hegemony Patrol", "Tri-Tachyon Picket", …).
- Until revealed, their ships are ordinary vanilla hulls with vanilla weapons, in that faction's own liveries, and their captains show their old faces. Nothing on the map gives them away.
- **Revealing them:**
  - when their ships first become visible, there's a 15% chance your sensors see through the disguise;
  - otherwise it drops when they get within 450 units of you, or as soon as you open comms.
- **On reveal**, every ship turns into its real stage hull and loadout (an impostor can hide any stage), its captains' faces change to their assimilated stage, and the fleet attacks.
- Attacking an unrevealed impostor costs **no reputation** with the faction it was posing as.

### Strays
Rare encounters in other remote systems: a 3% chance (× remoteness) on entering a system, with a 30-day cooldown. A stray is either a sleeper (only where there are derelicts) or an impostor, impostors twice as likely.

### Salvage ambushes
After you **salvage** a derelict ship, station, probe, survey ship or similar site (anything used up by salvaging; debris fields don't count), a Convergence fleet may appear nearby and close in. A mist blooms out of nothing around you, and the fleet comes out of it straight at you. The mist is a real nebula, about 1,700 units across: fleets inside it are hard to see, and a battle fought there is fought in the clouds. It clears after about 10 days. In hyperspace there's no mist.

| Where | Chance |
| --- | --- |
| In a Convergence system | 25% |
| Any other unclaimed system, or hyperspace | 3%, rising to 6% at full remoteness |

An ambush is sized against you: a random 0.9–1.3 × the fleet points of your warships (civilian ships don't count), up to 30 ships. There's a 30-day cooldown.

## In battle
- Every ship has a captain, and none of them retreat.
- Converged and Bound ships regenerate hull and armour from a finite reserve; see [[Lattice-Reserve-and-Glow]].
- AI-controlled Convergence ships' shields are a weak point: they take 25% more shield damage. Your own recovered Convergence ships don't have this weakness.
- Lattice ships explode harder and wider when destroyed. Keep your distance from a dying Converged capital.

## Warning beacons
Convergence systems get **warning beacons** in hyperspace, the same entity as the Remnant's, with Convergence quarantine text. The level follows the system's rating: **low** (1), **medium** (2), **high** (3).

A beacon is raised the first time you meet a Convergence fleet **inside a Convergence system**, one of:
- opening comms or a dialog with the fleet;
- unmasking an impostor;
- winning a battle against it.

A message tells you when one lights. Fights with strays and ambushes outside Convergence systems don't raise one.

## Before the Academy
Until the [Galatia Academy](The-Galatia-Academy) research is done, Convergence ships **can't be recovered** and leave no derelicts.
