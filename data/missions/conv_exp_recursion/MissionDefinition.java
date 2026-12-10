package data.missions.conv_exp_recursion;

import com.fs.starfarer.api.fleet.FleetGoal;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.mission.FleetSide;
import com.fs.starfarer.api.mission.MissionDefinitionAPI;
import com.fs.starfarer.api.mission.MissionDefinitionPlugin;

/**
 * EXPERIMENTAL weapon test: the Recursion Cannon (conv_exp_recursion). Two Medusas carry it, one for the player
 * and one on AI, against shielded, unshielded, fast and carrier targets.
 */
public class MissionDefinition implements MissionDefinitionPlugin {

    public void defineMission(MissionDefinitionAPI api) {
        api.initFleet(FleetSide.PLAYER, "ISS", FleetGoal.ATTACK, false);
        api.initFleet(FleetSide.ENEMY, "", FleetGoal.ATTACK, true);

        api.setFleetTagline(FleetSide.PLAYER, "Weapons trial: Recursion Cannon");
        api.setFleetTagline(FleetSide.ENEMY, "Target group: shields, bare hulls, fighters and fast movers");

        api.addBriefingItem("EXPERIMENTAL: weapon group 1 on your Medusa is the Recursion Cannon (manual fire)");
        api.addBriefingItem("Each hit sends four fragments out and back into the impact point, 15% damage each");
        api.addBriefingItem("The Cerberus and Hound have no shields; the Condor launches fighters");

        api.addToFleet(FleetSide.PLAYER, "conv_exp_recursion_medusa", FleetMemberType.SHIP, "Recursion", true);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_recursion_medusa", FleetMemberType.SHIP, "Echoing Answer", false);

        api.addToFleet(FleetSide.ENEMY, "enforcer_Balanced", FleetMemberType.SHIP, true);
        api.addToFleet(FleetSide.ENEMY, "hammerhead_Balanced", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "lasher_Assault", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "wolf_Assault", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "condor_Support", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "conv_cerberus_taken_test", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "conv_hound_taken_test", FleetMemberType.SHIP, false);

        float width = 12000f;
        float height = 12000f;
        api.initMap(-width / 2f, width / 2f, -height / 2f, height / 2f);
    }
}
