package kete.convergence.hullmods;

import com.fs.starfarer.api.combat.BaseHullMod;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;

/**
 * Shared base for the three stage hullmods. Each stage hull has exactly one of
 * these built in. All stage buffs and penalties live in the subclasses'
 * constructor arguments, so balance is tuned in one place per stage.
 *
 * PLACEHOLDER VALUES: these numbers only prove the plumbing works. The real
 * buffs and penalties for each stage are still to be designed.
 */
public abstract class LatticeStageHullmod extends BaseHullMod {
    private final float sensorStrengthPercent;
    private final float maxCrPenalty;      // fraction, e.g. 0.05 = 5%
    private final float suppliesPercent;

    protected LatticeStageHullmod(float sensorStrengthPercent, float maxCrPenalty, float suppliesPercent) {
        this.sensorStrengthPercent = sensorStrengthPercent;
        this.maxCrPenalty = maxCrPenalty;
        this.suppliesPercent = suppliesPercent;
    }

    @Override
    public void applyEffectsBeforeShipCreation(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        stats.getSensorStrength().modifyPercent(id, sensorStrengthPercent);
        stats.getMaxCombatReadiness().modifyFlat(id, -maxCrPenalty, "Neural lattice");
        stats.getSuppliesPerMonth().modifyPercent(id, suppliesPercent);
    }

    @Override
    public String getDescriptionParam(int index, HullSize hullSize) {
        switch (index) {
            case 0: return Math.round(sensorStrengthPercent) + "%";
            case 1: return Math.round(maxCrPenalty * 100f) + "%";
            case 2: return Math.round(suppliesPercent) + "%";
            default: return null;
        }
    }
}
