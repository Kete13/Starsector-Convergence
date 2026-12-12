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
 * EXPERIMENTAL Predatory Munitions (conv_exp_predatory); built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * A shot that is running out of range without having hit anything starts to hunt: from HUNT_FROM of its flight
 * it curves toward the nearest hostile ship within REACQUIRE of it, turning at most TURN_RATE degrees a second,
 * so it bends round in a gentle arc rather than snapping onto a new line. Just before its flight runs out it is
 * swapped, seamlessly, for a fresh shot on the same heading and speed with the same damage, which keeps curving;
 * each swap is one more pass. Up to three passes at full lattice reserve, fewer as it drains (at least one).
 * Fighters, hulks, allies and phased ships are never hunted; with nothing in reach the shot flies on and fades.
 */
public class PredatoryOnFire implements OnFireEffectPlugin {
    static final int PASSES = 3;
    static final float REACQUIRE = 900f;
    /** Fraction of the first shot's flight after which it starts curving toward its prey. */
    static final float HUNT_FROM = 0.6f;
    /** Most the shot turns per second while hunting, in degrees. */
    static final float TURN_RATE = 110f;
    /** Fraction of a shot's flight at which it is swapped for the next pass, just before it would fade. */
    static final float RENEW_AT = 0.95f;

    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        if (ExperimentalShots.ignore(projectile)) return;
        Guard.run("Predatory Munitions", () -> {
            if (projectile == null || weapon == null || engine == null) return;
            ExperimentalShots.link(projectile, weapon);  // Severed off-lattice: half damage
            ExperimentalShots.track(engine, new Hunt(projectile, weapon, 0,
                    ExperimentalShots.count(PASSES, ExperimentalShots.potency(weapon.getShip(), ExperimentalShots.severed(weapon))), null));
        });
    }

    private static final class Hunt implements ExperimentalShots.Behaviour {
        final DamagingProjectileAPI shot;
        final WeaponAPI weapon;
        final int pass, passes;
        final float flight;   // seconds this shot flies before fading
        ShipAPI prey;

        Hunt(DamagingProjectileAPI shot, WeaponAPI weapon, int pass, int passes, ShipAPI prey) {
            this.shot = shot;
            this.weapon = weapon;
            this.pass = pass;
            this.passes = passes;
            this.prey = prey;
            this.flight = weapon.getRange() / Math.max(1f, weapon.getProjectileSpeed());
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            if (!ExperimentalShots.flying(engine, shot)) return true;
            float t = shot.getElapsed() / flight;
            if (pass == 0 && t < HUNT_FROM) return false;  // a fresh shot flies straight; later passes hunt throughout

            if (!huntable(prey)) prey = nearestHostile(engine, shot.getSource(), shot.getLocation());
            if (prey == null) return true;  // nothing in reach: fly on and fade
            steer(amount);
            if (t < RENEW_AT || pass >= passes) return false;

            // swap for a fresh shot on the same heading and speed: the next pass, with its range renewed
            Vector2f vel = new Vector2f(shot.getVelocity());
            Vector2f own = Misc.getUnitVectorAtDegreeAngle(shot.getFacing());
            own.scale(weapon.getProjectileSpeed());
            DamagingProjectileAPI next = ExperimentalShots.spawn(engine, shot.getSource(), weapon, null,
                    shot.getLocation(), shot.getFacing(), Vector2f.sub(vel, own, null), shot.getDamageAmount());
            if (next == null) return false;
            next.getVelocity().set(vel);
            engine.removeEntity(shot);
            ExperimentalShots.track(engine, new Hunt(next, weapon, pass + 1, passes, prey));
            return true;
        }

        /** Turns the shot toward its prey by at most TURN_RATE degrees a second. */
        void steer(float amount) {
            float want = Misc.getAngleInDegrees(shot.getLocation(), prey.getLocation());
            float diff = Misc.getAngleDiff(shot.getFacing(), want);
            if (diff < 0.5f) return;
            float turn = Math.min(diff, TURN_RATE * amount) * Misc.getClosestTurnDirection(shot.getFacing(), want);
            shot.setFacing(shot.getFacing() + turn);
            shot.getVelocity().set(Misc.rotateAroundOrigin(shot.getVelocity(), turn));
        }
    }

    static boolean huntable(ShipAPI s) {
        return s != null && !s.isHulk() && s.isAlive() && !s.isPhased();
    }

    static ShipAPI nearestHostile(CombatEngineAPI engine, ShipAPI source, Vector2f from) {
        if (source == null) return null;
        ShipAPI best = null;
        float bestDist = REACQUIRE;
        for (ShipAPI s : engine.getShips()) {
            if (s == null || s.isFighter() || !huntable(s)) continue;
            if (s.getOwner() == source.getOwner() || s.getOwner() > 1) continue;
            float d = Misc.getDistance(from, s.getLocation()) - s.getCollisionRadius();
            if (d < bestDist) {
                bestDist = d;
                best = s;
            }
        }
        return best;
    }
}
