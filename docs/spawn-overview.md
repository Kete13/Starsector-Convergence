# Current Convergence spawning routes

Defaults below are from data/config/convergence/spawning.json. Fleet strength/composition depends on the system's challenge rating, remoteness, available hulls and test mode.

| Route | Trigger and defaults |
| --- | --- |
| Resident impostor slots | Enter a Convergence system containing no tracked Convergence fleet. Rating 1: one impostor; rating 2: one or two; rating 3: two or three. These replace all former resident sleeper slots. Existing resident sleepers are replaced on the next visit when not in battle. |
| Additional resident impostor | During the same system population, an extra disguised fleet has a 25% / 40% / 60% chance at ratings 1 / 2 / 3. It closes on the player and reveals itself through proximity, comms or a sensor check. |
| Remote-system strays | Enter another remote system: up to 3% chance, scaled by remoteness, with a 30-day cooldown. Sleeper:impostor weights are 1:2; no salvage sites means only impostors qualify. Remote impostors emerge with a small 450-radius arrival cloud, lasting three days with a fade during its final day. |
| Salvage ambush | Finish consuming a salvage site (debris fields excluded). Chance is 25% in a Convergence system and normally 3–6% elsewhere in eligible unclaimed space or hyperspace. Budget is 0.9–1.3× player warship fleet score, with a 30-ship cap. A temporary cloud forms around the player outside hyperspace. |
| Orbital storm waves | Approach an orbiting cloud: 1,400-unit proximity threshold, 0.5-day active window, maximum two small fleets, waves at least 0.2 days apart. Each cloud has a 30-day cooldown and requires leaving beyond the larger 2,100-unit threshold before re-entry can trigger it again. |
| Scattered-cloud waves | Permanent scattered clouds now use exactly the same encounter controller, timings, caps and re-entry restriction as orbital storms. Existing scattered clouds register automatically. |

Cloud fleets are sized at random between a small fleet (`smallFleetPoints` 10 FP, `smallShips` 3) and the system's resident fleets at its threat rating (the rating's impostor FP range at the system's remoteness, and its ship cap), subject to available hulls. They are bound to their home gas, keep Convergence cloud sensor immunity and return/despawn after ten days. The global 12-fleet cap is checked before cloud and remote-stray spawns. Approaching several separate clouds can trigger each independently.

Resident system population happens again only on entering after the system is empty of tracked fleets and at least 90 days since its last population. The normal global-cap check is not applied to that population routine. A Convergence-system salvage ambush likewise currently bypasses the normal global-cap and 30-day salvage cooldown checks; outside Convergence systems those checks apply. The 25% local ambush chance is still rolled per consumed salvage site.

In test mode traditional probability rolls become guaranteed and their ordinary cooldown checks are bypassed. All eligible unoccupied systems become Convergence systems, with the documented Remnant/core/hidden/isolated/market exclusions. Cloud encounters intentionally retain their half-day cutoff, two-wave cap, re-entry latch and 30-day per-cloud cooldown, even in test mode. The Console Commands `conv_cloud orbit` command creates a live debug cloud using the same spawn rules; `conv_cloud spawn` creates a visual preview and does not add a separate encounter route.

Permanent cloud/environment creation is separate from fleet creation: each Convergence system gets 3–6 scattered persistent clouds and 2–3 orbital storms when first visited. Orbital layouts use distinct radius bands. Temporary salvage ambush mist and visual preview clouds are not registered as extra permanent scattered spawners, avoiding duplicate waves on top of the original salvage ambush.
