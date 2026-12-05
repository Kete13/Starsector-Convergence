package kete.convergence;

import com.fs.starfarer.api.Global;
import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Portrait sets for named captain identities, from captain_identities.csv.
 * Saves store only the identity id and stage, so portrait files can be
 * replaced or re-exported without breaking existing saves.
 */
public final class CaptainIdentityTable {
    private static final Logger log = Global.getLogger(CaptainIdentityTable.class);

    public static final class PortraitSet {
        public final String identityId;
        /** M or F from the csv's gender column, so the person's gender (and name) matches the face; null if unset. */
        public com.fs.starfarer.api.characters.FullName.Gender gender;
        private final Map<AssimilationStage, String> portraits = new EnumMap<>(AssimilationStage.class);
        /** Their face after the Galatia Academy frees them (csv column "severed"), or null. */
        public String severed;

        PortraitSet(String identityId) {
            this.identityId = identityId;
        }

        /** Portrait path for a stage, or null if that stage has no portrait yet. */
        public String portraitFor(AssimilationStage stage) {
            return portraits.get(stage);
        }
    }

    private static final Map<String, PortraitSet> sets = new LinkedHashMap<>();

    private CaptainIdentityTable() {}

    public static void load() throws Exception {
        sets.clear();
        JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod(
                "identity_id", ConvIds.CAPTAIN_IDENTITIES_CSV, ConvIds.MOD_ID);
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            String id = row.optString("identity_id", "").trim();
            if (id.isEmpty()) continue;
            PortraitSet set = new PortraitSet(id);
            String g = row.optString("gender", "").trim().toUpperCase();
            if (g.startsWith("M")) set.gender = com.fs.starfarer.api.characters.FullName.Gender.MALE;
            else if (g.startsWith("F")) set.gender = com.fs.starfarer.api.characters.FullName.Gender.FEMALE;
            for (AssimilationStage st : AssimilationStage.values()) {
                String path = row.optString(st.key(), "").trim();
                if (!path.isEmpty()) set.portraits.put(st, path);
            }
            String sev = row.optString("severed", "").trim();
            if (!sev.isEmpty()) set.severed = sev;
            sets.put(id, set);
        }
        log.info("Convergence: loaded " + sets.size() + " captain identity portrait set(s)");

        severedPool.clear();
        JSONArray pool = Global.getSettings().getMergedSpreadsheetDataForMod(
                "portrait_id", SEVERED_CSV, ConvIds.MOD_ID);
        for (int i = 0; i < pool.length(); i++) {
            JSONObject row = pool.getJSONObject(i);
            String path = row.optString("portrait", "").trim();
            if (path.isEmpty()) continue;
            SeveredPortrait sp = new SeveredPortrait(row.optString("portrait_id", "").trim(), path);
            String use = row.optString("use", "").trim().toLowerCase(java.util.Locale.ROOT);
            sp.use = use.isEmpty() ? SeveredPortrait.CAPTAIN : use;
            String g = row.optString("gender", "").trim().toUpperCase();
            if (g.startsWith("M")) sp.gender = com.fs.starfarer.api.characters.FullName.Gender.MALE;
            else if (g.startsWith("F")) sp.gender = com.fs.starfarer.api.characters.FullName.Gender.FEMALE;
            severedPool.add(sp);
        }
        log.info("Convergence: loaded " + severedPool.size() + " severed captain portrait(s)");
    }

    /**
     * Faces for freed captains whose identity has no severed portrait of its own
     * (data/config/convergence/severed_portraits.csv).
     */
    public static final class SeveredPortrait {
        public final String id;
        public final String path;
        public com.fs.starfarer.api.characters.FullName.Gender gender;
        /** "captain" (freed captains) or "crew" (Severed command crew). */
        public String use = CAPTAIN;
        public static final String CAPTAIN = "captain", CREW = "crew";

        SeveredPortrait(String id, String path) {
            this.id = id;
            this.path = path;
        }
    }

    public static final String SEVERED_CSV = "data/config/convergence/severed_portraits.csv";
    private static final java.util.List<SeveredPortrait> severedPool = new java.util.ArrayList<>();

    public static java.util.List<SeveredPortrait> severedPool() {
        return Collections.unmodifiableList(severedPool);
    }

    /** Pool portraits for one use: SeveredPortrait.CAPTAIN or SeveredPortrait.CREW. */
    public static java.util.List<SeveredPortrait> severedPool(String use) {
        java.util.List<SeveredPortrait> out = new java.util.ArrayList<>();
        for (SeveredPortrait p : severedPool) if (use.equals(p.use)) out.add(p);
        return out;
    }

    public static PortraitSet get(String identityId) {
        return sets.get(identityId);
    }

    public static Map<String, PortraitSet> all() {
        return Collections.unmodifiableMap(sets);
    }
}
