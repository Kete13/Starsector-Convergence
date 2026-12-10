package data.missions.conv_exp_range;

import com.fs.starfarer.api.fleet.FleetGoal;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.mission.FleetSide;
import com.fs.starfarer.api.mission.MissionDefinitionAPI;
import com.fs.starfarer.api.mission.MissionDefinitionPlugin;
import kete.convergence.combat.TargetRange;

/**
 * EXPERIMENTAL target range: every experimental weapon and wing against one stationary target that can't fire,
 * move or die (an unarmed Onslaught given a million hull points by {@link TargetRange}). Every five seconds each
 * test ship shows the damage per second it dealt to the target, and the target shows the total.
 * Each test ship is named after the weapon or wings it carries, on a mix of Convergence stages (Taken, Bound,
 * Converged, Severed), so the lattice reserve's effect on the experimental weapons shows. Add every new
 * experimental weapon to both missions (see docs/experimental-weapons.md).
 */
public class MissionDefinition implements MissionDefinitionPlugin {

    public void defineMission(MissionDefinitionAPI api) {
        api.initFleet(FleetSide.PLAYER, "ISS", FleetGoal.ATTACK, false);
        api.initFleet(FleetSide.ENEMY, "", FleetGoal.ATTACK, true);

        api.setFleetTagline(FleetSide.PLAYER, "Weapons trial: all experimental weapons and wings");
        api.setFleetTagline(FleetSide.ENEMY, "Stationary target: unarmed, immobile, 1,000,000 hull");

        api.addBriefingItem("EXPERIMENTAL: weapon group 1 on each Medusa is its test weapon (manual fire); the Herons carry the test wings");
        api.addBriefingItem("Effects scale with the ship's lattice reserve: full on Bound, Converged and Severed, half on Taken");
        api.addBriefingItem("Damage per second shows over each ship every 5 seconds; the target's armour is restored each time");

        api.addToFleet(FleetSide.PLAYER, "conv_exp_recursion_medusa", FleetMemberType.SHIP, "Recursion Cannon", true);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_bifurcation_medusa", FleetMemberType.SHIP, "Bifurcation Lance", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_echo_medusa", FleetMemberType.SHIP, "Echo Cannon", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_predatory_medusa", FleetMemberType.SHIP, "Predatory Munitions", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_synaptic_medusa", FleetMemberType.SHIP, "Synaptic Discharge", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_entanglement_medusa", FleetMemberType.SHIP, "Entanglement Beam", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_consumption_medusa", FleetMemberType.SHIP, "Consumption Ray", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_seeder_medusa", FleetMemberType.SHIP, "Lattice Seeder", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_implosion_medusa", FleetMemberType.SHIP, "Implosion Mortar", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_swarm_medusa", FleetMemberType.SHIP, "Dormant Swarm", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_interceptors_heron", FleetMemberType.SHIP, "Reflex, Antibody and Phage", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_fighters_heron", FleetMemberType.SHIP, "Synapse, Mandible and Ganglion", false);
        api.addToFleet(FleetSide.PLAYER, "conv_exp_bombers_heron", FleetMemberType.SHIP, "Brood, Inoculator and Collapse", false);

        api.addToFleet(FleetSide.ENEMY, "conv_exp_target_onslaught", FleetMemberType.SHIP, "Target", true);

        float width = 10000;
        float height = 10000;
        api.initMap(-width / 2f, width / 2f, -height / 2f, height / 2f);

        api.addPlugin(new TargetRange());
    }
}
