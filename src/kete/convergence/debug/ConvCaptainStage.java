package kete.convergence.debug;

import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import kete.convergence.AssimilationStage;
import kete.convergence.CaptainIdentityTable;
import kete.convergence.campaign.CaptainAssimilation;
import kete.convergence.campaign.CaptainIdentity;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.CommonStrings;
import org.lazywizard.console.Console;

public class ConvCaptainStage implements BaseCommand {
    @Override
    public CommandResult runCommand(String args, CommandContext context) {
        if (!context.isInCampaign()) {
            Console.showMessage(CommonStrings.ERROR_CAMPAIGN_ONLY);
            return CommandResult.WRONG_CONTEXT;
        }
        String[] a = args.trim().split("\\s+");
        if (a.length != 3) return CommandResult.BAD_SYNTAX;
        FleetMemberAPI m = DebugFleet.byIndex(a[0]);
        AssimilationStage st = AssimilationStage.parse(a[2]);
        if (m == null || st == null) return CommandResult.BAD_SYNTAX;
        PersonAPI cap = m.getCaptain();
        if (cap == null || cap.isDefault()) {
            Console.showMessage("That ship has no officer.");
            return CommandResult.ERROR;
        }
        if (CaptainIdentityTable.get(a[1]) == null) {
            Console.showMessage("Unknown identity '" + a[1] + "'. Known: " + CaptainIdentityTable.all().keySet());
            return CommandResult.ERROR;
        }
        CaptainIdentity c = CaptainAssimilation.bind(cap, a[1]);
        CaptainAssimilation.setStage(cap, c, st, "debug command");
        CaptainAssimilation.applyPortrait(cap, c);
        Console.showMessage(cap.getNameString() + " is now " + c.identityId + "/" + st.key());
        return CommandResult.SUCCESS;
    }
}
