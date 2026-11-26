package kete.convergence.debug;

import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import kete.convergence.campaign.CaptainAssimilation;
import kete.convergence.campaign.CaptainIdentity;
import kete.convergence.campaign.ShipAssimilation;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.CommonStrings;
import org.lazywizard.console.Console;

import java.util.List;

public class ConvStatus implements BaseCommand {
    @Override
    public CommandResult runCommand(String args, CommandContext context) {
        if (!context.isInCampaign()) {
            Console.showMessage(CommonStrings.ERROR_CAMPAIGN_ONLY);
            return CommandResult.WRONG_CONTEXT;
        }
        List<FleetMemberAPI> list = DebugFleet.members();
        StringBuilder sb = new StringBuilder("Convergence status, player fleet:\n");
        for (int i = 0; i < list.size(); i++) {
            FleetMemberAPI m = list.get(i);
            sb.append(i).append(": ").append(m.getShipName()).append(" [").append(m.getHullSpec().getHullId()).append("] ship=");
            sb.append(ShipAssimilation.canAssimilate(m) ? ShipAssimilation.getStage(m).key() : "n/a");
            PersonAPI cap = m.getCaptain();
            if (cap != null && !cap.isDefault()) {
                CaptainIdentity c = CaptainAssimilation.identityOf(cap);
                sb.append(" | captain ").append(cap.getNameString()).append(" = ");
                sb.append(c == null ? "unbound" : c.identityId + "/" + c.stage.key());
            }
            sb.append('\n');
        }
        Console.showMessage(sb.toString());
        return CommandResult.SUCCESS;
    }
}
