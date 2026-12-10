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
 * EXPERIMENTAL Predatory Munitions (conv_exp_predatory), test missions only.
 *
 * A shot that reaches the end of its range without hitting anything turns toward the nearest hostile ship
 * within REACQUIRE of where it is, and flies a new pass at it with the same damage. It does this up to three
 * times at full lattice reserve, fewer as it drains (at least once). Fighters, hulks, allies and phased ships are never chosen. With no target in reach, the shot fades
 * as normal.
 */
public class PredatoryOnFire implements OnFireEffectPlugin {
    static final int PASSES = 3;
    static final float REACQUIRE = 900f;

    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        if (ExperimentalShots.ignore(projectile)) return;
        Guard.run("Predatory Munitions", () -> {
            if (projectile == null || weapon == null || engine == null) return;
            ExperimentalShots.track(engine, new Hunt(projectile, weapon, 0,
                    ExperimentalShots.count(PASSES, ExperimentalShots.potency(weapon.getShip()))));
        });
    }

    private static final class Hunt implements ExperimentalShots.Behaviour {
        final DamagingProjectileAPI shot;
        final WeaponAPI weapon;
        final int pass, passes;

        Hunt(DamagingProjectileAPI shot, WeaponAPI weapon, int pass, int passes) {
            this.shot = shot;
            this.weapon = weapon;
            this.pass = pass;
            this.passes = passes;
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            if (!ExperimentalShots.flying(engine, shot)) return true;
            if (!shot.isFading()) return false;
            if (pass >= passes) return true;

            ShipAPI source = shot.getSource();
            ShipAPI prey = nearestHostile(engine, source, shot.getLocation());
            if (prey == null) return true;
            Vector2f at = shot.getLocation();
            DamagingProjectileAPI next = ExperimentalShots.spawn(engine, source, weapon, null, at,
                    Misc.getAngleInDegrees(at, prey.getLocation()), new Vector2f(), shot.getDamageAmount());
            if (next == null) return true;
            ExperimentalShots.flash(engine, at, 20f);
            engine.removeEntity(shot);
            ExperimentalShots.track(engine, new Hunt(next, weapon, pass + 1, passes));
            return true;
        }
    }

    static ShipAPI nearestHostile(CombatEngineAPI engine, ShipAPI source, Vector2f from) {
        if (source == null) return null;
        ShipAPI best = null;
        float bestDist = REACQUIRE;
        for (ShipAPI s : engine.getShips()) {
            if (s == null || s.isFighter() || s.isHulk() || !s.isAlive() || s.isPhased()) continue;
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
