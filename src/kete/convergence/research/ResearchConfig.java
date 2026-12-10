package kete.convergence.research;

import com.fs.starfarer.api.Global;
import kete.convergence.ConvIds;
import kete.convergence.world.SpawnConfig;
import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Values from data/config/convergence/research.json. */
public final class ResearchConfig {
    private static final Logger log = Global.getLogger(ResearchConfig.class);
    public static final String PATH = "data/config/convergence/research.json";

    public static float captainChance = 0.35f;
    /** Chance that a Convergence ship the player destroys and doesn't recover still yields its captain, pulled out by the salvage crews. */
    public static float lostCaptainChance = 0.6f;
    public static float researchDays = 30f;
    public static float rehabDays = 60f;
    public static int rehabCostPerCaptain = 20000;
    public static int freedLevel = 5;
    public static List<String> freedSkills = new ArrayList<>(Arrays.asList(
            "helmsmanship", "target_analysis", "damage_control", "combat_endurance", "impact_mitigation"));
    public static float hybridDays = 45f;
    public static int hybridCostPerFP = 2000;
    public static float costMultFrigate = 1f, costMultDestroyer = 2f, costMultCruiser = 4f, costMultCapital = 8f;
    public static float rehabFitChance = 0.15f;
    public static float lossWeightDeath = 0.4f, lossWeightMadness = 0.3f, lossWeightDespair = 0.3f;
    public static int captainsPerNode = 7;
    public static float crewChancePerCaptain = 0.1f, crewChancePerSpareSlot = 0.6f;
    public static int nodesFrigate = 1, nodesDestroyer = 2, nodesCruiser = 4, nodesCapital = 8;
    public static float nodeDropConverged = 0.45f, nodeDropBound = 0.14f, nodeDropTaken = 0f;
    // recovering weaponry (WeaponRecovery): days, nodes by size plus one per recoverMountsPerNode mounts, odds by stage
    public static float recoverDays = 20f;
    public static int recoverNodesFrigate = 1, recoverNodesDestroyer = 1, recoverNodesCruiser = 2, recoverNodesCapital = 3;
    public static int recoverMountsPerNode = 8;
    public static float recoverChanceConverged = 0.6f, recoverChanceBound = 0.35f;

    private ResearchConfig() {}

    /** Credits per captain the Academy charges for rehabilitation; 1 in test mode. */
    public static int rehabCost() {
        return SpawnConfig.testMode ? 1 : rehabCostPerCaptain;
    }

    /** Credits per fleet point and size multiplier for severing a ship; 1 in test mode. */
    public static float hybridCost(float sizeMult) {
        return SpawnConfig.testMode ? 1f : hybridCostPerFP * sizeMult;
    }

    /** Lattice Nodes the Academy asks for severing a ship of a size; 1 in test mode. */
    public static int nodesPerShip(int configured) {
        return SpawnConfig.testMode ? 1 : configured;
    }

    public static void load() {
        try {
            JSONObject j = Global.getSettings().getMergedJSONForMod(PATH, ConvIds.MOD_ID);
            captainChance = (float) j.optDouble("captainChance", captainChance);
            lostCaptainChance = (float) j.optDouble("lostCaptainChance", lostCaptainChance);
            researchDays = (float) j.optDouble("researchDays", researchDays);
            rehabDays = (float) j.optDouble("rehabDays", rehabDays);
            rehabCostPerCaptain = j.optInt("rehabCostPerCaptain", rehabCostPerCaptain);
            freedLevel = j.optInt("freedLevel", freedLevel);
            JSONArray sk = j.optJSONArray("freedSkills");
            if (sk != null) {
                freedSkills.clear();
                for (int i = 0; i < sk.length(); i++) freedSkills.add(sk.getString(i));
            }
            hybridDays = (float) j.optDouble("hybridDays", hybridDays);
            hybridCostPerFP = j.optInt("hybridCostPerFP", hybridCostPerFP);
            rehabFitChance = (float) j.optDouble("rehabFitChance", rehabFitChance);
            lossWeightDeath = (float) j.optDouble("lossWeightDeath", lossWeightDeath);
            lossWeightMadness = (float) j.optDouble("lossWeightMadness", lossWeightMadness);
            lossWeightDespair = (float) j.optDouble("lossWeightDespair", lossWeightDespair);
            captainsPerNode = Math.max(1, j.optInt("captainsPerNode", captainsPerNode));
            crewChancePerCaptain = (float) j.optDouble("crewChancePerCaptain", crewChancePerCaptain);
            crewChancePerSpareSlot = (float) j.optDouble("crewChancePerSpareSlot", crewChancePerSpareSlot);
            costMultFrigate = (float) j.optDouble("costMultFrigate", costMultFrigate);
            costMultDestroyer = (float) j.optDouble("costMultDestroyer", costMultDestroyer);
            costMultCruiser = (float) j.optDouble("costMultCruiser", costMultCruiser);
            costMultCapital = (float) j.optDouble("costMultCapital", costMultCapital);
            nodesFrigate = j.optInt("nodesFrigate", nodesFrigate);
            nodesDestroyer = j.optInt("nodesDestroyer", nodesDestroyer);
            nodesCruiser = j.optInt("nodesCruiser", nodesCruiser);
            nodesCapital = j.optInt("nodesCapital", nodesCapital);
            nodeDropConverged = (float) j.optDouble("nodeDropConverged", nodeDropConverged);
            nodeDropBound = (float) j.optDouble("nodeDropBound", nodeDropBound);
            nodeDropTaken = (float) j.optDouble("nodeDropTaken", nodeDropTaken);
            recoverDays = (float) j.optDouble("recoverDays", recoverDays);
            recoverNodesFrigate = j.optInt("recoverNodesFrigate", recoverNodesFrigate);
            recoverNodesDestroyer = j.optInt("recoverNodesDestroyer", recoverNodesDestroyer);
            recoverNodesCruiser = j.optInt("recoverNodesCruiser", recoverNodesCruiser);
            recoverNodesCapital = j.optInt("recoverNodesCapital", recoverNodesCapital);
            recoverMountsPerNode = Math.max(1, j.optInt("recoverMountsPerNode", recoverMountsPerNode));
            recoverChanceConverged = (float) j.optDouble("recoverChanceConverged", recoverChanceConverged);
            recoverChanceBound = (float) j.optDouble("recoverChanceBound", recoverChanceBound);
        } catch (Exception ex) {
            log.error("Convergence: could not load " + PATH + ", using defaults", ex);
            kete.convergence.Guard.notice("config:" + PATH, "The Convergence couldn't read " + PATH + " and is using its default research settings. "
                    + "Details are in starsector.log.");
        }
    }

    /** Waits shrink to a day in test mode. */
    public static float days(float d) {
        return SpawnConfig.testMode ? 1f : d;
    }

    public static float chance(float c) {
        return SpawnConfig.testMode ? 1f : c;
    }
}
