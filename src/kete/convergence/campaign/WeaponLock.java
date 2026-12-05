package kete.convergence.campaign;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CampaignUIAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.StageHullTable;
import kete.convergence.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Convergence weapons only work on Convergence hulls (Taken, Bound, Converged, Severed).
 * The game can't restrict a weapon to particular hulls in the refit screen, so once the
 * player leaves it, any Convergence weapon on another hull goes back to cargo.
 */
public class WeaponLock implements EveryFrameScript {
    /** weapon_data.csv tag on every Convergence weapon. */
    public static final String TAG = "conv_weapon";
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
        timer -= Math.max(amount, 0.016f);
        if (timer > 0f) return;
        timer = 0.5f;
        CampaignUIAPI ui = Global.getSector().getCampaignUI();
        // leave the refit screen (and every other core screen) alone while it's open
        if (ui == null || ui.getCurrentCoreTab() != null) return;
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        if (pf == null) return;

        Map<String, Integer> removed = new LinkedHashMap<>();
        List<String> ships = new ArrayList<>();
        for (FleetMemberAPI m : pf.getFleetData().getMembersListCopy()) {
            if (m.isFighterWing() || StageHullTable.isConvergenceHull(m.getHullSpec().getHullId())) continue;
            ShipVariantAPI v = m.getVariant().clone();
            v.setSource(com.fs.starfarer.api.loading.VariantSource.REFIT);
            if (strip(v, pf, removed)) {
                m.setVariant(v, false, true);
                ships.add(m.getShipName());
            }
        }
        if (removed.isEmpty()) return;

        int total = 0;
        for (int n : removed.values()) total += n;
        Global.getSector().getCampaignUI().addMessage(
                Text.get("weapon_lock", "count", "" + total, "s", Text.plural(total), "ships", Misc.getAndJoined(ships)),
                Misc.getNegativeHighlightColor());
    }

    /** Removes Convergence weapons from the variant (and its modules) into cargo. */
    private static boolean strip(ShipVariantAPI v, CampaignFleetAPI pf, Map<String, Integer> removed) {
        boolean changed = false;
        for (String slot : new ArrayList<>(v.getNonBuiltInWeaponSlots())) {
            String id = v.getWeaponId(slot);
            if (id == null) continue;
            WeaponSpecAPI spec = Global.getSettings().getWeaponSpec(id);
            if (spec == null || !spec.hasTag(TAG)) continue;
            v.clearSlot(slot);
            pf.getCargo().addWeapons(id, 1);
            Integer n = removed.get(id);
            removed.put(id, n == null ? 1 : n + 1);
            changed = true;
        }
        for (String mod : v.getModuleSlots()) {
            ShipVariantAPI mv = v.getModuleVariant(mod);
            if (mv != null && strip(mv, pf, removed)) {
                v.setModuleVariant(mod, mv);
                changed = true;
            }
        }
        return changed;
    }
}
