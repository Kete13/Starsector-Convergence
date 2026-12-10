package data.missions.conv_exp_weapons;

import com.fs.starfarer.api.fleet.FleetGoal;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.mission.FleetSide;
import com.fs.starfarer.api.mission.MissionDefinitionAPI;
import com.fs.starfarer.api.mission.MissionDefinitionPlugin;
import kete.convergence.campaign.LatticeCaptains;

import java.util.Random;

/**
 * EXPERIMENTAL fleet battle: every experimental weapon and wing, fighting together against a mixed fleet with
 * shielded, unshielded, fast and carrier targets.
 * Each test ship is named after the weapon or wings it carries. All are Converged, so every experimental effect
 * starts at full strength from a full lattice reserve. Add every new experimental weapon to both missions (see
 * docs/experimental-weapons.md). Every test ship gets a Convergence captain, as in the campaign: untended, a
 * Converged hull's lattice caps its CR at 10% and adds malfunctions.
 */
public class MissionDefinition implements MissionDefinitionPlugin {

    /** A Convergence captain tends the lattice, so the test ship suffers none of its penalties. */
    private static void crew(FleetMemberAPI m, Random rng) {
        LatticeCaptains.forMission(m, rng);
    }

    public void defineMission(MissionDefinitionAPI api) {
        api.initFleet(FleetSide.PLAYER, "ISS", FleetGoal.ATTACK, false);
        api.initFleet(FleetSide.ENEMY, "", FleetGoal.ATTACK, true);

        api.setFleetTagline(FleetSide.PLAYER, "Weapons trial: all experimental weapons and wings");
        api.setFleetTagline(FleetSide.ENEMY, "Opposing fleet: shields, bare hulls, fighters and fast movers");

        api.addBriefingItem("EXPERIMENTAL: weapon group 1 on each Medusa is its test weapon (manual fire); the Herons carry the test wings");
        api.addBriefingItem("All test ships are Converged: effects start at full strength and weaken as the lattice reserve drains");
        api.addBriefingItem("The Cerberus and Hound have no shields; the Condors launch fighters");

        Random rng = new Random();
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_recursion_medusa", FleetMemberType.SHIP, "Recursion Cannon", true), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_bifurcation_medusa", FleetMemberType.SHIP, "Bifurcation Lance", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_echo_medusa", FleetMemberType.SHIP, "Echo Cannon", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_predatory_medusa", FleetMemberType.SHIP, "Predatory Munitions", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_synaptic_medusa", FleetMemberType.SHIP, "Synaptic Discharge", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_entanglement_medusa", FleetMemberType.SHIP, "Entanglement Beam", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_consumption_medusa", FleetMemberType.SHIP, "Consumption Ray", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_seeder_medusa", FleetMemberType.SHIP, "Lattice Seeder", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_implosion_medusa", FleetMemberType.SHIP, "Implosion Mortar", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_swarm_medusa", FleetMemberType.SHIP, "Dormant Swarm", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_interceptors_heron", FleetMemberType.SHIP, "Reflex, Antibody and Phage", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_fighters_heron", FleetMemberType.SHIP, "Synapse, Mandible and Ganglion", false), rng);
        crew(api.addToFleet(FleetSide.PLAYER, "conv_exp_bombers_heron", FleetMemberType.SHIP, "Brood, Inoculator and Collapse", false), rng);

        api.addToFleet(FleetSide.ENEMY, "dominator_Assault", FleetMemberType.SHIP, true);
        api.addToFleet(FleetSide.ENEMY, "eagle_Balanced", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "falcon_Attack", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "enforcer_Balanced", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "enforcer_Balanced", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "hammerhead_Balanced", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "hammerhead_Balanced", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "condor_Support", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "condor_Support", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "lasher_Assault", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "lasher_Assault", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "wolf_Assault", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "wolf_Assault", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "conv_cerberus_taken_test", FleetMemberType.SHIP, false);
        api.addToFleet(FleetSide.ENEMY, "conv_hound_taken_test", FleetMemberType.SHIP, false);

        float width = 16000;
        float height = 16000;
        api.initMap(-width / 2f, width / 2f, -height / 2f, height / 2f);
    }
}
