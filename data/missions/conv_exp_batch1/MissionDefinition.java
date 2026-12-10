package data.missions.conv_exp_batch1;

import com.fs.starfarer.api.fleet.FleetGoal;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.mission.FleetSide;
import com.fs.starfarer.api.mission.MissionDefinitionAPI;
import com.fs.starfarer.api.mission.MissionDefinitionPlugin;

/**
 * EXPERIMENTAL weapon test, batch 1 (projectile behaviour): Bifurcation Lance, Echo Cannon and Predatory
 * Munitions, one Medusa each, against shielded, unshielded, fast and carrier targets.
 */
public class MissionDefinition implements MissionDefinitionPlugin {

    public void defineMission(MissionDefinitionAPI api) {
        api.initFleet(FleetSide.PLAYER, "ISS", FleetGoal.ATTACK, false);
        api.initFleet(FleetSide.ENEMY, "", FleetGoal.ATTACK, true);

        api.setFleetTagline(FleetSide.PLAYER, "Weapons trial: Bifurcation Lance, Echo Cannon, Predatory Munitions");
        api.setFleetTagline(FleetSide.ENEMY, "Target group: shields, bare hulls, fighters and fast movers");

        api.addBriefingItem("EXPERIMENTAL: weapon group 1 on each Medusa is its test weapon (manual fire)");
        api.addBriefingItem("Bifurcation: splits into 8 shots | Echo: two delayed echoes | Predatory: misses turn on a new target");
        api.addBriefingItem("The Cerberus and Hound have no shields; the Condor launches fighters");

        api.addToFleet(FleetSide.PLAYER, "conv_exp_bifurcation_medusa", FleetMemberType.SHIP, "Forking Path", true);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_echo_medusa", FleetMemberType.SHIP, "Second Voice", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_predatory_medusa", FleetMemberType.SHIP, "Patient Hunger", false);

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
