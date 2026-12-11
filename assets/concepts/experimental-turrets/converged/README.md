# Approved Converged experimental turret concepts

All eighteen approved: Recursion medium/large, Bifurcation medium/large, Echo small/medium, Predatory small/medium, Seeder small/medium, Synaptic small/medium, Entanglement medium, Consumption medium/large, Implosion medium/large, Swarm medium.

These are full-resolution design masters. `tools/export_experimental_turrets.py` exports them to game size (small 32, medium 46, large 78 px on the longest side, lightly sharpened) as `graphics/weapons/convergence/experimental/turret_<weapon>_<size>.png`, with a glow mask (`_glow`, white where the red cores are, tinted by the weapon's glowColor as it fires) and Severed green copies (`_sev`). No hardpoint graphics are required: the weapons use the turret sprite for hardpoints too. Rerun the tool after changing a master.
