package data.scripts.convergence.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps one captain's assimilation stages to portrait sprite paths.
 * Loaded from data/config/convergence/portrait_sets.csv at application load;
 * not stored in saves, so updated artwork applies to existing campaigns.
 */
public class PortraitSet {

    private final String id;
    private final String gender;
    /** stage constant -> sprite path */
    private final Map paths = new HashMap();

    public PortraitSet(String id, String gender) {
        this.id = id;
        this.gender = CaptainIdentity.FEMALE.equalsIgnoreCase(gender) ? CaptainIdentity.FEMALE : CaptainIdentity.MALE;
    }

    public String getId() {
        return id;
    }

    public String getGender() {
        return gender;
    }

    public void setPath(String stage, String path) {
        if (!AssimilationStage.isValid(stage)) {
            throw new IllegalArgumentException("Not an assimilation stage: " + stage);
        }
        if (path == null || path.trim().length() == 0) {
            paths.remove(stage);
        } else {
            paths.put(stage, path.trim());
        }
    }

    /** Exact path for this stage, or null if none was configured. */
    public String getExactPath(String stage) {
        return (String) paths.get(stage);
    }

    /**
     * Path for this stage. If a stage has no art yet, falls back to the nearest
     * earlier stage that does, ending at Original. May return null if even the
     * original portrait is missing.
     */
    public String getPath(String stage) {
        int i = AssimilationStage.index(stage);
        if (i < 0) i = 0;
        for (; i >= 0; i--) {
            String p = (String) paths.get(AssimilationStage.byIndex(i));
            if (p != null) return p;
        }
        return null;
    }

    public String getOriginalPath() {
        return getExactPath(AssimilationStage.ORIGINAL);
    }
}
