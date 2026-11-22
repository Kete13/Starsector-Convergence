package data.console.commands.convergence;

import data.scripts.convergence.campaign.ConvergenceCampaign;
import java.util.Iterator;
import java.util.List;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.Console;

/** Prints the encounter location and every stored captain/ship stage. */
public class ConvergenceStatus implements BaseCommand {

    public BaseCommand.CommandResult runCommand(String args, BaseCommand.CommandContext context) {
        if (!context.isInCampaign()) {
            Console.showMessage("This command only works on the campaign map.");
            return BaseCommand.CommandResult.WRONG_CONTEXT;
        }
        List lines = ConvergenceCampaign.statusLines();
        StringBuilder sb = new StringBuilder();
        for (Iterator it = lines.iterator(); it.hasNext();) {
            sb.append((String) it.next()).append("\n");
        }
        Console.showMessage(sb.toString());
        return BaseCommand.CommandResult.SUCCESS;
    }
}
