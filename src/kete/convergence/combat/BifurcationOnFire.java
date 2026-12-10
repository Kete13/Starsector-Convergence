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
 * EXPERIMENTAL Bifurcation Lance (conv_exp_bifurcation), test missions only.
 *
 * The shot splits in two at 25%, 45% and 65% of the weapon's range, so it reaches the end of its range as
 * eight shots. Each split halves the damage, so the total is conserved; the halves spread 7 degrees either
 * side. The number of splits follows the lattice reserve: three at full potency, fewer as it drains (one at
 * the least), so a drained ship fires fewer, heavier shots. A shot that has already hit doesn't split, and children stop at the weapon's range measured from
 * where the original shot was fired, not from where they were spawned.
 */
public class BifurcationOnFire implements OnFireEffectPlugin {
    static final float[] SPLIT_AT = {0.25f, 0.45f, 0.65f};
    static final float SPREAD = 7f;

    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        if (ExperimentalShots.ignore(projectile)) return;
        Guard.run("Bifurcation Lance", () -> {
            if (projectile == null || weapon == null || engine == null) return;
            int generations = ExperimentalShots.count(SPLIT_AT.length, ExperimentalShots.potency(weapon.getShip()));
            ExperimentalShots.track(engine, new Split(projectile, weapon, 0, generations,
                    new Vector2f(projectile.getLocation()), weapon.getRange()));
        });
    }

    private static final class Split implements ExperimentalShots.Behaviour {
        final DamagingProjectileAPI shot;
        final WeaponAPI weapon;
        final int generation, generations;
        final Vector2f origin;
        final float range;

        Split(DamagingProjectileAPI shot, WeaponAPI weapon, int generation, int generations, Vector2f origin, float range) {
            this.shot = shot;
            this.weapon = weapon;
            this.generation = generation;
            this.generations = generations;
            this.origin = origin;
            this.range = range;
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            if (!ExperimentalShots.flying(engine, shot)) return true;
            float travelled = Misc.getDistance(origin, shot.getLocation());
            if (generation > 0 && travelled > range) {
                engine.removeEntity(shot);
                return true;
            }
            if (generation >= generations || travelled < SPLIT_AT[generation] * range) return false;

            ShipAPI ship = shot.getSource();
            float damage = shot.getDamageAmount() / 2f;
            Vector2f at = shot.getLocation();
            for (int side = -1; side <= 1; side += 2) {
                DamagingProjectileAPI child = ExperimentalShots.spawn(engine, ship, weapon, null, at,
                        shot.getFacing() + side * SPREAD, new Vector2f(), damage);
                if (child != null) {
                    ExperimentalShots.track(engine, new Split(child, weapon, generation + 1, generations, origin, range));
                }
            }
            ExperimentalShots.flash(engine, at, 30f - generation * 6f);
            engine.removeEntity(shot);
            return true;
        }
    }
}
