# Broken weapon commodity icons

Approved style: preserve the recognisable intact base weapon; fully desaturate it to lifeless cold steel with dark inactive cores. Surround it with attached torn mounting machinery, severed cables, ruptured pipes and sheared ship ribs, as if forcibly extracted and drained of its sustaining circulation. Damage belongs mainly to the surrounding machinery. No glow, literal blood, flesh, crate or platform. Transparent background; chunky readable shapes for commodity icons.

Approved (12): Recursion medium/large, Bifurcation medium/large, Echo small/medium, Predatory small/medium, Seeder small/medium, Synaptic small/medium. PNGs are full-resolution design masters.

Still to draw: Entanglement medium, Consumption medium/large, Implosion medium/large, Swarm medium (each has an interim icon made from its turret, drained to grey, until its art is added here), and the nine experimental wings (these show the generic broken icon with the fighter drawn over it).

`tools/export_experimental_turrets.py` exports every master here to a 128 px cargo icon, `graphics/icons/cargo/broken/<experimental weapon id>.png` (file names map `<weapon>-<size>` to `conv_exp_<weapon>`, `_s` for small, `_l` for large), and registers them in `data/config/settings.json`; adding a new master here and rerunning it replaces the interim icon.
