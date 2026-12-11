package kete.convergence.world;

import com.fs.starfarer.api.Global;
import kete.convergence.AssimilationStage;
import kete.convergence.ConvIds;
import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Values from data/config/convergence/spawning.json, loaded once at application load. */
public final class SpawnConfig {
    private static final Logger log = Global.getLogger(SpawnConfig.class);
    public static final String PATH = "data/config/convergence/spawning.json";

    public static boolean testMode;
    public static float minDistanceLY = 8f;
    public static float fullDistanceLY = 20f;
    public static int maxActiveFleets = 12;

    public static float systemsRemnantMultiplier = 1f;
    public static int systemsMinCount = 2;
    public static float systemsMinSpacingLY = 4f;
    public static float systemsSalvageSiteBonus = 0.3f;
    public static float systemsDerelictThemeBonus = 1.5f;

    public static float[] residentSleepers = {1f, 2f};
    public static float residentImpostorChance = 0.35f;
    public static float regrowDays = 90f;

    public static float salvageConvergenceSystemChance = 0.25f;
    /** Unclaimed, non-Remnant, non-Convergence systems and hyperspace; x(1 + remoteness). */
    public static float salvageChance = 0.03f;
    public static float salvageCooldownDays = 30f;
    public static float[] salvageFP = {25f, 80f};

    public static float entryChance = 0.03f;
    public static float entryCooldownDays = 30f;
    public static float sleeperWeight = 1f;
    public static float impostorWeight = 2f;

    public static float[] sleeperFP = {40f, 120f};
    public static float sleeperLifetimeDays = 365f;

    public static float[] impostorFP = {25f, 70f};
    public static float impostorLifetimeDays = 45f;
    public static float impostorDetectChance = 0.15f;
    public static float impostorRevealRange = 450f;
    public static List<String> impostorNames = new ArrayList<>();
    /** Faction id -> weight for what an impostor pretends to be. */
    public static final Map<String, Float> disguiseFactions = new LinkedHashMap<>();
    public static List<String> factionDisguiseNames = new ArrayList<>();
    /** Faction id -> hull id suffixes that mark that faction's livery. */
    public static final Map<String, List<String>> factionHullMarkers = new LinkedHashMap<>();
    public static float liveryWeight = 3f;

    public static final Map<FleetKind, Map<AssimilationStage, Float>> stageMix = new EnumMap<>(FleetKind.class);

    public static int maxShipsPerFleet = 10;
    /** Converged ships every Convergence fleet has at least, even over its fleet-point budget. */
    public static int minConvergedPerFleet = 1;

    /**
     * A Convergence system's challenge rating (1 to 3) decides how many fleets live there, how big they are
     * and how far along their ships are. Index 0 is rating 1.
     */
    public static final class Rating {
        public float[] sleeperFP, impostorFP, sleepers;
        public float impostorChance;
        public int maxShips;
        public final Map<AssimilationStage, Float> mix = new EnumMap<>(AssimilationStage.class);

        Rating(float[] sleeperFP, float[] impostorFP, float[] sleepers, float impostorChance, int maxShips,
               float taken, float bound, float converged) {
            this.sleeperFP = sleeperFP;
            this.impostorFP = impostorFP;
            this.sleepers = sleepers;
            this.impostorChance = impostorChance;
            this.maxShips = maxShips;
            mix.put(AssimilationStage.TAKEN, taken);
            mix.put(AssimilationStage.BOUND, bound);
            mix.put(AssimilationStage.CONVERGED, converged);
        }
    }

    public static final int MAX_RATING = 3;
    /**
     * Threat rating by distance: the share of the way from minDistanceLY to the edge of known space where rating 2
     * and rating 3 begin.
     */
    public static float[] ratingSplits = {1f / 3f, 2f / 3f};
    public static final Rating[] ratings = {
            new Rating(new float[]{40f, 80f}, new float[]{25f, 50f}, new float[]{1f, 1f}, 0.25f, 8, 0.70f, 0.25f, 0.05f),
            new Rating(new float[]{80f, 160f}, new float[]{50f, 100f}, new float[]{1f, 2f}, 0.40f, 12, 0.40f, 0.40f, 0.20f),
            new Rating(new float[]{140f, 260f}, new float[]{90f, 160f}, new float[]{2f, 3f}, 0.60f, 16, 0.15f, 0.40f, 0.45f)};

    /** Uniform random ambush budget multiplier against the player's warship fleet points. */
    public static float ambushRatingMin = 0.9f;
    public static float ambushRatingMax = 1.3f;
    public static boolean orbitClouds = true;
    public static int orbitCloudMinCount = 2;
    public static int orbitCloudMaxCount = 3;
    public static boolean scatteredClouds = true;
    public static float orbitTriggerRange = 1400f;
    public static float orbitWindowDays = 0.5f;
    public static float orbitCooldownDays = 30f;
    public static int orbitMaxFleets = 3;
    /** Average fleets a cloud sends per window (maxFleetsPerWindow may be fractional): orbitMaxFleets, plus one more by the fraction. */
    public static float orbitFleetsPerWindow = 3.2f;
    /** Cloud fleets range from this small fleet up to the system's resident fleet size. */
    public static float cloudSmallFP = 10f;
    public static int cloudSmallShips = 3;
    public static int ambushMaxShips = 30;
    /** Salvage ambushes emerge from a nebula that forms around them (not in hyperspace). */
    public static boolean ambushMist = true;
    public static float ambushMistRadius = 840f;
    public static float ambushMistDays = 10f;

    /** Rating 1..3 (0 or less counts as 1, more than 3 as 3). */
    public static Rating rating(int r) {
        return ratings[Math.max(1, Math.min(MAX_RATING, r)) - 1];
    }
    public static float civilianWeight = 0.35f;

    private SpawnConfig() {}

    public static void load() {
        try {
            JSONObject j = Global.getSettings().getMergedJSONForMod(PATH, ConvIds.MOD_ID);
            testMode = j.optBoolean("testMode", false);
            minDistanceLY = (float) j.optDouble("minDistanceLY", minDistanceLY);
            fullDistanceLY = (float) j.optDouble("fullDistanceLY", fullDistanceLY);
            maxActiveFleets = j.optInt("maxActiveFleets", maxActiveFleets);

            JSONObject orbital = j.optJSONObject("orbitalClouds");
            if (orbital != null) {
                orbitClouds = orbital.optBoolean("enabled", true);
                orbitCloudMinCount = Math.max(2, Math.min(3, orbital.optInt("minCountPerSystem", 2)));
                orbitCloudMaxCount = Math.max(orbitCloudMinCount, Math.min(3, orbital.optInt("maxCountPerSystem", 3)));
                scatteredClouds = orbital.optBoolean("scatteredClouds", true);
                orbitTriggerRange = Math.max(100f, (float)orbital.optDouble("triggerRange", 1400));
                orbitWindowDays = Math.max(0.01f, (float)orbital.optDouble("windowDays", 0.5));
                orbitCooldownDays = Math.max(orbitWindowDays, (float)orbital.optDouble("cooldownDays", 30));
                orbitFleetsPerWindow = Math.max(1f, Math.min(6f, (float) orbital.optDouble("maxFleetsPerWindow", 3.2)));
                orbitMaxFleets = (int) Math.floor(orbitFleetsPerWindow);
                cloudSmallFP = Math.max(1f, (float) orbital.optDouble("smallFleetPoints", cloudSmallFP));
                cloudSmallShips = Math.max(1, orbital.optInt("smallShips", cloudSmallShips));
            }
            org.json.JSONArray splits = j.optJSONArray("ratingSplits");
            if (splits != null && splits.length() >= 2) {
                float a = (float) splits.optDouble(0, ratingSplits[0]), b = (float) splits.optDouble(1, ratingSplits[1]);
                a = Math.max(0f, Math.min(1f, a));
                ratingSplits = new float[]{a, Math.max(a, Math.min(1f, b))};
            }
            JSONObject sys = j.optJSONObject("systems");
            if (sys != null) {
                systemsRemnantMultiplier = (float) sys.optDouble("remnantMultiplier", systemsRemnantMultiplier);
                systemsMinCount = sys.optInt("minCount", systemsMinCount);
                systemsMinSpacingLY = (float) sys.optDouble("minSpacingLY", systemsMinSpacingLY);
                systemsSalvageSiteBonus = (float) sys.optDouble("salvageSiteBonus", systemsSalvageSiteBonus);
                systemsDerelictThemeBonus = (float) sys.optDouble("derelictThemeBonus", systemsDerelictThemeBonus);
            }
            JSONObject cs = j.optJSONObject("convergenceSystem");
            if (cs != null) {
                residentSleepers = range(cs, "sleepers", residentSleepers);
                residentImpostorChance = (float) cs.optDouble("impostorChance", residentImpostorChance);
                regrowDays = (float) cs.optDouble("regrowDays", regrowDays);
            }
            JSONObject s = j.optJSONObject("salvage");
            if (s != null) {
                salvageConvergenceSystemChance = (float) s.optDouble("convergenceSystemChance", salvageConvergenceSystemChance);
                salvageChance = (float) s.optDouble("unclaimedChance", s.optDouble("chance", salvageChance));
                salvageCooldownDays = (float) s.optDouble("cooldownDays", salvageCooldownDays);
                salvageFP = range(s, "fleetPoints", salvageFP);
                ambushRatingMin = Math.max(0.01f, (float) s.optDouble("fleetRatingMin", ambushRatingMin));
                ambushRatingMax = Math.max(ambushRatingMin, (float) s.optDouble("fleetRatingMax", ambushRatingMax));
                ambushMaxShips = s.optInt("maxShips", ambushMaxShips);
                ambushMist = s.optBoolean("mist", ambushMist);
                ambushMistRadius = (float) s.optDouble("mistRadius", ambushMistRadius);
                ambushMistDays = (float) s.optDouble("mistDays", ambushMistDays);
            }
            JSONObject e = j.optJSONObject("systemEntry");
            if (e != null) {
                entryChance = (float) e.optDouble("chance", entryChance);
                entryCooldownDays = (float) e.optDouble("cooldownDays", entryCooldownDays);
                sleeperWeight = (float) e.optDouble("sleeperWeight", sleeperWeight);
                impostorWeight = (float) e.optDouble("impostorWeight", impostorWeight);
            }
            JSONObject sl = j.optJSONObject("sleeper");
            if (sl != null) {
                sleeperFP = range(sl, "fleetPoints", sleeperFP);
                sleeperLifetimeDays = (float) sl.optDouble("lifetimeDays", sleeperLifetimeDays);
            }
            JSONObject im = j.optJSONObject("impostor");
            if (im != null) {
                impostorFP = range(im, "fleetPoints", impostorFP);
                impostorLifetimeDays = (float) im.optDouble("lifetimeDays", impostorLifetimeDays);
                impostorDetectChance = (float) im.optDouble("detectChance", impostorDetectChance);
                impostorRevealRange = (float) im.optDouble("revealRange", impostorRevealRange);
                JSONArray names = im.optJSONArray("names");
                impostorNames.clear();
                if (names != null) {
                    for (int i = 0; i < names.length(); i++) impostorNames.add(names.getString(i));
                }
            }
            if (impostorNames.isEmpty()) impostorNames.add("Independent Fleet");
            disguiseFactions.clear();
            factionDisguiseNames.clear();
            if (im != null) {
                JSONObject df = im.optJSONObject("disguiseFactions");
                if (df != null) {
                    Iterator<?> keys = df.keys();
                    while (keys.hasNext()) {
                        String f = (String) keys.next();
                        float w = (float) df.optDouble(f, 0);
                        if (w > 0f) disguiseFactions.put(f, w);
                    }
                }
                factionHullMarkers.clear();
                JSONObject mk = im.optJSONObject("factionHullMarkers");
                if (mk != null) {
                    Iterator<?> fk = mk.keys();
                    while (fk.hasNext()) {
                        String f = (String) fk.next();
                        JSONArray arr = mk.optJSONArray(f);
                        List<String> list = new ArrayList<>();
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) list.add(arr.getString(i));
                        }
                        factionHullMarkers.put(f, list);
                    }
                }
                liveryWeight = (float) im.optDouble("liveryWeight", liveryWeight);
                JSONArray fn = im.optJSONArray("factionDisguiseNames");
                if (fn != null) {
                    for (int i = 0; i < fn.length(); i++) factionDisguiseNames.add(fn.getString(i));
                }
            }
            if (disguiseFactions.isEmpty()) disguiseFactions.put("independent", 1f);
            if (factionDisguiseNames.isEmpty()) factionDisguiseNames.add("Patrol");

            stageMix.clear();
            JSONObject mix = j.optJSONObject("stageMix");
            for (FleetKind kind : FleetKind.values()) {
                Map<AssimilationStage, Float> m = new EnumMap<>(AssimilationStage.class);
                JSONObject k = mix == null ? null : mix.optJSONObject(kind.key());
                m.put(AssimilationStage.TAKEN, k == null ? 0.5f : (float) k.optDouble("taken", 0));
                m.put(AssimilationStage.BOUND, k == null ? 0.4f : (float) k.optDouble("bound", 0));
                m.put(AssimilationStage.CONVERGED, k == null ? 0.1f : (float) k.optDouble("converged", 0));
                stageMix.put(kind, m);
            }
            maxShipsPerFleet = j.optInt("maxShipsPerFleet", maxShipsPerFleet);
            minConvergedPerFleet = Math.max(0, j.optInt("minConvergedPerFleet", minConvergedPerFleet));
            JSONObject rs = j.optJSONObject("ratings");
            if (rs != null) {
                for (int i = 1; i <= MAX_RATING; i++) {
                    JSONObject o = rs.optJSONObject("" + i);
                    if (o == null) continue;
                    Rating r = ratings[i - 1];
                    r.sleeperFP = range(o, "sleeperFleetPoints", r.sleeperFP);
                    r.impostorFP = range(o, "impostorFleetPoints", r.impostorFP);
                    r.sleepers = range(o, "sleepers", r.sleepers);
                    r.impostorChance = (float) o.optDouble("impostorChance", r.impostorChance);
                    r.maxShips = o.optInt("maxShips", r.maxShips);
                    JSONObject m = o.optJSONObject("stageMix");
                    if (m != null) {
                        r.mix.put(AssimilationStage.TAKEN, (float) m.optDouble("taken", r.mix.get(AssimilationStage.TAKEN)));
                        r.mix.put(AssimilationStage.BOUND, (float) m.optDouble("bound", r.mix.get(AssimilationStage.BOUND)));
                        r.mix.put(AssimilationStage.CONVERGED, (float) m.optDouble("converged", r.mix.get(AssimilationStage.CONVERGED)));
                    }
                }
            }
            civilianWeight = (float) j.optDouble("civilianWeight", civilianWeight);
            log.info("Convergence: spawning config loaded" + (testMode ? " (TEST MODE)" : ""));
        } catch (Exception ex) {
            log.error("Convergence: could not load " + PATH + ", using defaults", ex);
            kete.convergence.Guard.notice("config:" + PATH, "The Convergence couldn't read " + PATH + " and is using its default spawning settings. "
                    + "Details are in starsector.log.");
        }
    }

    private static float[] range(JSONObject o, String key, float[] def) {
        JSONArray a = o.optJSONArray(key);
        if (a == null || a.length() < 2) return def;
        return new float[]{(float) a.optDouble(0, def[0]), (float) a.optDouble(1, def[1])};
    }

    /** A disguise faction by weight; skips factions that don't exist in this game. */
    public static String pickDisguiseFaction(Random rng) {
        float total = 0f;
        for (Map.Entry<String, Float> e : disguiseFactions.entrySet()) {
            if (Global.getSector().getFaction(e.getKey()) != null) total += e.getValue();
        }
        float r = rng.nextFloat() * total;
        for (Map.Entry<String, Float> e : disguiseFactions.entrySet()) {
            if (Global.getSector().getFaction(e.getKey()) == null) continue;
            r -= e.getValue();
            if (r <= 0f) return e.getKey();
        }
        return "independent";
    }

    /** The faction whose livery this hull id carries, or null for a plain hull. */
    public static String liveryFaction(String hullId) {
        for (Map.Entry<String, List<String>> e : factionHullMarkers.entrySet()) {
            for (String suffix : e.getValue()) {
                if (hullId.endsWith(suffix)) return e.getKey();
            }
        }
        return null;
    }

    /** Chance with test mode applied. */
    public static float chance(float c) {
        return testMode ? 1f : c;
    }

    /** Fleets for one cloud window: the whole part of orbitFleetsPerWindow, plus one with the chance of its fraction. */
    public static int rollCloudFleets(java.util.Random rng) {
        int n = (int) Math.floor(orbitFleetsPerWindow);
        return n + (rng.nextFloat() < orbitFleetsPerWindow - n ? 1 : 0);
    }

    public static float cooldown(float days) {
        return testMode ? 0f : days;
    }
}
