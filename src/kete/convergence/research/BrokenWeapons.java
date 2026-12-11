package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCampaignEventListener;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.CargoAPI.CargoItemType;
import com.fs.starfarer.api.campaign.CargoStackAPI;
import com.fs.starfarer.api.campaign.FleetEncounterContextPlugin;
import com.fs.starfarer.api.campaign.FleetEncounterContextPlugin.DataForEncounterSide;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponSize;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import kete.convergence.AssimilationStage;
import kete.convergence.StageHullTable;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Broken experimental weapons (special item conv_broken_weapon; its data is the experimental weapon or wing id):
 * the remains of the experimental weapons and wings built into Bound and Converged ships. Once the Galatia Academy's
 * research is complete they turn up in the loot after battles, at the same odds as ordinary weapons and wings
 * (vanilla's salvageWeaponProb and salvageWingProb, or the "own" versions for the player's own lost ships). The
 * Academy restores each into its Severed version (conv_sev_*), for Dormant Lattice Nodes by size: small 1x, medium 2x,
 * large 3x brokenNodeCost (wings count as medium). See docs/experimental-weapons.md, *Severed weapons*.
 */
public final class BrokenWeapons {
    private static final Logger log = Global.getLogger(BrokenWeapons.class);
    public static final String ID = "conv_broken_weapon";
    static final String EXP = "conv_exp_", SEV = "conv_sev_", FIGHTER = "conv_exp_f_";

    private BrokenWeapons() {}

    public static SpecialItemData item(String expId) {
        return new SpecialItemData(ID, expId);
    }

    static boolean isWing(String expId) {
        return expId != null && expId.endsWith("_wing");
    }

    /** 1 small, 2 medium, 3 large; wings count as medium. */
    public static int sizeMult(String expId) {
        if (isWing(expId)) return 2;
        try {
            WeaponSize s = Global.getSettings().getWeaponSpec(expId).getSize();
            return s == WeaponSize.LARGE ? 3 : s == WeaponSize.MEDIUM ? 2 : 1;
        } catch (RuntimeException ex) {
            return 2;
        }
    }

    public static String sizeName(String expId) {
        if (isWing(expId)) return "wing";
        int m = sizeMult(expId);
        return m == 3 ? "large" : m == 2 ? "medium" : "small";
    }

    /** Dormant Lattice Nodes the Academy needs to restore one. */
    public static int nodes(String expId) {
        return ResearchConfig.nodesPerShip(ResearchConfig.brokenNodeCost * sizeMult(expId));
    }

    public static String severed(String expId) {
        return SEV + expId.substring(EXP.length());
    }

    /** The experimental weapon's or wing's name, without "(Experimental)". */
    public static String name(String expId) {
        try {
            String n;
            if (isWing(expId)) {
                FighterWingSpecAPI w = Global.getSettings().getFighterWingSpec(expId);
                n = w.getWingName() + " wing";
            } else {
                WeaponSpecAPI w = Global.getSettings().getWeaponSpec(expId);
                n = w.getWeaponName();
            }
            return n.replace(" (Experimental)", "").replace(", Experimental)", ")");
        } catch (RuntimeException ex) {
            return expId;
        }
    }

    /** Broken weapons in the player's cargo: experimental id to count, in name order. */
    public static Map<String, Integer> inCargo() {
        Map<String, Integer> out = new java.util.TreeMap<>((a, b) -> name(a).compareTo(name(b)));
        for (CargoStackAPI s : Global.getSector().getPlayerFleet().getCargo().getStacksCopy()) {
            if (!s.isSpecialStack() || s.getSpecialDataIfSpecial() == null) continue;
            SpecialItemData d = s.getSpecialDataIfSpecial();
            if (!ID.equals(d.getId()) || d.getData() == null) continue;
            out.merge(d.getData(), Math.round(s.getSize()), Integer::sum);
        }
        return out;
    }

    public static void take(String expId) {
        Global.getSector().getPlayerFleet().getCargo().removeItems(CargoItemType.SPECIAL, item(expId), 1);
    }

    public static void give(String expId) {
        Global.getSector().getPlayerFleet().getCargo().addSpecial(item(expId), 1);
    }

    /** Adds the Severed version to the player's cargo; returns its name, or null if there is none. */
    public static String restore(String expId) {
        String sev = severed(expId);
        CargoAPI cargo = Global.getSector().getPlayerFleet().getCargo();
        try {
            if (isWing(expId)) {
                FighterWingSpecAPI w = Global.getSettings().getFighterWingSpec(sev);
                cargo.addFighters(sev, 1);
                return w.getWingName() + " wing";
            }
            WeaponSpecAPI w = Global.getSettings().getWeaponSpec(sev);
            cargo.addWeapons(sev, 1);
            return w.getWeaponName();
        } catch (RuntimeException ex) {
            log.warn("Convergence: no Severed version of " + expId, ex);
            return null;
        }
    }

    /** The experimental weapons and wings built into a ship (a weapon once per mount); empty unless Bound or Converged. */
    static List<String> experimental(FleetMemberAPI m) {
        List<String> out = new ArrayList<>();
        if (m == null || m.getHullSpec() == null) return out;
        AssimilationStage st = StageHullTable.stageOf(m.getHullSpec().getHullId());
        if (st != AssimilationStage.BOUND && st != AssimilationStage.CONVERGED) return out;
        Map<String, String> built = m.getHullSpec().getBuiltInWeapons();
        if (built != null) {
            for (String w : built.values()) {
                if (w != null && w.startsWith(EXP) && !w.startsWith(FIGHTER)) out.add(w);
            }
        }
        List<String> wings = m.getHullSpec().getBuiltInWings();
        if (wings != null) for (String w : wings) if (w != null && w.startsWith(EXP)) out.add(w);
        return out;
    }

    /** Rolls each experimental weapon and wing built into a lost (or scrapped) ship at the given odds into found. */
    public static void roll(FleetMemberAPI m, float weaponProb, float wingProb, Random rng, Map<String, Integer> found) {
        for (String id : experimental(m)) {
            if (rng.nextFloat() < ResearchConfig.chance(isWing(id) ? wingProb : weaponProb)) found.merge(id, 1, Integer::sum);
        }
    }

    /** Extracted items in a cargo (the restore picker's selection): experimental id to count. */
    public static Map<String, Integer> in(CargoAPI cargo) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (cargo == null) return out;
        for (CargoStackAPI s : cargo.getStacksCopy()) {
            if (!s.isSpecialStack() || s.getSpecialDataIfSpecial() == null) continue;
            SpecialItemData d = s.getSpecialDataIfSpecial();
            if (ID.equals(d.getId()) && d.getData() != null) out.merge(d.getData(), Math.round(s.getSize()), Integer::sum);
        }
        return out;
    }

    /** Dormant Lattice Nodes needed to restore everything in the map. */
    public static int nodes(Map<String, Integer> items) {
        int n = 0;
        for (Map.Entry<String, Integer> e : items.entrySet()) n += nodes(e.getKey()) * e.getValue();
        return n;
    }

    public static float setting(String key, float fallback) {
        try {
            return Global.getSettings().getFloat(key);
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    /** After a battle (research complete): each experimental weapon and wing on a lost Bound or Converged ship may drop. */
    public static class Loot extends BaseCampaignEventListener {
        private final Random rng = new Random();

        public Loot() {
            super(false);
        }

        @Override
        public void reportEncounterLootGenerated(FleetEncounterContextPlugin plugin, CargoAPI loot) {
            kete.convergence.Guard.run("broken experimental weapon loot", () -> lootGuarded(plugin, loot));
        }

        private void lootGuarded(FleetEncounterContextPlugin plugin, CargoAPI loot) {
            if (plugin == null || loot == null || !ResearchState.get().isUnlocked()) return;
            Map<String, Integer> found = new LinkedHashMap<>();
            roll(plugin.getLoserData(), found);
            roll(plugin.getWinnerData(), found);
            for (Map.Entry<String, Integer> e : found.entrySet()) loot.addSpecial(item(e.getKey()), e.getValue());
            if (!found.isEmpty()) log.info("Convergence: broken experimental weapons in the loot: " + found);
        }

        private void roll(DataForEncounterSide side, Map<String, Integer> found) {
            if (side == null) return;
            boolean own = side.getFleet() != null && side.getFleet().isPlayerFleet();
            float weapon = setting(own ? "salvageOwnWeaponProb" : "salvageWeaponProb", 0.3f);
            float wing = setting(own ? "salvageOwnWingProb" : "salvageWingProb", 0.3f);
            List<FleetMemberAPI> lost = new ArrayList<>();
            lost.addAll(side.getDestroyedInLastEngagement());
            lost.addAll(side.getDisabledInLastEngagement());
            for (FleetMemberAPI m : lost) BrokenWeapons.roll(m, weapon, wing, rng, found);
        }
    }
}
