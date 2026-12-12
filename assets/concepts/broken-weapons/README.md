# Broken weapon commodity icons

All 18 full-resolution design masters approved and uploaded, final six approved 2026-12-11: Recursion medium/large, Bifurcation medium/large, Echo small/medium, Predatory small/medium, Seeder small/medium, Synaptic small/medium, Entanglement medium, Consumption medium/large, Implosion medium/large, Swarm medium. The nine experimental wings' broken designs are in `../broken-fighters/`.

Preserve the recognisable intact base weapon; desaturate to lifeless cold steel with inactive cores. Attached torn mounting machinery, severed cables, ruptured pipes and sheared ship ribs. Damage mainly around the weapon. No glow, blood, flesh, crate or platform.

`tools/export_experimental_turrets.py` exports every master here (and in `../broken-fighters/`) to a 128 px cargo icon, `graphics/icons/cargo/broken/<experimental id>.png` (`<weapon>-<size>` maps to `conv_exp_<weapon>`, `_s` for small, `_l` for large; a fighter `<wing>` to `conv_exp_<wing>_wing`), and registers them in `data/config/settings.json`. Rerun it after adding or changing a master.
