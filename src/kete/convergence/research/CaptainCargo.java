package kete.convergence.research;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.CargoAPI.CargoItemType;
import com.fs.starfarer.api.campaign.SpecialItemData;

/**
 * Shows the catatonic captains in the player's medical bay as a cargo item
 * (special item conv_catatonic_captain, one per captain). The research state is the
 * record of who is aboard; the item only mirrors it, so selling, dumping or losing it
 * changes nothing, and the count is put right a moment later.
 */
public class CaptainCargo implements EveryFrameScript {
    public static final String ID = "conv_catatonic_captain";
    private static final SpecialItemData ITEM = new SpecialItemData(ID, null);
    private static final float INTERVAL = 1f;

    private float timer;

    @Override
    public boolean isDone() {
        return false;
    }

    @Override
    public boolean runWhilePaused() {
        return true;
    }

    @Override
    public void advance(float amount) {
        kete.convergence.Guard.run("the catatonic captain cargo item", () -> advanceGuarded(amount));
    }

    private void advanceGuarded(float amount) {
        timer -= amount;
        if (timer > 0f) return;
        timer = INTERVAL;
        sync();
    }

    /** Makes the cargo match the captains aboard. */
    public static void sync() {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        CargoAPI cargo = fleet.getCargo();
        int want = Math.max(0, ResearchState.get().aboard());
        int have = Math.round(cargo.getQuantity(CargoItemType.SPECIAL, ITEM));
        if (have < want) cargo.addSpecial(ITEM, want - have);
        else if (have > want) cargo.removeItems(CargoItemType.SPECIAL, ITEM, have - want);
    }
}
