package kete.convergence.combat;

import com.fs.starfarer.api.combat.BeamAPI;
import com.fs.starfarer.api.combat.BeamEffectPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import com.fs.starfarer.api.combat.listeners.DamageListener;
import kete.convergence.Guard;

import java.awt.Color;

/**
 * EXPERIMENTAL Consumption Ray (conv_exp_consumption); built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * Hull damage the ray deals is fed back to the firing ship: it regains HEAL_SHARE of that damage as hull, up to
 * its maximum. Shield and armour damage feed nothing, so the ray has to break through first. The share follows the
 * firing ship's lattice reserve (HEAL_SHARE, 10%, at full). Healing works on any stage, Taken included, but not on
 * fighters, and never on a ship that is already destroyed.
 *
 * The beam effect only makes sure the target carries a {@link Feeder} listener, which sees the real hull damage
 * each beam tick does after armour and modifiers.
 */
public class ConsumptionBeamEffect implements BeamEffectPlugin {
    static final String WEAPON_ID = "conv_exp_consumption";
    static final float HEAL_SHARE = 0.10f;
    static final Color HEAL = new Color(255, 90, 110, 255);

    @Override
    public void advance(float amount, CombatEngineAPI engine, BeamAPI beam) {
        if (engine == null || beam == null) return;
        Guard.run("Consumption Ray", () -> {
            ExperimentalShots.link(beam.getWeapon());  // Severed off-lattice: half damage
            CombatEntityAPI t = beam.getDamageTarget();
            if (t instanceof ShipAPI && !((ShipAPI) t).hasListenerOfClass(Feeder.class)) {
                ((ShipAPI) t).addListener(new Feeder());
            }
        });
    }

    /** Any Consumption Ray: experimental or Severed, any size. */
    static boolean isRay(String id) {
        return id != null && (id.startsWith(WEAPON_ID) || id.startsWith(ExperimentalShots.SEV + "consumption"));
    }

    /** On a ship the ray has touched: heals the ray's owner from the hull damage it takes. */
    public static final class Feeder implements DamageListener {
        @Override
        public void reportDamageApplied(Object source, CombatEntityAPI target, ApplyDamageResultAPI result) {
            if (!(source instanceof BeamAPI) || result == null || result.getDamageToHull() <= 0f) return;
            WeaponAPI w = ((BeamAPI) source).getWeapon();
            if (w == null || !isRay(w.getId())) return;
            ShipAPI ship = w.getShip();
            if (ship == null || !ship.isAlive() || ship.isHulk() || ship.isFighter()) return;
            Guard.run("Consumption Ray", () -> {
                boolean sev = ExperimentalShots.severed(w);
                float heal = result.getDamageToHull() * HEAL_SHARE * ExperimentalShots.potency(ship, sev);
                ship.setHitpoints(Math.min(ship.getMaxHitpoints(), ship.getHitpoints() + heal));
                ship.setJitterUnder(WEAPON_ID, ExperimentalShots.tint(HEAL, sev), 0.5f, 2, 0f, 5f);  // a shimmer while it feeds
            });
        }
    }
}
