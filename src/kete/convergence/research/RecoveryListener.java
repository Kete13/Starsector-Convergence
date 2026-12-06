package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.listeners.ShipRecoveryListener;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.AssimilationStage;
import kete.convergence.StageHullTable;
import kete.convergence.Text;
import kete.convergence.campaign.CaptainAssimilation;
import kete.convergence.campaign.CaptainIdentity;

import java.util.List;

/**
 * Every Convergence ship the player recovers (once the Academy has calmed the
 * lattice) comes with the captain woven into it. Registered as a transient listener.
 */
public class RecoveryListener implements ShipRecoveryListener {
    @Override
    public void reportShipsRecovered(List<FleetMemberAPI> ships, InteractionDialogAPI dialog) {
        kete.convergence.Guard.run("recovering Convergence ships", () -> reportShipsRecoveredGuarded(ships, dialog));
    }

    private void reportShipsRecoveredGuarded(List<FleetMemberAPI> ships, InteractionDialogAPI dialog) {
        ResearchState s = ResearchState.get();
        s.onShipsRecovered(ships);
        if (!s.isUnlocked() || ships == null) return;
        int found = 0;
        for (FleetMemberAPI m : ships) {
            if (!s.convergenceMembers.remove(m.getId())) continue;  // only ships the Convergence fielded
            s.weaveFrom(m);
            found++;
        }
        if (found > 0) {
            String msg = Text.get("recovered", "count", "" + found, "s", Text.plural(found), "was", found == 1 ? "was" : "were");
            if (dialog != null) dialog.getTextPanel().addPara(msg, Misc.getHighlightColor());
            else Global.getSector().getCampaignUI().addMessage(msg, Misc.getHighlightColor());
        }
    }
}
