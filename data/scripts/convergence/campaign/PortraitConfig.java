package data.scripts.convergence.campaign;

import com.fs.starfarer.api.Global;
import data.scripts.convergence.core.AssimilationStage;
import data.scripts.convergence.core.PortraitRegistry;
import data.scripts.convergence.core.PortraitSet;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Loads data/config/convergence/portrait_sets.csv once per game launch.
 *
 * Holding the registry in a static field is safe: it contains only strings
 * from config files, never campaign objects.
 */
public final class PortraitConfig {

    private static PortraitRegistry registry = new PortraitRegistry();

    private PortraitConfig() {
    }

    public static PortraitRegistry get() {
        return registry;
    }

    public static void load() {
        PortraitRegistry loaded = new PortraitRegistry();
        try {
            JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod(
                    "id", ConvergenceIds.PORTRAIT_SETS_CSV, ConvergenceIds.MOD_ID);
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                String id = row.optString("id", "").trim();
                if (id.length() == 0 || id.startsWith("#")) continue;
                PortraitSet set = new PortraitSet(id, row.optString("gender", "MALE"));
                for (int s = 0; s < AssimilationStage.count(); s++) {
                    String stage = AssimilationStage.byIndex(s);
                    set.setPath(stage, row.optString(stage.toLowerCase(), ""));
                }
                if (set.getOriginalPath() == null) {
                    ConvergenceLog.warn("Portrait set '" + id + "' has no original portrait; recovery would have no face to restore.");
                }
                loaded.add(set);
            }
        } catch (Exception e) {
            ConvergenceLog.error("Failed to load " + ConvergenceIds.PORTRAIT_SETS_CSV, e);
        }
        registry = loaded;
        ConvergenceLog.info("Loaded " + loaded.size() + " captain portrait set(s).");
        preloadTextures();
    }

    private static void preloadTextures() {
        List paths = registry.allPaths();
        for (Iterator it = paths.iterator(); it.hasNext();) {
            String path = (String) it.next();
            try {
                Global.getSettings().loadTexture(path);
            } catch (Exception e) {
                ConvergenceLog.error("Could not load portrait texture " + path, e);
            }
        }
    }
}
