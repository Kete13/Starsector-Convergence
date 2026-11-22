package data.scripts.convergence.campaign;

import com.fs.starfarer.api.Global;
import org.apache.log4j.Logger;

/** Thin wrapper so all mod output appears in starsector.log under one logger. */
public final class ConvergenceLog {

    private static final Logger LOG = Global.getLogger(ConvergenceLog.class);

    private ConvergenceLog() {
    }

    public static void info(String message) {
        LOG.info("[Convergence] " + message);
    }

    public static void warn(String message) {
        LOG.warn("[Convergence] " + message);
    }

    public static void error(String message, Throwable t) {
        LOG.error("[Convergence] " + message, t);
    }

    public static void debug(String message) {
        if (Global.getSettings().optBoolean(ConvergenceIds.SETTING_VERBOSE_LOGGING, false)) {
            LOG.info("[Convergence:debug] " + message);
        }
    }
}
