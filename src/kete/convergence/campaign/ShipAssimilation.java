package kete.convergence.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.VariantSource;
import kete.convergence.AssimilationStage;
import kete.convergence.ConvIds;
import kete.convergence.StageHullTable;
import org.apache.log4j.Logger;

/**
 * Ship stage changes. A ship's stage is its hull: changing stage swaps the hull
 * spec for the matching stage skin. Weapons, fitted and permanent hullmods
 * (including D-mods), officer, name and CR carry over.
 *
 * This is the only place that should change a ship's stage. Gameplay code
 * (assimilation, purge, containment...) calls setStage with a reason; there is
 * deliberately no refit-screen route.
 */
public final class ShipAssimilation {
    private static final Logger log = Global.getLogger(ShipAssimilation.class);

    private ShipAssimilation() {}

    public static AssimilationStage getStage(FleetMemberAPI member) {
        return StageHullTable.stageOf(member.getHullSpec().getHullId());
    }

    /** True if this hull has at least one stage hull defined. */
    public static boolean canAssimilate(FleetMemberAPI member) {
        return StageHullTable.entryFor(member.getHullSpec().getHullId()) != null;
    }

    /**
     * Moves a ship to the given stage.
     *
     * @return the ship's record, with the change appended to its history
     * @throws IllegalArgumentException if the hull has no hull for that stage
     */
    public static ShipRecord setStage(FleetMemberAPI member, AssimilationStage target, String reason) {
        String currentHullId = member.getHullSpec().getHullId();
        StageHullTable.Entry entry = StageHullTable.entryFor(currentHullId);
        if (entry == null) {
            throw new IllegalArgumentException("Hull '" + currentHullId + "' has no Convergence stage hulls");
        }
        String targetHullId = entry.hullFor(target);
        if (targetHullId == null) {
            throw new IllegalArgumentException("Hull '" + entry.baseHullId + "' has no " + target.key() + " stage hull yet");
        }

        AssimilationStage from = getStage(member);
        ShipRecord record = recordFor(member, entry.baseHullId);
        if (from == target) return record;

        ShipHullSpecAPI targetSpec = Global.getSettings().getHullSpec(targetHullId);
        float cr = member.getRepairTracker().getCR();

        ShipVariantAPI variant = member.getVariant().clone();
        variant.setHullSpecAPI(targetSpec);
        // Stage hullmods come from the stage skin's builtInMods. Clear any copies
        // left on the variant so a ship never carries two stages' effects.
        for (int i = 1; i < ConvIds.LATTICE_MODS.length; i++) {
            String mod = ConvIds.LATTICE_MODS[i];
            if (i == target.level) continue;
            variant.removePermaMod(mod);
            variant.removeMod(mod);
        }
        // Bound and Converged hulls build every bay in with experimental wings: no other fighters stay aboard
        if (target.level >= AssimilationStage.BOUND.level) {
            for (int i = 0; i < variant.getWings().size(); i++) {
                if (!variant.getHullSpec().isBuiltInWing(i)) variant.setWingId(i, null);
            }
            variant.refreshBuiltInWings();
        }
        variant.setSource(VariantSource.REFIT);
        member.setVariant(variant, false, true);
        member.updateStats();

        float maxCr = member.getRepairTracker().getMaxCR();
        member.getRepairTracker().setCR(Math.min(cr, maxCr));

        record.history.add(new StageEvent(Global.getSector().getClock().getTimestamp(), from, target, reason));
        log.info("Convergence: ship '" + member.getShipName() + "' (" + member.getId() + ") "
                + from.key() + " -> " + target.key() + " [" + currentHullId + " -> " + targetHullId + "]: " + reason);
        return record;
    }

    private static ShipRecord recordFor(FleetMemberAPI member, String baseHullId) {
        ConvergenceRegistry reg = ConvergenceRegistry.get();
        ShipRecord r = reg.getShip(member.getId());
        if (r == null) {
            r = new ShipRecord(member.getId(), baseHullId, member.getShipName());
            reg.putShip(r);
        }
        return r;
    }
}
