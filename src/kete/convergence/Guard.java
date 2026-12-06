package kete.convergence;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.util.Misc;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keeps one failing feature from taking the game down with it.
 *
 * Everything the game calls into (per-frame scripts, listeners, hullmods, load hooks) runs through
 * {@link #run}: an exception is logged (the first few times, with its stack trace) instead of crashing
 * the game. A feature that keeps failing is switched off for the rest of the session, and the player
 * gets a one-time notice. Saved state isn't touched, so the next session tries again.
 *
 * {@link #notice} is for the quiet failures: an optional integration that can't be used, a config
 * file that didn't load, something the mod expected to find in the Sector and didn't. Each is shown
 * once per session, on the campaign screen, and logged.
 */
public final class Guard {
    private static final Logger log = Global.getLogger(Guard.class);
    /** Failures after which a feature is switched off for the session. */
    public static final int LIMIT = 10;
    /** Stack traces logged per feature (the rest are counted). */
    private static final int TRACES = 3;

    private static final Map<String, Integer> failures = new HashMap<>();
    private static final Set<String> disabled = new HashSet<>();
    private static final Set<String> noticed = new HashSet<>();
    private static final Set<String> pending = new LinkedHashSet<>();

    private Guard() {}

    /** True if this feature has been switched off for the session. */
    public static boolean off(String feature) {
        return disabled.contains(feature);
    }

    /** Runs code for a feature; an exception is logged and counted instead of crashing the game. */
    public static void run(String feature, Runnable code) {
        if (disabled.contains(feature)) return;
        try {
            code.run();
        } catch (VirtualMachineError e) {
            throw e; // out of memory and the like: nothing sensible to do here
        } catch (Throwable t) {
            fail(feature, t);
        }
    }

    /** Loads a piece of the mod's data; if it fails, the player is told at once (not only after repeated failures). */
    public static void load(String what, Runnable code) {
        try {
            code.run();
        } catch (VirtualMachineError e) {
            throw e;
        } catch (Throwable t) {
            log.error("Convergence: couldn't load " + what, t);
            notice("load:" + what, "The Convergence couldn't load its " + what + "; parts of the mod won't work. "
                    + "Details are in starsector.log.");
        }
    }

    /** Records a failure: logged, and after {@link #LIMIT} of them the feature is off for the session. */
    public static void fail(String feature, Throwable t) {
        Integer n = failures.get(feature);
        n = n == null ? 1 : n + 1;
        failures.put(feature, n);
        if (n <= TRACES) log.error("Convergence: " + feature + " failed (" + n + ")", t);
        else log.error("Convergence: " + feature + " failed (" + n + "): " + t);
        if (n >= LIMIT && disabled.add(feature)) {
            log.error("Convergence: " + feature + " switched off for this session after " + n + " failures");
            notice("off:" + feature, "The Convergence: " + feature + " kept failing and has been switched off until you "
                    + "restart. Details are in starsector.log.");
        }
    }

    /** A one-time message for the player (once per session per key), logged as a warning too. */
    public static void notice(String key, String message) {
        if (!noticed.add(key)) return;
        log.warn("Convergence: " + message);
        pending.add(message);
    }

    /** Shows queued notices on the campaign screen. Runs as a transient script. */
    public static class Notices implements EveryFrameScript {
        @Override
        public boolean isDone() {
            return false;
        }

        @Override
        public boolean runWhilePaused() {
            return true;
        }

        @Override
        public void advance(float amount) {
            if (pending.isEmpty()) return;
            try {
                if (Global.getSector() == null || Global.getSector().getCampaignUI() == null) return;
                List<String> show = new ArrayList<>(pending);
                pending.clear();
                for (String m : show) Global.getSector().getCampaignUI().addMessage(m, Misc.getNegativeHighlightColor());
            } catch (Throwable t) {
                log.warn("Convergence: couldn't show a notice", t);
            }
        }
    }
}
