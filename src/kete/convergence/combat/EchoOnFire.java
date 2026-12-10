package kete.convergence.combat;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.OnFireEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;

/**
 * EXPERIMENTAL Echo Cannon (conv_exp_echo); built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * A light shot, then its echoes: 0.75 seconds after each shot an echo fires from the point where the shot
 * was fired, in the same direction and with the ship's velocity at that moment, and 0.2 seconds later a second.
 * Each echo deals SHARE (twice) the shot's damage and flies faster (1600 against the shot's 900; the speed comes
 * from the hidden conv_exp_echo_ghost weapon). The echoes stay where the shot was fired even if the ship moves on,
 * so a ship that keeps still lines them up behind the original and one that manoeuvres spreads them. If the ship
 * is destroyed before an echo fires, the echo is lost. Echo damage scales with the ship's lattice reserve.
 */
public class EchoOnFire implements OnFireEffectPlugin {
    static final float[] DELAYS = {0.75f, 0.95f};
    static final float SHARE = 2.0f;
    /** Hidden weapon that fires the echoes, so they fly with their own speed, range and sprite. */
    static final String ECHO_WEAPON = "conv_exp_echo_ghost";
    static final Color ECHO = new Color(255, 90, 110, 255);

    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        if (ExperimentalShots.ignore(projectile)) return;
        Guard.run("Echo Cannon", () -> {
            if (projectile == null || weapon == null || engine == null || weapon.getShip() == null) return;
            ExperimentalShots.link(projectile, weapon);  // Severed off-lattice: half damage
            ShipAPI ship = weapon.getShip();
            ExperimentalShots.track(engine, new Echoes(ship, weapon, new Vector2f(projectile.getLocation()),
                    projectile.getFacing(), new Vector2f(ship.getVelocity()),
                    projectile.getDamageAmount() * SHARE * ExperimentalShots.potency(ship, ExperimentalShots.severed(weapon))));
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
                ExperimentalShots.spawnAs(engine, ship, weapon, ExperimentalShots.sibling(weapon, ECHO_WEAPON), at, angle, shipVel, damage);
                engine.addHitParticle(new Vector2f(at), new Vector2f(), 45f, 1f, 0.25f, ExperimentalShots.tint(ECHO, ExperimentalShots.severed(weapon)));  // the echo's ripple
                fired++;
            }
            return fired >= DELAYS.length;
        }
    }
}
