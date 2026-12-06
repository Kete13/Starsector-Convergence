package kete.convergence.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.PlayerMarketTransaction;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.SubmarketAPI;
import com.fs.starfarer.api.campaign.listeners.ColonyInteractionListener;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.AssimilationStage;
import kete.convergence.StageHullTable;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Convergence hulls can't be sold. The game has no sale restriction for ships (only for weapons and
 * items), so a sale is undone as soon as it completes: the ship goes back to the player's fleet and
 * the credits are taken back. Storing a ship (a free transfer) is not a sale and is left alone.
 * Registered as a transient listener.
 */
public class NoSale implements ColonyInteractionListener {
    private static final Logger log = Global.getLogger(NoSale.class);

    public static boolean isUnsellable(FleetMemberAPI m) {
        return m != null && m.getHullSpec() != null
                && StageHullTable.stageOf(m.getHullSpec().getHullId()) != AssimilationStage.ORIGINAL;
    }

    @Override
    public void reportPlayerMarketTransaction(PlayerMarketTransaction t) {
        if (t == null || t.getShipsSold() == null || t.getSubmarket() == null) return;
        SubmarketAPI sub = t.getSubmarket();
        if (sub.getPlugin() != null && sub.getPlugin().isFreeTransfer()) return; // storage, not a sale
        List<PlayerMarketTransaction.ShipSaleInfo> sold = new ArrayList<>(t.getShipsSold());
        List<String> names = new ArrayList<>();
        for (PlayerMarketTransaction.ShipSaleInfo info : sold) {
            FleetMemberAPI m = info.getMember();
            if (!isUnsellable(m)) continue;
            try {
                CargoAPI cargo = sub.getCargo();
                if (cargo != null && cargo.getMothballedShips() != null) cargo.getMothballedShips().removeFleetMember(m);
                Global.getSector().getPlayerFleet().getFleetData().addFleetMember(m);
                Global.getSector().getPlayerFleet().getCargo().getCredits().subtract(info.getPrice());
                names.add(m.getShipName());
            } catch (RuntimeException ex) {
                log.warn("Convergence: couldn't undo the sale of " + m.getShipName(), ex);
            }
        }
        if (!names.isEmpty()) {
            Global.getSector().getCampaignUI().addMessage(
                    "Convergence hulls can't be sold. " + String.join(", ", names) + " returned to your fleet, and the credits taken back.",
                    Misc.getNegativeHighlightColor());
            log.info("Convergence: undid the sale of " + names);
        }
    }

    @Override
    public void reportPlayerOpenedMarket(MarketAPI market) {}

    @Override
    public void reportPlayerClosedMarket(MarketAPI market) {}

    @Override
    public void reportPlayerOpenedMarketAndCargoUpdated(MarketAPI market) {}
}
