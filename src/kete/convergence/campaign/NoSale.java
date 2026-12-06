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
 * Convergence hulls (Taken, Bound, Converged) are restricted like AI ships: markets won't take them,
 * only the black market. The game's one ship restriction is BaseSubmarketPlugin.isIllegalOnSubmarket:
 * a ship it counts as automated (Misc.isAutomated: the "automated" hullmod or tag) can't be sold
 * anywhere but a black market. Being automated brings the automated-ship rules (AI-core captains only),
 * so the hull specs carry the tag only while the market's trade screen is open, and lose it the moment
 * any other screen is showing (fleet, refit, the market dialog itself): hull specs aren't saved, so
 * nothing can be left behind. Captains the game unassigns while the tag is on are put back when it
 * comes off. Storage is a free transfer and is unaffected.
 *
 * Backup, in case the market screen ever lets one through: a sale outside a black market is undone
 * (ship back, credits taken back), whichever listener the game tells about it, and on leaving the
 * market any Convergence ship that ended up in a non-storage, non-black-market submarket is returned.
 */
public class NoSale extends BaseCampaignEventListener implements ColonyInteractionListener,
        com.fs.starfarer.api.campaign.listeners.SubmarketInteractionListener {
    /** The hull tag Misc.isAutomated looks for. */
    static final String AUTOMATED = "automated";
    private static final java.util.Set<String> tagged = new java.util.HashSet<>();

    /** Null until checked: whether a hull spec's tags can be taken off again (getTags() is the live set). */
    private static Boolean removable;

    /**
     * Checks once that a tag added to a hull spec can be removed again. If it can't, the restriction stays off
     * (only the backup undo runs), so a Convergence ship can never be left counting as automated.
     */
    private static boolean tagsRemovable() {
        if (removable != null) return removable;
        removable = false;
        try {
            for (com.fs.starfarer.api.combat.ShipHullSpecAPI spec : Global.getSettings().getAllShipHullSpecs()) {
                if (spec == null || !covered(spec.getHullId())) continue;
                String probe = "conv_tag_probe";
                spec.addTag(probe);
                spec.getTags().remove(probe);
                removable = !spec.hasTag(probe);
                break;
            }
        } catch (RuntimeException ex) {
            removable = false;
        }
        Global.getLogger(NoSale.class).info("Convergence: market restriction for Convergence hulls "
                + (removable ? "enabled" : "disabled (hull tags can't be removed; sales are undone instead)"));
        return removable;
    }

    /** Restricts every Convergence and Severed hull spec (with their d-modded versions) while at a market. */
    public static void restrict() {
        if (!tagged.isEmpty() || !tagsRemovable()) return;
        // remember who commands each restricted ship, in case the game unassigns them while it counts as automated
        captains.clear();
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        if (pf != null) {
            for (FleetMemberAPI m : pf.getFleetData().getMembersListCopy()) {
                com.fs.starfarer.api.characters.PersonAPI c = m.getCaptain();
                if (isUnsellable(m) && c != null && !c.isDefault() && !c.isAICore()) captains.put(m.getId(), c);
            }
        }
        for (com.fs.starfarer.api.combat.ShipHullSpecAPI spec : Global.getSettings().getAllShipHullSpecs()) {
            if (spec == null || !covered(spec.getHullId())) continue;
            if (spec.hasTag(AUTOMATED)) continue; // genuinely automated hulls keep theirs
            spec.addTag(AUTOMATED);
            tagged.add(spec.getHullId());
        }
    }

    /** Lifts the market restriction (leaving the market, or any time no dialog or screen is open). */
    public static void unrestrict() {
        if (tagged.isEmpty()) return;
        for (String id : tagged) {
            try {
                com.fs.starfarer.api.combat.ShipHullSpecAPI spec = Global.getSettings().getHullSpec(id);
                if (spec != null) {
                    spec.getTags().remove(AUTOMATED);
                    if (spec.hasTag(AUTOMATED)) Global.getLogger(NoSale.class).error("Convergence: couldn't lift the market restriction from " + id);
                }
            } catch (RuntimeException ex) {
                Global.getLogger(NoSale.class).error("Convergence: couldn't lift the market restriction from " + id, ex);
            }
        }
        tagged.clear();
        restoreCaptains();
    }

    /** Captains of restricted ships when the restriction went on: member id -> captain. */
    private static final Map<String, com.fs.starfarer.api.characters.PersonAPI> captains = new HashMap<>();

    /** Puts back any captain the game took off a restricted ship, if they are still an unassigned officer. */
    private static void restoreCaptains() {
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        if (pf == null || captains.isEmpty()) {
            captains.clear();
            return;
        }
        java.util.Set<com.fs.starfarer.api.characters.PersonAPI> assigned = new java.util.HashSet<>();
        for (FleetMemberAPI m : pf.getFleetData().getMembersListCopy()) {
            if (m.getCaptain() != null && !m.getCaptain().isDefault()) assigned.add(m.getCaptain());
        }
        for (FleetMemberAPI m : pf.getFleetData().getMembersListCopy()) {
            com.fs.starfarer.api.characters.PersonAPI c = captains.get(m.getId());
            if (c == null || (m.getCaptain() != null && !m.getCaptain().isDefault()) || assigned.contains(c)) continue;
            if (pf.getFleetData().getOfficerData(c) == null) continue; // dismissed meanwhile
            m.setCaptain(c);
            assigned.add(c);
            log.info("Convergence: " + c.getNameString() + " put back in command of " + m.getShipName());
        }
        captains.clear();
    }

    public static boolean restricted() {
        return !tagged.isEmpty();
    }

    @Override
    public void reportPlayerOpenedSubmarket(SubmarketAPI submarket, com.fs.starfarer.api.campaign.listeners.SubmarketInteractionListener.SubmarketInteractionType type) {
        kete.convergence.Guard.run("the market restriction", () -> reportPlayerOpenedSubmarketGuarded(submarket, type));
    }

    private void reportPlayerOpenedSubmarketGuarded(SubmarketAPI submarket, com.fs.starfarer.api.campaign.listeners.SubmarketInteractionListener.SubmarketInteractionType type) {
        restrict();
    }

    /**
     * Keeps the restriction on only while a market's trade screen is showing: on as it opens, off on any other screen
     * (fleet, refit, the market dialog) or back on the map, so officers can be assigned to these ships anywhere.
     */
    public static class Lifter implements com.fs.starfarer.api.EveryFrameScript {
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
            kete.convergence.Guard.run("the market restriction", () -> advanceGuarded(amount));
        }

        private void advanceGuarded(float amount) {
            com.fs.starfarer.api.campaign.CampaignUIAPI ui = Global.getSector().getCampaignUI();
            boolean trading = false;
            if (ui != null && ui.isShowingDialog() && ui.getCurrentCoreTab() == com.fs.starfarer.api.campaign.CoreUITabId.CARGO) {
                com.fs.starfarer.api.campaign.InteractionDialogAPI d = ui.getCurrentInteractionDialog();
                trading = d != null && d.getInteractionTarget() != null && d.getInteractionTarget().getMarket() != null;
            }
            if (trading && !restricted()) restrict();
            else if (!trading && restricted()) unrestrict();
        }
    }
    private static final Logger log = Global.getLogger(NoSale.class);

    /** Convergence ships in the player's fleet when the market was opened: member id -> member. */
    private final Map<String, FleetMemberAPI> atOpen = new HashMap<>();

    public NoSale() {
        super(false);
    }

    /** Convergence stage hulls and Severed hulls (the Unbroken Vigil included), with their d-modded versions. */
    static boolean covered(String hullId) {
        return StageHullTable.stageOf(hullId) != AssimilationStage.ORIGINAL || StageHullTable.isHybrid(hullId);
    }

    public static boolean isUnsellable(FleetMemberAPI m) {
        return m != null && m.getHullSpec() != null
                && covered(m.getHullSpec().getHullId());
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
                "Convergence hulls are restricted: only a black market will take them. " + Misc.getAndJoined(names) + " returned to your fleet, and the credits taken back.",
                Misc.getNegativeHighlightColor());
        log.info("Convergence: undid the sale of " + names);
    }

    private static boolean isStorage(SubmarketAPI sub) {
        return sub.getPlugin() != null && sub.getPlugin().isFreeTransfer();
    }

    /** Black markets take restricted ships, as they do AI ships. */
    private static boolean isBlackMarket(SubmarketAPI sub) {
        return sub.getPlugin() != null && sub.getPlugin().isBlackMarket();
    }

    @Override
    public void reportPlayerMarketTransaction(PlayerMarketTransaction t) {
        kete.convergence.Guard.run("the market restriction", () -> reportPlayerMarketTransactionGuarded(t));
    }

    private void reportPlayerMarketTransactionGuarded(PlayerMarketTransaction t) {
        if (t == null || t.getShipsSold() == null || t.getSubmarket() == null) return;
        if (isStorage(t.getSubmarket()) || isBlackMarket(t.getSubmarket())) return;
        List<String> names = new ArrayList<>();
        for (PlayerMarketTransaction.ShipSaleInfo info : new ArrayList<>(t.getShipsSold())) {
            FleetMemberAPI m = info.getMember();
            if (isUnsellable(m) && undo(m, t.getSubmarket(), info.getPrice())) names.add(m.getShipName());
        }
        announce(names);
    }

    @Override
    public void reportPlayerOpenedMarket(MarketAPI market) {
        kete.convergence.Guard.run("the market restriction", () -> reportPlayerOpenedMarketGuarded(market));
    }

    private void reportPlayerOpenedMarketGuarded(MarketAPI market) {
        // no restriction yet: only the trade screen gets it (Lifter), so the fleet and refit screens here stay normal
        atOpen.clear();
        if (player() == null) return;
        for (FleetMemberAPI m : player().getFleetData().getMembersListCopy()) if (isUnsellable(m)) atOpen.put(m.getId(), m);
    }

    @Override
    public void reportPlayerClosedMarket(MarketAPI market) {
        kete.convergence.Guard.run("the market restriction", () -> reportPlayerClosedMarketGuarded(market));
    }

    private void reportPlayerClosedMarketGuarded(MarketAPI market) {
        unrestrict();
        if (market == null || atOpen.isEmpty() || player() == null) {
            atOpen.clear();
            return;
        }
        List<String> names = new ArrayList<>();
        for (FleetMemberAPI m : new ArrayList<>(atOpen.values())) {
            if (inPlayerFleet(m)) continue;
            for (SubmarketAPI sub : market.getSubmarketsCopy()) {
                if (isStorage(sub) || isBlackMarket(sub) || sub.getCargo() == null || sub.getCargo().getMothballedShips() == null) continue;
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
