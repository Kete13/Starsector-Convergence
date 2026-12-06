package kete.convergence.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCampaignEventListener;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Convergence hulls (Taken, Bound, Converged) can't be sold. The game has no sale restriction for
 * ships, and blocking it in the market screen would mean replacing the vanilla submarket plugins,
 * which other mods (Nexerelin) also replace. So a sale is undone instead: the ship goes back to the
 * player's fleet and the credits are taken back. Storing a ship (a free transfer) is not a sale.
 *
 * Belt and braces, since it's not certain which listener the game tells about a sale:
 * - registered both as a campaign event listener and as a colony interaction listener (the same
 *   reportPlayerMarketTransaction); a ship is only returned once;
 * - and when the player leaves a market, any Convergence ship that left the fleet there and sits in
 *   a non-storage submarket is returned too, charged at its base sale value.
 */
public class NoSale extends BaseCampaignEventListener implements ColonyInteractionListener {
    private static final Logger log = Global.getLogger(NoSale.class);

    /** Convergence ships in the player's fleet when the market was opened: member id -> member. */
    private final Map<String, FleetMemberAPI> atOpen = new HashMap<>();

    public NoSale() {
        super(false);
    }

    public static boolean isUnsellable(FleetMemberAPI m) {
        return m != null && m.getHullSpec() != null
                && StageHullTable.stageOf(m.getHullSpec().getHullId()) != AssimilationStage.ORIGINAL;
    }

    private static CampaignFleetAPI player() {
        return Global.getSector().getPlayerFleet();
    }

    private static boolean inPlayerFleet(FleetMemberAPI m) {
        for (FleetMemberAPI f : player().getFleetData().getMembersListCopy()) if (f == m || f.getId().equals(m.getId())) return true;
        return false;
    }

    /** Moves the ship from the submarket back to the player's fleet and takes the credits back. */
    private static boolean undo(FleetMemberAPI m, SubmarketAPI sub, float price) {
        if (inPlayerFleet(m)) return false; // already returned by the other listener
        try {
            CargoAPI cargo = sub == null ? null : sub.getCargo();
            if (cargo != null && cargo.getMothballedShips() != null) cargo.getMothballedShips().removeFleetMember(m);
            player().getFleetData().addFleetMember(m);
            if (price > 0f) player().getCargo().getCredits().subtract(price);
            return true;
        } catch (RuntimeException ex) {
            log.warn("Convergence: couldn't undo the sale of " + m.getShipName(), ex);
            return false;
        }
    }

    private static void announce(List<String> names) {
        if (names.isEmpty()) return;
        Global.getSector().getCampaignUI().addMessage(
                "Convergence hulls can't be sold. " + Misc.getAndJoined(names) + " returned to your fleet, and the credits taken back.",
                Misc.getNegativeHighlightColor());
        log.info("Convergence: undid the sale of " + names);
    }

    private static boolean isStorage(SubmarketAPI sub) {
        return sub.getPlugin() != null && sub.getPlugin().isFreeTransfer();
    }

    @Override
    public void reportPlayerMarketTransaction(PlayerMarketTransaction t) {
        if (t == null || t.getShipsSold() == null || t.getSubmarket() == null) return;
        if (isStorage(t.getSubmarket())) return;
        List<String> names = new ArrayList<>();
        for (PlayerMarketTransaction.ShipSaleInfo info : new ArrayList<>(t.getShipsSold())) {
            FleetMemberAPI m = info.getMember();
            if (isUnsellable(m) && undo(m, t.getSubmarket(), info.getPrice())) names.add(m.getShipName());
        }
        announce(names);
    }

    @Override
    public void reportPlayerOpenedMarket(MarketAPI market) {
        atOpen.clear();
        if (player() == null) return;
        for (FleetMemberAPI m : player().getFleetData().getMembersListCopy()) if (isUnsellable(m)) atOpen.put(m.getId(), m);
    }

    @Override
    public void reportPlayerClosedMarket(MarketAPI market) {
        if (market == null || atOpen.isEmpty() || player() == null) {
            atOpen.clear();
            return;
        }
        List<String> names = new ArrayList<>();
        for (FleetMemberAPI m : new ArrayList<>(atOpen.values())) {
            if (inPlayerFleet(m)) continue;
            for (SubmarketAPI sub : market.getSubmarketsCopy()) {
                if (isStorage(sub) || sub.getCargo() == null || sub.getCargo().getMothballedShips() == null) continue;
                boolean there = false;
                for (FleetMemberAPI s : sub.getCargo().getMothballedShips().getMembersListCopy()) {
                    if (s == m || s.getId().equals(m.getId())) {
                        there = true;
                        break;
                    }
                }
                if (there && undo(m, sub, m.getBaseSellValue())) {
                    names.add(m.getShipName());
                    break;
                }
            }
        }
        atOpen.clear();
        announce(names);
    }

    @Override
    public void reportPlayerOpenedMarketAndCargoUpdated(MarketAPI market) {}
}
