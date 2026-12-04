package kete.convergence.world;

import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.listeners.ShowLootListener;

/** Salvage operations in remote space can wake a Convergence fleet. Registered as a transient listener. */
public class SalvageListener implements ShowLootListener {
    @Override
    public void reportAboutToShowLootToPlayer(CargoAPI loot, InteractionDialogAPI dialog) {
        ConvergenceFleetManager.get().onSalvage(dialog);
    }
}
