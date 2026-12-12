# Convergence ambush nebula and storm

Six approved sprites are preserved byte-for-byte in graphics/terrain/convergence:
01 is the original; 02 is the successful exact-prompt repeat; 03–06 are the final approved batch. All other generated variants were rejected and are excluded.

## Behaviour

Salvage ambush mist retains vanilla nebula terrain for sensors and battlefield generation. A separate campaign entity overlays one randomly selected approved sprite, at a random rotation, above fleets. It fades in over 0.25 campaign days. Its broad central cloud obscures the surrounding view.

The visual storm uses irregular 0.8–3.8 second quiet intervals, longer recursively jagged, forked near-white bolts with pale hot cores, a cool white glow and multiple brightness pulses and a independent localized white illumination of the alpha-masked cloud. The lightning does not cause damage, flux or EMP; the orbital gas itself applies nebula movement and sensor penalties. Animation stops while paused. Storm brightness follows cloud opacity.

When a player battle involving the associated ambush fleet finishes, the cloud fades from its current opacity to zero over exactly one campaign day, then both the overlay and vanilla terrain are removed. Victory is not required. Unrelated battles do not trigger dispersal; repeated callbacks do not restart the timer. An unattended cloud retains its configured lifetime, fading during its final day. State is saved with the existing fleet manager and custom campaign entity; old saves with vanilla-only clouds retain their existing cleanup behaviour.

## Validation and current limitation

Compiled successfully against the user-supplied Starsector API, JSON, LWJGL and log4j jars using Eclipse ECJ with Java 8 source/bytecode targets. Verified the rebuilt jar contains MistStorm, Mist and its Cloud, CommsListener and ConvergenceFleetManager, all with class-file version 52, and excludes compile-only Console Commands/LunaLib stand-ins. The matching storm entity registration is enabled. PNG transparency, source hashes, configuration references and fade endpoints were also checked. In-game visual and lifecycle testing remains pending.

build.sh verifies MistStorm.class before publishing the jar and activating the registration staged in tools/config/nebula-custom-entities.json. Distribute jars/convergence.jar and data/config/custom_entities.json together.

In game, test an ambush: watch fade-in and at least several discharges, pause, save/reload, then win or retreat and check opacity at 0, 0.5 and 1 day after battle. Also test an unrelated battle and an ambush avoided until its configured expiry. Check cloud scale, visual occlusion, zoom, GL state and frame rate, and tune density/brightness based on play testing.

## Exact approved generation prompt

Create a single game-ready nebula sprite for a Starsector mod faction called the Converged. Top-down 2D space game environmental sprite, similar to Starsector's soft painterly nebula clouds: an irregular sprawling cloud formation, smoky layered dust, delicate diffuse gaseous edges, realistic understated space-game texture, no hard boundary. Predominantly desaturated charcoal grey, muted slate and dusty grey-mauve gas, with restrained crimson red wisps winding organically through the cloud, like subtle thin tendrils and internal filaments. Low saturation overall; red is visible but atmospheric, not neon. Some deeper smoky cavities and soft pale dusty highlights give depth. Broad asymmetrical organic silhouette with several curling lobes, all edges feather naturally into full transparency. Cloud fills most of a square canvas with comfortable transparent margins. Isolated nebula only, transparent background. No stars, no planets, no ships, no text, no frame, no symbols, no bright explosions. High-quality hand-painted sci-fi game asset, detailed at close range yet cohesive when scaled down.

Generated individually with the built-in image tool and transparent_background=true. Do not add silhouette constraints to this prompt: those attempts were rejected.

## Storm and ambush tracking revision

Lightning uses five levels of midpoint displacement for 32-segment main channels, with three jagged branches per channel and occasional paired channels. Three layers of near-white additive world-space quads replace driver-dependent straight GL lines. Discharges last 0.65 seconds and illuminate the cloud more strongly. Visual tuning still needs an in-game check.

While the associated ambush cloud is active before its battle finishes, only its ambusher receives 20x sensor strength and +10,000 sensor range. This supplements the existing INTERCEPT and always-pursue behaviour so nebula concealment is less likely to break contact. The named modifiers are refreshed for existing clouds and removed after battle or cloud cleanup; they do not affect the player or other fleets and do not provide sector-wide knowledge. In-game pursuit should be verified while the player moves through and out of the mist.

## Ambush fleet budget

Each salvage ambush rolls a fresh uniform multiplier from 0.9 to 1.3 against the player's warship fleet-point score (civilian ships excluded). The previous fixed minimum budget is removed so small fleets do not receive oversized ambushes. Fleets with no warship score do not trigger this ambush. Actual composition depends on available hulls and the existing 30-ship cap. The range is configurable through salvage.fleetRatingMin and salvage.fleetRatingMax in spawning.json.

## Synchronized fade and internal lightning

Ambush terrain now uses MistTerrain, a vanilla nebula subclass whose render colour alpha follows exactly the overlay opacity, including on the map. Existing saved ambush nebulae are replaced with the subclass using the same tile parameters and position. Natural nebulae are untouched. This removes the fully visible vanilla layer that previously remained until cleanup.

Visible forks are near-white with a cool white halo. Independent, randomly positioned sheet-lightning flashes brighten local patches of the actual cloud texture with soft radial falloff and multiple pulses; the texture alpha masks the flash to cloud gas. Internal flashes can occur without a visible bolt.

## Cloud motion, debug tools and orbital crescents

The cloud sprite is now drawn on a 32×32 continuous textured mesh. Slow overlapping waves provide ripple and sway without opening holes in its dense centre. Gas, internal light patches and bolt endpoints share the deformation. Motion pauses with the campaign and resumes from its saved phase. Existing clouds default to the combined motion style. Fade-in and post-battle fade-out remain 0.25 and 1 campaign days.

The approved 45-degree orbital cloud is sprite 7. Its curve is aligned to its parent star using exact circular world-space geometry. Orbital storms apply vanilla-equivalent effects only within their alpha-derived gas footprint, without introducing a circular vanilla nebula across the transparent hollow. Two or three are seeded when visiting a Convergence system with a primary star, once per system per save, including existing saves. They orbit at radii of 10,000–16,000 units (or farther when needed to clear a large star by 5,000 units), with periods scaling from 180 days at a 12,000-unit radius. Other systems are unchanged except explicit debug placement.

Approaching within 1,400 units starts a 0.5-day spawn window. A cloud may produce at most two small fleets, spaced by at least 0.2 days. Each targets 15–25% of player warship FP with an 8–60 FP budget and five-ship cap (actual composition follows available hulls). Global active fleet limits still apply; the special test-mode Onslaught injection is excluded for these small fleets. Fleets pursue for two days, then receive a return/despawn assignment. They get the temporary ambush sensor bonus during pursuit. The cutoff stops new spawns; it does not erase existing fleets. The cloud remains in orbit.

After triggering, a 30-day cooldown applies, and the player must leave beyond 2,100 units before another approach can trigger it. Leaving the system or returning after the cutoff never produces catch-up waves. Trigger timestamps, wave count, exit latch, orbit and cooldown are saved. All six orbital settings are in `orbitalClouds` in `data/config/convergence/spawning.json`; setting `enabled` false stops natural seeding/spawning. Defaults: `minCountPerSystem: 2`, `maxCountPerSystem: 3`, `scatteredClouds: true`, `triggerRange: 1400`, `windowDays: 0.5`, `cooldownDays: 30`, `maxFleetsPerWindow: 3.2` (60% more than the original 2; the fraction is the chance of one more fleet, so three fleets, four one time in five).

### Console Commands debug options

Requires Console Commands. Run on the campaign map in a normal star system. Sprite 1–6 are approved full clouds; sprite 7 is the approved 45-degree arc.

| Command | Effect |
| --- | --- |
| `conv_cloud spawn 1 all` | Spawn a debug cloud at the player, with combined ripple and sway |
| `conv_cloud spawn 7 ripple` | Preview the new crescent with rippling motion |
| `conv_cloud sprite 4` | Switch the latest debug cloud's image |
| `conv_cloud motion still` | Disable motion for comparison; also accepts `ripple`, `sway`, `all` |
| `conv_cloud lighting internal` | Isolate internal sheet lightning; also accepts `bolts`, `both`, `off` |
| `conv_cloud flash` | Trigger both flash generators on the next unpaused frame |
| `conv_cloud fade` | Start the latest debug cloud's one-day dispersal |
| `conv_cloud orbit` | Add an orbiting debug crescent near the player, with live spawning rules |
| `conv_cloud status` | Report orbital window/cooldown, spawn count and exit latch in this location |
| `conv_cloud clear` | Remove only debug clouds; natural clouds and fleets are retained |

Compilation and standalone checks passed for timer cutoff boundaries, re-entry/cooldown restrictions, spawn caps and continuous, bounded, non-folding mesh deformation. In-game appearance, orbit placement, actual fleet AI, save/reload and frame rate still require testing. Run the standalone checks by compiling `tests/CloudMechanicsTest.java` with `CloudMotion.java` and `CloudWindow.java`, then running `CloudMechanicsTest`.

## Approved large 45-degree orbital storm

Replaces the earlier C-shaped prototype with the approved 2172×724 horizontal arc, byte-for-byte. The renderer preserves its aspect and texture detail rather than stretching it into a square. A measured alpha-weighted texture centreline is mapped to a mathematically exact 45-degree circular arc around the star. The gas thickness, internal flashes, forks and subtle ripple/sway all use that shared mapping.

Natural radii are 10,000–16,000 campaign units, increased if necessary to remain at least 5,000 units above the star's surface. At these radii the chord is about 7,654–12,246 units and the orbital arc length about 7,854–12,566 units. Orbital period is 180 × (radius / 12,000)^1.5 days. The local positive Y direction points away from the star; the storm midpoint follows its entity orbit.

Encounter distance is now measured to the nearest point of the whole curved band, including its ends, rather than only to the entity midpoint. Spawn positions are sampled along the arc itself. The 0.5-day cutoff, two-fleet cap, 30-day cooldown and re-entry latch are unchanged. Existing saved orbital clouds migrate in place to the large-radius geometry without adding duplicates or resetting their encounter timestamps/counts. `conv_cloud orbit` creates a large storm at the player's orbital direction; near a star it may be farther away to satisfy the minimum radius. `conv_cloud status` reports its radius.

Full compilation and standalone geometry tests passed: centreline radius, chord width, proximity at midpoint/endpoints, radial offset, angle wrap and opposite-side exclusion. Existing motion/timer checks also pass. In-game scale, visuals and save migration remain to be verified.

## Non-interactive clouds and orbital nebula penalties

The cloud entity is tagged with Starsector's `non_clickable` tag and has a default selection radius of zero. The earlier unrecognised `isClickable` configuration is removed. Runtime tagging also repairs already-saved clouds on their first render or advance, including when paused. Cloud rendering does not depend on the selection radius.

Orbital gas now applies vanilla nebula movement and visibility effects to all fleets passing through it: `Misc.getBurnMultForTerrain(fleet)` determines the max-burn multiplier, and the detected-range multiplier is the native nebula's 0.5. Both use the same short-lived stat modifiers as vanilla, so they expire shortly after leaving. Effects are skipped when the fleet is already inside vanilla or ambush nebula terrain to prevent stacking.

The footprint follows dense gas cross-sections measured from the approved sprite alpha, transformed by the same rotation, orbital curvature and subtle ripple/sway as rendering. Transparent margins, the starward hollow, and space outside the band are unaffected. Timed spawning range is unchanged; it is deliberately wider than the movement-effect footprint.

Compilation passed against the supplied API jars. Actual compiled-plugin tests passed for runtime non-clickability, old-save tag repair and dense-gas containment at multiple radii/rotations, with hollow and empty-space exclusion. Existing orbit geometry, mesh and encounter timer checks passed. In-game click-target and movement behaviour still require verification.

## Convergence cloud habitats

Each Convergence system gains 3–6 scattered persistent clouds at random positions when visited, including existing saves. These use the approved full-cloud sprites, randomly selected rotation, size, mirroring and animation phase. Ambush clouds use the same free-rotation/variation setup. Scattered clouds keep their nebula terrain and do not expire on the ambush timer. Set `orbitalClouds.scatteredClouds` false to stop seeding additional scattered clouds.

Orbital layouts now contain a stable random 2–3 natural storms per system. Radius bands are separated by at least 2,400 units: base radius is max(10,000, star radius + 5,000), each subsequent band starts 4,000 units farther out, with up to 1,600 units of jitter. Existing layouts upgrade once, adding a third storm only where the saved roll calls for one; existing encounter timestamps and counts are retained. Debug storms do not count toward natural layouts. Orbital phases and texture mirroring are random, but facing remains aligned to the star: arbitrary independent rotation would break the approved circular curve. The same approved arc is mapped to every radius, so no additional artwork is needed.

Revealed resident fleets have a 70% chance every two days to seek a nearby cloud, biased toward closer ones, without replacing an active interception or withdrawal. The preference is inserted as a temporary movement assignment so their earlier duties remain queued. Disguised fleets keep their disguise behaviour.

Fleets born in clouds receive a saved home cloud and a waypoint within its gas. Cloud-born fleets use their exact spawn phase, follow that moving waypoint as the storm orbits, attack the player only while both are within their home gas, and return when displaced outside it. The always-pursue flag is removed for these fleets. Existing saved orbital children are adopted as well; previously tracked fleets found inside gas on their first habitat check receive a home. Fleets return/despawn after ten campaign days to avoid filling the global active-fleet limit indefinitely. The half-day spawn window, two-wave cap and 30-day cooldown remain unchanged.

Convergence fleets, including disguised ones, ignore the custom clouds' sensor/visibility penalty while still receiving movement drag. A temporary counter cancels overlapping natural-nebula visibility penalties while inside Convergence gas; repeated terrain instances are counted only once. Other fleets retain the normal penalties.

`conv_cloud status` now reports the scattered persistent-cloud count as well as orbital encounter timers. Full compilation and standalone tests passed for cloud count/radius separation, home-cloud chase restrictions, gas waypoints under mirroring and all motion styles, faction/disguise detection, sensor-immunity overlap cancellation and cleanup, plus the prior mesh/timing/footprint checks. In-game seeding, fleet behaviour, visual variation and save/reload verification remain pending.

## Shared spawning for scattered and orbital clouds

Permanent scattered clouds now register idempotently with the same saved encounter controller as orbital storms, including clouds from existing saves. They use the identical proximity trigger, 0.5-day window, two-wave cap, 0.2-day spacing, 30-day cooldown and leave/re-enter requirement. Their fleets use the same small-fleet budget and home-cloud retention rules. Static cloud registration does not require an orbital radius or star and does not overwrite its original fade/rotation. Orbital layout counting explicitly excludes scattered spawners. Temporary salvage mist and visual-only preview clouds are excluded.

`conv_cloud status` lists both kinds of spawning cloud. See `docs/spawn-overview.md` for all fleet creation routes, default probabilities, repopulation and test-mode/cap exceptions. Full compilation and scattered registration/proximity/shared-window tests passed, alongside the habitat, sensor and prior timer tests; in-game verification remains pending.

## Resident impostors, map visibility and finer lightning tips

Resident population now fills the former sleeper slots with disguised impostors, keeping the same per-rating counts and the existing additional impostor chance. Existing resident sleepers are replaced when their Convergence system is next visited, except fleets currently in battle. Remote-system sleeper strays remain available. Remote-system impostors get a small arrival cloud (450-unit terrain radius, three-day lifetime, final-day fade); this temporary arrival cloud is not an extra permanent wave generator. Legacy `sleepers` count keys are retained for settings compatibility and their resident-facing Luna labels now say impostors.

Every cloud now has a saved map-only terrain helper that renders the actual textured mesh, matching its shape, orientation, location, orbital motion and fade at map zoom. It adds no clickable marker or duplicate terrain effects, automatically attaches to old saved clouds, and cleans itself up when its owner disappears. Map rendering omits lightning for clarity and performance.

Main lightning channels taper smoothly to 1.5% of full width at both tips. Forks start thinner and narrow toward their ends. The generated segment geometry carries continuous endpoint widths; legacy saved four-coordinate segments remain readable until the next discharge.

There is one distinct orbital sprite/design in the repository: approved `nebula_07.png`, the 45-degree arc. Each system has 2–3 instances at different radii/positions with mirroring and animation variation. `nebula_01.png` through `nebula_06.png` are full-cloud designs, not additional orbital variants.

Full compilation and targeted lightning width/geometry and map-helper zoom/position/cleanup tests passed, with scattered-spawn, habitat and sensor tests passing too. In-game map appearance and resident migration remain to be verified.


### Bowed orbital cloud (sprite 8)

The approved sketch-derived cloud is a second orbital variant alongside sprite 7. Its dense backbone is projected onto an exact 65-degree circular arc; radial wisps retain their uneven shape. Its source texture is rotated losslessly into the renderer's horizontal convention. Alpha-derived centre/footprint samples live in `OrbitalArc`; the same variant geometry drives the campaign and map mesh, lightning, slowdown, proximity and fleet waypoints. Radius follows the existing separated orbital bands (at least 10,000 units and 5,000 above the stellar surface).

New orbital clouds choose between sprites 7 (45 degrees) and 8 (65 degrees). Existing natural clouds receive alternating variants once per system without changing their radii, encounter timers or fleets. Existing non-orbital clouds are unaffected.

Console preview: `conv_cloud orbit 8` places the new orbiting storm near the player; `conv_cloud orbit 7` selects the original, and `conv_cloud orbit` chooses randomly. `conv_cloud clear` removes debug clouds. Sprite 8 retains the existing 0.25-day fade-in, cloud movement penalty, Converged sensor exemption and bounded fleet-spawning window/cooldown. Map art is generated with `tools/make_cloud_map_sprites.py`.

Validation: full Java 8-targeted build against the game API (optional Console Commands/LunaLib compile stubs); geometry and rotated-footprint tests cover both arcs, and habitat tests cover mirrored animated waypoints for all eight sprites. In-game visual/playtest approval remains pending.

### Further approved sketch variants (sprites 9 and 10)

- Sprite 9: 60-degree main arc with large asymmetric sweeping branches.
- Sprite 10: shallow 22-degree main arc with three detached lanes, representing the approved larger-radius revision.

`conv_cloud orbit 9` and `conv_cloud orbit 10` preview these directly. The random orbital pool now contains sprites 7–10. Existing natural clouds receive sprites 9/10 once per system without resetting their orbits or encounters. There are four implemented orbital textures in total. The earlier unrevised four-lane preview is not used.

Both new textures are rotated losslessly into the horizontal renderer convention. `OrbitalProfiles` records their main-spine tracks and two-dimensional alpha masks, retaining separate gas lanes and empty gaps instead of filling a single radial envelope. Main spines project onto exact circular arcs at the assigned orbital radius. The source haze and side details remain part of each texture; in-game visual validation remains pending. The supplied map-generation script supports two-digit sprite indices.

Validation includes all eight cloud test suites, including new detached-lane/gap round trips through the compiled footprint lookup and animated mirrored habitat waypoints for all ten sprites. Full jar rebuilt against the game API with optional compile stubs.
