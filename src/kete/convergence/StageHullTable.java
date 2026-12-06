package kete.convergence;

import com.fs.starfarer.api.Global;
import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Maps each base hull to its per-stage hull ids, and back again.
 * Loaded from data/config/convergence/stage_hulls.csv (merged across mods,
 * so other mods can add stage hulls for their own ships).
 */
public final class StageHullTable {
    private static final Logger log = Global.getLogger(StageHullTable.class);

    /** One row: a base hull and its stage hulls. */
    public static final class Entry {
        public final String baseHullId;
        private final Map<AssimilationStage, String> hulls = new EnumMap<>(AssimilationStage.class);

        Entry(String baseHullId) {
            this.baseHullId = baseHullId;
            hulls.put(AssimilationStage.ORIGINAL, baseHullId);
        }

        private String hybrid;

        public String hullFor(AssimilationStage stage) {
            return hulls.get(stage);
        }

        /** The Academy's hybrid of this hull, or null if there isn't one. */
        public String hybrid() {
            return hybrid;
        }
    }

    private static final Map<String, Entry> byBase = new HashMap<>();
    /** Any hull id (base or stage) to its entry. */
    private static final Map<String, Entry> byAnyHull = new HashMap<>();
    private static final Map<String, AssimilationStage> stageOfHull = new HashMap<>();

    private StageHullTable() {}

    public static void load() throws Exception {
        byBase.clear();
        byAnyHull.clear();
        stageOfHull.clear();
        hybridHulls.clear();

        JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod(
                "base_hull_id", ConvIds.STAGE_HULLS_CSV, ConvIds.MOD_ID);
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            String base = row.optString("base_hull_id", "").trim();
            if (base.isEmpty()) continue;

            Entry e = new Entry(base);
            register(e, AssimilationStage.ORIGINAL, base);
            for (AssimilationStage st : AssimilationStage.values()) {
                if (st == AssimilationStage.ORIGINAL) continue;
                String id = row.optString(st.key(), "").trim();
                if (id.isEmpty()) continue;
                if (!hullExists(id)) {
                    log.warn("Convergence: stage hull '" + id + "' for '" + base + "' does not exist; skipped");
                    continue;
                }
                e.hulls.put(st, id);
                register(e, st, id);
            }
            String hybrid = row.optString("hybrid", "").trim();
            if (!hybrid.isEmpty()) {
                if (hullExists(hybrid)) {
                    e.hybrid = hybrid;
                    hybridHulls.add(hybrid);
                }
                else log.warn("Convergence: hybrid hull '" + hybrid + "' for '" + base + "' does not exist; skipped");
            }
            byBase.put(base, e);
        }
        // Captain Ilyra Sable's personal Severed Onslaught
        if (hullExists(ConvIds.VIGIL_HULL)) hybridHulls.add(ConvIds.VIGIL_HULL);
        log.info("Convergence: loaded stage hulls for " + byBase.size() + " base hull(s)");
    }

    /** getHullSpec throws for unknown ids on some versions, so guard both ways. */
    private static boolean hullExists(String id) {
        try {
            return Global.getSettings().getHullSpec(id) != null;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /**
     * Treats another mod's reskin as its vanilla base hull: it assimilates into
     * the base hull's stages and counts as an original (unassimilated) ship.
     */
    public static boolean registerAlias(String reskinHullId, String baseHullId) {
        Entry e = byBase.get(baseHullId);
        if (e == null || byAnyHull.containsKey(reskinHullId)) return false;
        register(e, AssimilationStage.ORIGINAL, reskinHullId);
        return true;
    }

    private static void register(Entry e, AssimilationStage st, String hullId) {
        byAnyHull.put(hullId, e);
        stageOfHull.put(hullId, st);
    }

    /** Removes the D-hull suffix so damaged hulls resolve to their clean id. */
    public static String cleanHullId(String hullId) {
        if (hullId != null && hullId.endsWith(ConvIds.D_HULL_SUFFIX)) {
            return hullId.substring(0, hullId.length() - ConvIds.D_HULL_SUFFIX.length());
        }
        return hullId;
    }

    /** Entry for any base or stage hull id, or null if this hull cannot be assimilated. */
    public static Entry entryFor(String hullId) {
        return byAnyHull.get(cleanHullId(hullId));
    }

    /** Stage implied by a hull id; ORIGINAL for unknown hulls. */
    public static AssimilationStage stageOf(String hullId) {
        AssimilationStage st = stageOfHull.get(cleanHullId(hullId));
        return st == null ? AssimilationStage.ORIGINAL : st;
    }

    private static final java.util.Set<String> hybridHulls = new java.util.HashSet<>();

    /** True for the Academy's Severed hulls. */
    public static boolean isHybrid(String hullId) {
        return hybridHulls.contains(cleanHullId(hullId));
    }

    /** Taken, Bound, Converged or Severed: hulls that can mount Convergence weapons. */
    public static boolean isConvergenceHull(String hullId) {
        return stageOf(hullId) != AssimilationStage.ORIGINAL || isHybrid(hullId);
    }

    public static Map<String, Entry> all() {
        return Collections.unmodifiableMap(byBase);
    }
}
