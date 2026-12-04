package kete.convergence.world;

import com.fs.starfarer.api.campaign.BaseCampaignEventListener;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;

/** Opening comms with a disguised Convergence fleet gives it away. Registered as a transient listener. */
public class CommsListener extends BaseCampaignEventListener {
    public CommsListener() {
        super(false);
    }

    @Override
    public void reportShownInteractionDialog(InteractionDialogAPI dialog) {
        ConvergenceFleetManager.get().onInteraction(dialog);
    }
}
