package kete.convergence.campaign;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CampaignUIAPI;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.CargoStackAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.VariantSource;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Text;

import java.util.ArrayList;

/**
 * Convergence weapons exist only as built-ins on Bound and Converged hulls. They
 * don't drop and markets don't sell them, but older saves can have loose ones: in
 * cargo, or fitted to an ordinary slot from before they were built in. Once the
 * player is out of the refit screen those are removed; they die with their lattice.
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

    private static boolean isConvergenceWeapon(String id) {
        if (id == null) return false;
        WeaponSpecAPI spec = Global.getSettings().getWeaponSpec(id);
        return spec != null && spec.hasTag(TAG);
    }

    @Override
    public void advance(float amount) {
        kete.convergence.Guard.run("the Convergence weapon lock", () -> advanceGuarded(amount));
    }

    private void advanceGuarded(float amount) {
        timer -= Math.max(amount, 0.016f);
        if (timer > 0f) return;
        timer = 1f;
        CampaignUIAPI ui = Global.getSector().getCampaignUI();
        if (ui == null || ui.getCurrentCoreTab() != null) return;
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        if (pf == null) return;

        int removed = 0;
        for (FleetMemberAPI m : pf.getFleetData().getMembersListCopy()) {
            if (m.isFighterWing()) continue;
            ShipVariantAPI v = m.getVariant().clone();
            int n = strip(v);
            if (n > 0) {
                v.setSource(VariantSource.REFIT);
                m.setVariant(v, false, true);
                removed += n;
            }
        }
        CargoAPI cargo = pf.getCargo();
        for (CargoStackAPI st : new ArrayList<>(cargo.getStacksCopy())) {
            if (st.isWeaponStack() && isConvergenceWeapon(st.getWeaponSpecIfWeapon().getWeaponId())) {
                removed += Math.round(st.getSize());
                cargo.removeStack(st);
            }
        }
        if (removed > 0) {
            ui.addMessage(Text.get("weapon_lock", "count", "" + removed, "s", Text.plural(removed)),
                    Misc.getNegativeHighlightColor());
        }
    }

    /** Clears Convergence weapons from ordinary (non-built-in) slots, modules included. */
    private static int strip(ShipVariantAPI v) {
        int n = 0;
        for (String slot : new ArrayList<>(v.getNonBuiltInWeaponSlots())) {
            if (isConvergenceWeapon(v.getWeaponId(slot))) {
                v.clearSlot(slot);
                n++;
            }
        }
        for (String mod : v.getModuleSlots()) {
            ShipVariantAPI mv = v.getModuleVariant(mod);
            if (mv == null) continue;
            int k = strip(mv);
            if (k > 0) {
                v.setModuleVariant(mod, mv);
                n += k;
            }
        }
        return n;
    }
}
