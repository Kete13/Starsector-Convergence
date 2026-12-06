package kete.convergence.research;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.FullName;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import kete.convergence.CaptainIdentityTable;
import kete.convergence.StageHullTable;
import org.apache.log4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Severed crew: command crew recovered alongside rehabilitated captains, when
 * Captains, Crews & Consciousness (CCC) is installed. They're ordinary CCC crew,
 * tagged so that instead of CCC's role fleet benefit, the strongest of them in each
 * department gives Severed and Convergence ships in the player's fleet a lattice
 * benefit. Without CCC (or with a CCC that has no CrewApi) nothing here triggers.
 *
 * CCC is reached through method handles: Starsector doesn't allow java.lang.reflect.
 */
public final class SeveredCrew {
    private static final Logger log = Global.getLogger(SeveredCrew.class);
    public static final String CCC_MOD_ID = "legendary_hero_hulls";
    public static final String TAG = "convergence_severed";
    public static final String LABEL = "Severed crew";

    private static boolean resolved;
    private static MethodHandle registerTag, addCrew, leaders;

    /** Department -> strength of the strongest active Severed crew member there. */
    private static Map<String, Float> current = Collections.emptyMap();

    private SeveredCrew() {}

    // ------------------------------------------------------------------ CCC bridge

    private static void resolve() {
        if (resolved) return;
        resolved = true;
        try {
            if (!Global.getSettings().getModManager().isModEnabled(CCC_MOD_ID)) return;
            Class<?> api = Class.forName("kete.fo.CrewApi", true, SeveredCrew.class.getClassLoader());
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            registerTag = lookup.findStatic(api, "registerTag", MethodType.methodType(void.class,
                    String.class, String.class, Map.class, Map.class));
            addCrew = lookup.findStatic(api, "addCrew", MethodType.methodType(String.class,
                    String.class, String.class, String.class, String.class, String.class, long.class));
            leaders = lookup.findStatic(api, "leaders", MethodType.methodType(Map.class, String.class));
            log.info("Convergence: Captains, Crews & Consciousness found; Severed crew enabled");
        } catch (Throwable t) {
            registerTag = addCrew = leaders = null;
            log.warn("Convergence: Captains, Crews & Consciousness CrewApi not available; Severed crew disabled (" + t + ")");
            kete.convergence.Guard.notice("ccc-crew", "The Convergence: Captains, Crews & Consciousness is installed, but its crew "
                    + "interface couldn't be used, so Severed crew are off. Update CCC; details are in starsector.log.");
        }
    }

    public static boolean available() {
        resolve();
        return addCrew != null;
    }

    /** Registers the department benefit text with CCC. Call at load and when settings change. */
    public static void register() {
        if (!available() || registerTag == null) return;
        Map<String, String> shortText = new LinkedHashMap<>(), longText = new LinkedHashMap<>();
        for (Dept d : Dept.values()) {
            shortText.put(d.name(), d.shortText());
            longText.put(d.name(), d.longText());
        }
        try {
            registerTag.invoke(TAG, LABEL, shortText, longText);
        } catch (Throwable t) {
            log.warn("Convergence: couldn't register Severed crew text with CCC", t);
        }
    }

    /**
     * Adds a Severed crew member to the player's CCC roster.
     *
     * @return {name, role title, department}, or null if CCC isn't available
     */
    public static String[] add(Random rng) {
        if (!available()) return null;
        try {
            String m = severedPortrait(FullName.Gender.MALE, rng), f = severedPortrait(FullName.Gender.FEMALE, rng);
            String r = (String) addCrew.invoke(TAG, (String) null, "Galatia Academy (severed)", m, f, rng.nextLong());
            refresh();
            return r == null ? null : r.split("\\|", 3);
        } catch (Throwable t) {
            log.warn("Convergence: couldn't add a Severed crew member through CCC", t);
            return null;
        }
    }

    private static String severedPortrait(FullName.Gender g, Random rng) {
        List<String> match = new ArrayList<>();
        for (CaptainIdentityTable.SeveredPortrait p : CaptainIdentityTable.severedPool(CaptainIdentityTable.SeveredPortrait.CREW)) {
            if (p.gender == null || p.gender == g) match.add(p.path);
        }
        return match.isEmpty() ? null : match.get(rng.nextInt(match.size()));
    }

    // ------------------------------------------------------------------ rolls

    /**
     * How many crew a hand-over of {@code captains} captains using {@code nodes} nodes
     * yields: a chance per captain, and a better one per unused captain place in the
     * nodes (e.g. 4 captains in one 7-captain node leaves 3 places).
     */
    public static int roll(int captains, int nodes, Random rng) {
        if (!available()) return 0;
        int n = 0;
        for (int i = 0; i < captains; i++) if (rng.nextFloat() < ResearchConfig.crewChancePerCaptain) n++;
        int spare = Math.max(0, nodes * Math.max(1, ResearchConfig.captainsPerNode) - captains);
        for (int i = 0; i < spare; i++) if (rng.nextFloat() < ResearchConfig.crewChancePerSpareSlot) n++;
        return n;
    }

    // ------------------------------------------------------------------ fleet benefits

    /** CCC departments and the lattice benefit each gives. Values in lattice.json ("severedCrew"). */
    public enum Dept {
        COMMAND, ENGINEERING, SCIENCE, NAVIGATION, OPERATIONS, PERSONNEL;

        float value() {
            Float v = DEPT_VALUES.get(this);
            return v == null ? 0f : v;
        }

        String shortText() {
            switch (this) {
                case COMMAND: return "+" + fmt(value()) + "% lattice ship damage";
                case ENGINEERING: return "+" + fmt(value()) + "% lattice regeneration";
                case SCIENCE: return "-" + fmt(value()) + "% untended lattice penalties";
                case NAVIGATION: return "+" + fmt(value()) + "% lattice ship speed";
                case OPERATIONS: return "-" + fmt(value()) + "% lattice ship supply use";
                default: return "-" + fmt(value()) + "% lattice ship crew losses";
            }
        }

        String longText() {
            String who = " for Severed and Convergence ships in the fleet";
            switch (this) {
                case COMMAND: return "+" + fmt(value()) + "% weapon damage" + who;
                case ENGINEERING: return "+" + fmt(value()) + "% hull and armour regeneration" + who;
                case SCIENCE: return "untended lattice penalties reduced by " + fmt(value()) + "%" + who;
                case NAVIGATION: return "+" + fmt(value()) + "% maximum speed and manoeuvrability" + who;
                case OPERATIONS: return "-" + fmt(value()) + "% monthly supply use" + who;
                default: return "-" + fmt(value()) + "% crew casualties and +" + fmt(value() / 2f) + "% CR recovery" + who;
            }
        }
    }

    /** Percent at strength 1, per department; set from lattice.json and LunaLib. */
    public static final Map<Dept, Float> DEPT_VALUES = new HashMap<>();

    static {
        DEPT_VALUES.put(Dept.COMMAND, 3f);
        DEPT_VALUES.put(Dept.ENGINEERING, 10f);
        DEPT_VALUES.put(Dept.SCIENCE, 10f);
        DEPT_VALUES.put(Dept.NAVIGATION, 3f);
        DEPT_VALUES.put(Dept.OPERATIONS, 5f);
        DEPT_VALUES.put(Dept.PERSONNEL, 10f);
    }

    static String fmt(float v) {
        return Math.abs(v - Math.round(v)) < 0.01f ? String.valueOf(Math.round(v)) : String.valueOf(Math.round(v * 10f) / 10f);
    }

    /** Strength of the department's provider (0: none). */
    public static float strength(Dept d) {
        Float s = current.get(d.name());
        return s == null ? 0f : s;
    }

    /** Re-reads the providers from CCC; refreshes Convergence ship stats if they changed. */
    public static void refresh() {
        if (!available() || leaders == null) return;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Float> now = (Map<String, Float>) leaders.invoke(TAG);
            if (now == null) now = Collections.emptyMap();
            if (!now.equals(current)) {
                current = new HashMap<>(now);
                if (Global.getSector() != null && Global.getSector().getPlayerFleet() != null) {
                    for (FleetMemberAPI m : Global.getSector().getPlayerFleet().getFleetData().getMembersListCopy()) {
                        if (StageHullTable.isConvergenceHull(m.getHullSpec().getHullId())) m.updateStats();
                    }
                }
            }
        } catch (Throwable t) {
            log.warn("Convergence: couldn't read Severed crew from CCC", t);
        }
    }

    /** True if this ship belongs to the player's fleet (the crew benefits are theirs only). */
    public static boolean playerShip(MutableShipStatsAPI stats) {
        FleetMemberAPI m = stats == null ? null : stats.getFleetMember();
        return m != null && m.getFleetData() != null && m.getFleetData().getFleet() != null
                && m.getFleetData().getFleet().isPlayerFleet();
    }

    /** Dynamic stat the lattice regeneration reads in combat. */
    public static final String REGEN_STAT = "conv_lattice_regen_mult";

    /**
     * Applies the department benefits to a Severed or Convergence ship in the player's
     * fleet. Returns the factor (1 = unchanged) for untended lattice penalties.
     */
    public static float apply(MutableShipStatsAPI stats, String id) {
        if (current.isEmpty() || !playerShip(stats)) return 1f;
        float s;
        if ((s = strength(Dept.COMMAND)) > 0f) {
            float pct = Dept.COMMAND.value() * s;
            stats.getBallisticWeaponDamageMult().modifyPercent(id + "_crew", pct);
            stats.getEnergyWeaponDamageMult().modifyPercent(id + "_crew", pct);
            stats.getMissileWeaponDamageMult().modifyPercent(id + "_crew", pct);
        }
        if ((s = strength(Dept.ENGINEERING)) > 0f) {
            stats.getDynamic().getStat(REGEN_STAT).modifyPercent(id + "_crew", Dept.ENGINEERING.value() * s);
        }
        if ((s = strength(Dept.NAVIGATION)) > 0f) {
            float pct = Dept.NAVIGATION.value() * s;
            stats.getMaxSpeed().modifyPercent(id + "_crew", pct);
            stats.getAcceleration().modifyPercent(id + "_crew", pct);
            stats.getDeceleration().modifyPercent(id + "_crew", pct);
            stats.getTurnAcceleration().modifyPercent(id + "_crew", pct);
            stats.getMaxTurnRate().modifyPercent(id + "_crew", pct);
        }
        if ((s = strength(Dept.OPERATIONS)) > 0f) {
            stats.getSuppliesPerMonth().modifyMult(id + "_crew", Math.max(0.1f, 1f - Dept.OPERATIONS.value() * s / 100f));
        }
        if ((s = strength(Dept.PERSONNEL)) > 0f) {
            stats.getCrewLossMult().modifyMult(id + "_crew", Math.max(0.1f, 1f - Dept.PERSONNEL.value() * s / 100f));
            stats.getBaseCRRecoveryRatePercentPerDay().modifyPercent(id + "_crew", Dept.PERSONNEL.value() * s / 2f);
        }
        s = strength(Dept.SCIENCE);
        return s > 0f ? Math.max(0f, 1f - Dept.SCIENCE.value() * s / 100f) : 1f;
    }

    /** Keeps the provider cache fresh while in the campaign. */
    public static class Watcher implements EveryFrameScript {
        private float timer;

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
            timer -= Math.max(amount, 0.016f);
            if (timer > 0f) return;
            timer = 1f;
            refresh();
        }
    }
}
