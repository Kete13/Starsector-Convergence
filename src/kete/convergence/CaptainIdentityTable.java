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
            sets.put(id, set);
        }
        log.info("Convergence: loaded " + sets.size() + " captain identity portrait set(s)");
    }

    public static PortraitSet get(String identityId) {
        return sets.get(identityId);
    }

    public static Map<String, PortraitSet> all() {
        return Collections.unmodifiableMap(sets);
    }
}
