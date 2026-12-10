# Encounters

Convergence fleets appear only **away from settled space**: at least 8 light years from the nearest system with a non-hidden market of size 3 or more. Chances and fleet strength rise to full at 20 LY. They never appear in Remnant systems or in systems with a market. At most 12 Convergence fleets exist at once.

## Convergence systems
Like the Remnant, each save has a set of remote systems where the Convergence is always present.
- **How many:** as many as the save's active Remnant systems, and at least 2.
- **Where:** at least 4 LY apart, preferring systems with derelicts, ruins and salvage sites.
- **Populated on entry.** Entering one fills it with resident impostor fleets unless its fleets are already there. A cleared system regrows on a visit at least 90 days after it was last seeded.
- **Clouds.** On your first visit, each Convergence system also gets 3–6 drifting Convergence clouds and 2–3 vast crescent storms orbiting its star. See [Convergence clouds](#convergence-clouds).

### Threat ratings
Each Convergence system gets a rating from 1 to 3 by how far it is from the core worlds. Systems just past where the Convergence starts appearing (8 LY out) are **low (1)**, those at the **edge of known space** are **high (3)**, and those in between are medium (2): the distance from 8 LY to the furthest reachable system is split into thirds. A system keeps its rating once given, so a colony founded nearby later doesn't change it. The rating sets what lives there:

| Rating | Resident impostors | Size (FP) | Chance of one more | Max ships | Stage mix (Taken / Bound / Converged) |
| --- | --- | --- | --- | --- | --- |
| 1 | 1 | 25–50 | 25% | 8 | 70 / 25 / 5 |
| 2 | 1–2 | 50–100 | 40% | 12 | 40 / 40 / 20 |
| 3 | 2–3 | 90–160 | 60% | 16 | 15 / 40 / 45 |

Fleet size also rises with distance from settled space.

## Fleet types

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
Rare encounters in other remote systems: a 3% chance (× remoteness) on entering a system, with a 30-day cooldown. A stray is either a dormant sleeper fleet guarding a derelict (only where there are derelicts) or an impostor, impostors twice as likely. An impostor stray arrives in a small cloud that thins out over three days.

### Salvage ambushes
After you **salvage** a derelict ship, station, probe, survey ship or similar site (anything used up by salvaging; debris fields don't count), a Convergence fleet may appear nearby and close in. A mist blooms out of nothing around you, and the fleet comes out of it straight at you. The mist is a real nebula, about 1,700 units across: fleets inside it are hard to see, and a battle fought there is fought in the clouds. It thins away within a day of the battle, or after about 10 days if no battle comes. In hyperspace there's no mist.

| Where | Chance |
| --- | --- |
| In a Convergence system | 25% |
| Any other unclaimed system, or hyperspace | 3%, rising to 6% at full remoteness |

An ambush is sized against you: a random 0.9–1.3 × the fleet points of your warships (civilian ships don't count), up to 30 ships. There's a 30-day cooldown.

### Cloud fleets
Getting within about 1,400 units of a Convergence cloud or orbital storm stirs it: drive signatures form inside, and over the next half day up to two small fleets come out, at least a fifth of a day apart. Each is a random size, from a small fleet (about 10 FP, up to three ships) up to the size of the fleets that live in that system at its threat rating. Cloud fleets stay close to their cloud, chase you only while you're near it, and return to it to vanish after ten days. A stirred cloud then rests for 30 days, and only stirs again after you've left its vicinity. Each cloud is separate, so passing several can wake several.

## Convergence clouds
Red-veined clouds of Convergence gas, animated and lit by lightning:
- **Drifting clouds**, 3–6 per Convergence system, scattered between 6,000 and 21,000 units from the star.
- **Orbital storms**, 2–3 per Convergence system: crescents 45° wide, 10,000 to 16,000+ units out, slowly orbiting the star in separate bands.

They count as nebula: inside the gas, your sensors are weaker and you're slowed. Convergence fleets are slowed too, but see through their own clouds. Clouds show on the system map. They're also where [cloud fleets](#cloud-fleets) come from.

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
