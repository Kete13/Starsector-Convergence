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
 * EXPERIMENTAL Bifurcation Lance (conv_exp_bifurcation); built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * The shot splits in two at 25%, 45% and 65% of the weapon's range, so it reaches the end of its range as
 * eight shots. Each split halves the damage, so the total is conserved. The shot forks smoothly: it carries on
 * as one half, the other starts on the same path at the same speed, and the two bend 7 degrees apart over
 * DIVERGE seconds (each half turns 7 degrees, so siblings end 14 degrees apart). The number of splits follows the lattice reserve: three at full potency, fewer as it drains (one at
 * the least), so a drained ship fires fewer, heavier shots. A shot that has already hit doesn't split, and children stop at the weapon's range measured from
 * where the original shot was fired, not from where they were spawned.
 */
public class BifurcationOnFire implements OnFireEffectPlugin {
    static final float[] SPLIT_AT = {0.25f, 0.45f, 0.65f};
    static final float SPREAD = 7f;
    /** Seconds over which the two halves bend apart after a split. */
    static final float DIVERGE = 0.3f;

    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        if (ExperimentalShots.ignore(projectile)) return;
        Guard.run("Bifurcation Lance", () -> {
            if (projectile == null || weapon == null || engine == null) return;
            ExperimentalShots.link(projectile, weapon);  // Severed off-lattice: half damage
            int generations = ExperimentalShots.count(SPLIT_AT.length, ExperimentalShots.potency(weapon.getShip(), ExperimentalShots.severed(weapon)));
            ExperimentalShots.track(engine, new Split(projectile, weapon, 0, generations,
                    new Vector2f(projectile.getLocation()), weapon.getRange(), 0f));
        });
    }

    /** Follows one shot for its whole flight: splits it, and bends it smoothly onto its new heading. */
    private static final class Split implements ExperimentalShots.Behaviour {
        final DamagingProjectileAPI shot;
        final WeaponAPI weapon;
        final int generations;
        final Vector2f origin;
        final float range;
        int generation;
        float side, bend;   // bending direction (+1/-1, 0 = straight) and progress through DIVERGE (0..1)

        Split(DamagingProjectileAPI shot, WeaponAPI weapon, int generation, int generations, Vector2f origin,
              float range, float side) {
            this.shot = shot;
            this.weapon = weapon;
            this.generation = generation;
            this.generations = generations;
            this.origin = origin;
            this.range = range;
            this.side = side;
            this.bend = side == 0f ? 1f : 0f;
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            if (!ExperimentalShots.flying(engine, shot)) return true;
            diverge(amount);
            float travelled = Misc.getDistance(origin, shot.getLocation());
            if (generation > 0 && travelled > range) {
                ExperimentalShots.flash(engine, shot.getLocation(), 12f, ExperimentalShots.severed(weapon));
                engine.removeEntity(shot);
                return true;
            }
            if (generation >= generations || travelled < SPLIT_AT[generation] * range) return false;

            // the shot carries on as one half; the other half starts on exactly the same path and speed, and the
            // two bend apart, so the split reads as one shot forking rather than one vanishing and two appearing
            float damage = shot.getDamageAmount() / 2f;
            shot.setDamageAmount(damage);
            generation++;
            Vector2f vel = new Vector2f(shot.getVelocity());
            Vector2f own = Misc.getUnitVectorAtDegreeAngle(shot.getFacing());
            own.scale(weapon.getProjectileSpeed());
            DamagingProjectileAPI twin = ExperimentalShots.spawn(engine, shot.getSource(), weapon, null,
                    shot.getLocation(), shot.getFacing(), Vector2f.sub(vel, own, null), damage);
            if (twin != null) {
                twin.getVelocity().set(vel);
                ExperimentalShots.track(engine, new Split(twin, weapon, generation, generations, origin, range, -1f));
            }
            side = 1f;
            bend = 0f;
            return false;
        }

        /** Turns the shot SPREAD degrees toward its side over DIVERGE seconds, easing in and out. */
        void diverge(float amount) {
            if (bend >= 1f) return;
            float before = ease(bend);
            bend = Math.min(1f, bend + amount / DIVERGE);
            float turn = side * SPREAD * (ease(bend) - before);
            shot.setFacing(shot.getFacing() + turn);
            Vector2f v = Misc.rotateAroundOrigin(shot.getVelocity(), turn);
            shot.getVelocity().set(v);
        }

        static float ease(float t) {
            return t * t * (3f - 2f * t);
        }
    }
}
