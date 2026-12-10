package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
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
 * Recovering weaponry at the Galatia Academy: a Bound or Converged ship is cut apart for its experimental weapons
 * and wings, which come out Severed (conv_sev_*: green, mountable on any ship, but powered by a lattice; see
 * docs/experimental-weapons.md, *Severed weapons*). The hull is destroyed.
 *
 * Each experimental weapon built into the hull, and each experimental wing in its bays, comes back as its Severed
 * version with a chance by stage (recoverChanceConverged, recoverChanceBound). Nodes: a base by hull size plus one
 * for every recoverMountsPerNode built-in weapons and bays.
 */
public final class WeaponRecovery {
    private static final Logger log = Global.getLogger(WeaponRecovery.class);
    static final String EXP = "conv_exp_", SEV = "conv_sev_", FIGHTER = "conv_exp_f_";

    private WeaponRecovery() {}

    static AssimilationStage stage(FleetMemberAPI m) {
        return StageHullTable.stageOf(m.getHullSpec().getHullId());
    }

    /** A Bound or Converged ship with at least one experimental weapon or wing to recover. */
    public static boolean canRecover(FleetMemberAPI m) {
        AssimilationStage st = stage(m);
        return (st == AssimilationStage.BOUND || st == AssimilationStage.CONVERGED) && !items(m).isEmpty();
    }

    /** The experimental weapons and wings built into the ship, by id (a weapon once per mount). */
    static List<String> items(FleetMemberAPI m) {
        List<String> out = new ArrayList<>();
        Map<String, String> built = m.getHullSpec().getBuiltInWeapons();
        if (built != null) {
            for (String w : built.values()) {
                if (w != null && w.startsWith(EXP) && !w.startsWith(FIGHTER)) out.add(w);
            }
        }
        List<String> wings = m.getHullSpec().getBuiltInWings();
        if (wings != null) {
            for (String w : wings) if (w != null && w.startsWith(EXP)) out.add(w);
        }
        return out;
    }

    /** Built-in weapons and fighter bays: the mounts the yard has to cut out. */
    static int mounts(FleetMemberAPI m) {
        Map<String, String> built = m.getHullSpec().getBuiltInWeapons();
        return (built == null ? 0 : built.size()) + m.getHullSpec().getFighterBays();
    }

    /** Dormant Lattice Nodes the Academy needs to strip this ship: a base by size, plus one per few mounts. */
    public static int nodes(FleetMemberAPI m) {
        int base;
        switch (m.getHullSpec().getHullSize()) {
            case CAPITAL_SHIP: base = ResearchConfig.recoverNodesCapital; break;
            case CRUISER: base = ResearchConfig.recoverNodesCruiser; break;
            case DESTROYER: base = ResearchConfig.recoverNodesDestroyer; break;
            default: base = ResearchConfig.recoverNodesFrigate;
        }
        return ResearchConfig.nodesPerShip(base + mounts(m) / Math.max(1, ResearchConfig.recoverMountsPerNode));
    }

    public static int nodes(List<FleetMemberAPI> ms) {
        int n = 0;
        for (FleetMemberAPI m : ms) n += nodes(m);
        return n;
    }

    /** Chance each weapon or wing comes out whole: higher from a Converged hull than a Bound one. */
    public static float chance(FleetMemberAPI m) {
        return chanceFor(stage(m));
    }

    public static float chanceFor(AssimilationStage st) {
        return ResearchConfig.chance(st == AssimilationStage.CONVERGED
                ? ResearchConfig.recoverChanceConverged : ResearchConfig.recoverChanceBound);
    }

    /** About how many items to expect back from the ship. */
    public static float expected(FleetMemberAPI m) {
        return items(m).size() * chance(m);
    }

    static String severed(String id) {
        return SEV + id.substring(EXP.length());
    }

    /**
     * Cuts the ship apart: rolls each item, adds what survives to the player's cargo, and returns it as Severed id
     * to count (weapons and wings together; wings end in "_wing").
     */
    public static Map<String, Integer> recover(FleetMemberAPI m, Random rng) {
        Map<String, Integer> got = new LinkedHashMap<>();
        CargoAPI cargo = Global.getSector().getPlayerFleet().getCargo();
        float p = chance(m);
        for (String id : items(m)) {
            if (rng.nextFloat() >= p) continue;
            String sev = severed(id);
            boolean wing = sev.endsWith("_wing");
            try {
                if (wing) {
                    Global.getSettings().getFighterWingSpec(sev);
                    cargo.addFighters(sev, 1);
                } else {
                    Global.getSettings().getWeaponSpec(sev);
                    cargo.addWeapons(sev, 1);
                }
            } catch (RuntimeException ex) {
                log.warn("Convergence: no Severed version of " + id + " to recover", ex);
                continue;
            }
            got.merge(sev, 1, Integer::sum);
        }
        log.info("Convergence: recovered " + got + " from " + m.getShipName() + " (" + m.getHullSpec().getHullId() + ")");
        return got;
    }

    /** "2 × Echo Cannon (Severed), Synapse (Severed) wing" */
    public static String describe(Map<String, Integer> got) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : got.entrySet()) {
            if (sb.length() > 0) sb.append(", ");
            if (e.getValue() > 1) sb.append(e.getValue()).append(" × ");
            sb.append(name(e.getKey()));
        }
        return sb.toString();
    }

    static String name(String id) {
        try {
            if (id.endsWith("_wing")) {
                FighterWingSpecAPI w = Global.getSettings().getFighterWingSpec(id);
                return w.getWingName() + " wing";
            }
            WeaponSpecAPI w = Global.getSettings().getWeaponSpec(id);
            return w.getWeaponName();
        } catch (RuntimeException ex) {
            return id;
        }
    }
}
