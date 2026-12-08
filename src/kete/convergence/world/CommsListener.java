package kete.convergence.world;

import com.fs.starfarer.api.campaign.BaseCampaignEventListener;
import com.fs.starfarer.api.campaign.BattleAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import kete.convergence.research.ResearchState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Campaign events the Convergence cares about: opening comms with a disguised
 * fleet gives it away, and winning a battle against one may turn up a captain.
 * Registered as a transient listener.
 */
public class CommsListener extends BaseCampaignEventListener {
    public CommsListener() {
        super(false);
    }

    @Override
    public void reportShownInteractionDialog(InteractionDialogAPI dialog) {
        kete.convergence.Guard.run("Convergence comms", () -> reportShownInteractionDialogGuarded(dialog));
    }

    private void reportShownInteractionDialogGuarded(InteractionDialogAPI dialog) {
        ConvergenceFleetManager.get().onInteraction(dialog);
    }

    @Override
    public void reportBattleFinished(CampaignFleetAPI primaryWinner, BattleAPI battle) {
        kete.convergence.Guard.run("Convergence battles", () -> reportBattleFinishedGuarded(primaryWinner, battle));
    }

    private void reportBattleFinishedGuarded(CampaignFleetAPI primaryWinner, BattleAPI battle) {
        // separately guarded: a mist failure mustn't stop the battle report below
        kete.convergence.Guard.run("the ambush mist", () -> ConvergenceFleetManager.get().onMistBattleFinished(battle));
        if (battle == null || primaryWinner == null || !battle.isPlayerInvolved()) return;
        if (!battle.isPlayerSide(Collections.singletonList(primaryWinner))) return;
        List<CampaignFleetAPI> enemies = new ArrayList<>(battle.getNonPlayerSideSnapshot());
        enemies.addAll(battle.getNonPlayerSide());
        ResearchState.get().onBattleWon();
        for (CampaignFleetAPI f : enemies) {
            if (f != null && f.getMemoryWithoutUpdate().getBoolean(FleetBuilder.MEM_CONVERGENCE)) {
                if (com.fs.starfarer.api.Global.getSector().getPlayerFleet() != null) {
                    WarningBeacons.ensure(com.fs.starfarer.api.Global.getSector().getPlayerFleet().getContainingLocation());
                }
                ResearchState.get().onConvergenceBattleWon(f);
                return;
            }
        }
    }
}
