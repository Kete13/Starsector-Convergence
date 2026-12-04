package kete.convergence.hullmods;

import com.fs.starfarer.api.combat.BaseHullMod;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;

/**
 * Built into hybrid hulls made at the Galatia Academy: the calmed lattice now
 * works for the crew. In-combat hull regeneration and longer peak performance,
 * no drawbacks. With a freed captain (Lattice Rapport) the regeneration is
 * stronger. PLACEHOLDER VALUES.
 */
public class SymbioticLattice extends BaseHullMod {
    /** % of max hull repaired per second in combat. */
    public static final float REPAIR_RATE = 0.5f;
    public static final float REPAIR_CAP = 0.6f;
    public static final float RAPPORT_REPAIR_RATE = 1.0f;
    public static final float RAPPORT_REPAIR_CAP = 0.8f;
    public static final float PEAK_CR_PERCENT = 25f;

    @Override
    public void applyEffectsBeforeShipCreation(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        boolean rapport = LatticeStageHullmod.hasRapport(stats);
        stats.getHullCombatRepairRatePercentPerSecond().modifyFlat(id, rapport ? RAPPORT_REPAIR_RATE : REPAIR_RATE);
        stats.getMaxCombatHullRepairFraction().modifyFlat(id, rapport ? RAPPORT_REPAIR_CAP : REPAIR_CAP);
        stats.getPeakCRDuration().modifyPercent(id, PEAK_CR_PERCENT);
    }

    @Override
    public String getDescriptionParam(int index, HullSize hullSize) {
        switch (index) {
            case 0: return trim(REPAIR_RATE) + "%";
            case 1: return Math.round(REPAIR_CAP * 100f) + "%";
            case 2: return Math.round(PEAK_CR_PERCENT) + "%";
            case 3: return trim(RAPPORT_REPAIR_RATE) + "%";
            case 4: return Math.round(RAPPORT_REPAIR_CAP * 100f) + "%";
            default: return null;
        }
    }

    private static String trim(float f) {
        return f == Math.round(f) ? String.valueOf(Math.round(f)) : String.valueOf(f);
    }
}
