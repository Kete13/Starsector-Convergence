package kete.convergence;

import com.fs.starfarer.api.Global;
import org.apache.log4j.Logger;

/**
 * LunaLib is optional. This class never touches LunaLib itself; it only calls
 * LunaOverrides (which does) when LunaLib is enabled, so the mod loads fine
 * without it. Without LunaLib, the values in data/config/convergence/*.json apply.
 */
public final class LunaBridge {
    private static final Logger log = Global.getLogger(LunaBridge.class);
    public static final String LUNALIB_ID = "lunalib";

    private LunaBridge() {}

    public static boolean present() {
        return Global.getSettings().getModManager().isModEnabled(LUNALIB_ID);
    }

    /** Applies the player's LunaLib menu values over the JSON defaults, and listens for changes. */
    public static void apply() {
        if (!present()) return;
        try {
            LunaOverrides.apply();
            LunaOverrides.listen();
        } catch (Throwable t) {
            log.error("Convergence: couldn't read LunaLib settings; using the config files", t);
        }
    }
}
