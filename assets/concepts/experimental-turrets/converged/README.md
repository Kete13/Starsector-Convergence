# Approved Converged experimental turret concepts

All eighteen approved: Recursion medium/large, Bifurcation medium/large, Echo small/medium, Predatory small/medium, Seeder small/medium, Synaptic small/medium, Entanglement medium, Consumption medium/large, Implosion medium/large, Swarm medium.

These are full-resolution design masters. `tools/export_experimental_turrets.py` exports them to game size (fitted within vanilla's turret sizes, width x length at most small 20x24, medium 30x36, large 44x58 px, lightly sharpened; it also writes each barrel tip into the weapon's turret and hardpoint offsets) as `graphics/weapons/convergence/experimental/turret_<weapon>_<size>.png`, with a glow mask (`_glow`, white where the red cores are, tinted by the weapon's glowColor as it fires) and Severed green copies (`_sev`). No hardpoint graphics are required: the weapons use the turret sprite for hardpoints too. Rerun the tool after changing a master.
