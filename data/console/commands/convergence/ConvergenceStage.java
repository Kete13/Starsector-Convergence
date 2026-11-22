package data.console.commands.convergence;

import data.scripts.convergence.campaign.ConvergenceCampaign;
import data.scripts.convergence.campaign.ConvergenceData;
import data.scripts.convergence.core.AssimilationStage;
import data.scripts.convergence.core.AssimilationState;
import data.scripts.convergence.core.CaptainRecord;
import data.scripts.convergence.core.ShipRecord;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.Console;

/**
 * convergencestage captain|ship <stage|next|prev> [id]
 *
 * Changes one track only, so captain and ship can be tested independently.
 * Without an id it targets the prototype encounter's captain or ship.
 */
public class ConvergenceStage implements BaseCommand {

    public BaseCommand.CommandResult runCommand(String args, BaseCommand.CommandContext context) {
        if (!context.isInCampaign()) {
            Console.showMessage("This command only works on the campaign map.");
            return BaseCommand.CommandResult.WRONG_CONTEXT;
        }
        String[] parts = args == null ? new String[0] : args.trim().split("\\s+");
        if (parts.length < 2 || parts[0].length() == 0) return BaseCommand.CommandResult.BAD_SYNTAX;

        String track = parts[0].toLowerCase();
        String stageArg = parts[1];
        String id = parts.length >= 3 ? parts[2] : null;

        ConvergenceData data = ConvergenceData.get();
        AssimilationState state = data.getState();
        try {
            if (track.equals("captain")) {
                if (id == null) id = data.getEncounterCaptainId();
                CaptainRecord r = id == null ? null : state.getCaptain(id);
                if (r == null) {
                    Console.showMessage("No captain with id '" + id + "'. Known: " + state.getCaptainIds());
                    return BaseCommand.CommandResult.ERROR;
                }
                String stage = resolveStage(stageArg, r.getStage());
                if (stage == null) return BaseCommand.CommandResult.BAD_SYNTAX;
                boolean changed = ConvergenceCampaign.setCaptainStage(id, stage);
                Console.showMessage(r.getIdentity().getFullName() + ": " + AssimilationStage.displayName(r.getStage())
                        + (changed ? "" : " (unchanged)"));
                return BaseCommand.CommandResult.SUCCESS;
            }
            if (track.equals("ship")) {
                if (id == null) id = data.getEncounterShipMemberId();
                ShipRecord r = id == null ? null : state.getShip(id);
                if (r == null) {
                    Console.showMessage("No ship with member id '" + id + "'. Known: " + state.getShipIds());
                    return BaseCommand.CommandResult.ERROR;
                }
                String stage = resolveStage(stageArg, r.getStage());
                if (stage == null) return BaseCommand.CommandResult.BAD_SYNTAX;
                boolean changed = ConvergenceCampaign.setShipStage(id, stage);
                Console.showMessage(r.getOriginalShipName() + ": " + AssimilationStage.displayName(r.getStage())
                        + (changed ? "" : " (unchanged)"));
                return BaseCommand.CommandResult.SUCCESS;
            }
            return BaseCommand.CommandResult.BAD_SYNTAX;
        } catch (Exception e) {
            Console.showException("Failed to change stage", e);
            return BaseCommand.CommandResult.ERROR;
        }
    }

    private static String resolveStage(String arg, String current) {
        String a = arg.toLowerCase();
        if (a.equals("next")) return AssimilationStage.next(current);
        if (a.equals("prev") || a.equals("previous")) return AssimilationStage.previous(current);
        return AssimilationStage.parse(arg);
    }
}
