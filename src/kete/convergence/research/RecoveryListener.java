package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.listeners.ShipRecoveryListener;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.AssimilationStage;
import kete.convergence.StageHullTable;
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
        ResearchState s = ResearchState.get();
        if (!s.isUnlocked() || ships == null) return;
        int found = 0;
        for (FleetMemberAPI m : ships) {
            if (!s.convergenceMembers.remove(m.getId())) continue;  // only ships the Convergence fielded
            AssimilationStage stage = StageHullTable.stageOf(m.getHullSpec().getHullId());
            if (stage == AssimilationStage.ORIGINAL) stage = AssimilationStage.TAKEN;
            PersonAPI p = m.getCaptain();
            CaptainIdentity id = p == null || p.isDefault() ? null : CaptainAssimilation.identityOf(p);
            if (id == null) {
                p = Victims.create(stage);
                id = CaptainAssimilation.identityOf(p);
            }
            m.setCaptain(null);
            s.held.add(new WovenCaptain(p, id.identityId, stage, m.getShipName()));
            found++;
        }
        if (found > 0) {
            String msg = found + " woven captain" + (found == 1 ? " was" : "s were") + " cut free with the recovered "
                    + "Convergence ship" + (found == 1 ? "" : "s") + ". Catatonic; in the medical bay. The Galatia Academy can help.";
            if (dialog != null) dialog.getTextPanel().addPara(msg, Misc.getHighlightColor());
            else Global.getSector().getCampaignUI().addMessage(msg, Misc.getHighlightColor());
        }
    }
}
