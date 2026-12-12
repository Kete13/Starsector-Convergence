package kete.convergence.combat;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.OnFireEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

/**
 * EXPERIMENTAL Brood wing torpedo (conv_exp_f_brood_torp), test missions only.
 *
 * The torpedo breaks open within SPLIT_RANGE of a hostile ship, or after SPLIT_TIME seconds, into SEEKERS homing
 * seekers fanned across SPREAD degrees, each carrying a sixth of its damage. A drained carrier's torpedoes release
 * fewer seekers (at least one). A torpedo that hits before splitting deals its full damage.
 */
public class BroodOnFire implements OnFireEffectPlugin {
    static final int SEEKERS = 6;
    static final float SPLIT_RANGE = 550f, SPLIT_TIME = 2.5f, SPREAD = 60f;
    static final String SEEKER_WEAPON = "conv_exp_f_brood_seeker";  // hidden weapon, for the seekers' speed and guidance

    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        if (ExperimentalShots.ignore(projectile)) return;
        Guard.run("Brood", () -> {
            if (projectile == null || weapon == null || engine == null) return;
            ExperimentalShots.link(projectile, weapon);  // Severed off-lattice: half damage
            ExperimentalShots.track(engine, new Brood(projectile, weapon));
        });
    }

    private static final class Brood implements ExperimentalShots.Behaviour {
        final DamagingProjectileAPI torp;
        final WeaponAPI weapon;

        Brood(DamagingProjectileAPI torp, WeaponAPI weapon) {
            this.torp = torp;
            this.weapon = weapon;
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            if (!ExperimentalShots.flying(engine, torp)) return true;
            ShipAPI source = torp.getSource();
            ShipAPI near = PredatoryOnFire.nearestHostile(engine, source, torp.getLocation());
            boolean close = near != null && Misc.getDistance(near.getLocation(), torp.getLocation())
                    - near.getCollisionRadius() < SPLIT_RANGE;
            if (!close && torp.getElapsed() < SPLIT_TIME) return false;
            int n = ExperimentalShots.count(SEEKERS, ExperimentalShots.potency(source, ExperimentalShots.severed(weapon)));
            float each = torp.getDamageAmount() / SEEKERS;
            Vector2f at = torp.getLocation();
            for (int i = 0; i < n; i++) {
                float angle = torp.getFacing() + (n == 1 ? 0f : -SPREAD / 2f + SPREAD * i / (n - 1));
                ExperimentalShots.spawnAs(engine, source, weapon, ExperimentalShots.sibling(weapon, SEEKER_WEAPON), at, angle, new Vector2f(), each);
            }
            ExperimentalShots.flash(engine, at, 40f, ExperimentalShots.severed(weapon));
            engine.removeEntity(torp);
            return true;
        }
    }
}
