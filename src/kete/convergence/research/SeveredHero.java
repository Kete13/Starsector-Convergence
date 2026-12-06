package kete.convergence.research;

import com.fs.starfarer.api.Global;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * The severed notable captain (Captain Ilyra Sable), who lives in Captains, Crews & Consciousness (CCC). Reached through
 * method handles on CCC's CrewApi (version 2), like {@link SeveredCrew}: no compile-time dependency. Until CCC defines her
 * the status is UNKNOWN and nothing here triggers.
 */
public final class SeveredHero {
    public static final String KEY = "convergence_severed";
    public static final String REFIT_MOD = "lh_sealed_compartments";
    public static final String AVAILABLE = "AVAILABLE", RECRUITED = "RECRUITED";

    private static boolean resolved;
    private static MethodHandle status, recruit;

    private SeveredHero() {}

    private static void resolve() {
        if (resolved) return;
        resolved = true;
        try {
            if (!Global.getSettings().getModManager().isModEnabled(SeveredCrew.CCC_MOD_ID)) return;
            Class<?> api = Class.forName("kete.fo.CrewApi", true, SeveredHero.class.getClassLoader());
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            // VERSION through a method handle: Starsector doesn't allow java.lang.reflect (getField threw,
            // which silently switched the whole notable-captain hand-off off)
            int version = (int) lookup.findStaticGetter(api, "VERSION", int.class).invoke();
            if (version < 2) {
                Global.getLogger(SeveredHero.class).warn("Convergence: CCC CrewApi is version " + version + "; the severed captain needs 2");
                kete.convergence.Guard.notice("ccc-hero", "The Convergence: your Captains, Crews & Consciousness is too old for Captain "
                        + "Ilyra Sable to join. Update CCC.");
                return;
            }
            status = lookup.findStatic(api, "heroStatus", MethodType.methodType(String.class, String.class));
            recruit = lookup.findStatic(api, "recruitHero", MethodType.methodType(String.class, String.class));
            Global.getLogger(SeveredHero.class).info("Convergence: CCC notable-captain API found (CrewApi version " + version + ")");
        } catch (Throwable t) {
            status = recruit = null;
            Global.getLogger(SeveredHero.class).warn("Convergence: CCC notable-captain API not available (" + t + ")");
            kete.convergence.Guard.notice("ccc-hero", "The Convergence: Captains, Crews & Consciousness is installed, but Captain "
                    + "Ilyra Sable can't be handed over to it. Update CCC; details are in starsector.log.");
        }
    }

    /** CCC's answer for her (AVAILABLE, LIMIT, RECRUITED, ...), or null when CCC or its hero API isn't there. */
    public static String status() {
        resolve();
        if (status == null) return null;
        try {
            return (String) status.invoke(KEY);
        } catch (Throwable t) {
            return null;
        }
    }

    /** True when CCC is installed with the hero API and the captain can join the player now. */
    public static boolean available() {
        resolve();
        if (status == null) return false;
        try {
            return AVAILABLE.equals((String) status.invoke(KEY));
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Her refit of the ship she was found in: it becomes the Unbroken Vigil (her own hull and livery, same slots,
     * fitting and D-mods kept), with CCC's Sealed Compartments as a permanent hullmod when CCC has it.
     */
    public static void refit(com.fs.starfarer.api.fleet.FleetMemberAPI ship) {
        makeVigil(ship);
        try {
            if (ship == null || Global.getSettings().getHullModSpec(REFIT_MOD) == null) return;
            ship.getVariant().addPermaMod(REFIT_MOD);
            ship.updateStats();
        } catch (Throwable t) {
            Global.getLogger(SeveredHero.class).warn("Convergence: could not add " + REFIT_MOD + " (" + t + ")");
        }
    }

    /** Swaps a Severed Onslaught to the Unbroken Vigil hull and renames it. Fitting, D-mods and CR are kept. */
    public static void makeVigil(com.fs.starfarer.api.fleet.FleetMemberAPI m) {
        try {
            if (m == null || kete.convergence.ConvIds.VIGIL_HULL.equals(m.getHullSpec().getBaseHullId())
                    || kete.convergence.ConvIds.VIGIL_HULL.equals(m.getHullSpec().getHullId())) return;
            com.fs.starfarer.api.combat.ShipHullSpecAPI spec = Global.getSettings().getHullSpec(kete.convergence.ConvIds.VIGIL_HULL);
            if (spec == null) return;
            float cr = m.getRepairTracker().getCR();
            com.fs.starfarer.api.combat.ShipVariantAPI v = m.getVariant().clone();
            v.setHullSpecAPI(spec);
            v.setSource(com.fs.starfarer.api.loading.VariantSource.REFIT);
            m.setVariant(v, false, true);
            m.setShipName(kete.convergence.ConvIds.VIGIL_NAME);
            m.updateStats();
            m.getRepairTracker().setCR(Math.min(cr, m.getRepairTracker().getMaxCR()));
            Global.getLogger(SeveredHero.class).info("Convergence: " + m.getId() + " is now the Unbroken Vigil");
        } catch (Throwable t) {
            Global.getLogger(SeveredHero.class).warn("Convergence: could not make the Unbroken Vigil (" + t + ")");
        }
    }

    /**
     * Saves from before the Vigil hull existed: her Onslaught is the Severed one carrying Sealed Compartments.
     * Checked in the player's fleet and in storage on every load.
     */
    public static void upgradeOld() {
        java.util.List<com.fs.starfarer.api.fleet.FleetMemberAPI> ships = new java.util.ArrayList<>();
        if (Global.getSector().getPlayerFleet() != null) ships.addAll(Global.getSector().getPlayerFleet().getFleetData().getMembersListCopy());
        for (com.fs.starfarer.api.campaign.econ.MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            com.fs.starfarer.api.campaign.econ.SubmarketAPI storage = market.getSubmarket(com.fs.starfarer.api.impl.campaign.ids.Submarkets.SUBMARKET_STORAGE);
            if (storage != null && storage.getCargo() != null && storage.getCargo().getMothballedShips() != null)
                ships.addAll(storage.getCargo().getMothballedShips().getMembersListCopy());
        }
        for (com.fs.starfarer.api.fleet.FleetMemberAPI m : ships) {
            if (!m.getVariant().getPermaMods().contains(REFIT_MOD)) continue;
            if (!kete.convergence.StageHullTable.isHybrid(m.getHullSpec().getHullId())) continue;
            if (!"onslaught".equals(m.getHullSpec().getBaseHullId()) && !m.getHullSpec().getHullId().startsWith("conv_onslaught")) continue;
            makeVigil(m);
        }
    }

    /** Recruits her. True on success. */
    public static boolean recruit() {
        resolve();
        if (recruit == null) return false;
        try {
            return RECRUITED.equals((String) recruit.invoke(KEY));
        } catch (Throwable t) {
            Global.getLogger(SeveredHero.class).warn("Convergence: severed captain recruit failed (" + t + ")");
            return false;
        }
    }
}
