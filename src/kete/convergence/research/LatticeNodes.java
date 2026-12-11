package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCampaignEventListener;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.CargoAPI.CargoItemType;
import com.fs.starfarer.api.campaign.FleetEncounterContextPlugin;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import kete.convergence.AssimilationStage;
import kete.convergence.StageHullTable;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Dormant Lattice Nodes (special item conv_lattice_node): rare loot from
 * Convergence ships, needed by the Galatia Academy to sever a recovered ship.
 */
public final class LatticeNodes {
    private static final Logger log = Global.getLogger(LatticeNodes.class);
    public static final String ID = "conv_lattice_node";
    private static final SpecialItemData ITEM = new SpecialItemData(ID, null);

    private LatticeNodes() {}

    private static CargoAPI cargo() {
        return Global.getSector().getPlayerFleet().getCargo();
    }

    /** Nodes in the player's cargo. */
    public static int count() {
        return Math.round(cargo().getQuantity(CargoItemType.SPECIAL, ITEM));
    }

    public static void remove(int n) {
        cargo().removeItems(CargoItemType.SPECIAL, ITEM, n);
    }

    /** Nodes the Academy needs to sever this ship. */
    public static int needed(FleetMemberAPI m) {
        switch (m.getHullSpec().getHullSize()) {
            case CAPITAL_SHIP: return ResearchConfig.nodesPerShip(ResearchConfig.nodesCapital);
            case CRUISER: return ResearchConfig.nodesPerShip(ResearchConfig.nodesCruiser);
            case DESTROYER: return ResearchConfig.nodesPerShip(ResearchConfig.nodesDestroyer);
            default: return ResearchConfig.nodesPerShip(ResearchConfig.nodesFrigate);
        }
    }

    /** Credits the Academy charges to sever this ship: fleet points x rate x hull size multiplier. */
    public static int cost(FleetMemberAPI m) {
        float mult;
        switch (m.getHullSpec().getHullSize()) {
            case CAPITAL_SHIP: mult = ResearchConfig.costMultCapital; break;
            case CRUISER: mult = ResearchConfig.costMultCruiser; break;
            case DESTROYER: mult = ResearchConfig.costMultDestroyer; break;
            default: mult = ResearchConfig.costMultFrigate;
        }
        return kete.convergence.world.SpawnConfig.testMode ? 1 : Math.round(m.getFleetPointCost() * ResearchConfig.hybridCostPerFP * mult);
    }

    public static int needed(List<FleetMemberAPI> ms) {
        int n = 0;
        for (FleetMemberAPI m : ms) n += needed(m);
        return n;
    }

    /** Chance a lost ship of this stage gives up a node (0 for anything that isn't a Convergence stage). */
    public static float dropChance(AssimilationStage st) {
        if (st == null) return 0f;
        switch (st) {
            case CONVERGED: return ResearchConfig.nodeDropConverged;
            case BOUND: return ResearchConfig.nodeDropBound;
            case TAKEN: return ResearchConfig.nodeDropTaken;
            default: return 0f;
        }
    }

    /** One roll for a destroyed (or scrapped) ship: true if it gives up a node. */
    public static boolean roll(FleetMemberAPI m, Random rng) {
        if (m == null || m.getHullSpec() == null) return false;
        float c = dropChance(StageHullTable.stageOf(m.getHullSpec().getHullId()));
        return c > 0f && rng.nextFloat() < ResearchConfig.chance(c);
    }

    public static void add(int n) {
        if (n > 0) cargo().addSpecial(ITEM, n);
    }

    /** Adds nodes to battle loot: a roll for every Convergence stage ship the enemy lost. */
    public static class Loot extends BaseCampaignEventListener {
        private final Random rng = new Random();

        public Loot() {
            super(false);
        }

        @Override
        public void reportEncounterLootGenerated(FleetEncounterContextPlugin plugin, CargoAPI loot) {
            kete.convergence.Guard.run("Dormant Lattice Node loot", () -> reportEncounterLootGeneratedGuarded(plugin, loot));
        }

        private void reportEncounterLootGeneratedGuarded(FleetEncounterContextPlugin plugin, CargoAPI loot) {
            if (plugin == null || loot == null || plugin.getLoserData() == null) return;
            List<FleetMemberAPI> lost = new ArrayList<>();
            lost.addAll(plugin.getLoserData().getDestroyedInLastEngagement());
            lost.addAll(plugin.getLoserData().getDisabledInLastEngagement());
            int found = 0;
            for (FleetMemberAPI m : lost) if (roll(m, rng)) found++;
            if (found > 0) {
                loot.addSpecial(ITEM, found);
                log.info("Convergence: " + found + " Dormant Lattice Node(s) in the loot");
            }
        }
    }
}
