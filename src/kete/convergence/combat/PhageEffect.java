package kete.convergence.combat;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.EveryFrameWeaponEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;

/**
 * EXPERIMENTAL Phage wing terminal discharge, test missions only. Sits on the Phage's gun
 * (conv_exp_f_phage_gun, everyFrameEffect) so it learns which fighters are Phages.
 *
 * When a Phage is destroyed, it releases its charge as EMP arcs into up to ARCS hostile ships or fighters within
 * REACH of where it died, each dealing DAMAGE energy and EMP_DAMAGE EMP, scaled by the carrier's lattice reserve.
 * A Phage that is simply recalled or retreats doesn't discharge.
 */
public class PhageEffect implements EveryFrameWeaponEffectPlugin {
    static final String KEY = "conv_exp_phage";
    static final int ARCS = 3;
    static final float REACH = 320f, DAMAGE = 150f, EMP_DAMAGE = 600f;
    static final Color FRINGE = new Color(255, 70, 90, 255);
    static final Color CORE = new Color(255, 220, 225, 255);

    @Override
    public void advance(float amount, CombatEngineAPI engine, WeaponAPI weapon) {
        if (engine == null || weapon == null || weapon.getShip() == null) return;
        ShipAPI ship = weapon.getShip();
        if (ship.getCustomData().containsKey(KEY)) return;
        Guard.run("Phage", () -> {
            ship.setCustomData(KEY, Boolean.TRUE);
            ExperimentalShots.track(engine, new Terminal(ship, ExperimentalShots.severed(weapon)));
        });
    }

    private static final class Terminal implements ExperimentalShots.Behaviour {
        final ShipAPI phage;
        final ShipAPI carrier;
        final Vector2f last;
        final boolean severed;

        Terminal(ShipAPI phage, boolean severed) {
            this.severed = severed;
            this.phage = phage;
            this.carrier = phage.getWing() == null ? null : phage.getWing().getSourceShip();
            this.last = new Vector2f(phage.getLocation());
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            boolean dead = phage.isHulk() || !phage.isAlive() || phage.getHitpoints() <= 0f;
            if (!dead) {
                if (!engine.isEntityInPlay(phage)) return true;  // landed or left: no discharge
                last.set(phage.getLocation());
                return false;
            }
            float p = ExperimentalShots.potency(carrier != null ? carrier : phage, severed);
            Set<ShipAPI> struck = new HashSet<>();
            for (int i = 0; i < ARCS; i++) {
                ShipAPI t = nearest(engine, struck);
                if (t == null) break;
                struck.add(t);
                engine.spawnEmpArc(phage, last, t, t, DamageType.ENERGY, DAMAGE * p, EMP_DAMAGE * p, 10000f,
                        "tachyon_lance_emp_impact", 12f, ExperimentalShots.tint(FRINGE, severed),
                        ExperimentalShots.tint(CORE, severed));
            }
            return true;
        }

        ShipAPI nearest(CombatEngineAPI engine, Set<ShipAPI> exclude) {
            ShipAPI best = null;
            float bestDist = REACH;
            for (ShipAPI s : engine.getShips()) {
                if (exclude.contains(s) || s.isHulk() || !s.isAlive() || s.isPhased()) continue;
                if (s.getOwner() == phage.getOwner() || s.getOwner() > 1) continue;
                float d = Misc.getDistance(last, s.getLocation()) - s.getCollisionRadius();
                if (d < bestDist) {
                    bestDist = d;
                    best = s;
                }
            }
            return best;
        }
    }
}
