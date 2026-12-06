# Shared mod icon style

Approved by Kete on 6 December 2026. Use this as the default for future mod icons and revisions unless the user requests a different direction.

## Visual direction

- Borderless square composition on a near-black background.
- Mostly monochrome: silver, ivory, charcoal and black, with ONE striking accent hue per mod.
- High-contrast, hand-painted science-fiction game artwork with sculptural metallic relief, broad clear shapes and consistent directional lighting.
- A large centered motif that communicates the mod's theme, with a small safe margin so tips and edges remain intact.
- Match the visual weight and scale of the approved icons. Prioritize a recognizable silhouette at 40 × 40.
- No circular borders, medallions, enclosing frames, decorative orbit rings, text, or labels within the icon.
- Avoid multiple accent colours, excessive fine detail, and busy backgrounds. Restrained glow may use the same accent hue.
- For biological subjects, retain an organic silhouette; match the silver/charcoal palette and rendering rather than forcing mechanical details.

## Approved family

| Mod | Accent | Motif | Approved reference |
| --- | --- | --- | --- |
| Captains, Crews & Consciousness | Gold/yellow | Upright starship above three crew busts | [CCC](https://github.com/Kete13/Captains-Crews-Consciousness/blob/main/icon.png) |
| Hyperspace Fauna / Living Hyperspace | Violet/purple | Swept-wing alien manta with a curling tail | [Fauna](https://github.com/Kete13/Living-Hyperspace/blob/main/icon.png) |
| The Convergence | Crimson/red | Threefold angular alien lattice around a dark energy aperture | [Convergence](https://github.com/Kete13/Starsector-Convergence/blob/main/icon.png) |
| Service Liveries | Teal | Upright silver/charcoal ship with a bold teal lightning chevron | [Service Liveries](https://github.com/Kete13/ServiceLiveries/blob/main/icon.png) |

These are colour families, not measured hexadecimal specifications. For new mods choose one accent that supports their theme while retaining the shared monochrome treatment.

## Reusable generation brief

Create a borderless square Starsector mod icon showing [MOTIF]. Use high-contrast silver/ivory and charcoal artwork with ONE striking [ACCENT] hue on a near-black background. Sophisticated hand-painted sci-fi game icon aesthetic, sculptural relief, broad clear shapes, consistent directional lighting, large centered silhouette with safe edge margins. Optimize readability at 40 pixels. No enclosing frame, circular badge, decorative orbit ring, text, labels, extra accent hues or busy background. Use the approved family icons as visual references.

## Export and implementation

1. Generate a preview and obtain approval before replacing artwork.
2. If using a comparison sheet, extract each artwork panel without its labels or gutters; preserve the full silhouette and square proportions.
3. Export a clean 256 × 256 PNG using high-quality downsampling.
4. Inspect at both 256 × 256 and 40 × 40 at actual size.
5. Use identical image content for root `icon.png` (TriOS) and the path configured in `data/config/LunaSettingsConfig.json` (LunaLib).
6. Confirm both files and the configured path after upload. State whether actual in-game rendering was tested.
7. Preserve source artwork when practical. Do not use superseded framed designs as the reference.

## Current LunaLib paths

| Repository | Path |
| --- | --- |
| Captains-Crews-Consciousness | `graphics/ui/nc_mod_icon.png` |
| Living-Hyperspace | `graphics/ui/living_hyperspace_icon.png` |
| Starsector-Convergence | `graphics/icons/convergence_icon.png` |
| ServiceLiveries | `graphics/icons/service_liveries.png` |
