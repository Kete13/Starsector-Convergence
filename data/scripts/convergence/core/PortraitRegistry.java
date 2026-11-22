package data.scripts.convergence.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Lookup from portrait set id to {@link PortraitSet}. */
public class PortraitRegistry {

    private final Map sets = new HashMap();

    public void add(PortraitSet set) {
        sets.put(set.getId(), set);
    }

    public PortraitSet get(String id) {
        if (id == null) return null;
        return (PortraitSet) sets.get(id);
    }

    public int size() {
        return sets.size();
    }

    /** Every sprite path referenced by any set, for texture preloading. */
    public List allPaths() {
        List out = new ArrayList();
        for (Iterator it = sets.values().iterator(); it.hasNext();) {
            PortraitSet set = (PortraitSet) it.next();
            for (int i = 0; i < AssimilationStage.count(); i++) {
                String p = set.getExactPath(AssimilationStage.byIndex(i));
                if (p != null && !out.contains(p)) out.add(p);
            }
        }
        Collections.sort(out);
        return out;
    }

    /**
     * The portrait a captain should show at a given stage. Uses the captain's
     * portrait set when there is one, otherwise the original portrait stored in
     * their identity. The original portrait is always the final fallback, so a
     * missing set never leaves a captain without a face.
     */
    public String resolve(CaptainIdentity identity, String stage) {
        PortraitSet set = get(identity.getPortraitSetId());
        if (set != null) {
            String p = set.getPath(stage);
            if (p != null) return p;
        }
        return identity.getOriginalPortrait();
    }
}
