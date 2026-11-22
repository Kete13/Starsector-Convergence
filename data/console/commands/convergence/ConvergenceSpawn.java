package data.console.commands.convergence;

import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import data.scripts.convergence.campaign.ConvergenceCampaign;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.Console;

/**
 * Respawns the prototype encounter, either next to the player ("here", the
 * default) or in a random remote system ("remote"). Stored captain and ship
 * stages and identity are kept.
 */
public class ConvergenceSpawn implements BaseCommand {

    public BaseCommand.CommandResult runCommand(String args, BaseCommand.CommandContext context) {
        if (!context.isInCampaign()) {
            Console.showMessage("This command only works on the campaign map.");
            return BaseCommand.CommandResult.WRONG_CONTEXT;
        }
        String mode = args == null ? "" : args.trim().toLowerCase();
        if (mode.length() == 0) mode = "here";
        if (!mode.equals("here") && !mode.equals("remote")) {
            return BaseCommand.CommandResult.BAD_SYNTAX;
        }
        try {
            CampaignFleetAPI fleet = mode.equals("here")
                    ? ConvergenceCampaign.spawnTestEncounterNearPlayer()
                    : ConvergenceCampaign.spawnTestEncounterRemote();
            if (fleet == null) {
                Console.showMessage("Could not spawn the encounter; see starsector.log.");
                return BaseCommand.CommandResult.ERROR;
            }
            Console.showMessage("Spawned '" + fleet.getName() + "' in " + fleet.getContainingLocation().getName() + ".");
            return BaseCommand.CommandResult.SUCCESS;
        } catch (Exception e) {
            Console.showException("Failed to spawn the Convergence encounter", e);
            return BaseCommand.CommandResult.ERROR;
        }
    }
}
