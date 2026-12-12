package kete.convergence.combat;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.OnFireEffectPlugin;
import com.fs.starfarer.api.combat.WeaponAPI;
import kete.convergence.Guard;

/**
 * Severed weapons whose projectile has no onFire effect of its own (tools/make_severed_weapons.py adds this one):
 * ties the shot to the lattice, so it deals half damage from a ship without a lattice reserve
 * ({@link ExperimentalShots#link}).
 */
public class SeveredOnFire implements OnFireEffectPlugin {
    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        Guard.run("Severed weapons", () -> ExperimentalShots.link(projectile, weapon));
    }
}
