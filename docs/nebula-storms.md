# Convergence ambush nebula and storm

Six approved sprites are preserved byte-for-byte in graphics/terrain/convergence:
01 is the original; 02 is the successful exact-prompt repeat; 03–06 are the final approved batch. All other generated variants were rejected and are excluded.

## Behaviour

Salvage ambush mist retains vanilla nebula terrain for sensors and battlefield generation. A separate campaign entity overlays one randomly selected approved sprite, at a random rotation, above fleets. It fades in over 0.25 campaign days. Its broad central cloud obscures the surrounding view.

The visual storm uses irregular 2–9 second quiet intervals, short branching crimson bolts and a brief additive red illumination of the alpha-masked cloud. The storm is visual only; it does not cause damage, flux or EMP. Animation stops while paused. Storm brightness follows cloud opacity.

When a player battle involving the associated ambush fleet finishes, the cloud fades from its current opacity to zero over exactly one campaign day, then both the overlay and vanilla terrain are removed. Victory is not required. Unrelated battles do not trigger dispersal; repeated callbacks do not restart the timer. An unattended cloud retains its configured lifetime, fading during its final day. State is saved with the existing fleet manager and custom campaign entity; old saves with vanilla-only clouds retain their existing cleanup behaviour.

## Validation and current limitation

PNG dimensions, RGBA transparency, source hashes, config references and lifecycle maths were checked. This workspace does not contain the Starsector API jars or game runtime. The new Java sources have not been compiled or tested in game; the existing jars/convergence.jar is deliberately unchanged. Build with STARSECTOR_CORE set using ./build.sh before testing. Source upload alone does not activate these changes in the distributed jar. Until rebuilt, data/config/custom_entities.json is empty so the game does not load a missing MistStorm class. The full registration is staged in tools/config/nebula-custom-entities.json. After compilation, build.sh verifies MistStorm.class is present, publishes the jar, then activates that registration. Distribute the resulting jar and config together.

In game, test an ambush: watch fade-in and at least several discharges, pause, save/reload, then win or retreat and check opacity at 0, 0.5 and 1 day after battle. Also test an unrelated battle and an ambush avoided until its configured expiry. Check cloud scale, visual occlusion, zoom, GL state and frame rate, and tune density/brightness based on play testing.

## Exact approved generation prompt

Create a single game-ready nebula sprite for a Starsector mod faction called the Converged. Top-down 2D space game environmental sprite, similar to Starsector's soft painterly nebula clouds: an irregular sprawling cloud formation, smoky layered dust, delicate diffuse gaseous edges, realistic understated space-game texture, no hard boundary. Predominantly desaturated charcoal grey, muted slate and dusty grey-mauve gas, with restrained crimson red wisps winding organically through the cloud, like subtle thin tendrils and internal filaments. Low saturation overall; red is visible but atmospheric, not neon. Some deeper smoky cavities and soft pale dusty highlights give depth. Broad asymmetrical organic silhouette with several curling lobes, all edges feather naturally into full transparency. Cloud fills most of a square canvas with comfortable transparent margins. Isolated nebula only, transparent background. No stars, no planets, no ships, no text, no frame, no symbols, no bright explosions. High-quality hand-painted sci-fi game asset, detailed at close range yet cohesive when scaled down.

Generated individually with the built-in image tool and transparent_background=true. Do not add silhouette constraints to this prompt: those attempts were rejected.
