package kete.convergence.combat;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.OnHitEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

/**
 * EXPERIMENTAL Mandible wing jaws (conv_exp_f_mandible), test missions only.
 *
 * A short-range energy bite that punishes getting round a shield: a hit on armour or hull (not shield) bites
 * again for FLANK_BONUS of the shot's damage, scaled by the carrier's lattice reserve. The wing is set to attack
 * from the side (attackPositionOffset in wing_data.csv).
 */
public class MandibleOnHit implements OnHitEffectPlugin {
    static final float FLANK_BONUS = 0.6f;

    @Override
    public void onHit(DamagingProjectileAPI projectile, CombatEntityAPI target, Vector2f point, boolean shieldHit,
                      ApplyDamageResultAPI result, CombatEngineAPI engine) {
        if (shieldHit || !(target instanceof ShipAPI) || projectile == null || point == null) return;
        Guard.run("Mandible", () -> {
            ShipAPI ship = (ShipAPI) target;
            if (!ship.isAlive() || ship.isPhased()) return;
            float bonus = projectile.getDamageAmount() * FLANK_BONUS * ExperimentalShots.potency(projectile.getSource(),
                    ExperimentalShots.severed(projectile));
            engine.applyDamage(ship, point, bonus, DamageType.ENERGY, 0f, false, false, projectile.getSource());
        });
    }
}
