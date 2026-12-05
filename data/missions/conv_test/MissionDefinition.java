package data.missions.conv_test;

import com.fs.starfarer.api.fleet.FleetGoal;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.mission.FleetSide;
import com.fs.starfarer.api.mission.MissionDefinitionAPI;
import com.fs.starfarer.api.mission.MissionDefinitionPlugin;
import kete.convergence.campaign.LatticeCaptains;

import java.util.Random;

/**
 * TEMPORARY test mission: a mixed vanilla fleet against Convergence ships at
 * every stage. Uses the generated *_test variants; replace when real variants
 * and encounters exist.
 */
public class MissionDefinition implements MissionDefinitionPlugin {

    private static final String[] PLAYER = {
        "conv_test_onslaught", "conv_test_eagle", "conv_test_aurora", "conv_test_falcon",
        "conv_test_enforcer", "conv_test_hammerhead", "conv_test_medusa", "conv_test_sunder",
        "conv_test_wolf", "conv_test_lasher",
        "conv_test_conquest", "conv_test_dominator", "conv_test_apogee", "conv_test_champion"
    };

    // one or more of each stage, across sizes and faction variants
    private static final String[] ENEMY = {
        "conv_onslaught_converged_test",
        "conv_legion_bound_test",
        "conv_eagle_taken_test",
        "conv_dominator_converged_test",
        "conv_falcon_LG_bound_test",
        "conv_enforcer_converged_test",
        "conv_hammerhead_taken_test",
        "conv_medusa_bound_test",
        "conv_brawler_tritachyon_converged_test",
        "conv_wolf_hegemony_taken_test",
        "conv_lasher_pather_bound_test",
        "conv_hound_d_pirates_converged_test",
        // added so every Convergence weapon appears in this mission
        "conv_paragon_converged_test",
        "conv_apogee_bound_test",
        "conv_gryphon_bound_test",
        "conv_sunder_LG_bound_test",
        "conv_eagle_bound_test",
        "conv_atlas2_bound_test"
    };

    public void defineMission(MissionDefinitionAPI api) {
        api.initFleet(FleetSide.PLAYER, "ISS", FleetGoal.ATTACK, false);
        api.initFleet(FleetSide.ENEMY, "", FleetGoal.ATTACK, true);

        api.setFleetTagline(FleetSide.PLAYER, "Salvage task force, answering a lost-contact beacon");
        api.setFleetTagline(FleetSide.ENEMY, "Unknown contacts broadcasting the beacon's crew IDs");

        api.addBriefingItem("TEST MISSION: every enemy ship is a Convergence stage hull (Taken, Bound or Converged)");
        api.addBriefingItem("Check sprites, outlines, weapon and engine positions, and the Neural Lattice hullmods");
        api.addBriefingItem("Bound and Converged ships carry Convergence weapons (all 23 appear); Taken ships carry vanilla weapons");
        api.addBriefingItem("Every Convergence ship has a fearless captain; none of them retreat");

        for (int i = 0; i < PLAYER.length; i++) {
            api.addToFleet(FleetSide.PLAYER, PLAYER[i], FleetMemberType.SHIP, i == 0);
        }
        Random rng = new Random();
        for (int i = 0; i < ENEMY.length; i++) {
            FleetMemberAPI m = api.addToFleet(FleetSide.ENEMY, ENEMY[i], FleetMemberType.SHIP, i == 0);
            // like in the campaign: a fearless Convergence captain with the face of the ship's stage
            LatticeCaptains.forMission(m, rng);
        }

        float width = 18000f;
        float height = 16000f;
        api.initMap(-width / 2f, width / 2f, -height / 2f, height / 2f);
        api.addNebula(-3000f, 1500f, 1200f);
        api.addNebula(3500f, -2000f, 900f);
    }
}
