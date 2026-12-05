package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.VariantSource;
import kete.convergence.AssimilationStage;
import kete.convergence.ConvIds;
import kete.convergence.StageHullTable;
import org.apache.log4j.Logger;

/** Turning recovered Convergence ships into hybrids at the Academy. */
public final class Hybrids {
    private static final Logger log = Global.getLogger(Hybrids.class);

    private Hybrids() {}

    /** A Convergence stage ship (Taken, Bound or Converged) whose hull has a hybrid. */
    public static boolean canHybridise(FleetMemberAPI m) {
        String hull = m.getHullSpec().getHullId();
        if (StageHullTable.stageOf(hull) == AssimilationStage.ORIGINAL) return false;
        StageHullTable.Entry e = StageHullTable.entryFor(hull);
        return e != null && e.hybrid() != null;
    }

    /**
     * Swaps the hull for its Severed version, keeping fitted and permanent hullmods
     * (D-mods), fighter wings, name and CR. Every weapon is lost: the Convergence
     * weapons were part of the lattice, and the Severed hull has ordinary mounts.
     */
    public static void convert(FleetMemberAPI m) {
        StageHullTable.Entry e = StageHullTable.entryFor(m.getHullSpec().getHullId());
        if (e == null || e.hybrid() == null) return;
        String from = m.getHullSpec().getHullId();
        float cr = m.getRepairTracker().getCR();
        ShipVariantAPI v = m.getVariant().clone();
        v.setHullSpecAPI(Global.getSettings().getHullSpec(e.hybrid()));
        for (String slot : new java.util.ArrayList<>(v.getFittedWeaponSlots())) {
            if (v.getHullSpec().isBuiltIn(slot)) continue; // the base hull's own built-ins stay
            v.clearSlot(slot);
        }
        v.getWeaponGroups().clear();
        for (int i = 1; i < ConvIds.LATTICE_MODS.length; i++) {
            v.removePermaMod(ConvIds.LATTICE_MODS[i]);
            v.removeMod(ConvIds.LATTICE_MODS[i]);
        }
        v.setSource(VariantSource.REFIT);
        m.setVariant(v, false, true);
        m.updateStats();
        m.getRepairTracker().setCR(Math.min(cr, m.getRepairTracker().getMaxCR()));
        log.info("Convergence: hybridised " + m.getShipName() + " " + from + " -> " + e.hybrid());
    }
}
