# Convergence ambush nebula and storm

Six approved sprites are preserved byte-for-byte in graphics/terrain/convergence:
01 is the original; 02 is the successful exact-prompt repeat; 03–06 are the final approved batch. All other generated variants were rejected and are excluded.

## Behaviour

Salvage ambush mist retains vanilla nebula terrain for sensors and battlefield generation. A separate campaign entity overlays one randomly selected approved sprite, at a random rotation, above fleets. It fades in over 0.25 campaign days. Its broad central cloud obscures the surrounding view.

The visual storm uses irregular 0.8–3.8 second quiet intervals, longer recursively jagged, forked near-white bolts with pale hot cores, a cool white glow and multiple brightness pulses and a independent localized white illumination of the alpha-masked cloud. The storm is visual only; it does not cause damage, flux or EMP. Animation stops while paused. Storm brightness follows cloud opacity.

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
