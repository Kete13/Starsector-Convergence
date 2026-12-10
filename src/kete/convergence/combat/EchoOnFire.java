package kete.convergence.combat;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.OnFireEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

/**
 * EXPERIMENTAL Echo Cannon (conv_exp_echo), test missions only.
 *
 * Each shot leaves an echo where it was fired: 0.3 and 0.6 seconds later, a fainter copy fires from that same
 * point, in the same direction and with the ship's velocity at the moment of firing, each dealing 25% of the
 * shot's damage. The echoes stay where the shot was fired even if the ship moves on, so a ship that keeps
 * still lines them up behind the original and a ship that manoeuvres spreads them. If the ship is destroyed
 * before an echo fires, the echo is lost. Echo damage scales with the ship's lattice reserve.
 */
public class EchoOnFire implements OnFireEffectPlugin {
    static final float[] DELAYS = {0.3f, 0.6f};
    static final float SHARE = 0.25f;
    static final String ECHO_SPEC = "conv_exp_echo_ghost";

    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        if (ExperimentalShots.ignore(projectile)) return;
        Guard.run("Echo Cannon", () -> {
            if (projectile == null || weapon == null || engine == null || weapon.getShip() == null) return;
            ShipAPI ship = weapon.getShip();
            ExperimentalShots.track(engine, new Echoes(ship, weapon, new Vector2f(projectile.getLocation()),
                    projectile.getFacing(), new Vector2f(ship.getVelocity()),
                    projectile.getDamageAmount() * SHARE * ExperimentalShots.potency(ship)));
        });
    }

    private static final class Echoes implements ExperimentalShots.Behaviour {
        final ShipAPI ship;
        final WeaponAPI weapon;
        final Vector2f at, shipVel;
        final float angle, damage;
        float age;
        int fired;

        Echoes(ShipAPI ship, WeaponAPI weapon, Vector2f at, float angle, Vector2f shipVel, float damage) {
            this.ship = ship;
            this.weapon = weapon;
            this.at = at;
            this.angle = angle;
            this.shipVel = shipVel;
            this.damage = damage;
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            if (!engine.isEntityInPlay(ship) || !ship.isAlive()) return true;
            age += amount;
            while (fired < DELAYS.length && age >= DELAYS[fired]) {
                ExperimentalShots.spawn(engine, ship, weapon, ECHO_SPEC, at, angle, shipVel, damage);
                ExperimentalShots.flash(engine, at, 22f);
                fired++;
            }
            return fired >= DELAYS.length;
        }
    }
}
