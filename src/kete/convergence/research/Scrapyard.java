package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import kete.convergence.AssimilationStage;
import kete.convergence.StageHullTable;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Scrapping Taken, Bound and Converged ships at the Galatia Academy. A scrapped ship gives what it would have given
 * destroyed in battle: a roll for a Dormant Lattice Node by its stage (nodeDrop* in research.json; a Taken ship
 * gives scrapNodesTaken instead, whatever its size) and a roll for each
 * experimental weapon and wing built into it, at vanilla's weapon and wing salvage odds. Weapons and wings the player
 * fitted to it go back to cargo.
 */
public final class Scrapyard {
    private static final Logger log = Global.getLogger(Scrapyard.class);

    private Scrapyard() {}

    /** What scrapping gave. */
    public static final class Result {
        public int ships;
        public int nodes;
        public final Map<String, Integer> extracted = new LinkedHashMap<>();
        public int fittedReturned;
    }

    public static boolean canScrap(FleetMemberAPI m) {
        if (m == null || m.getHullSpec() == null || m.isFlagship()) return false;
        AssimilationStage st = StageHullTable.stageOf(m.getHullSpec().getHullId());
        return st == AssimilationStage.TAKEN || st == AssimilationStage.BOUND || st == AssimilationStage.CONVERGED;
    }

    /** The player's Taken, Bound and Converged ships, except the flagship and the given one (the lead's Onslaught). */
    public static List<FleetMemberAPI> candidates(FleetMemberAPI keep) {
        List<FleetMemberAPI> out = new ArrayList<>();
        for (FleetMemberAPI m : Global.getSector().getPlayerFleet().getFleetData().getMembersListCopy()) {
            if (m != keep && canScrap(m)) out.add(m);
        }
        return out;
    }

    public static Result scrap(List<FleetMemberAPI> ships, Random rng) {
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        CargoAPI cargo = pf.getCargo();
        float weapon = BrokenWeapons.setting("salvageWeaponProb", 0.3f);
        float wing = BrokenWeapons.setting("salvageWingProb", 0.3f);
        Result r = new Result();
        for (FleetMemberAPI m : ships) {
            if (!canScrap(m) || !pf.getFleetData().getMembersListCopy().contains(m)) continue;
            if (StageHullTable.stageOf(m.getHullSpec().getHullId()) == AssimilationStage.TAKEN) {
                r.nodes += ResearchConfig.scrapNodesTaken;   // a fixed yield, whatever the hull size
            } else if (LatticeNodes.roll(m, rng)) {
                r.nodes++;
            }
            BrokenWeapons.roll(m, weapon, wing, rng, r.extracted);
            r.fittedReturned += returnFitted(m.getVariant(), cargo);
            if (m.getCaptain() != null && !m.getCaptain().isDefault()) m.setCaptain(null);
            pf.getFleetData().removeFleetMember(m);
            r.ships++;
            log.info("Convergence: scrapped " + m.getShipName() + " (" + m.getHullSpec().getHullId() + ") at the Academy");
        }
        LatticeNodes.add(r.nodes);
        for (Map.Entry<String, Integer> e : r.extracted.entrySet()) cargo.addSpecial(BrokenWeapons.item(e.getKey()), e.getValue());
        pf.getFleetData().syncIfNeeded();
        return r;
    }

    /** Convergence weapons and wings (part of the lattice, never loose), but not the Academy's Severed ones. */
    private static boolean lattice(String id) {
        return id.startsWith("conv_") && !id.startsWith("conv_sev_");
    }

    /** Puts the weapons and wings the player fitted (not the hull's built-ins) into cargo; returns how many. */
    private static int returnFitted(ShipVariantAPI v, CargoAPI cargo) {
        int n = 0;
        for (String slot : v.getFittedWeaponSlots()) {
            if (v.getHullSpec().isBuiltIn(slot)) continue;
            String w = v.getWeaponId(slot);
            if (w == null || lattice(w)) continue;
            cargo.addWeapons(w, 1);
            n++;
        }
        List<String> built = v.getHullSpec().getBuiltInWings();
        List<String> wings = v.getFittedWings();
        for (int i = 0; i < wings.size(); i++) {
            String w = wings.get(i);
            if (w == null || (built != null && i < built.size() && w.equals(built.get(i))) || lattice(w)) continue;
            cargo.addFighters(w, 1);
            n++;
        }
        return n;
    }
}
