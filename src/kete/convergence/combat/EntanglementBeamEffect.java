package kete.convergence.combat;

import com.fs.starfarer.api.combat.BeamAPI;
import com.fs.starfarer.api.combat.BeamEffectPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import kete.convergence.Guard;

import java.awt.Color;

/**
 * EXPERIMENTAL Entanglement Beam (conv_exp_entanglement); built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * Holding the beam on a ship (shield or hull) entangles it over RAMP seconds of contact: its top speed,
 * acceleration and turn rate fall by up to MAX_SLOW, and it shimmers crimson while held. Once
 * contact is lost the entanglement unwinds at half the rate it built. The strongest slow follows the firing
 * ship's lattice reserve (MAX_SLOW at full). One entanglement per target; several beams don't stack beyond it,
 * they just hold it longer.
 */
public class EntanglementBeamEffect implements BeamEffectPlugin {
    static final float RAMP = 4f;
    static final float MAX_SLOW = 0.5f;
    static final String KEY = "conv_exp_entangled";
    static final Color TINT = new Color(255, 60, 80, 255);

    @Override
    public void advance(float amount, CombatEngineAPI engine, BeamAPI beam) {
        if (engine == null || engine.isPaused() || beam == null) return;
        Guard.run("Entanglement Beam", () -> {
            CombatEntityAPI t = beam.getDamageTarget();
            ExperimentalShots.link(beam.getWeapon());  // Severed off-lattice: half damage
            if (!(t instanceof ShipAPI) || beam.getBrightness() < 0.5f || beam.getSource() == null) return;
            ShipAPI target = (ShipAPI) t;
            if (target.getOwner() == beam.getSource().getOwner() || !target.isAlive()) return;
            Object o = target.getCustomData().get(KEY);
            Entangled e;
            if (o instanceof Entangled) {
                e = (Entangled) o;
            } else {
                e = new Entangled(target);
                target.setCustomData(KEY, e);
                ExperimentalShots.track(engine, e);
            }
            e.contact = 0.25f;  // contact is refreshed every frame the beam holds
            boolean sev = ExperimentalShots.severed(beam.getWeapon());
            e.severed = sev;
            e.potency = Math.max(e.potency, ExperimentalShots.potency(beam.getSource(), sev));
            e.level = Math.min(1f, e.level + amount / RAMP);
        });
    }

    /** One entangled ship; applies and unwinds the slow. */
    static final class Entangled implements ExperimentalShots.Behaviour {
        final ShipAPI ship;
        float level, contact, potency;
        boolean severed;   // shimmers green when held by a Severed beam

        Entangled(ShipAPI ship) {
            this.ship = ship;
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            MutableShipStatsAPI stats = ship.getMutableStats();
            if (!engine.isEntityInPlay(ship) || !ship.isAlive()) {
                clear(stats);
                return true;
            }
            contact -= amount;
            if (contact <= 0f) {
                level -= amount / (RAMP * 2f);
                potency = Math.max(0f, potency - amount * 0.1f);
            }
            if (level <= 0f) {
                clear(stats);
                return true;
            }
            float slow = MAX_SLOW * potency * level;
            stats.getMaxSpeed().modifyMult(KEY, 1f - slow);
            stats.getAcceleration().modifyMult(KEY, 1f - slow);
            stats.getDeceleration().modifyMult(KEY, 1f - slow);
            stats.getMaxTurnRate().modifyMult(KEY, 1f - slow);
            stats.getTurnAcceleration().modifyMult(KEY, 1f - slow);
            ship.setJitterUnder(KEY, ExperimentalShots.tint(TINT, severed), 0.6f * level, 3, 0f, 6f * level);
            return false;
        }

        void clear(MutableShipStatsAPI stats) {
            stats.getMaxSpeed().unmodify(KEY);
            stats.getAcceleration().unmodify(KEY);
            stats.getDeceleration().unmodify(KEY);
            stats.getMaxTurnRate().unmodify(KEY);
            stats.getTurnAcceleration().unmodify(KEY);
            ship.removeCustomData(KEY);
        }
    }
}
