package kete.convergence.debug;

import com.fs.starfarer.api.fleet.FleetMemberAPI;
import kete.convergence.AssimilationStage;
import kete.convergence.campaign.ShipAssimilation;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.CommonStrings;
import org.lazywizard.console.Console;

public class ConvShipStage implements BaseCommand {
    @Override
    public CommandResult runCommand(String args, CommandContext context) {
        if (!context.isInCampaign()) {
            Console.showMessage(CommonStrings.ERROR_CAMPAIGN_ONLY);
            return CommandResult.WRONG_CONTEXT;
        }
        String[] a = args.trim().split("\\s+");
        if (a.length != 2) return CommandResult.BAD_SYNTAX;
        FleetMemberAPI m = DebugFleet.byIndex(a[0]);
        AssimilationStage st = AssimilationStage.parse(a[1]);
        if (m == null || st == null) return CommandResult.BAD_SYNTAX;
        try {
            ShipAssimilation.setStage(m, st, "debug command");
        } catch (IllegalArgumentException ex) {
            Console.showMessage(ex.getMessage());
            return CommandResult.ERROR;
        }
        Console.showMessage(m.getShipName() + " is now " + st.displayName + " [" + m.getHullSpec().getHullId() + "]");
        return CommandResult.SUCCESS;
    }
}
