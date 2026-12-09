# Unbroken Vigil — approved replacement art

Approved 2026-12-09: restart from the base Severed Onslaught, preserving flowing lattice lines with sleek blackened metal and stronger emerald underglow. The final approved edit adds worn ivory markings along both outer arms and small matching identification bars at their tips. It supersedes the ivory/burgundy engineering-armour design and the unapproved heavy-bulkhead and black/red or black/green paint trials.

Approved full-resolution source: `assets/concepts/unbroken-vigil/approved-emerald-ivory.png` (1086 × 1448, transparent). Native export: `graphics/ships/convergence/onslaught_base/unbroken_vigil.png` (288 × 384). `tools/export_unbroken_vigil.py` crops transparent source padding and uniformly fits the artwork into the existing Severed Onslaught's occupied bounds without changing the native canvas. It regenerates the half-resolution additive glow and native-size drained-lattice overlay using the existing `make_lattice_glow.py` functions, plus wiki/forum comparison images.

The hull ID, sprite path, base hull, hardpoints, engines, collision data, fitting and gameplay remain unchanged. Existing Unbroken Vigil ships receive the art on restart. The `_dead.png` file is the reserve-drained colour overlay, not a separate wreck.

Validation: native/export dimensions, alpha margins, overlay alignment and skin paths checked; inspected the native sprite and comparison image. Full-resolution source retained for future edits. In-game weapon/engine registration and glow intensity still need playtesting. No Java changes or jar rebuild are required for this asset replacement.
