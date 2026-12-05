# Rehabilitated hull art workflow

## Approved target

Use [Dominator option A](../assets/concepts/rehabilitated-ships/dominator-dark-steel-green-A.png) as the material, lighting and contrast reference for subsequent rehabilitated hulls.

- Retain the Converged hull's twisted alien metallic lattice and transformed silhouette.
- Replace all flesh, membranes and living-looking inserts with hard armour and machinery informed by that hull's original sprite.
- Use dark bare gunmetal for BOTH the inset armour and lattice; no original faction paint.
- Emerald green energy emerges from underneath the lattice through narrow recessed seams and selected circular cores. It is light, not green paint or glowing flesh.
- Deep nearly black recesses and crisp worn silver highlights on raised edges provide high local contrast while the ship stays dark overall.
- Preserve each hull's own proportions, weapons, engine positions and orientation.

Option A is the approved finish. Options B (black lattice over lighter armour) and C (bright lattice over black armour) were comparison trials, not the selected style. Cyan, amber and violet were lighting trials; emerald green is the selected treatment.

## Inputs and their roles

| Input | Role |
| --- | --- |
| This hull's Converged sprite | Edit target; authority for silhouette, alien lattice, transformed structure and component placement |
| This hull's original/base sprite | Restoration reference for actual armour, panel layout, vents and machinery; not an overlay to paste over the generated hull |
| Approved Dominator option A | Material/contrast/lighting reference only when working on another hull; never borrow its geometry |

For the Dominator, the supplied inputs were `converged.webp` and `dominator_base.webp`. Native source identifiers: `libfile_e72d341ce20c81918b01f6c78769b57c` and `libfile_c53ec639f8b88191af743fc888e78977`, respectively.

Approved output: `assets/concepts/rehabilitated-ships/dominator-dark-steel-green-A.png`, 1387 × 1134 PNG.
SHA-256: `6c5f4d44c3677b914d130f95397514b7ff967ad0abdce0d88cca83a4ad5e21f8`.
Git blob: `a91fa87d85505347476528091bb3e52202c2cefa`.

## Actual generation method

This was a sequence of reference-image edits using the built-in image-generation tool, not a deterministic Photoshop/Pillow composite, multiply layer or programmatic recolour. Each intermediate was inspected before the next edit. All calls requested `transparent_background: true`. No seed, explicit model version or size parameter was supplied. Re-running prompts can produce differences; the committed approved image remains the visual authority.

The successful lineage was:

1. Converged target + base-hull reference → rehabilitated hull retaining original painted armour.
2. That result → bare silver metal with cyan recessed underglow.
3. Cyan result → dark gunmetal armour and lattice with emerald green underglow.
4. Dark green result → option A with deeper recesses and sharper worn silver highlights.

The green version was derived from the cyan version, not from the amber or violet trials.

Intermediate native file identifiers, for recovering the original editing chain if needed:

| Stage | Native file identifier |
| --- | --- |
| Restored original-colour armour | `libfile_53acb900607881918c58e95323693c23` |
| Bare metal / cyan | `libfile_e1f11f0f50048191ae2b08c70e49cf03` |
| Dark metal / green | `libfile_41b98f46c5b08191b5183403cd72f4db` |
| Approved option A | `libfile_5105d091dad08191b007e705ea4989ac` |

## Repeating the workflow for another hull

1. Load and inspect that hull's original and Converged images. Identify all fleshy regions and all structural details that must remain.
2. Apply the restoration edit below with Converged first and base second. Substitute the hull name and its actual paint/material details.
3. Apply the bare-metal, dark-green and contrast edits in order, each using the previous result as its edit target.
4. If option A is supplied as an extra style reference, explicitly identify it as a finish reference only.
5. Review the result at both full resolution and intended in-game viewing size. Regenerate a targeted defect rather than accumulating unnecessary redesign passes.
6. Keep the approved full-resolution source PNG and its provenance. Exporting a game-ready hull, collision geometry, hardpoints and engine coordinates is a separate implementation step.

Do not paste sections of the original hull on top of the generated artwork. The base image informs restored mechanical surfaces; the Converged image controls the transformed structure.

## Exact Dominator prompts

The following are the prompts actually used on the successful lineage, preserved verbatim.

### 1. Restore hard surfaces beneath the Converged framework

Inputs: Converged image first, original Dominator second.

```text
Edit/composite the attached Starsector Dominator into a REHABILITATED CONVERGED hull concept. Image 1 is the EDIT TARGET: Converged ship, authoritative for silhouette, twisted alien metallic exoskeleton, skeletal ribs, exact overhead geometry, gun positions, engine positions and all proportions. Image 2 is MATERIAL/RESTORATION SOURCE: original Dominator, authoritative for restored armour plates, cream/ivory and muted olive industrial paint, grey metal machinery, copper-orange mechanical panels, vents and surface texture. Preserve the Converged target's dark metallic alien skeletal framework and twisted structurally transformed appearance. Replace ALL red fleshy organic tissue, red membranes, bloody tendons, red glowing cores and red living-looking inserts INSIDE and BETWEEN that framework with the corresponding BASE SHIP's solid armour and mechanical textures: ivory/olive armour plates, grey machinery, copper-orange panelwork and vents placed in their corresponding hull regions. The idea is original Dominator material exposed through the retained alien framework, not repainting flesh beige. No organic tissue remains: every inset is recognisably hard industrial metal from image 2. Red glowing circular organs become unlit mechanical gun mount/vent assemblies based on source. Retain alien dark silver ribs over those restored original surfaces. Result should remain alien, twisted and visibly scarred by assimilation, but fully non-fleshy, rehabilitated and mechanically functional. Do not revert to stock Dominator or replace the alien structure with clean original outline. Preserve target exact wide compact hull proportions and orientation, bow up, engines down. One isolated COMPLETE ship, strict orthographic TOP DOWN 2D painterly Starsector sprite, fine crisp industrial details, no perspective or 3D scene, no text, no comparison sheet, no extra ships, no new appendages. Transparent background, generous clear margin, no cropping. Match original source placement rather than redesigning the ship.
```

### 2. Bare metal and recessed illumination

Input: stage 1 result.

```text
Edit this rehabilitated Converged Dominator spaceship sprite. Preserve EXACT ship geometry, wide compact silhouette, twisted alien skeletal framework, gun and engine positions, strict orthographic top-down orientation and all fine mechanical details. Change ONLY materials and added under-framework illumination. All original cream/ivory/olive and orange painted inset hull plates must become UNPAINTED BARE METAL: brushed silver steel, worn aluminium and gunmetal with clearly readable panel seams, vents and original machinery. Keep outer twisted alien framework darker charcoal steel, hard metallic and non-fleshy. Add restrained luminous CYAN / ICE BLUE energy glow emanating from BENEATH the framework: recessed light in narrow seams and gaps between alien ribs and bare metal armour, local soft cyan illumination on undersides of ribs, selected recessed circular cores softly cyan. Light source concealed under structure, NOT painted coloured ribs or neon outlines around entire hull, NOT broad glowing membranes. Most hull remains neutral bare metal, mechanical surfaces detailed and readable. No flesh, no red, no cream/orange paint. One complete isolated ship, transparent background, generous margin, no text, no scenery, no perspective, no cropping, preserve source proportions.
```

### 3. Darken the metal and select green

Input: stage 2 cyan result.

```text
Edit this rehabilitated Converged Dominator spaceship sprite. Preserve EXACT existing geometry, wide compact silhouette, proportions, twisted alien lattice ribs, gun mounts, engines, vents, fine mechanical detail and strict orthographic top-down orientation. Two changes ONLY: (1) Darken BOTH bare metal inset hull plating AND alien lattice substantially: smoked gunmetal / dark graphite steel plating, deeper charcoal blackened steel lattice. No bright silver panels; retain subtle worn steel edge highlights and readable industrial texture so dark forms remain distinct. Lattice should feel metallic, alien and twisted, never fleshy. (2) Replace ALL cyan illumination with luminous EMERALD GREEN energy from UNDERNEATH the lattice: narrow recessed green seams, hidden light leaking from gaps between ribs and hard armour, selected circular cores softly green, controlled local reflected light on undersides of dark ribs. Pure green rather than teal or yellow. Most ship remains dark neutral metal, not green painted armour. Glow clearly visible against dark metal but does not wash out machinery. No organic membranes, no flesh, no red, no orange or cream paint, no structural redesign or added appendages. One isolated complete ship on transparent background, no text, no scenery, no perspective, generous clear margin and no cropping.
```

### 4. Approved option A contrast pass

Input: stage 3 dark-metal / green result.

```text
Create metal contrast variant A of this EXACT rehabilitated Dominator sprite. Preserve identical geometry, silhouette, proportions, framework paths, mounts, engines and green underglow placement. Treatment A: DARK STEEL with sharply defined silver edge highlights. Keep hull and alien lattice dark gunmetal, deepen recessed crevices nearly black, add brighter crisp worn silver highlights on raised rib edges, panel bevels, pipes and mechanical details. Strong local surface contrast, forms readable at small sprite scale, rich dark overall value, not flat grey. Emerald energy remains restrained recessed under-framework glow, not larger or brighter than reference. All surfaces hard bare metal, no flesh or coloured paint. Same strict orthographic top-down one complete isolated ship, transparent background, generous margin, no text or labels, no perspective or structural redesign.
```

## Condensed prompt for new hulls

This is a proposed shortcut for matching the approved finish; it was not the exact multi-pass process used for the Dominator. If it drifts, use the staged process above.

```text
Create a rehabilitated Converged [HULL NAME] from the supplied images. Image 1 is this hull's Converged edit target and controls all geometry, silhouette, alien lattice, gun positions, engines and proportions. Image 2 is this hull's original sprite and supplies mechanical armour, panel and vent details. Image 3 is approved Dominator option A, a material/contrast/lighting reference ONLY; do not copy its shape.

Keep the twisted alien structural transformation, but replace every fleshy membrane, tendon and red living core with hard mechanical armour and machinery informed by image 2. Both lattice and inset hull must be dark unpainted gunmetal steel. Deep nearly black recesses, crisp worn silver highlights on raised rib edges, bevels and machinery; strong local contrast but dark overall. Restrained emerald green energy leaks from UNDERNEATH the lattice in narrow seams and selected recessed circular cores. Neutral metal stays neutral; no green painted plates, glowing membranes, red flesh or original faction paint.

Preserve this hull's exact proportions, footprint, orientation and component placement. Strict orthographic top-down painterly Starsector sprite; one complete isolated ship on transparent background, with clear margins and no text, perspective, scenery, extra appendages or cropping.
```

## Review criteria

- Same recognisable hull and Converged framework; no stretching, squashing or unintended new silhouette.
- All formerly organic areas read as hard panels, vents or machinery.
- Dark lattice and dark armour with sharp metal highlights; not the unselected lighter-armour B or bright-lattice C treatment.
- Emerald glow is underneath the framework and does not obscure surface detail.
- No red tissue, coloured faction paint or flesh-like beige replacements.
- Weapon mounts and engines remain in their original relative positions.
- Full hull fits within the canvas; inspect the alpha channel and check for clipping/halos before a game export.
- AI edits are not guaranteed pixel-aligned even when prompted; verify geometry rather than assuming exact registration.


## Base hull scope (2026-12-05)

Generate one rehabilitated artwork per base hull only. Do not generate separate LP/Pather, P/pirate, Hegemony/XIV, LG, Tri-Tachyon or other faction-specific livery variants. Base-game hulls with distinct structures remain distinct; faction recolours are skipped.
